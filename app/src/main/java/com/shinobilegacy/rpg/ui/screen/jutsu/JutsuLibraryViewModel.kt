package com.shinobilegacy.rpg.ui.screen.jutsu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.data.local.entity.CharacterEntity
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.logic.CombatEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.JutsuDefinition
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class JutsuLibraryViewModel(
    private val slotId: String,
    private val saveRepository: SaveRepository
) : ViewModel() {

    val allJutsu: List<JutsuDefinition> = saveRepository.getAllJutsu()

    val session: StateFlow<ActiveSessionState?> = saveRepository.observeActiveSession(slotId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val progression: StateFlow<CharacterProgressionEntity?> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(null) else saveRepository.observeProgression(s.characterId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val knownJutsuIds: StateFlow<Set<String>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptySet())
            else saveRepository.observeKnownJutsu(s.characterId).map { list -> list.map { it.jutsuId }.toSet() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun unmetRequirements(jutsu: JutsuDefinition, s: ActiveSessionState, p: CharacterProgressionEntity): List<String> {
        val tempChar = CharacterEntity(
            characterId = s.characterId,
            worldStateId = s.worldStateId,
            firstName = s.firstName,
            surname = s.surname,
            gender = s.gender,
            appearanceDescription = s.appearanceDescription,
            personality = s.personality,
            birthplace = s.birthplace,
            clanId = s.clanId,
            clanName = s.clanName,
            isCustomClan = s.isCustomClan,
            customClanTradition = s.customClanTradition,
            backgroundId = s.backgroundId,
            backgroundName = s.backgroundName,
            familyHistory = s.familyHistory,
            bloodlineId = s.bloodlineId,
            bloodlineStatus = s.bloodlineStatus,
            villageId = s.villageId,
            villageName = s.villageName,
            villageReputation = s.villageReputation,
            currentLocation = s.currentLocation,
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
        return CombatEngine.checkJutsuLearnEligibility(jutsu, tempChar, p)
    }

    fun learnJutsu(jutsuId: String) {
        viewModelScope.launch {
            when (val result = saveRepository.learnJutsu(slotId, jutsuId)) {
                is OperationResult.Success -> _feedback.value = result.value
                is OperationResult.Failure -> _feedback.value = result.message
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
            return JutsuLibraryViewModel(slotId, saveRepository) as T
        }
    }
}
