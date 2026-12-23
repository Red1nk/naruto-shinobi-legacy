package com.shinobilegacy.rpg.ui.screen.missions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.MissionRecordEntity
import com.shinobilegacy.rpg.domain.logic.MissionEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.MissionDecisionChoice
import com.shinobilegacy.rpg.domain.model.MissionDefinition
import com.shinobilegacy.rpg.domain.model.MissionPreludeChoice
import com.shinobilegacy.rpg.domain.model.MissionResolutionResult
import com.shinobilegacy.rpg.domain.model.MissionStatus
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MissionBoardViewModel(
    private val slotId: String,
    private val saveRepository: SaveRepository
) : ViewModel() {

    val authoredMissions: List<MissionDefinition> = saveRepository.getAuthoredMissions()

    val session: StateFlow<ActiveSessionState?> = saveRepository.observeActiveSession(slotId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val missionRecords: StateFlow<List<MissionRecordEntity>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyList()) else saveRepository.observeMissionRecords(s.characterId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeMission = MutableStateFlow<MissionDefinition?>(null)
    val activeMission: StateFlow<MissionDefinition?> = _activeMission.asStateFlow()

    private val _selectedPrelude = MutableStateFlow<MissionPreludeChoice?>(null)
    val selectedPrelude: StateFlow<MissionPreludeChoice?> = _selectedPrelude.asStateFlow()

    private val _lastResolution = MutableStateFlow<MissionResolutionResult?>(null)
    val lastResolution: StateFlow<MissionResolutionResult?> = _lastResolution.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun generateSandboxContracts(s: ActiveSessionState): List<MissionDefinition> {
        return MissionEngine.generateSandboxMissions(
            worldSeed = s.worldSeed,
            currentYear = s.calendar.year,
            currentMonth = s.calendar.month,
            currentDay = s.calendar.day,
            characterRank = s.rank,
            isRogue = s.isRogue,
            locationName = s.currentLocation
        )
    }

    fun resolvedOutcomeMap(records: List<MissionRecordEntity>): Map<String, MissionStatus> {
        return records
            .filter { it.status == MissionStatus.COMPLETED || it.status == MissionStatus.FAILED }
            .associate { it.missionId to it.status }
    }

    fun storyBranchInfo(mission: MissionDefinition, records: List<MissionRecordEntity>): Pair<Int, String?> {
        return MissionEngine.storyBranchModifier(mission, resolvedOutcomeMap(records))
    }

    fun eligibilityError(
        mission: MissionDefinition,
        s: ActiveSessionState,
        records: List<MissionRecordEntity>
    ): String? {
        val resolved = resolvedOutcomeMap(records)
        val tempChar = CharacterEntity(
            characterId = s.characterId,
            worldStateId = s.worldStateId,
            firstName = s.firstName,
            surname = s.surname,
            clanId = s.clanId,
            clanName = s.clanName,
            villageId = s.villageId,
            villageName = s.villageName,
            currentLocationId = s.currentLocationId,
            currentLocation = s.currentLocation,
            isRogue = s.isRogue,
            bountyRyo = s.bountyRyo,
            wantedLevel = s.wantedLevel,
            ageYears = s.ageYears,
            rank = s.rank,
            level = s.level,
            experience = s.experience,
            currentHealth = s.currentHealth,
            maxHealth = s.maxHealth,
            currentChakra = s.currentChakra,
            maxChakra = s.maxChakra,
            currentStamina = s.currentStamina,
            maxStamina = s.maxStamina,
            ryo = s.ryo,
            isAlive = s.isAlive,
            currentActivity = s.currentActivity
        )
        return MissionEngine.checkEligibility(mission, tempChar, resolved)
    }

    fun acceptMission(mission: MissionDefinition) {
        _lastResolution.value = null
        _selectedPrelude.value = null
        _activeMission.value = mission
    }

    fun selectPreludeChoice(choice: MissionPreludeChoice) {
        _selectedPrelude.value = choice
    }

    fun dismissBriefing() {
        _selectedPrelude.value = null
        _activeMission.value = null
    }

    fun chooseApproach(choice: MissionDecisionChoice) {
        val mission = _activeMission.value ?: return
        val prelude = _selectedPrelude.value
        viewModelScope.launch {
            when (val res = saveRepository.executeMissionChoice(slotId, mission, choice, prelude)) {
                is OperationResult.Success -> {
                    _lastResolution.value = res.value
                    _selectedPrelude.value = null
                    _activeMission.value = null
                }
                is OperationResult.Failure -> _feedback.value = res.message
            }
        }
    }

    fun abandonActiveMission() {
        val mission = _activeMission.value ?: return
        viewModelScope.launch {
            when (val res = saveRepository.abandonMission(slotId, mission)) {
                is OperationResult.Success -> {
                    _feedback.value = res.value
                    _selectedPrelude.value = null
                    _activeMission.value = null
                }
                is OperationResult.Failure -> _feedback.value = res.message
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    class Factory(
        private val slotId: String,
        private val saveRepository: SaveRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MissionBoardViewModel(slotId, saveRepository) as T
        }
    }
}
