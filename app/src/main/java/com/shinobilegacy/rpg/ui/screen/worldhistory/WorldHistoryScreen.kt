package com.shinobilegacy.rpg.ui.screen.worldhistory

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.domain.logic.WorldSimulationEngine
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldHistoryScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val session by remember(slotId) { saveRepository.observeActiveSession(slotId) }.collectAsState(initial = null)
    val worldId = session?.worldStateId
    val charId = session?.characterId
    LaunchedEffect(worldId) {
        if (worldId != null) saveRepository.ensureWorldSimulationSeeded(worldId)
    }

    val villages by remember(worldId) {
        if (worldId == null) flowOf(emptyList()) else saveRepository.observeVillageStates(worldId)
    }.collectAsState(initial = emptyList())
    val events by remember(worldId) {
        if (worldId == null) flowOf(emptyList()) else saveRepository.observeWorldEvents(worldId)
    }.collectAsState(initial = emptyList())
    val progression by remember(charId) {
        if (charId == null) flowOf(null) else saveRepository.observeProgression(charId)
    }.collectAsState(initial = null)
    val joinedOrgs by remember(charId) {
        if (charId == null) flowOf(emptyList()) else saveRepository.observeCharacterOrganizations(charId)
    }.collectAsState(initial = emptyList())

    val allOrganizations = remember { saveRepository.getAllOrganizations() }
    val joinedOrgIds = remember(joinedOrgs) { joinedOrgs.map { it.organizationId }.toSet() }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("World History & Factions") },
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
                Text("Reading world dispatches...")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Events (${events.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Villages (${villages.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Factions") })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                border = BorderStroke(1.dp, KonohaAmber)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "World Seed #${s.worldSeed} • ${s.calendar.formatted()}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KonohaGold
                                    )
                                    Text(
                                        text = "The shinobi world evolves independently of player participation. Advance a week to receive regional intelligence dispatches and simulate geopolitical shifts.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                when (val res = saveRepository.simulateWorldDispatchWeek(slotId, 7)) {
                                                    is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                    is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Public, contentDescription = null)
                                        Spacer(modifier = Modifier.padding(3.dp))
                                        Text("Advance 7 Days & Receive World Dispatch")
                                    }
                                }
                            }
                        }

                        if (events.isEmpty()) {
                            item {
                                Text(
                                    text = "No major regional dispatches recorded yet in this timeline.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(events, key = { it.recordId }) { evt ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                    border = BorderStroke(1.dp, ScrollBorder)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(evt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Text(evt.category.displayName, style = MaterialTheme.typography.labelMedium, color = KonohaGold)
                                        }
                                        Text("${evt.affectedVillageName} • ${evt.inGameDate}", style = MaterialTheme.typography.labelMedium, color = ChakraBlue)
                                        Text(evt.description, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item { Spacer(modifier = Modifier.height(4.dp)) }
                        items(villages, key = { it.villageId }) { v ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                border = BorderStroke(1.dp, if (v.politicalTension >= 55) CrimsonSeal else ScrollBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(v.villageName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = v.allianceStatus,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (v.politicalTension >= 55) CrimsonSeal else JadeStamina
                                        )
                                    }
                                    Text("Leadership: ${v.leaderTitle}", style = MaterialTheme.typography.labelMedium, color = KonohaGold)
                                    VillageMetricBar("Political Tension", v.politicalTension, CrimsonSeal)
                                    VillageMetricBar("Military Strength", v.militaryStrength, KonohaAmber)
                                    VillageMetricBar("Resources", v.resources, JadeStamina)
                                    VillageMetricBar("Security", v.securityLevel, ChakraBlue)
                                }
                            }
                        }
                    }

                    2 -> {
                        item { Spacer(modifier = Modifier.height(4.dp)) }
                        val p = progression
                        items(allOrganizations, key = { it.id }) { org ->
                            val isMember = org.id in joinedOrgIds
                            val tempChar = CharacterEntity(
                                characterId = s.characterId,
                                worldStateId = s.worldStateId,
                                firstName = s.firstName,
                                surname = s.surname,
                                clanId = s.clanId,
                                clanName = s.clanName,
                                villageId = s.villageId,
                                villageName = s.villageName,
                                villageReputation = s.villageReputation,
                                currentLocationId = s.currentLocationId,
                                currentLocation = s.currentLocation,
                                isRogue = s.isRogue,
                                bountyRyo = s.bountyRyo,
                                wantedLevel = s.wantedLevel,
                                ageYears = s.ageYears,
                                rank = s.rank,
                                level = s.level,
                                experience = s.experience,
                                currentHealth = s.currentHealth,
                                maxHealth = s.maxHealth,
                                currentChakra = s.currentChakra,
                                maxChakra = s.maxChakra,
                                currentStamina = s.currentStamina,
                                maxStamina = s.maxStamina,
                                ryo = s.ryo,
                                isAlive = s.isAlive,
                                currentActivity = s.currentActivity
                            )
                            val unmet = if (p != null) WorldSimulationEngine.checkOrganizationEligibility(org, tempChar, p) else emptyList()

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                border = BorderStroke(1.dp, if (isMember) JadeStamina else ScrollBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(org.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text(
                                            text = if (isMember) "MEMBER" else org.category,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isMember) JadeStamina else KonohaGold
                                        )
                                    }
                                    Text(org.description, style = MaterialTheme.typography.bodyMedium)
                                    Text("Perks: ${org.perkSummary}", style = MaterialTheme.typography.labelMedium, color = ChakraBlue)
                                    Text("Consequences: ${org.consequences}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!isMember && unmet.isNotEmpty()) {
                                        unmet.forEach { reason ->
                                            Text("• $reason", style = MaterialTheme.typography.labelMedium, color = CrimsonSeal)
                                        }
                                    }
                                    if (isMember) {
                                        OutlinedButton(
                                            onClick = {
                                                scope.launch {
                                                    when (val res = saveRepository.toggleOrganizationMembership(slotId, org.id)) {
                                                        is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                        is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text("Resign from ${org.name}") }
                                    } else {
                                        Button(
                                            onClick = {
                                                scope.launch {
                                                    when (val res = saveRepository.toggleOrganizationMembership(slotId, org.id)) {
                                                        is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                        is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                                    }
                                                }
                                            },
                                            enabled = unmet.isEmpty(),
                                            modifier = Modifier.fillMaxWidth()
                                        ) { Text(if (unmet.isEmpty()) "Join ${org.name}" else "Requirements Not Met") }
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun VillageMetricBar(label: String, value: Int, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label ($value)", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.42f))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(0.58f)
                .height(6.dp)
                .padding(top = 4.dp),
            color = color
        )
    }
}
