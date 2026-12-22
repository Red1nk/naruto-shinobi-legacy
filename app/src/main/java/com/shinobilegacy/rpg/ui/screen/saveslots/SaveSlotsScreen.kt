package com.shinobilegacy.rpg.ui.screen.saveslots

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
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.model.SaveSlotStatus
import com.shinobilegacy.rpg.domain.model.SaveSlotSummary
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveSlotsScreen(
    saveRepository: SaveRepository,
    onBack: () -> Unit,
    onOpenDashboard: (String) -> Unit
) {
    val vm: SaveSlotsViewModel = viewModel(factory = SaveSlotsViewModel.Factory(saveRepository))
    val slots by vm.slots.collectAsState()
    val backups by vm.backups.collectAsState()
    val statusMessage by vm.statusMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteSlot by remember { mutableStateOf<SaveSlotSummary?>(null) }

    LaunchedEffect(statusMessage) {
        statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearStatusMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Save Slots & Backups") },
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
                    text = "Active & Archived Shinobi Saves",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            if (slots.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, ScrollBorder)
                    ) {
                        Text(
                            text = "No save slots yet. Return to the Main Menu and select New Shinobi to begin a world.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(slots, key = { it.slotId }) { slot ->
                    SaveSlotCard(
                        slot = slot,
                        onLoad = { onOpenDashboard(slot.slotId) },
                        onBackup = { vm.backupSlot(slot.slotId) },
                        onDelete = { pendingDeleteSlot = slot }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Verified Local Backups (${backups.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold
                )
                Text(
                    text = "Backups are signed with SHA-256 checksums to detect corruption. Permanent death records prevent resurrecting deceased shinobi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (backups.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, ScrollBorder)
                    ) {
                        Text(
                            text = "No manual backups created yet. Use Backup on any save slot above.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(backups, key = { it.absolutePath }) { backup ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(
                            1.dp,
                            if (backup.isIntegrityValid) ScrollBorder else CrimsonSeal
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = backup.slotName,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = backup.fileName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (backup.isIntegrityValid) {
                                        "SHA-256 Verified • ${formatTimestamp(backup.exportedAtEpochMs)}"
                                    } else {
                                        "CORRUPTED — Integrity check failed"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (backup.isIntegrityValid) JadeStamina else CrimsonSeal
                                )
                            }
                            OutlinedButton(
                                onClick = { vm.restoreBackup(backup.absolutePath) },
                                enabled = backup.isIntegrityValid
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("Recover")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    pendingDeleteSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { pendingDeleteSlot = null },
            title = { Text("Delete Save Slot?") },
            text = {
                Text(
                    "Remove '${slot.slotName}' and its active world data from this device? Any permanent death records remain preserved in the Hall of Legacy."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.deleteSlot(slot.slotId)
                        pendingDeleteSlot = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteSlot = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SaveSlotCard(
    slot: SaveSlotSummary,
    onLoad: () -> Unit,
    onBackup: () -> Unit,
    onDelete: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slot.characterFullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = slot.status.displayName.uppercase(Locale.US),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (slot.status == SaveSlotStatus.ACTIVE) JadeStamina else CrimsonSeal
                )
            }
            Text(
                text = "${slot.rank.displayName} (Lv.${slot.level}) • Age ${slot.ageYears} • ${slot.clanName}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${slot.villageName} • ${slot.inGameDate}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Last saved: ${formatTimestamp(slot.lastSavedAtEpochMs)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onLoad,
                    enabled = slot.status == SaveSlotStatus.ACTIVE && !slot.deathSealed,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.padding(2.dp))
                    Text("Load")
                }
                OutlinedButton(
                    onClick = onBackup,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null)
                    Spacer(modifier = Modifier.padding(2.dp))
                    Text("Backup")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete Save",
                        tint = CrimsonSeal
                    )
                }
            }
        }
    }
}

private fun formatTimestamp(epochMs: Long): String {
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(epochMs))
}
