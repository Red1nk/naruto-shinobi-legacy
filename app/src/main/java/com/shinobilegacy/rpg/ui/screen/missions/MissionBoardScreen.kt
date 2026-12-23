package com.shinobilegacy.rpg.ui.screen.missions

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.logic.MissionEngine
import com.shinobilegacy.rpg.domain.model.MissionCategory
import com.shinobilegacy.rpg.domain.model.MissionDefinition
import com.shinobilegacy.rpg.domain.model.MissionRank
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissionBoardScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val vm: MissionBoardViewModel = viewModel(
        key = "missions-$slotId",
        factory = MissionBoardViewModel.Factory(slotId, saveRepository)
    )
    val session by vm.session.collectAsState()
    val records by vm.missionRecords.collectAsState()
    val activeMission by vm.activeMission.collectAsState()
    val selectedPrelude by vm.selectedPrelude.collectAsState()
    val lastResolution by vm.lastResolution.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var rankFilter by remember { androidx.compose.runtime.mutableStateOf("ALL") }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(activeMission?.title ?: "Mission Board & Story") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (activeMission != null) vm.dismissBriefing() else onBack()
                    }) {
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
                Text("Opening mission desk...")
            }
            return@Scaffold
        }

        val currentBriefing = activeMission
        if (currentBriefing != null) {
            val (branchMod, branchNote) = vm.storyBranchInfo(currentBriefing, records)
            val preludeScene = remember(currentBriefing.id) { MissionEngine.getPreludeScene(currentBriefing) }
            val chosenPrelude = selectedPrelude
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, KonohaAmber)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${currentBriefing.rank.displayName} • ${currentBriefing.category.displayName} • ${if (chosenPrelude == null) "Stage 1: Dialogue & Approach" else "Stage 2: Decisive Climax"}",
                                style = MaterialTheme.typography.labelLarge,
                                color = KonohaGold
                            )
                            Text(currentBriefing.title, style = MaterialTheme.typography.headlineSmall)
                            Text(preludeScene.settingText, style = MaterialTheme.typography.bodyMedium)
                            if (branchNote != null) {
                                Text(
                                    text = branchNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (branchMod > 0) CrimsonSeal else JadeStamina
                                )
                            }
                            Text("Objective: ${currentBriefing.objectives}", style = MaterialTheme.typography.bodyMedium, color = ChakraBlue)
                            Text(
                                text = "Location: ${currentBriefing.locationName} • Duration: ${currentBriefing.daysRequired}d • Risk: ${currentBriefing.riskLevel} • Base: +${currentBriefing.xpReward} XP, +${currentBriefing.ryoReward} Ryō",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (chosenPrelude == null) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(1.dp, ChakraBlue)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${preludeScene.speakerName} (${preludeScene.speakerRole})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KonohaGold
                                )
                                Text(preludeScene.openingDialogue, style = MaterialTheme.typography.bodyLarge)
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Choose Your Response",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold
                        )
                    }
                    items(preludeScene.choices, key = { it.id }) { pChoice ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(1.dp, ScrollBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(pChoice.dialogueOption, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Button(
                                    onClick = { vm.selectPreludeChoice(pChoice) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Respond & Advance Scene")
                                }
                            }
                        }
                    }
                } else {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(1.dp, JadeStamina)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "You said: ${chosenPrelude.dialogueOption}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${preludeScene.speakerName}: ${chosenPrelude.responseDialogue}",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = chosenPrelude.sceneTwist,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KonohaGold
                                )
                            }
                        }
                    }
                    item {
                        Text(
                            text = "Stage 2: Commit Your Decisive Action",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold
                        )
                    }
                    items(currentBriefing.choices, key = { it.id }) { choice ->
                        val totalMod = branchMod + chosenPrelude.climaxDifficultyDelta
                        val effectiveDiff = (choice.difficulty + totalMod).coerceAtLeast(8)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(1.dp, ScrollBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(choice.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Check: ${choice.statCheck} (Difficulty $effectiveDiff" +
                                        (if (totalMod != 0) ", ${if (totalMod > 0) "+$totalMod" else "$totalMod"} scene/story mod" else "") + ")",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KonohaGold
                                )
                                Button(
                                    onClick = { vm.chooseApproach(choice) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Execute Decision")
                                }
                            }
                        }
                    }
                }
                item {
                    OutlinedButton(
                        onClick = { vm.abandonActiveMission() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonSeal)
                    ) {
                        Text("Abandon Mission (-5 Reputation)")
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
            return@Scaffold
        }

        val sandboxMissions = remember(s.worldSeed, s.calendar, s.rank, s.isRogue, s.currentLocation) {
            vm.generateSandboxContracts(s)
        }
        val sortedAuthored = remember(vm.authoredMissions) {
            vm.authoredMissions.sortedWith(
                compareByDescending<MissionDefinition> { it.category == MissionCategory.MAIN_STORY }
                    .thenBy { it.storyChapter }
                    .thenBy { it.minLevel }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Story & Desk") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Sandbox (3)") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History (${records.size})") })
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                lastResolution?.let { res ->
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(
                                1.dp,
                                if (res.status == MissionStatus.COMPLETED) JadeStamina else CrimsonSeal
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${res.status.displayName}: ${res.missionTitle}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (res.status == MissionStatus.COMPLETED) JadeStamina else CrimsonSeal
                                )
                                Text(res.narrative, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "XP +${res.xpGained} • Ryō +${res.ryoDelta} • Rep ${if (res.reputationDelta >= 0) "+${res.reputationDelta}" else "${res.reputationDelta}"}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KonohaGold
                                )
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        val filteredAuthored = sortedAuthored.filter { m ->
                            when (rankFilter) {
                                "STORY" -> m.category == MissionCategory.MAIN_STORY
                                "D" -> m.rank == MissionRank.D && m.category != MissionCategory.MAIN_STORY
                                "C" -> m.rank == MissionRank.C && m.category != MissionCategory.MAIN_STORY
                                "B" -> m.rank == MissionRank.B && m.category != MissionCategory.MAIN_STORY
                                "A" -> m.rank == MissionRank.A && m.category != MissionCategory.MAIN_STORY
                                "S" -> m.rank == MissionRank.S && m.category != MissionCategory.MAIN_STORY
                                else -> true
                            }
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Storyline & Rank Contracts (${filteredAuthored.size} shown)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = KonohaGold,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val filters = listOf("ALL" to "All", "STORY" to "Story", "D" to "D-Rank", "C" to "C-Rank", "B" to "B-Rank", "A" to "A-Rank", "S" to "S-Rank")
                                    items(filters) { (key, label) ->
                                        FilterChip(
                                            selected = rankFilter == key,
                                            onClick = { rankFilter = key },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }
                        items(filteredAuthored, key = { it.id }) { mission ->
                            val err = vm.eligibilityError(mission, s, records)
                            MissionBoardCard(
                                mission = mission,
                                eligibilityError = err,
                                onAccept = { vm.acceptMission(mission) }
                            )
                        }
                    }
                    1 -> {
                        item {
                            Text(
                                text = "Procedural Field Contracts (Refreshes every 3 in-game days)",
                                style = MaterialTheme.typography.labelLarge,
                                color = KonohaGold,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(sandboxMissions, key = { it.id }) { mission ->
                            val err = vm.eligibilityError(mission, s, records)
                            MissionBoardCard(
                                mission = mission,
                                eligibilityError = err,
                                onAccept = { vm.acceptMission(mission) }
                            )
                        }
                    }
                    2 -> {
                        if (records.isEmpty()) {
                            item {
                                Text(
                                    text = "No missions completed, failed, or abandoned yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            }
                        } else {
                            items(records, key = { it.recordId }) { rec ->
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                    border = BorderStroke(
                                        1.dp,
                                        if (rec.status == MissionStatus.COMPLETED) JadeStamina else CrimsonSeal
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(rec.missionTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                            Text(
                                                text = "${rec.rank.displayName} • ${rec.status.displayName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (rec.status == MissionStatus.COMPLETED) JadeStamina else CrimsonSeal
                                            )
                                        }
                                        Text(rec.inGameDate, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Decision: ${rec.decisionTaken}", style = MaterialTheme.typography.labelMedium, color = KonohaGold)
                                        Text(rec.outcomeSummary, style = MaterialTheme.typography.bodyMedium)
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
private fun MissionBoardCard(
    mission: MissionDefinition,
    eligibilityError: String?,
    onAccept: () -> Unit
) {
    val isStory = mission.category == MissionCategory.MAIN_STORY
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, if (isStory) KonohaAmber else ScrollBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = mission.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${mission.rank.displayName} • ${mission.category.displayName}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isStory) KonohaAmber else KonohaGold
                )
            }
            Text(mission.description, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = "Rewards: +${mission.xpReward} XP, +${mission.ryoReward} Ryō • ${mission.daysRequired}d • Risk: ${mission.riskLevel}",
                style = MaterialTheme.typography.labelMedium,
                color = ChakraBlue
            )
            if (eligibilityError != null) {
                Text(
                    text = eligibilityError,
                    style = MaterialTheme.typography.labelMedium,
                    color = CrimsonSeal
                )
            }
            Button(
                onClick = onAccept,
                enabled = eligibilityError == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Text(if (eligibilityError == null) "Review Briefing & Accept" else "Locked")
            }
        }
    }
}
