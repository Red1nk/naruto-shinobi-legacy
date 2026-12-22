package com.shinobilegacy.rpg.ui.screen.mainmenu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MainMenuUiState(
    val mostRecentActiveSlotId: String? = null,
    val mostRecentActiveSlotName: String? = null,
    val totalSaveCount: Int = 0
)

class MainMenuViewModel(
    saveRepository: SaveRepository
) : ViewModel() {

    val uiState: StateFlow<MainMenuUiState> = saveRepository.observeSaveSlotSummaries()
        .map { slots ->
            val latestActive = slots.firstOrNull { it.status.name == "ACTIVE" }
            MainMenuUiState(
                mostRecentActiveSlotId = latestActive?.slotId,
                mostRecentActiveSlotName = latestActive?.slotName,
                totalSaveCount = slots.size
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = MainMenuUiState()
        )

    class Factory(private val saveRepository: SaveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainMenuViewModel(saveRepository) as T
        }
    }
}
