package app.novamouse.domain

import app.novamouse.engine.Control
import app.novamouse.engine.MouseSettings
import kotlinx.coroutines.flow.Flow

enum class Accent(val label: String, val argb: Long) {
    VIOLET("Ungu elektrik", 0xFF9B5CFF),
    BLUE("Biru cyan", 0xFF22D3EE),
}

data class Profile(val id: Long, val name: String, val gamePackage: String?, val controls: List<Control>)

data class AppSettings(
    val accent: Accent = Accent.VIOLET,
    val pureBlack: Boolean = false,
    val haptic: Boolean = true,
    val mouse: MouseSettings = MouseSettings(),
    val profiles: List<Profile> = emptyList(),
    val activeId: Long = 0,
    val loaded: Boolean = false,
) {
    val active get() = profiles.find { it.id == activeId }
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
}
