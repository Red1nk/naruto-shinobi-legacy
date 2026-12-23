package com.shinobilegacy.rpg.ui.screen.training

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
import androidx.compose.material.icons.filled.Hotel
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.logic.ProgressionEngine
import com.shinobilegacy.rpg.domain.model.InjurySeverity
import com.shinobilegacy.rpg.domain.model.TrainingType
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
fun TrainingScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val vm: TrainingViewModel = viewModel(
        key = "training-$slotId",
        factory = TrainingViewModel.Factory(slotId, saveRepository)
    )
    val session by vm.session.collectAsState()
    val progression by vm.progression.collectAsState()
    val lastOutcome by vm.lastOutcome.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Training Grounds & Mentors") },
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
        val p = progression
        if (s == null || p == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp)
            ) {
                Text("Loading training grounds...")
            }
            return@Scaffold
        }

        val activeMentor = remember(p.activeMentorId) { vm.findMentor(p.activeMentorId) }
        val villageMentors = remember(s.villageId) { vm.getVillageMentors(s.villageId) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Condition Header
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, if (p.injurySeverity != InjurySeverity.NONE) CrimsonSeal else ScrollBorder)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.calendar.formatted(),
                            style = MaterialTheme.typography.labelLarge,
                            color = KonohaGold
                        )
                        Text(
                            text = "Lv.${s.level} • ${p.injurySeverity.displayName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (p.injurySeverity == InjurySeverity.NONE) JadeStamina else CrimsonSeal
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Fatigue: ${p.fatigue}% / ${ProgressionEngine.MAX_TRAINING_FATIGUE}% max", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = if (p.fatigue >= ProgressionEngine.MAX_TRAINING_FATIGUE) {
                                "Too exhausted — Rest/Meditate!"
                            } else if (p.fatigue >= 75) {
                                "High injury risk!"
                            } else {
                                "Solo Cap: ${ProgressionEngine.trainingStatCapFor(s.rank, false)} • Mentor: ${activeMentor?.name ?: "None"}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (p.fatigue >= 75) CrimsonSeal else ChakraBlue
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (p.fatigue / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = if (p.fatigue >= 75) CrimsonSeal else KonohaAmber
                    )
                    Text(
                        text = if (p.trainingAllowance > 0) {
                            "Training Drills Available: ${p.trainingAllowance} / ${ProgressionEngine.MAX_TRAINING_ALLOWANCE} (Complete Missions or Combat to earn +${ProgressionEngine.FIELD_DRILLS_EARNED})"
                        } else {
                            "Drills Depleted (0/${ProgressionEngine.MAX_TRAINING_ALLOWANCE}) — Complete a Mission or Combat encounter to unlock +${ProgressionEngine.FIELD_DRILLS_EARNED} drills!"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (p.trainingAllowance > 0) JadeStamina else CrimsonSeal
                    )
                    OutlinedButton(
                        onClick = { vm.rest(1) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Hotel, contentDescription = null)
                        Spacer(modifier = Modifier.padding(4.dp))
                        Text(
                            if (p.recoveryDaysRemaining > 0) {
                                "Rest & Recover (1 Day • ${ProgressionEngine.DAILY_REST_COST_RYO} Ryō — ${p.recoveryDaysRemaining} injury day(s) left)"
                            } else {
                                "Rest & Recover (1 Day • ${ProgressionEngine.DAILY_REST_COST_RYO} Ryō meals/lodging)"
                            }
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Training (10)") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Mentors (${villageMentors.size})") }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    lastOutcome?.let { outcome ->
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 10.dp),
                                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                                border = BorderStroke(
                                    1.dp,
                                    if (outcome.injuryOccurred != null) CrimsonSeal else JadeStamina
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Latest Session: ${outcome.trainingType.displayName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KonohaGold
                                    )
                                    Text(outcome.narrativeSummary, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    items(TrainingType.entries) { type ->
                        val efficiency = vm.nextEfficiencyPercent(type, p)
                        val isLocked = type.requiresMentor && activeMentor == null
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
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = type.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${type.daysCost}d • ${if (type.baseFatigueCost >= 0) "+${type.baseFatigueCost}% Fat." else "${type.baseFatigueCost}% Fat."}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KonohaGold
                                    )
                                }
                                Text(
                                    text = type.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = when {
                                            isLocked -> "Requires an active Mentor"
                                            efficiency < 100 -> "Efficiency: $efficiency% (diminishing returns)"
                                            else -> "Efficiency: 100%"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            isLocked -> CrimsonSeal
                                            efficiency < 100 -> KonohaGold
                                            else -> JadeStamina
                                        }
                                    )
                                    Button(
                                        onClick = { vm.train(type) },
                                        enabled = !isLocked
                                    ) {
                                        Text("Train")
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Instructors in ${s.villageName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    items(villageMentors, key = { it.id }) { mentor ->
                        val isCurrent = p.activeMentorId == mentor.id
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(1.dp, if (isCurrent) KonohaAmber else ScrollBorder)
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
                                        text = "${mentor.name} (${mentor.rank.displayName})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isCurrent) {
                                        Text(
                                            text = "ACTIVE (Bond ${p.mentorRelationship})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = JadeStamina
                                        )
                                    }
                                }
                                Text(
                                    text = "Specialty: ${mentor.specialization} (+${mentor.trainingBonusPercent}% ${mentor.trainingFocus.displayName})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChakraBlue
                                )
                                Text(mentor.description, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    text = "Personality: ${mentor.personality} • ${mentor.availability}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Requirements: Lv.${mentor.minLevel}+, Chakra Control ${mentor.minChakraControl}+, Rep ${mentor.minReputation}+" +
                                        if (mentor.clanId != null) ", Clan-restricted" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KonohaGold
                                )
                                Text(
                                    text = "Signature Arts: ${mentor.signatureTechniques.joinToString(", ")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { vm.requestMentorship(mentor.id) },
                                    enabled = !isCurrent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Text(if (isCurrent) "Current Mentor" else "Request Mentorship")
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}
