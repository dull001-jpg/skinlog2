package com.skinlog.app.data.prefs

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark") }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val activeProfileId: Long = 0,
    val onlineSearch: Boolean = false,
    val community: Boolean = false,
    val blockScreenshots: Boolean = false
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val state = MutableStateFlow(read())
    val settings: StateFlow<Settings> = state.asStateFlow()

    private fun read() = Settings(
        theme = ThemeMode.values().firstOrNull { it.name == prefs.getString("theme", null) } ?: ThemeMode.SYSTEM,
        activeProfileId = prefs.getLong("profile", 0),
        onlineSearch = prefs.getBoolean("online", false),
        community = prefs.getBoolean("community", false),
        blockScreenshots = prefs.getBoolean("secure", false)
    )

    fun update(change: (Settings) -> Settings) {
        state.update(change)
        val s = state.value
        prefs.edit()
            .putString("theme", s.theme.name)
            .putLong("profile", s.activeProfileId)
            .putBoolean("online", s.onlineSearch)
            .putBoolean("community", s.community)
            .putBoolean("secure", s.blockScreenshots)
            .apply()
    }

    fun reset() {
        prefs.edit().clear().apply()
        state.value = read()
    }
}
