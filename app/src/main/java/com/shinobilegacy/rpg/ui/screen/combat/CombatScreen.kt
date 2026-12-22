package com.shinobilegacy.rpg.ui.screen.combat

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.shinobilegacy.rpg.domain.model.CombatActionType
import com.shinobilegacy.rpg.domain.model.CombatBattleState
import com.shinobilegacy.rpg.domain.model.CombatFieldItem
import com.shinobilegacy.rpg.domain.model.CombatOutcomeStatus
import com.shinobilegacy.rpg.domain.model.CombatantState
import com.shinobilegacy.rpg.domain.model.JutsuDefinition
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
fun CombatScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit,
    onCharacterDied: () -> Unit
) {
    val vm: CombatViewModel = viewModel(
        key = "combat-$slotId",
        factory = CombatViewModel.Factory(slotId, saveRepository)
    )
    val battle by vm.battleState.collectAsState()
    val knownJutsu by vm.knownJutsu.collectAsState()
    val outcomeSummary by vm.outcomeSummary.collectAsState()
    val errorMessage by vm.errorMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingJutsuPickerAction by remember { mutableStateOf<CombatActionType?>(null) }
    var showItemPicker by remember { mutableStateOf(false) }

    LaunchedEffect(errorMessage) {
        errorMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(battle?.encounter?.title ?: "Tactical Combat Arena") },
                navigationIcon = {
                    if (battle == null || battle?.status != CombatOutcomeStatus.ONGOING) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val activeBattle = battle
        if (activeBattle == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Select Combat Encounter",
                        style = MaterialTheme.typography.titleMedium,
                        color = KonohaGold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Text(
                        text = "Sparring is non-lethal. Lethal encounters can trigger Permanent Death if your Health reaches 0—Escape is always a valid tactic.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(vm.encounters, key = { it.id }) { enc ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, if (enc.isLethal) CrimsonSeal else JadeStamina)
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
                                    text = enc.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${enc.enemyRank.displayName} Lv.${enc.enemyLevel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (enc.isLethal) CrimsonSeal else JadeStamina
                                )
                            }
                            Text(
                                text = "Opponent: ${enc.enemyName} (${enc.element.displayName}) • Terrain: ${enc.terrain.displayName}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChakraBlue
                            )
                            Text(enc.description, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Rewards: +${enc.xpReward} XP, +${enc.ryoReward} Ryō",
                                style = MaterialTheme.typography.labelMedium,
                                color = KonohaGold
                            )
                            Button(
                                onClick = { vm.startEncounter(enc) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (enc.isLethal) CrimsonSeal else KonohaAmber
                                )
                            ) {
                                Text(if (enc.isLethal) "Engage (Lethal)" else "Start Spar")
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        } else {
            ActiveBattleView(
                battle = activeBattle,
                outcomeSummary = outcomeSummary,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                onAction = { action ->
                    when (action) {
                        CombatActionType.TAIJUTSU,
                        CombatActionType.NINJUTSU,
                        CombatActionType.GENJUTSU -> pendingJutsuPickerAction = action
                        CombatActionType.USE_ITEM -> showItemPicker = true
                        else -> vm.performAction(action)
                    }
                },
                onFinishBattle = {
                    if (activeBattle.status == CombatOutcomeStatus.DEFEATED_KILLED) {
                        onCharacterDied()
                    } else {
                        vm.exitBattleSummary()
                        onBack()
                    }
                }
            )
        }
    }

    pendingJutsuPickerAction?.let { actionType ->
        val options = vm.jutsuForCategory(actionType, knownJutsu)
        JutsuPickerDialog(
            title = "Select ${actionType.label}",
            options = options,
            player = battle?.player,
            onDismiss = { pendingJutsuPickerAction = null },
            onSelect = { jutsu ->
                pendingJutsuPickerAction = null
                vm.performAction(actionType, selectedJutsu = jutsu)
            }
        )
    }

    if (showItemPicker && battle != null) {
        AlertDialog(
            onDismissRequest = { showItemPicker = false },
            title = { Text("Use Field Item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CombatFieldItem.entries.forEach { item ->
                        val qty = battle!!.playerItems[item] ?: 0
                        OutlinedButton(
                            onClick = {
                                showItemPicker = false
                                vm.performAction(CombatActionType.USE_ITEM, selectedItem = item)
                            },
                            enabled = qty > 0,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("${item.displayName} (x$qty) — ${item.description}")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showItemPicker = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun ActiveBattleView(
    battle: CombatBattleState,
    outcomeSummary: String?,
    modifier: Modifier,
    onAction: (CombatActionType) -> Unit,
    onFinishBattle: () -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Terrain: ${battle.encounter.terrain.displayName} • Turn ${battle.turnNumber}",
            style = MaterialTheme.typography.labelLarge,
            color = KonohaGold,
            modifier = Modifier.padding(top = 6.dp)
        )

        CombatantStatusCard(combatant = battle.enemy, isEnemy = true)
        CombatantStatusCard(combatant = battle.player, isEnemy = false)

        // Anime-style Combat Log
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
            border = BorderStroke(1.dp, ScrollBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                battle.logEntries.takeLast(16).forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (line.startsWith("---")) KonohaGold else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (battle.status == CombatOutcomeStatus.ONGOING) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { onAction(CombatActionType.BASIC_ATTACK) }, modifier = Modifier.weight(1f)) { Text("Attack") }
                    Button(onClick = { onAction(CombatActionType.TAIJUTSU) }, modifier = Modifier.weight(1f)) { Text("Taijutsu") }
                    Button(onClick = { onAction(CombatActionType.NINJUTSU) }, modifier = Modifier.weight(1f)) { Text("Ninjutsu") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = { onAction(CombatActionType.GENJUTSU) }, modifier = Modifier.weight(1f)) { Text("Genjutsu") }
                    OutlinedButton(onClick = { onAction(CombatActionType.DEFEND) }, modifier = Modifier.weight(1f)) { Text("Defend") }
                    OutlinedButton(onClick = { onAction(CombatActionType.DODGE) }, modifier = Modifier.weight(1f)) { Text("Dodge") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onAction(CombatActionType.COUNTER) }, modifier = Modifier.weight(1f)) { Text("Counter") }
                    OutlinedButton(onClick = { onAction(CombatActionType.SUBSTITUTE) }, modifier = Modifier.weight(1f)) { Text("Substitute") }
                    OutlinedButton(onClick = { onAction(CombatActionType.USE_ITEM) }, modifier = Modifier.weight(1f)) { Text("Item") }
                }
                OutlinedButton(
                    onClick = { onAction(CombatActionType.ESCAPE) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Attempt Strategic Escape")
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(
                    2.dp,
                    if (battle.status == CombatOutcomeStatus.DEFEATED_KILLED) CrimsonSeal else KonohaAmber
                )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = when (battle.status) {
                            CombatOutcomeStatus.VICTORY -> "VICTORY"
                            CombatOutcomeStatus.ESCAPED -> "TACTICAL RETREAT"
                            CombatOutcomeStatus.DEFEATED_SPARRING -> "SPARRING DEFEAT"
                            CombatOutcomeStatus.DEFEATED_KILLED -> "PERMANENT DEATH"
                            CombatOutcomeStatus.ONGOING -> ""
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (battle.status == CombatOutcomeStatus.DEFEATED_KILLED) CrimsonSeal else KonohaGold
                    )
                    outcomeSummary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    Button(
                        onClick = onFinishBattle,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (battle.status == CombatOutcomeStatus.DEFEATED_KILLED) {
                                "Enter Hall of Legacy"
                            } else {
                                "Return to Dashboard"
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatantStatusCard(combatant: CombatantState, isEnemy: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, if (isEnemy) CrimsonSeal else ChakraBlue)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${combatant.name} (${combatant.rank.displayName} Lv.${combatant.level})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildString {
                        append(combatant.element?.displayName ?: "Untested")
                        if (combatant.isChakraExhausted) append(" • NO CHAKRA")
                        if (combatant.isStaminaExhausted) append(" • EXHAUSTED")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (combatant.isChakraExhausted || combatant.isStaminaExhausted) CrimsonSeal else KonohaGold
                )
            }
            MiniBar("HP", combatant.currentHealth, combatant.maxHealth, CrimsonSeal)
            MiniBar("CK", combatant.currentChakra, combatant.maxChakra, ChakraBlue)
            MiniBar("ST", combatant.currentStamina, combatant.maxStamina, JadeStamina)
        }
    }
}

@Composable
private fun MiniBar(label: String, cur: Int, max: Int, color: Color) {
    val pct = if (max > 0) (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$label $cur/$max", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(0.35f))
        LinearProgressIndicator(
            progress = { pct },
            modifier = Modifier
                .weight(0.65f)
                .height(6.dp)
                .padding(top = 4.dp),
            color = color
        )
    }
}

@Composable
private fun JutsuPickerDialog(
    title: String,
    options: List<JutsuDefinition>,
    player: CombatantState?,
    onDismiss: () -> Unit,
    onSelect: (JutsuDefinition) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (options.isEmpty()) {
                    Text("You have not learned any techniques in this category yet. Visit the Jutsu Library to study new arts.")
                } else {
                    options.forEach { jutsu ->
                        val cd = player?.cooldowns?.get(jutsu.id) ?: 0
                        val canAfford = player != null &&
                            player.currentChakra >= jutsu.chakraCost &&
                            player.currentStamina >= jutsu.staminaCost &&
                            cd == 0
                        OutlinedButton(
                            onClick = { onSelect(jutsu) },
                            enabled = canAfford,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${jutsu.name} (${jutsu.rank.displayName})" + if (cd > 0) " [CD ${cd}t]" else "",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "CK ${jutsu.chakraCost} • ST ${jutsu.staminaCost} • Pwr ${jutsu.basePower}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
