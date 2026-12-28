package app.novamouse.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.novamouse.NovaMouseApp
import app.novamouse.domain.AppSettings
import app.novamouse.domain.SettingsRepository
import app.novamouse.domain.Profile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(private val repository: SettingsRepository) : ViewModel() {
    val settings = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings())

    /** Draf editor; bertahan saat layar diputar. */
    var draft by mutableStateOf<Profile?>(null)

    fun addProfile(name: String, gamePackage: String? = null) = update {
        val p = Profile(System.currentTimeMillis(), name, gamePackage, emptyList())
        it.copy(profiles = it.profiles + p, activeId = p.id)
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { repository.update(transform) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { MainViewModel((this[APPLICATION_KEY] as NovaMouseApp).settings) }
        }
    }
}
