package com.shinobilegacy.rpg.ui.screen.relationships

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shinobilegacy.rpg.domain.logic.NpcEngine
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
fun RelationshipsScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit,
    onOpenNpcProfile: (String) -> Unit
) {
    val session by remember(slotId) { saveRepository.observeActiveSession(slotId) }.collectAsState(initial = null)
    val worldId = session?.worldStateId
    LaunchedEffect(worldId) {
        if (worldId != null) saveRepository.ensureWorldNpcsSeeded(worldId)
    }
    val npcStates by remember(worldId) {
        if (worldId == null) flowOf(emptyList()) else saveRepository.observeNpcStates(worldId)
    }.collectAsState(initial = emptyList())

    val npcDefs = remember { saveRepository.getAllNpcs().associateBy { it.id } }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Relationships & Ninja Team") },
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
                Text("Loading shinobi network...")
            }
            return@Scaffold
        }

        val squadMembers = npcStates.filter { it.isTeammate || it.isTeamSensei }
        val avgSynergy = if (squadMembers.isNotEmpty()) squadMembers.map { it.teamSynergy }.average().toInt() else 0
        val currentAbsDay = NpcEngine.absoluteDay(s.calendar.year, s.calendar.month, s.calendar.day)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Contacts (${npcStates.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Ninja Team (${squadMembers.size})") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            text = "Tap any shinobi to speak, spar, form rivalries, or review their memories of you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(npcStates, key = { it.npcId }) { state ->
                        val def = npcDefs[state.npcId] ?: return@items
                        val label = NpcEngine.relationshipLabel(state)
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNpcProfile(def.id) },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    state.hostility >= 40 -> CrimsonSeal
                                    state.isTeammate || state.isTeamSensei -> KonohaAmber
                                    else -> ScrollBorder
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(
                                        text = def.name + if (state.isTeammate) " [Teammate]" else if (state.isTeamSensei) " [Sensei]" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (state.hostility >= 40) CrimsonSeal else KonohaGold
                                    )
                                }
                                Text(
                                    text = "${state.rank.displayName} • Age ${state.ageYears} • ${def.clanName} • ${def.currentLocationName}" +
                                        NpcEngine.cooldownDaysRemaining(state, currentAbsDay).let { cd -> if (cd > 0) " • Busy (${cd}d)" else "" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChakraBlue
                                )
                                Text(
                                    text = "Friendship ${state.friendship} • Trust ${state.trust} • Respect ${state.respect} • Rivalry ${state.rivalry}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Three-Person Ninja Squad", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                                Text(
                                    text = "Traditional squads pair you with up to 2 peer teammates (within ±${NpcEngine.MAX_TEAMMATE_AGE_GAP} yrs of your age ${s.ageYears}, Friendship/Trust 20+) and 1 Jonin Sensei (Respect/Trust 25+).",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text("Team Synergy: $avgSynergy / 100", style = MaterialTheme.typography.labelLarge, color = JadeStamina)
                                LinearProgressIndicator(
                                    progress = { (avgSynergy / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp),
                                    color = JadeStamina
                                )
                                Button(
                                    onClick = {
                                        scope.launch {
                                            when (val res = saveRepository.runTeamSynergyDrill(slotId)) {
                                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                            }
                                        }
                                    },
                                    enabled = squadMembers.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Run Team Synergy Drill (2 Days • 25 Stamina)")
                                }
                            }
                        }
                    }
                    items(npcStates, key = { "team-${it.npcId}" }) { state ->
                        val def = npcDefs[state.npcId] ?: return@items
                        val inSquad = state.isTeammate || state.isTeamSensei
                        val eligibilityErr = if (inSquad) null else NpcEngine.checkTeamRecruitEligibility(s.ageYears, def, state)
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                            border = BorderStroke(1.dp, if (inSquad) JadeStamina else ScrollBorder)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text(def.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${state.rank.displayName} • Age ${state.ageYears} • ${if (def.isJoninSensei && !def.isTeamEligible) "Jonin Leader" else "Squad Teammate"} • Synergy ${state.teamSynergy}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (eligibilityErr != null) {
                                        Text(
                                            text = eligibilityErr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CrimsonSeal
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            when (val res = saveRepository.toggleTeamMember(slotId, def.id)) {
                                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                            }
                                        }
                                    },
                                    enabled = inSquad || eligibilityErr == null
                                ) {
                                    Text(if (inSquad) "Leave" else "Recruit")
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
