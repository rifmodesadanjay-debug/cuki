package app.novamouse

import android.app.Application
import app.novamouse.data.DataStoreSettingsRepository
import app.novamouse.domain.SettingsRepository

class NovaMouseApp : Application() {
    val settings: SettingsRepository by lazy { DataStoreSettingsRepository(this) }
}
