package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class OpeningPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("nuvia_opening_prefs", Context.MODE_PRIVATE)

    private val _hasSeenWelcome = MutableStateFlow(prefs.getBoolean(KEY_HAS_SEEN_WELCOME, false))
    val hasSeenWelcome = _hasSeenWelcome.asStateFlow()

    private val _soundEnabled = MutableStateFlow(prefs.getBoolean(KEY_SOUND_ENABLED, true))
    val soundEnabled = _soundEnabled.asStateFlow()

    private val _launchCount = MutableStateFlow(prefs.getInt(KEY_LAUNCH_COUNT, 0))
    val launchCount = _launchCount.asStateFlow()

    init {
        val newCount = prefs.getInt(KEY_LAUNCH_COUNT, 0) + 1
        prefs.edit().putInt(KEY_LAUNCH_COUNT, newCount).apply()
        _launchCount.value = newCount
    }

    fun setWelcomeSeen(seen: Boolean) {
        prefs.edit().putBoolean(KEY_HAS_SEEN_WELCOME, seen).apply()
        _hasSeenWelcome.value = seen
    }

    fun setSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply()
        _soundEnabled.value = enabled
    }

    fun resetWelcome() {
        prefs.edit().putBoolean(KEY_HAS_SEEN_WELCOME, false).apply()
        _hasSeenWelcome.value = false
    }

    companion object {
        private const val KEY_HAS_SEEN_WELCOME = "has_seen_welcome_v1"
        private const val KEY_SOUND_ENABLED = "sound_enabled"
        private const val KEY_LAUNCH_COUNT = "launch_count"
    }
}
