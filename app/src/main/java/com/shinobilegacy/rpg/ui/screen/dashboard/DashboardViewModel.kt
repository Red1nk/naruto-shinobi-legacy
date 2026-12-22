package com.shinobilegacy.rpg.ui.screen.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.data.local.entity.CharacterProgressionEntity
import com.shinobilegacy.rpg.data.local.entity.JournalEntryEntity
import com.shinobilegacy.rpg.data.local.entity.MissionRecordEntity
import com.shinobilegacy.rpg.domain.model.ActiveSessionState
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
class DashboardViewModel(
    private val slotId: String,
    private val saveRepository: SaveRepository
) : ViewModel() {

    val session: StateFlow<ActiveSessionState?> = saveRepository.observeActiveSession(slotId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val journalEntries: StateFlow<List<JournalEntryEntity>> = session
        .flatMapLatest { state ->
            if (state == null) flowOf(emptyList())
            else saveRepository.observeJournalForCharacter(state.characterId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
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

    val resolvedStoryOutcomes: StateFlow<Map<String, MissionStatus>> = session
        .flatMapLatest { state ->
            if (state == null) flowOf(emptyList<MissionRecordEntity>())
            else saveRepository.observeMissionRecords(state.characterId)
        }
        .flatMapLatest { records ->
            flowOf(
                records
                    .filter { it.status == MissionStatus.COMPLETED || it.status == MissionStatus.FAILED }
                    .associate { it.missionId to it.status }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun addJournalNote(title: String, body: String) {
        viewModelScope.launch {
            when (val result = saveRepository.addJournalNote(slotId, title, body)) {
                is OperationResult.Success -> {
                    _feedback.value = "Chronicle entry recorded and auto-saved."
                }
                is OperationResult.Failure -> {
                    _feedback.value = result.message
                }
            }
        }
    }

    fun createManualBackup() {
        viewModelScope.launch {
            when (val result = saveRepository.createManualBackup(slotId)) {
                is OperationResult.Success -> {
                    _feedback.value = "Manual backup saved: ${result.value}"
                }
                is OperationResult.Failure -> {
                    _feedback.value = result.message
                }
            }
        }
    }

    fun autoSaveAndExit(onComplete: () -> Unit) {
        viewModelScope.launch {
            saveRepository.autoSaveSlot(slotId)
            onComplete()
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
            return DashboardViewModel(slotId, saveRepository) as T
        }
    }
}
