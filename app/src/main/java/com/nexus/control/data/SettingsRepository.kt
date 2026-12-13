package com.nexus.control.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class UserSettings(val haptics: Boolean = true, val reduceMotion: Boolean = false)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("nexus_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(
        UserSettings(
            haptics = prefs.getBoolean(KEY_HAPTICS, true),
            reduceMotion = prefs.getBoolean(KEY_REDUCE_MOTION, false),
        ),
    )
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    fun setHaptics(value: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTICS, value).apply()
        _settings.update { it.copy(haptics = value) }
    }

    fun setReduceMotion(value: Boolean) {
        prefs.edit().putBoolean(KEY_REDUCE_MOTION, value).apply()
        _settings.update { it.copy(reduceMotion = value) }
    }

    private companion object {
        const val KEY_HAPTICS = "haptics"
        const val KEY_REDUCE_MOTION = "reduce_motion"
    }
}
