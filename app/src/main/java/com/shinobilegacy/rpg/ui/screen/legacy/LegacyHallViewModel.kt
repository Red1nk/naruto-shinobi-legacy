package com.shinobilegacy.rpg.ui.screen.legacy

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.shinobilegacy.rpg.data.local.entity.DeathRecordEntity
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class LegacyHallViewModel(
    saveRepository: SaveRepository
) : ViewModel() {

    val deathRecords: StateFlow<List<DeathRecordEntity>> = saveRepository.observeDeathRecords()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    class Factory(private val saveRepository: SaveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LegacyHallViewModel(saveRepository) as T
        }
    }
}
