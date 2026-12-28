package app.novamouse

import app.novamouse.data.MappingRepository
import app.novamouse.data.decodeProfiles
import app.novamouse.data.encodeProfiles
import app.novamouse.domain.AppSettings
import app.novamouse.domain.Profile
import app.novamouse.domain.SettingsRepository
import app.novamouse.engine.Control
import app.novamouse.engine.ControlType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private class MemoryStore : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())
    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        settings.value = transform(settings.value)
    }
}

class RepositoryTest {
    private val control = Control(0, ControlType.TAP, .25f, .75f, .2f, listOf("K:29", "M:1"))

    @Test fun savedProfilesLoadBack() {
        val list = listOf(Profile(1, "A", "com.example.game", listOf(control)), Profile(2, "B", null, emptyList()))
        assertEquals(list, decodeProfiles(encodeProfiles(list)))
    }

    @Test fun profileLifecycle() = runBlocking {
        val store = MemoryStore()
        val repo = MappingRepository(store) { 10L }
        repo.create("Game")
        repo.saveControls(10, listOf(control))
        repo.duplicate(10)
        assertEquals(11L, store.settings.value.activeId)
        repo.rename(11, " Kedua ")
        repo.saveControls(11, emptyList())
        assertEquals(listOf("Game", "Kedua"), store.settings.value.profiles.map { it.name })
        assertEquals(listOf(control), store.settings.value.profiles[0].controls)
        repo.select(10)
        repo.delete(10)
        assertEquals(0L, store.settings.value.activeId)
        assertEquals(1, store.settings.value.profiles.size)
    }
}
