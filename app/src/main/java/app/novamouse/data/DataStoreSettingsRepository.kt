package app.novamouse.data

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import app.novamouse.domain.Accent
import app.novamouse.domain.AppSettings
import app.novamouse.domain.SettingsRepository
import app.novamouse.engine.MouseSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("nova_settings")

private val AccentName = stringPreferencesKey("accent")
private val PureBlack = booleanPreferencesKey("pure_black")
private val Haptic = booleanPreferencesKey("haptic")
private val Profiles = stringPreferencesKey("profiles")
private val ActiveId = longPreferencesKey("active_profile")
private val MouseKey = stringPreferencesKey("mouse")

private fun Preferences.toSettings() = AppSettings(
    accent = Accent.entries.find { it.name == this[AccentName] } ?: Accent.VIOLET,
    pureBlack = this[PureBlack] ?: false,
    haptic = this[Haptic] ?: true,
    mouse = this[MouseKey]?.let { runCatching { decodeMouse(it) }.getOrNull() } ?: MouseSettings(),
    profiles = this[Profiles]?.let { runCatching { decodeProfiles(it) }.getOrNull() }.orEmpty(),
    activeId = this[ActiveId] ?: 0,
    loaded = true,
)

class DataStoreSettingsRepository(private val context: Context) : SettingsRepository {
    override val settings: Flow<AppSettings> = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it.toSettings() }

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val next = transform(p.toSettings())
            val before = p.toSettings()
            p[AccentName] = next.accent.name
            p[PureBlack] = next.pureBlack
            p[Haptic] = next.haptic
            p[ActiveId] = next.activeId
            if (next.mouse != before.mouse) p[MouseKey] = encodeMouse(next.mouse)
            // Hanya tulis bila berubah, agar data yang gagal dibaca tidak tertimpa.
            if (next.profiles != before.profiles) p[Profiles] = encodeProfiles(next.profiles)
        }
    }
}
