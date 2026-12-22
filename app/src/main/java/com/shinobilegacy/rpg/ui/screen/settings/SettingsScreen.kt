package com.shinobilegacy.rpg.ui.screen.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.BuildConfig
import com.shinobilegacy.rpg.data.local.ShinobiDatabase
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.domain.repository.SettingsRepository
import com.shinobilegacy.rpg.domain.repository.TextScalePreference
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settingsRepository: SettingsRepository,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val vm: SettingsViewModel = viewModel(
        factory = SettingsViewModel.Factory(settingsRepository, saveRepository)
    )
    val textScale by vm.textScale.collectAsState()
    val autoSaveNotifications by vm.autoSaveNotifications.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    Text(
                        text = "Reading Text Size",
                        style = MaterialTheme.typography.titleMedium,
                        color = KonohaGold
                    )
                    TextScalePreference.entries.forEach { option ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = textScale == option,
                                onClick = { vm.setTextScale(option) }
                            )
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, ScrollBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Save Confirmations",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold
                        )
                        Text(
                            text = "Show status messages when automatic saves and backups finish.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = autoSaveNotifications,
                        onCheckedChange = { vm.setAutoSaveNotifications(it) }
                    )
                }
            }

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
                    Text(
                        text = "Offline Architecture Diagnostics",
                        style = MaterialTheme.typography.titleMedium,
                        color = KonohaGold
                    )
                    Text(
                        text = "Network Mode: 100% Offline (no INTERNET permission)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "App Version: ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Room Database Schema: v${ShinobiDatabase.SCHEMA_VERSION}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Local Backup Folder: ${vm.backupDirectoryPath}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
