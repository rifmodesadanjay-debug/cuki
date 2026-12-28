package app.novamouse.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.novamouse.NovaMouseApp
import app.novamouse.data.MappingRepository
import app.novamouse.domain.AppSettings
import app.novamouse.domain.Profile
import app.novamouse.domain.SettingsRepository
import app.novamouse.engine.KeyBindingManager
import app.novamouse.engine.MappingConfiguration
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MappingViewModel(store: SettingsRepository) : ViewModel() {
    private val repository = MappingRepository(store)
    val settings = store.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    /** Draf editor; bertahan saat layar diputar. */
    private var current by mutableStateOf<Profile?>(null)
    private var saveJob: Job? = null

    /** Perubahan kontrol disimpan otomatis setelah jeda singkat. */
    var draft: Profile?
        get() = current
        set(value) {
            val previous = current
            current = value
            // Null dicek eksplisit agar tidak bergantung pada smart cast di ekspresi gabungan.
            if (value != null && previous != null && previous.id == value.id && previous.controls != value.controls) {
                saveJob?.cancel()
                saveJob = viewModelScope.launch {
                    delay(300)
                    repository.saveControls(value.id, value.controls)
                }
            }
        }

    fun bind(id: Int, code: String, slot: Int?) = editDraft { KeyBindingManager.bind(it, id, code, slot) }
    fun clearBinding(id: Int) = editDraft { KeyBindingManager.clear(it, id) }
    fun remove(id: Int) = editDraft { KeyBindingManager.remove(it, id) }

    fun create(name: String, game: String? = null) = launch { repository.create(name, game) }
    fun duplicate(id: Long) = launch { repository.duplicate(id) }
    fun rename(id: Long, name: String) = launch { repository.rename(id, name) }
    fun delete(id: Long) = launch { repository.delete(id) }
    fun select(id: Long) = launch { repository.select(id) }
    private fun editDraft(f: (MappingConfiguration) -> MappingConfiguration) {
        val current = draft ?: return
        draft = current.copy(controls = f(MappingConfiguration(current.controls)).controls)
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MappingViewModel((this[APPLICATION_KEY] as NovaMouseApp).settings) }
        }
    }
}
