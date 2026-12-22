package com.shinobilegacy.rpg.ui.screen.legacy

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import com.shinobilegacy.rpg.data.local.entity.FamilyMemberEntity
import com.shinobilegacy.rpg.domain.model.SuccessorMode
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegacyHallScreen(
    saveRepository: SaveRepository,
    onBack: () -> Unit,
    onOpenDashboard: (String) -> Unit,
    onStartNewWorld: () -> Unit
) {
    val vm: LegacyHallViewModel = viewModel(factory = LegacyHallViewModel.Factory(saveRepository))
    val records by vm.deathRecords.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var selectedRecordForSuccessor by remember { mutableStateOf<DeathRecordEntity?>(null) }
    var childrenForSelected by remember { mutableStateOf<List<FamilyMemberEntity>>(emptyList()) }

    LaunchedEffect(selectedRecordForSuccessor) {
        val rec = selectedRecordForSuccessor
        childrenForSelected = if (rec != null) saveRepository.getChildrenForCharacter(rec.characterId) else emptyList()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Hall of Legacy") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Permanent Death & Generational Successors",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    text = "Fallen shinobi are permanently etched into this ledger. Continue their world through a biological child, clan relative, or new shinobi—or begin an entirely new world.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (records.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, ScrollBorder)
                    ) {
                        Text(
                            text = "No shinobi have fallen yet. The memorial stone awaits its first name.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(records, key = { it.recordId }) { record ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, CrimsonSeal)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = record.fullName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${record.rankAtDeath.displayName} • Age ${record.ageAtDeath} • ${record.clanName} • ${record.villageName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KonohaGold
                            )
                            Text(
                                text = "Fallen: ${record.inGameDateOfDeath} — ${record.causeOfDeath}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonSeal
                            )
                            if (record.accomplishmentsSummary.isNotBlank()) {
                                Text(record.accomplishmentsSummary, style = MaterialTheme.typography.bodyMedium)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { selectedRecordForSuccessor = record },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Continue Legacy")
                                }
                                OutlinedButton(
                                    onClick = onStartNewWorld,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("New World")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    selectedRecordForSuccessor?.let { record ->
        val hasChild = childrenForSelected.isNotEmpty()
        var chosenMode by remember(record.recordId, hasChild) {
            mutableStateOf(if (hasChild) SuccessorMode.BIOLOGICAL_CHILD else SuccessorMode.CLAN_RELATIVE)
        }
        var successorFirstName by remember(record.recordId, hasChild) {
            mutableStateOf(
                if (hasChild) childrenForSelected.first().name.substringBefore(" ") else ""
            )
        }

        AlertDialog(
            onDismissRequest = { selectedRecordForSuccessor = null },
            title = { Text("Continue ${record.fullName}'s World") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Choose how to continue in this same living world (preserving world events, NPCs, and memorial history):",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    SuccessorMode.entries.forEach { mode ->
                        val enabled = mode != SuccessorMode.BIOLOGICAL_CHILD || hasChild
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = chosenMode == mode,
                                onClick = { if (enabled) chosenMode = mode },
                                enabled = enabled
                            )
                            Column {
                                Text(
                                    text = mode.displayName + if (mode == SuccessorMode.BIOLOGICAL_CHILD && !hasChild) " (No child)" else "",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = successorFirstName,
                        onValueChange = { successorFirstName = it },
                        label = { Text("Successor First Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val recId = record.characterId
                        val mode = chosenMode
                        val name = successorFirstName
                        selectedRecordForSuccessor = null
                        scope.launch {
                            when (val res = saveRepository.createSuccessorInSameWorld(recId, mode, name)) {
                                is OperationResult.Success -> onOpenDashboard(res.value)
                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                            }
                        }
                    },
                    enabled = successorFirstName.isNotBlank()
                ) { Text("Begin Next Generation") }
            },
            dismissButton = {
                TextButton(onClick = { selectedRecordForSuccessor = null }) { Text("Cancel") }
            }
        )
    }
}
