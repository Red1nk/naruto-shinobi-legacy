package com.shinobilegacy.rpg.ui.screen.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.shinobilegacy.rpg.domain.repository.SaveRepository
import com.shinobilegacy.rpg.domain.repository.SettingsRepository
import com.shinobilegacy.rpg.domain.repository.TextScalePreference
import kotlinx.coroutines.flow.StateFlow

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    saveRepository: SaveRepository
) : ViewModel() {

    val textScale: StateFlow<TextScalePreference> = settingsRepository.textScale
    val autoSaveNotifications: StateFlow<Boolean> = settingsRepository.autoSaveNotifications
    val backupDirectoryPath: String = saveRepository.getBackupDirectoryPath()

    fun setTextScale(preference: TextScalePreference) {
        settingsRepository.setTextScale(preference)
    }

    fun setAutoSaveNotifications(enabled: Boolean) {
        settingsRepository.setAutoSaveNotifications(enabled)
    }

    class Factory(
        private val settingsRepository: SettingsRepository,
        private val saveRepository: SaveRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsRepository, saveRepository) as T
        }
    }
}
