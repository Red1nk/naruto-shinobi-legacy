package com.shinobilegacy.rpg.ui.screen.mainmenu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.BuildConfig
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import com.shinobilegacy.rpg.ui.theme.ShinobiInk

@Composable
fun MainMenuScreen(
    saveRepository: SaveRepository,
    onOpenDashboard: (String) -> Unit,
    onOpenCharacterCreation: () -> Unit,
    onOpenSaveSlots: () -> Unit,
    onOpenLegacyHall: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val vm: MainMenuViewModel = viewModel(factory = MainMenuViewModel.Factory(saveRepository))
    val uiState by vm.uiState.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ShinobiInk, ScrollSlate, ShinobiInk)
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "NARUTO",
                    style = MaterialTheme.typography.labelLarge,
                    color = KonohaAmber,
                    letterSpacing = TextUnit(4f, TextUnitType.Sp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "SHINOBI LEGACY",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Alternate Timeline Offline Ninja Life Simulator",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, ScrollBorder)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (uiState.mostRecentActiveSlotId != null) {
                        Button(
                            onClick = { onOpenDashboard(uiState.mostRecentActiveSlotId!!) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KonohaAmber)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Column {
                                Text(
                                    text = "Continue Journey",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = uiState.mostRecentActiveSlotName.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }

                    MenuActionButton(
                        label = "New Shinobi",
                        icon = Icons.Default.AddCircleOutline,
                        isPrimary = uiState.mostRecentActiveSlotId == null,
                        onClick = onOpenCharacterCreation
                    )

                    MenuActionButton(
                        label = "Save Slots & Backups (${uiState.totalSaveCount})",
                        icon = Icons.Default.FolderOpen,
                        isPrimary = false,
                        onClick = onOpenSaveSlots
                    )

                    MenuActionButton(
                        label = "Hall of Legacy & Death Records",
                        icon = Icons.Default.HistoryEdu,
                        isPrimary = false,
                        onClick = onOpenLegacyHall
                    )

                    MenuActionButton(
                        label = "Settings & Offline Diagnostics",
                        icon = Icons.Default.Settings,
                        isPrimary = false,
                        onClick = onOpenSettings
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "100% Offline • Local Room Database • Permanent Death Ledger",
                    style = MaterialTheme.typography.labelMedium,
                    color = KonohaGold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Build v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MenuActionButton(
    label: String,
    icon: ImageVector,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    if (isPrimary) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.padding(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, ScrollBorder)
        ) {
            Icon(icon, contentDescription = null)
            Spacer(modifier = Modifier.padding(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelLarge)
        }
    }
}
