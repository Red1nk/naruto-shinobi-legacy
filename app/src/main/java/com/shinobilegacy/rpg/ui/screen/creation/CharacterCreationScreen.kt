package com.shinobilegacy.rpg.ui.screen.creation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shinobilegacy.rpg.domain.model.BackgroundDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineDefinition
import com.shinobilegacy.rpg.domain.model.ClanDefinition
import com.shinobilegacy.rpg.domain.model.CustomClanFocus
import com.shinobilegacy.rpg.domain.model.StartingVillageOption
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.ui.theme.ChakraBlue
import com.shinobilegacy.rpg.ui.theme.CrimsonSeal
import com.shinobilegacy.rpg.ui.theme.JadeStamina
import com.shinobilegacy.rpg.ui.theme.KonohaAmber
import com.shinobilegacy.rpg.ui.theme.KonohaGold
import com.shinobilegacy.rpg.ui.theme.ScrollBorder
import com.shinobilegacy.rpg.ui.theme.ScrollSlate

private val GENDER_OPTIONS = listOf("Male", "Female", "Non-Binary")
private val PERSONALITY_OPTIONS = listOf(
    "Disciplined",
    "Pragmatic",
    "Fiercely Loyal",
    "Quiet Strategist",
    "Bold & Driven",
    "Compassionate"
)
private val APPEARANCE_PRESETS = listOf(
    "Dark hair, calm expression, standard Academy training tunic.",
    "Short spiky hair, determined amber eyes, bandaged forearms.",
    "Long tied-back hair, observant dark eyes, neat village cloak.",
    "Silver-grey hair, faint training scar on cheek, minimalist shinobi gear."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CharacterCreationScreen(
    saveRepository: SaveRepository,
    onBack: () -> Unit,
    onCharacterCreated: (String) -> Unit
) {
    val vm: CharacterCreationViewModel = viewModel(
        factory = CharacterCreationViewModel.Factory(saveRepository)
    )
    val state by vm.uiState.collectAsState()
    val stepTitles = listOf(
        "1. Identity & Appearance",
        "2. Village & Clan",
        "3. Background & Family",
        "4. Review & Enroll"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Original Shinobi") },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state.stepIndex == 0) onBack() else vm.previousStep()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = ScrollSlate,
                tonalElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.stepIndex > 0) {
                        OutlinedButton(
                            onClick = { vm.previousStep() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Back")
                        }
                    }
                    if (state.stepIndex < 3) {
                        Button(
                            onClick = { vm.nextStep() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Continue")
                        }
                    } else {
                        Button(
                            onClick = { vm.submitCharacter(onCharacterCreated) },
                            enabled = !state.isSubmitting,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text(if (state.isSubmitting) "Creating..." else "Begin Shinobi Life")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stepTitles[state.stepIndex],
                style = MaterialTheme.typography.titleMedium,
                color = KonohaGold,
                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
            )
            LinearProgressIndicator(
                progress = { (state.stepIndex + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = KonohaAmber
            )
            Spacer(modifier = Modifier.height(12.dp))

            state.errorMessage?.let { error ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    colors = CardDefaults.cardColors(containerColor = ScrollSlate),
                    border = BorderStroke(1.dp, CrimsonSeal)
                ) {
                    Text(
                        text = error,
                        color = CrimsonSeal,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.stepIndex) {
                    0 -> StepIdentityAndAppearance(state = state, vm = vm)
                    1 -> StepVillageAndClan(
                        state = state,
                        villages = vm.villages,
                        clans = vm.clans,
                        bloodlineLookup = vm::findBloodline,
                        vm = vm
                    )
                    2 -> StepBackgroundAndFamily(
                        state = state,
                        backgrounds = vm.backgrounds,
                        vm = vm
                    )
                    3 -> StepReviewDossier(
                        vm = vm,
                        state = state
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepIdentityAndAppearance(
    state: CharacterCreationUiState,
    vm: CharacterCreationViewModel
) {
    OutlinedTextField(
        value = state.firstName,
        onValueChange = vm::updateFirstName,
        label = { Text("First Name *") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = state.surname,
        onValueChange = vm::updateSurname,
        label = { Text("Surname (Optional — auto-fills from Clan if blank)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Text("Gender", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GENDER_OPTIONS.forEach { option ->
            FilterChip(
                selected = state.gender == option,
                onClick = { vm.updateGender(option) },
                label = { Text(option) }
            )
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, ScrollBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Starting Age (Academy)", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Age ${state.ageYears} years old",
                    style = MaterialTheme.typography.bodyMedium,
                    color = KonohaGold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.adjustAge(-1) }, enabled = state.ageYears > 10) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease age")
                }
                Text(text = "${state.ageYears}", style = MaterialTheme.typography.titleMedium)
                IconButton(onClick = { vm.adjustAge(1) }, enabled = state.ageYears < 16) {
                    Icon(Icons.Default.Add, contentDescription = "Increase age")
                }
            }
        }
    }

    Text("Personality", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PERSONALITY_OPTIONS.forEach { trait ->
            FilterChip(
                selected = state.personality == trait,
                onClick = { vm.updatePersonality(trait) },
                label = { Text(trait) }
            )
        }
    }

    Text("Appearance Presets & Custom Description", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    APPEARANCE_PRESETS.forEachIndexed { idx, preset ->
        OutlinedButton(
            onClick = { vm.updateAppearance(preset) },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = "Preset ${idx + 1}: $preset",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
    OutlinedTextField(
        value = state.appearanceDescription,
        onValueChange = vm::updateAppearance,
        label = { Text("Appearance Description") },
        minLines = 2,
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = state.birthplace,
        onValueChange = vm::updateBirthplace,
        label = { Text("Birthplace (Optional — defaults to Starting Village)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StepVillageAndClan(
    state: CharacterCreationUiState,
    villages: List<StartingVillageOption>,
    clans: List<ClanDefinition>,
    bloodlineLookup: (String?) -> BloodlineDefinition?,
    vm: CharacterCreationViewModel
) {
    Text("Starting Hidden Village", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    villages.forEach { village ->
        val selected = state.selectedVillage.id == village.id
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.selectVillage(village) },
            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KonohaAmber else ScrollBorder)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                RadioButton(selected = selected, onClick = { vm.selectVillage(village) })
                Column(modifier = Modifier.padding(start = 6.dp)) {
                    Text(
                        text = "${village.name} (${village.nation})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = village.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text("Clan & Bloodline Lineage", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    Text(
        text = "Clans shape your heritage and training paths, but never grant overpowered or awakened bloodlines at Level 1. Clanless shinobi remain completely viable.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    // Sort native clans for the selected village first, then Clanless, then other villages' clans
    val sortedClans = clans.sortedWith(
        compareByDescending<ClanDefinition> { it.nativeVillageId == state.selectedVillage.id }
            .thenByDescending { it.id == "clanless" }
            .thenBy { it.name }
    )

    sortedClans.forEach { clan ->
        val selected = !state.isCustomClan && state.selectedClan.id == clan.id
        val bloodline = bloodlineLookup(clan.bloodlineId)
        val isNative = clan.nativeVillageId == state.selectedVillage.id
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.selectEstablishedOrClanless(clan) },
            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KonohaAmber else ScrollBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = clan.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            clan.id == "clanless" -> "INDEPENDENT"
                            isNative -> "NATIVE"
                            else -> "OUTSIDER LINEAGE"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNative || clan.id == "clanless") JadeStamina else KonohaGold
                    )
                }
                Text(
                    text = clan.history,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Advantages: ${clan.startingAdvantages}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ChakraBlue
                )
                if (bloodline != null) {
                    Text(
                        text = "Bloodline: ${bloodline.name} (${bloodline.startingState.displayName} at start)",
                        style = MaterialTheme.typography.labelMedium,
                        color = KonohaGold
                    )
                }
                if (selected) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Culture: ${clan.culture}", style = MaterialTheme.typography.bodyMedium)
                    Text("Traditions: ${clan.familyTraditions}", style = MaterialTheme.typography.bodyMedium)
                    Text("Paths: ${clan.uniqueProgressionPaths}", style = MaterialTheme.typography.bodyMedium)
                    if (bloodline != null) {
                        Text(
                            text = "Awakening Gate: ${bloodline.awakeningRequirements}",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonSeal
                        )
                    }
                }
            }
        }
    }

    // Custom Clan Option
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { vm.enableCustomClan() },
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(if (state.isCustomClan) 2.dp else 1.dp, if (state.isCustomClan) KonohaAmber else ScrollBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Found Original Custom Clan",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "CUSTOM",
                    style = MaterialTheme.typography.labelMedium,
                    color = KonohaGold
                )
            }
            Text(
                text = "Create your own ninja family with custom traditions and a balanced starting specialty.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (state.isCustomClan) {
                OutlinedTextField(
                    value = state.customClanName,
                    onValueChange = vm::updateCustomClanName,
                    label = { Text("Custom Clan Name * (e.g., Kurogane)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.customClanTradition,
                    onValueChange = vm::updateCustomClanTradition,
                    label = { Text("Clan Motto or Family Tradition") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Starting Specialty Focus", style = MaterialTheme.typography.labelLarge, color = KonohaGold)
                CustomClanFocus.entries.forEach { focus ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.selectCustomClanFocus(focus) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = state.customClanFocus == focus,
                            onClick = { vm.selectCustomClanFocus(focus) }
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(focus.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(focus.summary, style = MaterialTheme.typography.labelMedium, color = ChakraBlue)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.customClanDormantBloodline,
                        onCheckedChange = vm::setCustomClanDormantBloodline
                    )
                    Text(
                        text = "Include Dormant Hereditary Resonance (unawakened until Level 15+ discovery)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun StepBackgroundAndFamily(
    state: CharacterCreationUiState,
    backgrounds: List<BackgroundDefinition>,
    vm: CharacterCreationViewModel
) {
    Text("Childhood Background", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    Text(
        text = "Your upbringing shapes starting reputation, resources, NPC attitudes, and story hooks.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    backgrounds.forEach { bg ->
        val selected = state.selectedBackground.id == bg.id
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { vm.selectBackground(bg) },
            colors = CardDefaults.cardColors(containerColor = ScrollSlate),
            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) KonohaAmber else ScrollBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = bg.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = bg.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Reputation ${formatSigned(bg.reputationModifier)} • Starting Ryō ${formatSigned(bg.startingRyoModifier)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = KonohaGold
                )
                if (selected) {
                    Text(
                        text = "Relationships: ${bg.relationshipTendency}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Story Hook: ${bg.narrativeHook}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChakraBlue
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(6.dp))
    Text("Family History", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
    OutlinedTextField(
        value = state.familyHistory,
        onValueChange = vm::updateFamilyHistory,
        label = { Text("Family History (Editable)") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StepReviewDossier(
    vm: CharacterCreationViewModel,
    state: CharacterCreationUiState
) {
    val preview = vm.buildPreviewProfile()
    val bloodline = vm.findBloodline(preview.bloodlineId)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, KonohaAmber)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "${preview.firstName} ${preview.surname}".trim(),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Academy Student • Level 1 • Age ${preview.ageYears} • ${preview.gender}",
                style = MaterialTheme.typography.bodyMedium,
                color = KonohaGold
            )
            Text("Village: ${state.selectedVillage.name} (${state.selectedVillage.nation})", style = MaterialTheme.typography.bodyMedium)
            Text("Birthplace: ${preview.birthplace}", style = MaterialTheme.typography.bodyMedium)
            Text("Clan: ${preview.clanName}", style = MaterialTheme.typography.bodyMedium)
            Text("Background: ${preview.backgroundName}", style = MaterialTheme.typography.bodyMedium)
            Text("Personality: ${preview.personality}", style = MaterialTheme.typography.bodyMedium)
            Text("Appearance: ${preview.appearanceDescription}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Starting Vitals: HP ${preview.maxHealth} • Chakra ${preview.maxChakra} • Stamina ${preview.maxStamina}",
                style = MaterialTheme.typography.labelLarge,
                color = JadeStamina
            )
            Text(
                text = "Starting Ryō: ${preview.startingRyo} • Village Reputation: ${formatSigned(preview.villageReputation)}",
                style = MaterialTheme.typography.labelLarge,
                color = KonohaGold
            )
            Text(
                text = if (bloodline != null) {
                    "Bloodline: ${bloodline.name} (${preview.bloodlineStatus.displayName} — locked until awakening)"
                } else {
                    "Bloodline: None (Unrestricted Shinobi Path)"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (bloodline != null) CrimsonSeal else ChakraBlue
            )
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ScrollSlate),
        border = BorderStroke(1.dp, ScrollBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Opening Chronicle", style = MaterialTheme.typography.titleMedium, color = KonohaGold)
            Text(preview.openingChronicleBody, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

private fun formatSigned(value: Int): String = if (value >= 0) "+$value" else "$value"
