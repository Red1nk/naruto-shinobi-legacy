package com.shinobilegacy.rpg.ui.screen.saveslots

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.domain.model.BackupFileSummary
import com.shinobilegacy.rpg.domain.model.SaveSlotSummary
import com.shinobilegacy.rpg.domain.repository.OperationResult
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SaveSlotsViewModel(
    private val saveRepository: SaveRepository
) : ViewModel() {

    val slots: StateFlow<List<SaveSlotSummary>> = saveRepository.observeSaveSlotSummaries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _backups = MutableStateFlow<List<BackupFileSummary>>(emptyList())
    val backups: StateFlow<List<BackupFileSummary>> = _backups.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        refreshBackups()
    }

    fun refreshBackups() {
        viewModelScope.launch {
            _backups.value = saveRepository.listBackups()
        }
    }

    fun backupSlot(slotId: String) {
        viewModelScope.launch {
            when (val result = saveRepository.createManualBackup(slotId)) {
                is OperationResult.Success -> {
                    _statusMessage.value = "Backup created: ${result.value}"
                    refreshBackups()
                }
                is OperationResult.Failure -> {
                    _statusMessage.value = result.message
                }
            }
        }
    }

    fun restoreBackup(filePath: String) {
        viewModelScope.launch {
            when (val result = saveRepository.restoreBackup(filePath)) {
                is OperationResult.Success -> {
                    _statusMessage.value = "Backup verified and restored successfully."
                }
                is OperationResult.Failure -> {
                    _statusMessage.value = result.message
                }
            }
        }
    }

    fun deleteSlot(slotId: String) {
        viewModelScope.launch {
            when (val result = saveRepository.deleteSaveSlot(slotId)) {
                is OperationResult.Success -> {
                    _statusMessage.value = "Save slot deleted."
                }
                is OperationResult.Failure -> {
                    _statusMessage.value = result.message
                }
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    class Factory(private val saveRepository: SaveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SaveSlotsViewModel(saveRepository) as T
        }
    }
}
