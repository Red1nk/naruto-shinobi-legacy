package com.shinobilegacy.rpg.ui.screen.family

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
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shinobilegacy.rpg.domain.model.FamilyRelation
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyHistoryScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val session by remember(slotId) { saveRepository.observeActiveSession(slotId) }.collectAsState(initial = null)
    val worldId = session?.worldStateId
    LaunchedEffect(worldId) {
        if (worldId != null) saveRepository.ensureWorldNpcsSeeded(worldId)
    }

    val family by remember(worldId) {
        if (worldId == null) flowOf(emptyList()) else saveRepository.observeFamilyForWorld(worldId)
    }.collectAsState(initial = emptyList())
    val npcStates by remember(worldId) {
        if (worldId == null) flowOf(emptyList()) else saveRepository.observeNpcStates(worldId)
    }.collectAsState(initial = emptyList())
    val npcDefs = remember { saveRepository.getAllNpcs().associateBy { it.id } }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showChildDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Family & Generational Legacy") },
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
                Text("Loading family tree...")
            }
            return@Scaffold
        }

        val spouse = family.firstOrNull { it.parentCharacterId == s.characterId && it.relation == FamilyRelation.SPOUSE }
        val eligiblePartners = npcStates.filter { (it.romance >= 45 || (it.trust >= 65 && it.friendship >= 60)) && it.hostility < 20 }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(1.dp, KonohaAmber)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Generation ${s.generationNumber} • ${s.clanName}",
                            style = MaterialTheme.typography.titleMedium,
                            color = KonohaGold
                        )
                        Text(
                            text = "Family life is completely optional. Should your shinobi fall permanently in battle, biological children or clan relatives can continue your legacy in this same persistent world.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (spouse != null) {
                            Text(
                                text = "Married to: ${spouse.name} (${spouse.clanName})",
                                style = MaterialTheme.typography.labelLarge,
                                color = JadeStamina
                            )
                            Button(
                                onClick = { showChildDialog = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.ChildCare, contentDescription = null)
                                Spacer(modifier = Modifier.padding(3.dp))
                                Text("Welcome a Child into the Family")
                            }
                        } else {
                            Text(
                                text = "Unmarried. Build Romance (45+) or deep Trust (65+) & Friendship (60+) with an NPC in Bonds & Team to propose marriage.",
                                style = MaterialTheme.typography.labelMedium,
                                color = ChakraBlue
                            )
                        }
                    }
                }
            }

            if (spouse == null && eligiblePartners.isNotEmpty()) {
                item {
                    Text("Eligible Marriage Proposals", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
                }
                items(eligiblePartners, key = { "prop-${it.npcId}" }) { npc ->
                    val def = npcDefs[npc.npcId] ?: return@items
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, ScrollBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(def.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Romance ${npc.romance} • Trust ${npc.trust} • Friendship ${npc.friendship}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        when (val res = saveRepository.proposeMarriage(slotId, def.id)) {
                                            is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                            is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Favorite, contentDescription = null)
                                Spacer(modifier = Modifier.padding(2.dp))
                                Text("Propose")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Family Tree & Lineage Ledger (${family.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = KonohaGold
                )
            }

            if (family.isEmpty()) {
                item {
                    Text(
                        text = "No family members or ancestors recorded in this world yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(family, key = { it.memberId }) { member ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, ScrollBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(member.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(member.relation.displayName, style = MaterialTheme.typography.labelMedium, color = KonohaGold)
                            }
                            Text("${member.clanName} • Recorded ${member.birthInGameDate}", style = MaterialTheme.typography.labelMedium, color = ChakraBlue)
                            Text(member.legacyNote, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showChildDialog) {
        var childName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChildDialog = false },
            title = { Text("Welcome a Child") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Name your biological child. They inherit your clan name and dormant lineage potential, and can continue your story if you fall permanently.")
                    OutlinedTextField(
                        value = childName,
                        onValueChange = { childName = it },
                        label = { Text("Child's First Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val name = childName
                        showChildDialog = false
                        scope.launch {
                            when (val res = saveRepository.raiseChild(slotId, name)) {
                                is OperationResult.Success -> snackbarHostState.showSnackbar(res.value)
                                is OperationResult.Failure -> snackbarHostState.showSnackbar(res.message)
                            }
                        }
                    },
                    enabled = childName.isNotBlank()
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showChildDialog = false }) { Text("Cancel") }
            }
        )
    }
}
