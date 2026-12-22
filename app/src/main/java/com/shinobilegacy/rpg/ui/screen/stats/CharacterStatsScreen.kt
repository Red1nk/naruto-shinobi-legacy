package com.shinobilegacy.rpg.ui.screen.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material3.Button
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.model.CoreAttribute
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
fun CharacterStatsScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val vm: CharacterStatsViewModel = viewModel(
        key = "stats-$slotId",
        factory = CharacterStatsViewModel.Factory(slotId, saveRepository)
    )
    val session by vm.session.collectAsState()
    val progression by vm.progression.collectAsState()
    val roadmap by vm.rankRoadmap.collectAsState()
    val lifestyles by vm.lifestyles.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    LaunchedEffect(session?.level, progression?.totalTrainingSessions) {
        vm.refreshRankRoadmap()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Character Statistics & Rank") },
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
                Text("Loading shinobi statistics...")
            }
            return@Scaffold
        }

        val xpNeeded = vm.xpNeeded(s.level)
        val xpProgress = if (xpNeeded > 0 && xpNeeded != Long.MAX_VALUE) {
            (s.experience.toFloat() / xpNeeded.toFloat()).coerceIn(0f, 1f)
        } else 1f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Level & XP
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, KonohaAmber)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${s.fullName} — ${s.rank.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Lv. ${s.level} / 100",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { xpProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp),
                        color = KonohaAmber
                    )
                    Text(
                        text = "XP: ${s.experience} / $xpNeeded • Training Sessions: ${p.totalTrainingSessions}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (p.unspentAttributePoints > 0) {
                        Text(
                            text = "Unspent Attribute Points: ${p.unspentAttributePoints} (tap + below to invest)",
                            style = MaterialTheme.typography.labelLarge,
                            color = JadeStamina
                        )
                    }
                }
            }

            // Core Attributes
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, ScrollBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Core Attributes", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                    StatRow("Health", "${s.currentHealth} / ${s.maxHealth}")
                    StatRow("Chakra", "${s.currentChakra} / ${s.maxChakra}")
                    StatRow("Stamina", "${s.currentStamina} / ${s.maxStamina}")
                    Spacer(modifier = Modifier.height(4.dp))
                    val attrList = listOf(
                        CoreAttribute.STRENGTH to p.strength,
                        CoreAttribute.SPEED to p.speed,
                        CoreAttribute.INTELLIGENCE to p.intelligence,
                        CoreAttribute.PERCEPTION to p.perception,
                        CoreAttribute.ENDURANCE to p.endurance,
                        CoreAttribute.DEXTERITY to p.dexterity,
                        CoreAttribute.CHAKRA_CONTROL to p.chakraControl
                    )
                    attrList.forEach { (attr, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(attr.displayName, style = MaterialTheme.typography.bodyMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "$value",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = KonohaGold
                                )
                                if (p.unspentAttributePoints > 0) {
                                    IconButton(onClick = { vm.spendAttribute(attr) }) {
                                        Icon(
                                            Icons.Default.AddCircleOutline,
                                            contentDescription = "Increase ${attr.displayName}",
                                            tint = JadeStamina
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Specialized Proficiencies
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, ScrollBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Specialized Proficiencies", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                    StatRow("Ninjutsu", "${p.ninjutsu}")
                    StatRow("Genjutsu", "${p.genjutsu}")
                    StatRow("Taijutsu", "${p.taijutsu}")
                    StatRow("Kenjutsu", "${p.kenjutsu}")
                    StatRow("Shurikenjutsu", "${p.shurikenjutsu}")
                    StatRow("Medical Ninjutsu", "${p.medicalNinjutsu}")
                    StatRow("Fūinjutsu", "${p.fuinjutsu}")
                    StatRow("Sensory Techniques", "${p.sensory}")
                }
            }

            // Elemental Chakra Affinity
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, ChakraBlue)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Elemental Chakra Nature", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                    val primary = p.primaryElement
                    if (p.affinityDiscovered && primary != null) {
                        Text(
                            text = "Primary Affinity: ${primary.displayName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChakraBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Strong against ${primary.strongAgainst().displayName} (+30%) • Weak against ${primary.weakAgainst().displayName} (-25%)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Secondary Element: ${p.secondaryElement?.displayName ?: "Locked (requires Level 15+ & Chakra Control 35+)"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Primary elemental nature not yet tested. Use Chakra Induction Paper once you reach Level 2 or Chakra Control 12.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { vm.runChakraPaperTest() },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Take Chakra Paper Affinity Test")
                        }
                    }
                    Text(
                        text = "Cycle: Fire > Wind > Lightning > Earth > Water > Fire",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Rank Progression Roadmap
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, ScrollBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Ninja Rank & Recognition", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                    Text(
                        text = "Ranks are never awarded automatically by level alone—they require exams, missions, and village recognition.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    roadmap.forEach { gate ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = gate.targetRank.displayName + if (gate.isSeparateAssignment) " (Special Division)" else "",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (gate.isEligibleNow) "ELIGIBLE" else "LOCKED",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (gate.isEligibleNow) JadeStamina else CrimsonSeal
                                )
                            }
                            Text(gate.summary, style = MaterialTheme.typography.bodyMedium)
                            gate.unmetReasons.forEach { reason ->
                                Text(
                                    text = "• $reason",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!gate.isSeparateAssignment && gate.isEligibleNow) {
                                Button(
                                    onClick = { vm.attemptPromotion(gate.targetRank) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Text("Earn ${gate.targetRank.displayName} Rank")
                                }
                            }
                        }
                    }
                }
            }

            // Shinobi Lifestyle Paths & Ambitions (Replayability)
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, KonohaAmber)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Shinobi Lifestyle Paths (${lifestyles.count { it.achieved }}/${lifestyles.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = KonohaGold
                    )
                    Text(
                        text = "Title: ${com.shinobilegacy.rpg.domain.logic.LifestyleEngine.currentEpithet(lifestyles, s)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = JadeStamina
                    )
                    lifestyles.forEach { m ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(m.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = if (m.achieved) "EARNED" else m.pathName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (m.achieved) JadeStamina else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(m.description, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    }
}
