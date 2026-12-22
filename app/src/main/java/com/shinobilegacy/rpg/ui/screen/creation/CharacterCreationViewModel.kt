package com.shinobilegacy.rpg.ui.screen.creation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.domain.logic.CharacterCreationEngine
import com.shinobilegacy.rpg.domain.logic.ComputedStartingProfile
import com.shinobilegacy.rpg.domain.model.BackgroundDefinition
import com.shinobilegacy.rpg.domain.model.BloodlineDefinition
import com.shinobilegacy.rpg.domain.model.CharacterCreationRequest
import com.shinobilegacy.rpg.domain.model.ClanDefinition
import com.shinobilegacy.rpg.domain.model.CustomClanFocus
import com.shinobilegacy.rpg.domain.model.StartingVillageOption
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CharacterCreationUiState(
    val stepIndex: Int = 0,
    val firstName: String = "",
    val surname: String = "",
    val surnameEditedManually: Boolean = false,
    val gender: String = "Male",
    val ageYears: Int = 12,
    val appearanceDescription: String = "Dark hair, calm expression, standard Academy training tunic.",
    val personality: String = "Disciplined",
    val birthplace: String = "",
    val selectedVillage: StartingVillageOption,
    val selectedClan: ClanDefinition,
    val isCustomClan: Boolean = false,
    val customClanName: String = "",
    val customClanTradition: String = "",
    val customClanFocus: CustomClanFocus = CustomClanFocus.BALANCED,
    val customClanDormantBloodline: Boolean = false,
    val selectedBackground: BackgroundDefinition,
    val familyHistory: String,
    val familyHistoryEditedManually: Boolean = false,
    val errorMessage: String? = null,
    val isSubmitting: Boolean = false
)

class CharacterCreationViewModel(
    private val saveRepository: SaveRepository
) : ViewModel() {

    val villages: List<StartingVillageOption> = saveRepository.getStartingVillages()
    val clans: List<ClanDefinition> = saveRepository.getClans()
    val backgrounds: List<BackgroundDefinition> = saveRepository.getBackgrounds()

    private val defaultVillage = villages.first()
    private val defaultClan = clans.firstOrNull { it.id == "clanless" } ?: clans.first()
    private val defaultBackground = backgrounds.firstOrNull { it.id == "ordinary_civilian" } ?: backgrounds.first()

    private val _uiState = MutableStateFlow(
        CharacterCreationUiState(
            selectedVillage = defaultVillage,
            selectedClan = defaultClan,
            selectedBackground = defaultBackground,
            familyHistory = defaultBackground.familyHistoryTemplate
        )
    )
    val uiState: StateFlow<CharacterCreationUiState> = _uiState.asStateFlow()

    fun findBloodline(bloodlineId: String?): BloodlineDefinition? = saveRepository.findBloodlineById(bloodlineId)

    fun updateFirstName(value: String) {
        _uiState.update { it.copy(firstName = value, errorMessage = null) }
    }

    fun updateSurname(value: String) {
        _uiState.update { it.copy(surname = value, surnameEditedManually = value.isNotBlank(), errorMessage = null) }
    }

    fun updateGender(value: String) {
        _uiState.update { it.copy(gender = value) }
    }

    fun adjustAge(delta: Int) {
        _uiState.update { it.copy(ageYears = (it.ageYears + delta).coerceIn(10, 16)) }
    }

    fun updateAppearance(value: String) {
        _uiState.update { it.copy(appearanceDescription = value) }
    }

    fun updatePersonality(value: String) {
        _uiState.update { it.copy(personality = value) }
    }

    fun updateBirthplace(value: String) {
        _uiState.update { it.copy(birthplace = value) }
    }

    fun selectVillage(village: StartingVillageOption) {
        _uiState.update { it.copy(selectedVillage = village) }
    }

    fun selectEstablishedOrClanless(clan: ClanDefinition) {
        _uiState.update { state ->
            val updatedSurname = if (!state.surnameEditedManually) clan.defaultSurname else state.surname
            state.copy(
                selectedClan = clan,
                isCustomClan = false,
                surname = updatedSurname,
                errorMessage = null
            )
        }
    }

    fun enableCustomClan() {
        _uiState.update { it.copy(isCustomClan = true, errorMessage = null) }
    }

    fun updateCustomClanName(value: String) {
        _uiState.update { state ->
            val updatedSurname = if (!state.surnameEditedManually) {
                value.trim().removeSuffix("Clan").trim()
            } else {
                state.surname
            }
            state.copy(customClanName = value, surname = updatedSurname, errorMessage = null)
        }
    }

    fun updateCustomClanTradition(value: String) {
        _uiState.update { it.copy(customClanTradition = value) }
    }

    fun selectCustomClanFocus(focus: CustomClanFocus) {
        _uiState.update { it.copy(customClanFocus = focus) }
    }

    fun setCustomClanDormantBloodline(enabled: Boolean) {
        _uiState.update { it.copy(customClanDormantBloodline = enabled) }
    }

    fun selectBackground(background: BackgroundDefinition) {
        _uiState.update { state ->
            state.copy(
                selectedBackground = background,
                familyHistory = if (!state.familyHistoryEditedManually) background.familyHistoryTemplate else state.familyHistory
            )
        }
    }

    fun updateFamilyHistory(value: String) {
        _uiState.update { it.copy(familyHistory = value, familyHistoryEditedManually = true) }
    }

    fun nextStep() {
        val state = _uiState.value
        val stepError = when (state.stepIndex) {
            0 -> if (state.firstName.trim().isBlank()) "Please enter your shinobi's first name." else null
            1 -> if (state.isCustomClan && state.customClanName.trim().isBlank()) "Please enter a name for your custom clan." else null
            else -> null
        }
        if (stepError != null) {
            _uiState.update { it.copy(errorMessage = stepError) }
            return
        }
        _uiState.update { it.copy(stepIndex = (it.stepIndex + 1).coerceAtMost(3), errorMessage = null) }
    }

    fun previousStep() {
        _uiState.update { it.copy(stepIndex = (it.stepIndex - 1).coerceAtLeast(0), errorMessage = null) }
    }

    fun buildPreviewProfile(): ComputedStartingProfile {
        return CharacterCreationEngine.computeStartingProfile(
            request = toRequest(_uiState.value),
            bloodlineLookup = { id -> saveRepository.findBloodlineById(id) }
        )
    }

    fun submitCharacter(onCreated: (String) -> Unit) {
        val current = _uiState.value
        if (current.isSubmitting) return
        _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = saveRepository.createCharacterSaveSlot(toRequest(current))) {
                is OperationResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    onCreated(result.value)
                }
                is OperationResult.Failure -> {
                    _uiState.update { it.copy(isSubmitting = false, errorMessage = result.message) }
                }
            }
        }
    }

    private fun toRequest(state: CharacterCreationUiState): CharacterCreationRequest {
        return CharacterCreationRequest(
            firstName = state.firstName,
            surname = state.surname,
            gender = state.gender,
            ageYears = state.ageYears,
            appearanceDescription = state.appearanceDescription,
            personality = state.personality,
            birthplace = state.birthplace,
            village = state.selectedVillage,
            clan = if (state.isCustomClan) null else state.selectedClan,
            isCustomClan = state.isCustomClan,
            customClanName = state.customClanName,
            customClanTradition = state.customClanTradition,
            customClanFocus = state.customClanFocus,
            customClanDormantBloodline = state.customClanDormantBloodline,
            background = state.selectedBackground,
            familyHistory = state.familyHistory
        )
    }

    class Factory(private val saveRepository: SaveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CharacterCreationViewModel(saveRepository) as T
        }
    }
}
