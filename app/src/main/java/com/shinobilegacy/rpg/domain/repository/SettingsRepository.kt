package com.shinobilegacy.rpg.domain.repository

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TextScalePreference(val label: String, val multiplier: Float) {
    COMPACT("Compact (90%)", 0.90f),
    STANDARD("Standard (100%)", 1.00f),
    LARGE("Large (115%)", 1.15f)
}

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("shinobi_legacy_settings", Context.MODE_PRIVATE)

    private val _textScale = MutableStateFlow(loadTextScale())
    val textScale: StateFlow<TextScalePreference> = _textScale.asStateFlow()

    private val _autoSaveNotifications = MutableStateFlow(prefs.getBoolean(KEY_AUTOSAVE_TOAST, true))
    val autoSaveNotifications: StateFlow<Boolean> = _autoSaveNotifications.asStateFlow()

    fun setTextScale(preference: TextScalePreference) {
        prefs.edit().putString(KEY_TEXT_SCALE, preference.name).apply()
        _textScale.value = preference
    }

    fun setAutoSaveNotifications(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTOSAVE_TOAST, enabled).apply()
        _autoSaveNotifications.value = enabled
    }

    private fun loadTextScale(): TextScalePreference {
        val saved = prefs.getString(KEY_TEXT_SCALE, TextScalePreference.STANDARD.name)
        return TextScalePreference.entries.firstOrNull { it.name == saved }
            ?: TextScalePreference.STANDARD
    }

    companion object {
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_AUTOSAVE_TOAST = "autosave_notifications"
    }
}
