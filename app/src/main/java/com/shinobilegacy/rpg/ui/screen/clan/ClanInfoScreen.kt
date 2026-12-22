package com.shinobilegacy.rpg.ui.screen.clan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shinobilegacy.rpg.domain.model.BloodlineStatus
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.launch
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClanInfoScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val sessionFlow = remember(slotId) { saveRepository.observeActiveSession(slotId) }
    val session by sessionFlow.collectAsState(initial = null)
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(session?.clanName ?: "Clan & Bloodline") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    .padding(24.dp)
            ) {
                Text("Loading clan archives...", style = MaterialTheme.typography.bodyLarge)
            }
            return@Scaffold
        }

        val clanDef = remember(current.clanId) { saveRepository.findClanById(current.clanId) }
        val bloodlineDef = remember(current.bloodlineId) { saveRepository.findBloodlineById(current.bloodlineId) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                    Text(
                        text = current.clanName,
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = if (current.isCustomClan) {
                            "Original Custom Lineage • Founded in ${current.villageName}"
                        } else if (clanDef?.isEstablished == true) {
                            "Established Shinobi Clan"
                        } else {
                            "Independent Shinobi Path"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = KonohaGold
                    )
                    if (current.isCustomClan) {
                        Text(
                            text = "Family Tradition: ${current.customClanTradition.ifBlank { "A newly forged shinobi lineage whose deeds will write its own history." }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    } else if (clanDef != null) {
                        Text(clanDef.history, style = MaterialTheme.typography.bodyMedium)
                        Text("Culture: ${clanDef.culture}", style = MaterialTheme.typography.bodyMedium)
                        Text("Traditions: ${clanDef.familyTraditions}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Starting Advantages: ${clanDef.startingAdvantages}",
                            style = MaterialTheme.typography.labelLarge,
                            color = JadeStamina
                        )
                    }
                }
            }

            // Bloodline Dossier
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                border = BorderStroke(1.dp, if (bloodlineDef != null) CrimsonSeal else ScrollBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Bloodline & Kekkei Genkai",
                        style = MaterialTheme.typography.titleMedium,
                        color = KonohaGold
                    )
                    if (bloodlineDef != null) {
                        Text(
                            text = "${bloodlineDef.name} (${bloodlineDef.category})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Current Status: ${current.bloodlineStatus.displayName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonSeal
                        )
                        Text(bloodlineDef.description, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Awakening Requirements: ${bloodlineDef.awakeningRequirements}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = KonohaGold
                        )
                        Text(
                            text = "Advanced Evolution — ${bloodlineDef.advancedEvolution.name}: ${bloodlineDef.advancedEvolution.requirements}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (current.bloodlineStatus == BloodlineStatus.DORMANT || current.bloodlineStatus == BloodlineStatus.LATENT) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        when (val res = saveRepository.attemptBloodlineAwakening(slotId)) {
                                            is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                            is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                            ) {
                                Text("Attempt ${bloodlineDef.name} Awakening Trial")
                            }
                        }
                    } else {
                        Text(
                            text = "No Kekkei Genkai — Unrestricted Shinobi Potential",
                            style = MaterialTheme.typography.titleMedium,
                            color = ChakraBlue
                        )
                        Text(
                            text = "Shinobi without a bloodline are fully viable across every rank up to Kage, specializing in Elemental Ninjutsu, Taijutsu, Genjutsu, Medical Ninjutsu, Fūinjutsu, or Summoning arts.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            if (clanDef != null) {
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
                            text = "Clan Techniques (Progression Roadmap)",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold
                        )
                        clanDef.clanTechniques.forEach { technique ->
                            Text("• $technique", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Progression Paths: ${clanDef.uniqueProgressionPaths}", style = MaterialTheme.typography.bodyMedium)
                        Text("Potential Mentors: ${clanDef.potentialMentors.joinToString(", ")}", style = MaterialTheme.typography.bodyMedium)
                        Text("Clan Relationships: ${clanDef.clanRelationships}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Story Opportunities: ${clanDef.specialStoryOpportunities}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChakraBlue
                        )
                    }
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
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Personal Family History (${current.backgroundName})",
                        style = MaterialTheme.typography.titleMedium,
                        color = KonohaGold
                    )
                    Text(
                        text = current.familyHistory.ifBlank { "No family history recorded." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
