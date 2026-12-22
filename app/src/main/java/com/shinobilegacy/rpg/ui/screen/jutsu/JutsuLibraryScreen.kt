package com.shinobilegacy.rpg.ui.screen.jutsu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.model.JutsuCategory
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JutsuLibraryScreen(
    slotId: String,
    saveRepository: SaveRepository,
    onBack: () -> Unit
) {
    val vm: JutsuLibraryViewModel = viewModel(
        key = "jutsu-$slotId",
        factory = JutsuLibraryViewModel.Factory(slotId, saveRepository)
    )
    val session by vm.session.collectAsState()
    val progression by vm.progression.collectAsState()
    val knownIds by vm.knownJutsuIds.collectAsState()
    val feedback by vm.feedback.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedFilter by remember { mutableStateOf("ALL") }

    LaunchedEffect(feedback) {
        feedback?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearFeedback()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Jutsu Library (${knownIds.size} Known)") },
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
                Text("Loading jutsu scrolls...")
            }
            return@Scaffold
        }

        val filtered = remember(selectedFilter, knownIds, vm.allJutsu) {
            when (selectedFilter) {
                "ALL" -> vm.allJutsu
                "KNOWN" -> vm.allJutsu.filter { it.id in knownIds }
                else -> vm.allJutsu.filter { it.category.name == selectedFilter }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = selectedFilter == "ALL", onClick = { selectedFilter = "ALL" }, label = { Text("All") })
                FilterChip(selected = selectedFilter == "KNOWN", onClick = { selectedFilter = "KNOWN" }, label = { Text("Known") })
                JutsuCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedFilter == cat.name,
                        onClick = { selectedFilter = cat.name },
                        label = { Text(cat.displayName) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { jutsu ->
                    val isKnown = jutsu.id in knownIds
                    val unmet = if (isKnown) emptyList() else vm.unmetRequirements(jutsu, s, p)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                        border = BorderStroke(1.dp, if (isKnown) JadeStamina else ScrollBorder)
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
                                    text = jutsu.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${jutsu.rank.displayName} • ${if (isKnown) "KNOWN" else jutsu.category.displayName}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isKnown) JadeStamina else KonohaGold
                                )
                            }
                            Text(jutsu.description, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = "Cost: ${jutsu.chakraCost} Chakra, ${jutsu.staminaCost} Stamina • Power: ${jutsu.basePower} • Range: ${jutsu.range.displayName} • CD: ${jutsu.cooldownTurns}t" +
                                    (jutsu.requiredElement?.let { " • ${it.displayName}" } ?: ""),
                                style = MaterialTheme.typography.labelMedium,
                                color = ChakraBlue
                            )
                            Text(
                                text = "Method: ${jutsu.learningMethod} (${jutsu.trainingDaysToLearn}d, ${jutsu.ryoCostToLearn} Ryō)",
                                style = MaterialTheme.typography.labelMedium,
                                color = KonohaGold
                            )
                            Text(
                                text = "Limitations: ${jutsu.limitations}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!isKnown) {
                                if (unmet.isNotEmpty()) {
                                    unmet.forEach { reason ->
                                        Text(
                                            text = "• $reason",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CrimsonSeal
                                        )
                                    }
                                }
                                Button(
                                    onClick = { vm.learnJutsu(jutsu.id) },
                                    enabled = unmet.isEmpty(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    Text(if (unmet.isEmpty()) "Learn Technique" else "Requirements Not Met")
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}
