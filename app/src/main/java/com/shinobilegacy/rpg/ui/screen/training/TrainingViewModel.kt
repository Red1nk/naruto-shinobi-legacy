package com.shinobilegacy.rpg.ui.screen.training

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.logic.ProgressionEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.MentorDefinition
import com.shinobilegacy.rpg.domain.model.TrainingSessionOutcome
import com.shinobilegacy.rpg.domain.model.TrainingType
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
import kotlin.math.roundToInt

@OptIn(ExperimentalCoroutinesApi::class)
class TrainingViewModel(
    private val slotId: String,
    private val saveRepository: SaveRepository
) : ViewModel() {

    val session: StateFlow<ActiveSessionState?> = saveRepository.observeActiveSession(slotId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val progression: StateFlow<CharacterProgressionEntity?> = session
        .flatMapLatest { state ->
            if (state == null) flowOf(null)
            else saveRepository.observeProgression(state.characterId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    private val _lastOutcome = MutableStateFlow<TrainingSessionOutcome?>(null)
    val lastOutcome: StateFlow<TrainingSessionOutcome?> = _lastOutcome.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun getVillageMentors(villageId: String): List<MentorDefinition> =
        saveRepository.getMentorsForVillage(villageId)

    fun findMentor(mentorId: String?): MentorDefinition? = saveRepository.findMentorById(mentorId)

    fun nextEfficiencyPercent(type: TrainingType, prog: CharacterProgressionEntity): Int {
        if (type == TrainingType.MEDITATION) return 100
        val nextCount = if (prog.lastTrainingType == type) prog.consecutiveSameTrainingCount + 1 else 1
        return (ProgressionEngine.diminishingReturnMultiplier(nextCount) * 100f).roundToInt()
    }

    fun train(trainingType: TrainingType) {
        viewModelScope.launch {
            when (val result = saveRepository.performTraining(slotId, trainingType)) {
                is OperationResult.Success -> {
                    _lastOutcome.value = result.value
                    _feedback.value = null
                }
                is OperationResult.Failure -> {
                    _feedback.value = result.message
                }
            }
        }
    }

    fun rest(days: Int = 1) {
        viewModelScope.launch {
            when (val result = saveRepository.restAndRecover(slotId, days)) {
                is OperationResult.Success -> {
                    _feedback.value = result.value
                }
                is OperationResult.Failure -> {
                    _feedback.value = result.message
                }
            }
        }
    }

    fun requestMentorship(mentorId: String) {
        viewModelScope.launch {
            when (val result = saveRepository.requestMentorship(slotId, mentorId)) {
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
            return TrainingViewModel(slotId, saveRepository) as T
        }
    }
}
