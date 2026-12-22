package com.shinobilegacy.rpg.ui.screen.worldmap

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.model.LocationType
import com.shinobilegacy.rpg.domain.model.WorldLocationDefinition
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import com.shinobilegacy.rpg.ui.theme.ShinobiInk
import kotlin.math.hypot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldMapScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val vm: WorldMapViewModel = viewModel(
        key = "worldmap-$slotId",
        factory = WorldMapViewModel.Factory(slotId, saveRepository)
    )
    val session by vm.session.collectAsState()
    val discoveredIds by vm.discoveredIds.collectAsState()
    val selectedLocationId by vm.selectedLocationId.collectAsState()
    val lastOutcome by vm.lastOutcome.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDefectDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Shinobi World Map") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val s = session
        if (s == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
            ) {
                Text("Unrolling world map...")
            }
            return@Scaffold
        }

        val discoveredLocations = remember(discoveredIds, vm.allLocations) {
            vm.allLocations.filter { it.id in discoveredIds }
        }
        val currentLocation = remember(s.currentLocationId, vm.allLocations) {
            vm.allLocations.firstOrNull { it.id == s.currentLocationId }
        }
        val selectedLocation = remember(selectedLocationId, s.currentLocationId, discoveredLocations) {
            discoveredLocations.firstOrNull { it.id == selectedLocationId } ?: currentLocation
        }
        val travelPreview = remember(s.currentLocationId, s.calendar, selectedLocation?.id, s.isRogue) {
            if (selectedLocation != null) vm.buildTravelPreview(s, selectedLocation) else null
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                // Interactive Tactical Map Canvas
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ShinobiInk),
                    border = BorderStroke(1.dp, KonohaAmber)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Discovered: ${discoveredLocations.size} / ${vm.allLocations.size} Territories",
                                style = MaterialTheme.typography.labelMedium,
                                color = KonohaGold
                            )
                            Text(
                                text = s.calendar.formatted(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        InteractiveShinobiMapCanvas(
                            discoveredLocations = discoveredLocations,
                            currentLocationId = s.currentLocationId,
                            selectedLocationId = selectedLocation?.id,
                            onSelectLocation = vm::selectLocation
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Tap any pin on the map or select a territory below. Amber = You • Blue = Village • Green = Frontier • Red = Secret/Ruins",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            lastOutcome?.let { outcome ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, JadeStamina)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Travel & Scouting Log (${outcome.weather.displayName})",
                                style = MaterialTheme.typography.titleMedium,
                                color = KonohaGold
                            )
                            Text(outcome.narrative, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // Current location actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { vm.exploreCurrent() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Explore, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Explore (1d)")
                    }
                    if (currentLocation?.type == LocationType.HIDDEN_VILLAGE && !s.isRogue) {
                        OutlinedButton(
                            onClick = { vm.visitClinic() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.LocalHospital, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Clinic (60 Ryō)")
                        }
                    }
                }
            }

            // Selected Location Details & Travel Button
            selectedLocation?.let { loc ->
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, KonohaAmber)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = loc.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Danger ${loc.dangerRating}/5",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (loc.dangerRating >= 4) CrimsonSeal else KonohaGold
                                )
                            }
                            Text(
                                text = "${loc.nation} • ${loc.type.displayName}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChakraBlue
                            )
                            Text(loc.description, style = MaterialTheme.typography.bodyMedium)
                            Text("Leadership: ${loc.leadership}", style = MaterialTheme.typography.labelMedium)
                            Text("Security: ${loc.securityLevel}", style = MaterialTheme.typography.labelMedium)
                            Text("Politics: ${loc.politicalStance}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Facilities: ${loc.facilities.joinToString(", ")}", style = MaterialTheme.typography.labelMedium, color = KonohaGold)

                            if (travelPreview != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Route: ${travelPreview.estimatedDays} day(s) • ${travelPreview.weather.displayName} • -${travelPreview.staminaCost} Stamina • ${travelPreview.encounterRiskPercent}% Encounter Risk",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KonohaAmber
                                )
                                Button(
                                    onClick = { vm.travel(travelPreview) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Travel to ${loc.name}")
                                }
                            } else {
                                Text(
                                    text = "You are currently here.",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = JadeStamina
                                )
                            }
                        }
                    }
                }
            }

            // Rogue Ninja / Allegiance Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(1.dp, if (s.isRogue) CrimsonSeal else ScrollBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (s.isRogue) "BINGO BOOK: WANTED ROGUE NINJA" else "Village Allegiance: ${s.villageName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (s.isRogue) CrimsonSeal else KonohaGold
                        )
                        if (s.isRogue) {
                            Text(
                                text = "Bounty: ${s.bountyRyo} Ryō • Wanted Level ${s.wantedLevel}/5 • Hunter-nin actively pursue you on the road.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Text(
                                text = "You may abandon village service at any time to live outside the law as a Rogue Ninja. This is permanent and turns your home village hostile.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = { showDefectDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonSeal)
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("Defect & Become Rogue Ninja")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Discovered Territories (${discoveredLocations.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold
                )
            }

            items(discoveredLocations, key = { it.id }) { loc ->
                val isHere = loc.id == s.currentLocationId
                val isSelected = loc.id == selectedLocation?.id
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.selectLocation(loc.id) },
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isHere) KonohaAmber else ScrollBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = loc.name + if (isHere) " (Here)" else "",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${loc.nation} • ${loc.type.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Danger ${loc.dangerRating}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (loc.dangerRating >= 4) CrimsonSeal else KonohaGold
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showDefectDialog) {
        AlertDialog(
            onDismissRequest = { showDefectDialog = false },
            title = { Text("Defect as a Rogue Ninja?") },
            text = {
                Text(
                    "Slashing your headband makes you a Wanted Missing-Nin in the Bingo Book. Your home village becomes permanently hostile, a bounty is placed on your head, and Hunter-nin will hunt you during travel."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDefectDialog = false
                        vm.defectBecomeRogue()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonSeal)
                ) {
                    Text("Slash Headband & Defect")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDefectDialog = false }) { Text("Remain Loyal") }
            }
        )
    }
}

@Composable
private fun InteractiveShinobiMapCanvas(
    discoveredLocations: List<WorldLocationDefinition>,
    currentLocationId: String,
    selectedLocationId: String?,
    onSelectLocation: (String) -> Unit
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .pointerInput(discoveredLocations) {
                detectTapGestures { tapOffset ->
                    val hit = discoveredLocations.minByOrNull { loc ->
                        val px = loc.mapX * size.width
                        val py = loc.mapY * size.height
                        hypot((tapOffset.x - px).toDouble(), (tapOffset.y - py).toDouble())
                    }
                    if (hit != null) {
                        val px = hit.mapX * size.width
                        val py = hit.mapY * size.height
                        if (hypot((tapOffset.x - px).toDouble(), (tapOffset.y - py).toDouble()) <= 64.0) {
                            onSelectLocation(hit.id)
                        }
                    }
                }
            }
    ) {
        // Subtle map grid lines
        for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(ScrollBorder.copy(alpha = 0.35f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            val x = size.width * (i / 4f)
            drawLine(ScrollBorder.copy(alpha = 0.35f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        }

        val locMap = discoveredLocations.associateBy { it.id }
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

        // Draw routes between discovered nodes
        discoveredLocations.forEach { loc ->
            val start = Offset(loc.mapX * size.width, loc.mapY * size.height)
            loc.connectedIds.forEach { targetId ->
                val target = locMap[targetId]
                if (target != null && loc.id < target.id) {
                    val end = Offset(target.mapX * size.width, target.mapY * size.height)
                    drawLine(
                        color = ScrollBorder,
                        start = start,
                        end = end,
                        strokeWidth = 2.5f,
                        pathEffect = dash
                    )
                }
            }
        }

        // Draw location pins
        discoveredLocations.forEach { loc ->
            val center = Offset(loc.mapX * size.width, loc.mapY * size.height)
            val isHere = loc.id == currentLocationId
            val isSelected = loc.id == selectedLocationId
            val pinColor = when {
                isHere -> KonohaAmber
                loc.isSecret || loc.type == LocationType.HIDEOUT || loc.type == LocationType.RUINS -> CrimsonSeal
                loc.type == LocationType.HIDDEN_VILLAGE -> ChakraBlue
                else -> JadeStamina
            }
            if (isSelected || isHere) {
                drawCircle(
                    color = pinColor.copy(alpha = 0.30f),
                    radius = if (isHere) 20f else 16f,
                    center = center
                )
            }
            drawCircle(
                color = pinColor,
                radius = if (isHere) 10f else 7.5f,
                center = center
            )
        }
    }
}
