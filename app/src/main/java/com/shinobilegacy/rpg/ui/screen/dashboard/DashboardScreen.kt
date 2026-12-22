package com.shinobilegacy.rpg.ui.screen.dashboard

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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Diversity3
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SportsMartialArts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.model.NinjaRank
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onOpenStats: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenJutsuLibrary: () -> Unit,
    onOpenCombat: () -> Unit,
    onOpenWorldMap: () -> Unit,
    onOpenMissions: () -> Unit,
    onOpenJournal: () -> Unit,
    onOpenRelationships: () -> Unit,
    onOpenWorldHistory: () -> Unit,
    onOpenFamilyHistory: () -> Unit,
    onOpenInventory: () -> Unit,
    onOpenClanInfo: () -> Unit,
    onReturnToMainMenu: () -> Unit
) {
    val vm: DashboardViewModel = viewModel(
        key = "dashboard-$slotId",
        factory = DashboardViewModel.Factory(slotId, saveRepository)
    )
    val session by vm.session.collectAsState()
    val journal by vm.journalEntries.collectAsState()
    val progression by vm.progression.collectAsState()
    val resolvedStoryOutcomes by vm.resolvedStoryOutcomes.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var showNoteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(session?.fullName ?: "Shinobi Dashboard") },
                actions = {
                    IconButton(onClick = { vm.createManualBackup() }) {
                        Icon(Icons.Default.Backup, contentDescription = "Manual Backup")
                    }
                    IconButton(onClick = { vm.autoSaveAndExit(onReturnToMainMenu) }) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Save & Exit")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val current = session
        if (current == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text("Loading shinobi record...", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                CharacterStatusCard(session = current)
            }

            item {
                StoryGuideCard(
                    session = current,
                    affinityDiscovered = progression?.affinityDiscovered ?: false,
                    resolvedStoryOutcomes = resolvedStoryOutcomes,
                    onOpenMissions = onOpenMissions,
                    onOpenTraining = onOpenTraining,
                    onOpenStats = onOpenStats,
                    onOpenWorldMap = onOpenWorldMap
                )
            }

            item {
                WorldContextCard(session = current)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenMissions,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Missions")
                        }
                        Button(
                            onClick = onOpenWorldMap,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Map, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("World Map")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenCombat,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.SportsMartialArts, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Combat")
                        }
                        OutlinedButton(
                            onClick = onOpenTraining,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FitnessCenter, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Training")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenJutsuLibrary,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Jutsu")
                        }
                        OutlinedButton(
                            onClick = onOpenStats,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.BarChart, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Stats & Rank")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenRelationships,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Diversity3, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Bonds & Team")
                        }
                        OutlinedButton(
                            onClick = onOpenJournal,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Book, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Journal")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenWorldHistory,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("World & Factions")
                        }
                        OutlinedButton(
                            onClick = onOpenClanInfo,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Clan")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onOpenInventory,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Backpack, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Gear & Shop")
                        }
                        OutlinedButton(
                            onClick = onOpenFamilyHistory,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.FamilyRestroom, contentDescription = null)
                            Spacer(modifier = Modifier.padding(3.dp))
                            Text("Family")
                        }
                    }
                    OutlinedButton(
                        onClick = { showNoteDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.EditNote, contentDescription = null)
                        Spacer(modifier = Modifier.padding(3.dp))
                        Text("Add Chronicle Note")
                    }
                }
            }

            item {
                Text(
                    text = "Shinobi Journal (${journal.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            items(journal, key = { it.entryId }) { entry ->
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = entry.category.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = KonohaGold
                            )
                        }
                        Text(
                            text = entry.inGameDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = entry.body,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showNoteDialog) {
        AddJournalNoteDialog(
            onDismiss = { showNoteDialog = false },
            onSave = { title, body ->
                vm.addJournalNote(title, body)
                showNoteDialog = false
            }
        )
    }
}

@Composable
private fun CharacterStatusCard(session: ActiveSessionState) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, ScrollBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = session.fullName,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = "${session.rank.displayName} • Level ${session.level} • Age ${session.ageYears}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KonohaGold
                    )
                }
                Text(
                    text = "${session.ryo} Ryō",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold
                )
            }

            Text(
                text = "Clan: ${session.clanName} • Village: ${session.villageName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Background: ${session.backgroundName} • Personality: ${session.personality} • ${session.gender}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (session.isRogue) {
                    "ROGUE NINJA (Wanted Lv.${session.wantedLevel} • Bounty ${session.bountyRyo} Ryō)"
                } else {
                    "Bloodline: ${session.bloodlineStatus.displayName} • Village Reputation: ${if (session.villageReputation >= 0) "+${session.villageReputation}" else "${session.villageReputation}"}"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (session.isRogue) CrimsonSeal else KonohaGold
            )

            VitalBar(
                label = "Health",
                current = session.currentHealth,
                max = session.maxHealth,
                color = CrimsonSeal
            )
            VitalBar(
                label = "Chakra",
                current = session.currentChakra,
                max = session.maxChakra,
                color = ChakraBlue
            )
            VitalBar(
                label = "Stamina",
                current = session.currentStamina,
                max = session.maxStamina,
                color = JadeStamina
            )
        }
    }
}

@Composable
private fun StoryGuideCard(
    session: ActiveSessionState,
    affinityDiscovered: Boolean,
    resolvedStoryOutcomes: Map<String, MissionStatus>,
    onOpenMissions: () -> Unit,
    onOpenTraining: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenWorldMap: () -> Unit
) {
    val ch1Status = resolvedStoryOutcomes["story_accord_ch1"]
    val ch2Status = resolvedStoryOutcomes["story_accord_ch2"]
    val ch3Status = resolvedStoryOutcomes["story_accord_ch3"]

    val (stepTitle, guidance, ctaLabel, ctaAction) = when {
        ch1Status == null -> QuadGuide(
            "Story Guide — Begin Chapter 1",
            "Start the alternate-timeline storyline by opening Missions and selecting '[Story Ch.1] Whispers at Kannabi Crossing'. Both success and failure permanently shape the world!",
            "Start Story Chapter 1",
            onOpenMissions
        )
        session.level < 2 -> QuadGuide(
            "Next Step — Academy Training",
            if (ch1Status == MissionStatus.FAILED) {
                "The Ash-Vow Syndicate escaped Kannabi Crossing with the forged seals! Train at the Training Grounds to grow stronger before Chapter 2."
            } else {
                "You exposed Kurogami's ink signature at Kannabi Crossing! Train at the Training Grounds to reach Level 2 and unlock your Chakra Affinity Test."
            },
            "Go to Training Grounds",
            onOpenTraining
        )
        !affinityDiscovered -> QuadGuide(
            "Next Step — Discover Your Chakra Nature",
            "You're ready for Chakra Induction Paper! Open Stats & Rank to reveal your primary elemental affinity (Fire, Wind, Lightning, Earth, or Water).",
            "Take Affinity Test",
            onOpenStats
        )
        session.rank == NinjaRank.ACADEMY_STUDENT && !session.isRogue -> QuadGuide(
            "Next Step — Graduate to Genin",
            "Train to Level 3+ (5 training sessions, Ninjutsu 14+, Chakra Control 14+, Taijutsu 12+), then open Stats & Rank to pass the Academy Graduation Exam.",
            "Check Graduation Exam",
            onOpenStats
        )
        ch2Status == null -> QuadGuide(
            "Story Guide — Chapter 2: Missing Envoy",
            if (ch1Status == MissionStatus.FAILED) {
                "Because the Syndicate escaped Chapter 1, security at Three-Wolves Summit is heightened (+2 Difficulty). Reach Level 5+ as a Genin to launch Chapter 2!"
            } else {
                "Your Chapter 1 intel gives you an edge (-1 Difficulty) at Three-Wolves Summit. Reach Level 5+ as a Genin to launch Chapter 2!"
            },
            "Open Mission Board",
            onOpenMissions
        )
        ch3Status == null -> QuadGuide(
            "Story Guide — Chapter 3: Ultimatum at the Valley",
            if (ch2Status == MissionStatus.FAILED) {
                "Peace talks collapsed after Chapter 2! Kurogami's barrier-breaker is nearly charged at the Valley of the End. Reach Level 8+ to confront him!"
            } else {
                "Mediator Takeshi warned the Kage! Reach Level 8+ and open Missions to confront Kurogami in '[Story Ch.3] Ultimatum at the Valley'."
            },
            "Open Mission Board",
            onOpenMissions
        )
        else -> QuadGuide(
            if (ch3Status == MissionStatus.FAILED) "The Fractured Peace — Open Sandbox" else "Guardian of the Accord — Open Sandbox",
            if (ch3Status == MissionStatus.FAILED) {
                "Kurogami's partial detonation reshaped border politics. Survive the fallout, rise in rank, join ANBU or Akatsuki, or build your generational legacy."
            } else {
                "The Shattered Accord arc is complete! Pursue Chunin/Jonin/Kage promotions, explore secret ruins on the World Map, or start a family legacy."
            },
            "Explore World Map",
            onOpenWorldMap
        )
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.5.dp, KonohaGold)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stepTitle,
                style = MaterialTheme.typography.titleMedium,
                color = KonohaGold,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = guidance,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = ctaAction,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(ctaLabel)
            }
        }
    }
}

private data class QuadGuide(
    val title: String,
    val body: String,
    val buttonLabel: String,
    val action: () -> Unit
)

@Composable
private fun WorldContextCard(session: ActiveSessionState) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, ScrollBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = session.timelineName,
                style = MaterialTheme.typography.titleMedium,
                color = KonohaGold
            )
            Text(
                text = "Date: ${session.calendar.formatted()}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Location: ${session.currentLocation}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "Activity: ${session.currentActivity}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "World Seed #${session.worldSeed} • Generation ${session.generationNumber}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun VitalBar(
    label: String,
    current: Int,
    max: Int,
    color: Color
) {
    val progress = if (max > 0) (current.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium)
            Text(text = "$current / $max", style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp),
            color = color
        )
    }
}

@Composable
private fun AddJournalNoteDialog(
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Chronicle Entry") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Entry Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Notes") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, body) },
                enabled = title.isNotBlank() && body.isNotBlank()
            ) {
                Text("Save Entry")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
