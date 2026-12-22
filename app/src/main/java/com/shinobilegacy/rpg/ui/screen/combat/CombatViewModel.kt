package com.shinobilegacy.rpg.ui.screen.combat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.domain.logic.CombatEngine
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
import com.shinobilegacy.rpg.domain.model.CombatActionType
import com.shinobilegacy.rpg.domain.model.CombatBattleState
import com.shinobilegacy.rpg.domain.model.CombatEncounterPreset
import com.shinobilegacy.rpg.domain.model.CombatFieldItem
import com.shinobilegacy.rpg.domain.model.CombatOutcomeStatus
import com.shinobilegacy.rpg.domain.model.JutsuCategory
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
class CombatViewModel(
    private val slotId: String,
    private val saveRepository: SaveRepository
) : ViewModel() {

    val encounters: List<CombatEncounterPreset> = CombatEngine.defaultEncounters()

    val session: StateFlow<ActiveSessionState?> = saveRepository.observeActiveSession(slotId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val knownJutsu: StateFlow<List<JutsuDefinition>> = session
        .flatMapLatest { s ->
            if (s == null) flowOf(emptyList())
            else saveRepository.observeKnownJutsu(s.characterId).map { list ->
                list.mapNotNull { saveRepository.findJutsuById(it.jutsuId) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _battleState = MutableStateFlow<CombatBattleState?>(null)
    val battleState: StateFlow<CombatBattleState?> = _battleState.asStateFlow()

    private val _outcomeSummary = MutableStateFlow<String?>(null)
    val outcomeSummary: StateFlow<String?> = _outcomeSummary.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun startEncounter(encounter: CombatEncounterPreset) {
        viewModelScope.launch {
            when (val result = saveRepository.startCombatSession(slotId, encounter)) {
                is OperationResult.Success -> {
                    _errorMessage.value = null
                    _outcomeSummary.value = null
                    _battleState.value = result.value
                }
                is OperationResult.Failure -> _errorMessage.value = result.message
            }
        }
    }

    fun performAction(
        action: CombatActionType,
        selectedJutsu: JutsuDefinition? = null,
        selectedItem: CombatFieldItem? = null
    ) {
        val current = _battleState.value ?: return
        if (current.status != CombatOutcomeStatus.ONGOING) return

        val next = CombatEngine.executePlayerTurn(
            state = current,
            action = action,
            selectedJutsu = selectedJutsu,
            selectedItem = selectedItem,
            enemyJutsuLookup = { id -> saveRepository.findJutsuById(id) }
        )
        _battleState.value = next

        if (next.status != CombatOutcomeStatus.ONGOING) {
            viewModelScope.launch {
                when (val committed = saveRepository.commitBattleOutcome(slotId, next)) {
                    is OperationResult.Success -> _outcomeSummary.value = committed.value
                    is OperationResult.Failure -> _errorMessage.value = committed.message
                }
            }
        }
    }

    fun jutsuForCategory(action: CombatActionType, known: List<JutsuDefinition>): List<JutsuDefinition> {
        return when (action) {
            CombatActionType.TAIJUTSU -> known.filter {
                it.category == JutsuCategory.TAIJUTSU || it.category == JutsuCategory.WEAPON || it.id == "forbidden_eight_gates_initial"
            }
            CombatActionType.GENJUTSU -> known.filter {
                it.category == JutsuCategory.GENJUTSU || it.category == JutsuCategory.DOJUTSU
            }
            CombatActionType.NINJUTSU -> known.filter {
                it.category in setOf(
                    JutsuCategory.NINJUTSU,
                    JutsuCategory.MEDICAL_NINJUTSU,
                    JutsuCategory.FUINJUTSU,
                    JutsuCategory.SUMMONING,
                    JutsuCategory.CLAN,
                    JutsuCategory.FORBIDDEN
                ) && it.id != "academy_substitution" && it.id != "forbidden_eight_gates_initial"
            }
            else -> emptyList()
        }
    }

    fun exitBattleSummary() {
        _battleState.value = null
        _outcomeSummary.value = null
    }

    fun clearError() {
        _errorMessage.value = null
    }

    class Factory(
        private val slotId: String,
        private val saveRepository: SaveRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CombatViewModel(slotId, saveRepository) as T
        }
    }
}
