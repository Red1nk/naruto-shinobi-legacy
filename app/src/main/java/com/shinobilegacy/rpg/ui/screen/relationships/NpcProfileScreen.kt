package com.shinobilegacy.rpg.ui.screen.relationships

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shinobilegacy.rpg.domain.logic.NpcEngine
import com.shinobilegacy.rpg.domain.model.NpcInteractionType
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
fun NpcProfileScreen(
    slotId: String,
    npcId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val def = remember(npcId) { saveRepository.findNpcById(npcId) }
    val session by remember(slotId) { saveRepository.observeActiveSession(slotId) }.collectAsState(initial = null)
    val worldId = session?.worldStateId
    val npcState by remember(worldId, npcId) {
        if (worldId == null) flowOf(null) else saveRepository.observeNpcState(worldId, npcId)
    }.collectAsState(initial = null)
    val memories by remember(worldId, npcId) {
        if (worldId == null) flowOf(emptyList()) else saveRepository.observeNpcMemories(worldId, npcId)
    }.collectAsState(initial = emptyList())

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(def?.name ?: "NPC Profile") },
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
        val state = npcState
        if (def == null || s == null || state == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
            ) {
                Text("Loading NPC dossier...")
            }
            return@Scaffold
        }

        val greeting = remember(state, memories, s.villageReputation) {
            NpcEngine.buildContextualGreeting(def, state, memories, s.villageReputation)
        }
        val currentAbsDay = NpcEngine.absoluteDay(s.calendar.year, s.calendar.month, s.calendar.day)
        val cdLeft = NpcEngine.cooldownDaysRemaining(state, currentAbsDay)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(1.dp, KonohaAmber)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(def.name, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "${state.rank.displayName} • Age ${state.ageYears} • ${def.clanName} • ${NpcEngine.relationshipLabel(state)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = KonohaGold
                        )
                        Text("Location: ${def.currentLocationName} • Status: ${state.statusNote}", style = MaterialTheme.typography.bodyMedium, color = ChakraBlue)
                        Text("Personality: ${def.personality}", style = MaterialTheme.typography.bodyMedium)
                        Text("Background: ${def.background}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Skills: ${def.skills.joinToString(", ")}", style = MaterialTheme.typography.labelMedium)
                        Text("Goal: ${def.goals}", style = MaterialTheme.typography.labelMedium, color = JadeStamina)
                        Text("Fear: ${def.fears}", style = MaterialTheme.typography.labelMedium, color = CrimsonSeal)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(1.dp, ChakraBlue)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("${def.name} says:", style = MaterialTheme.typography.labelLarge, color = KonohaGold)
                        Text("\"$greeting\"", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(1.dp, ScrollBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Relationship Standing", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                        AxisBar("Friendship", state.friendship, JadeStamina)
                        AxisBar("Trust", state.trust, ChakraBlue)
                        AxisBar("Respect", state.respect, KonohaGold)
                        AxisBar("Rivalry", state.rivalry, KonohaAmber)
                        AxisBar("Romance", state.romance, Color(0xFFE06D94))
                        AxisBar("Hostility", state.hostility, CrimsonSeal)
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Dialogue & Interactions (1 Day • 7-Day Cooldown)", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                    Text(
                        text = if (cdLeft > 0) {
                            "${def.name} is busy on shinobi duties — available again in $cdLeft in-game day(s)."
                        } else {
                            "Available now. Outcomes scale with your Intelligence, Taijutsu, and Village Reputation."
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (cdLeft > 0) CrimsonSeal else JadeStamina
                    )
                }
            }

            items(NpcInteractionType.entries) { action ->
                val isHostileAction = action == NpcInteractionType.PROVOKE
                val requirementHint = when (action) {
                    NpcInteractionType.TALK_KINDLY -> "Cost: 25 Ryō • Check: Intelligence & Reputation"
                    NpcInteractionType.RESPECTFUL_SPAR -> "Cost: 20 Stamina, +14% Fatigue • Check: Taijutsu vs. Rank"
                    NpcInteractionType.DECLARE_RIVALRY -> "Requires: Respect 20+ • Check: Respect"
                    NpcInteractionType.DEEPEN_BOND -> "Requires: Friendship 40+, Trust 35+, Hostility < 15, appropriate age"
                    NpcInteractionType.PROVOKE -> "No cost • Permanently damages trust & adds insult memory"
                }
                Button(
                    onClick = {
                        scope.launch {
                            when (val res = saveRepository.interactWithNpc(slotId, npcId, action)) {
                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value.summary)
                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                            }
                        }
                    },
                    enabled = cdLeft == 0,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isHostileAction) CrimsonSeal else KonohaAmber
                    )
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(action.label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(action.description, style = MaterialTheme.typography.labelMedium)
                        Text(requirementHint, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            item {
                Text(
                    text = "Structured Memory Ledger (${memories.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (memories.isEmpty()) {
                item {
                    Text(
                        text = "${def.name} has no notable memories of you yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(memories, key = { it.memoryId }) { mem ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, ScrollBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(mem.memoryType.displayName, style = MaterialTheme.typography.labelLarge, color = KonohaGold)
                                Text(mem.inGameDate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(mem.summary, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
private fun AxisBar(label: String, value: Int, color: Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label ($value)", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.35f))
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(0.65f)
                .height(6.dp)
                .padding(top = 4.dp),
            color = color
        )
    }
}
