package com.shinobilegacy.rpg.ui.screen.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.domain.logic.LifestyleEngine
import com.shinobilegacy.rpg.domain.logic.LifestyleMilestone
import com.shinobilegacy.rpg.domain.logic.ProgressionEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.CoreAttribute
import com.shinobilegacy.rpg.domain.model.RankRequirementStatus
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CharacterStatsViewModel(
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

    val lifestyles: StateFlow<List<LifestyleMilestone>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyList())
            else combine(
                saveRepository.observeProgression(s.characterId),
                saveRepository.observeCharacterOrganizations(s.characterId),
                saveRepository.observeDiscoveredLocationIds(s.worldStateId)
            ) { p, orgs, discovered ->
                if (p == null) emptyList()
                else LifestyleEngine.evaluateLifestyles(
                    session = s,
                    progression = p,
                    joinedOrgIds = orgs.map { it.organizationId }.toSet(),
                    discoveredLocationCount = discovered.size
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _rankRoadmap = MutableStateFlow<List<RankRequirementStatus>>(emptyList())
    val rankRoadmap: StateFlow<List<RankRequirementStatus>> = _rankRoadmap.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    init {
        refreshRankRoadmap()
    }

    fun refreshRankRoadmap() {
        viewModelScope.launch {
            _rankRoadmap.value = saveRepository.evaluateRankRoadmap(slotId)
        }
    }

    fun spendAttribute(attribute: CoreAttribute) {
        viewModelScope.launch {
            when (val result = saveRepository.spendAttributePoint(slotId, attribute)) {
                is OperationResult.Success -> {
                    _feedback.value = "${attribute.displayName} increased (+1)."
                    refreshRankRoadmap()
                }
                is OperationResult.Failure -> _feedback.value = result.message
            }
        }
    }

    fun runChakraPaperTest() {
        viewModelScope.launch {
            when (val result = saveRepository.discoverPrimaryElement(slotId)) {
                is OperationResult.Success -> {
                    _feedback.value = "Chakra Paper revealed your primary affinity: ${result.value.displayName}!"
                }
                is OperationResult.Failure -> _feedback.value = result.message
            }
        }
    }

    fun attemptPromotion(targetRank: com.shinobilegacy.rpg.domain.model.NinjaRank) {
        viewModelScope.launch {
            when (val result = saveRepository.attemptRankPromotion(slotId, targetRank)) {
                is OperationResult.Success -> {
                    _feedback.value = result.value
                    refreshRankRoadmap()
                }
                is OperationResult.Failure -> _feedback.value = result.message
            }
        }
    }

    fun attemptAcademyGraduation() = attemptPromotion(com.shinobilegacy.rpg.domain.model.NinjaRank.GENIN)

    fun xpNeeded(level: Int): Long = ProgressionEngine.xpRequiredForNextLevel(level)

    fun clearFeedback() {
        _feedback.value = null
    }

    class Factory(
        private val slotId: String,
        private val saveRepository: SaveRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CharacterStatsViewModel(slotId, saveRepository) as T
        }
    }
}
