package app.novamouse.presentation.home

import android.view.InputDevice
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.components.NovaCard
import app.novamouse.components.NovaScreen
import app.novamouse.presentation.MainViewModel

@Composable
fun HomeScreen(viewModel: MainViewModel, onEdit: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    var keyboard by remember { mutableStateOf(false) }
    var mouse by remember { mutableStateOf(false) }
    // Diperiksa setiap kali aplikasi kembali ke depan.
    LifecycleResumeEffect(Unit) {
        val devices = InputDevice.getDeviceIds().toList().mapNotNull { InputDevice.getDevice(it) }
        keyboard = devices.any { !it.isVirtual && it.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC }
        mouse = devices.any { !it.isVirtual && it.supportsSource(InputDevice.SOURCE_MOUSE) }
        onPauseOrDispose { }
    }
    NovaScreen("NOVA MOUSE") {
        NovaCard(onClick = onEdit) {
            Text("Profil aktif", color = MaterialTheme.colorScheme.secondary)
            Text(s.active?.name ?: "Belum ada", style = MaterialTheme.typography.headlineSmall)
            Text(s.active?.let { "${it.controls.size} kontrol" } ?: "Buat profil di My Games atau Profiles.")
        }
        NovaCard {
            Text("Perangkat input", style = MaterialTheme.typography.titleMedium)
            Text("Keyboard: ${if (keyboard) "terdeteksi" else "tidak terdeteksi"}")
            Text("Mouse: ${if (mouse) "terdeteksi" else "tidak terdeteksi"}")
        }
        NovaCard {
            Text("Injeksi ke game: belum tersedia", style = MaterialTheme.typography.titleMedium)
            Text("Mapping saat ini hanya bisa diuji di Mapping Editor.")
        }
    }
}
