package app.novamouse.data

import app.novamouse.domain.AppSettings
import app.novamouse.domain.Profile
import app.novamouse.domain.SettingsRepository
import app.novamouse.engine.Control
import kotlinx.coroutines.flow.map

/** Operasi profil game; konfigurasi tiap profil terpisah. */
class MappingRepository(
    private val store: SettingsRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    val profiles = store.settings.map { it.profiles }

    private fun AppSettings.nextId() = maxOf(clock(), (profiles.maxOfOrNull { it.id } ?: 0) + 1)

    private fun AppSettings.add(name: String, game: String?, controls: List<Control>): AppSettings {
        val profile = Profile(nextId(), name, game, controls)
        return copy(profiles = profiles + profile, activeId = profile.id)
    }

    private fun AppSettings.edit(id: Long, f: (Profile) -> Profile) =
        copy(profiles = profiles.map { if (it.id == id) f(it) else it })

    suspend fun create(name: String, game: String? = null) = store.update { it.add(name, game, emptyList()) }

    /** Salinan tidak ditautkan ke game agar tiap game tetap punya satu profil. */
    suspend fun duplicate(id: Long) = store.update { s ->
        val source = s.profiles.find { it.id == id } ?: return@update s
        s.add("${source.name} (salinan)", null, source.controls)
    }

    suspend fun rename(id: Long, name: String) = store.update { s ->
        if (name.isBlank()) s else s.edit(id) { it.copy(name = name.trim()) }
    }

    suspend fun saveControls(id: Long, controls: List<Control>) =
        store.update { s -> s.edit(id) { it.copy(controls = controls) } }

    suspend fun delete(id: Long) = store.update { s ->
        s.copy(
            profiles = s.profiles.filter { it.id != id },
            activeId = if (s.activeId == id) 0 else s.activeId,
        )
    }

    suspend fun select(id: Long) = store.update { s ->
        if (s.profiles.any { it.id == id }) s.copy(activeId = id) else s
    }
}
