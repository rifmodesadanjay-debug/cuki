package app.novamouse.presentation.home

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import app.novamouse.backend.ShizukuController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.components.NovaCard
import app.novamouse.components.NovaScreen
import app.novamouse.input.rememberInputDevices
import app.novamouse.presentation.MainViewModel

@Composable
fun HomeScreen(viewModel: MainViewModel, onTester: () -> Unit, onEdit: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    val devices = rememberInputDevices()
    val context = LocalContext.current
    NovaScreen("NOVA MOUSE") {
        NovaCard(onClick = onEdit) {
            Text("Profil aktif", color = MaterialTheme.colorScheme.secondary)
            Text(s.active?.name ?: "Belum ada", style = MaterialTheme.typography.headlineSmall)
            Text(s.active?.let { "${it.controls.size} kontrol" } ?: "Buat profil di My Games atau Profiles.")
        }
        NovaCard {
            Text("Perangkat input", style = MaterialTheme.typography.titleMedium)
            Text("Keyboard: ${if (devices.keyboard) "terdeteksi" else "tidak terdeteksi"}")
            Text("Mouse: ${if (devices.mouse) "terdeteksi" else "tidak terdeteksi"}")
            OutlinedButton(onTester) { Text("Keyboard Tester") }
        }
        NovaCard {
            Text("Mapping di game (Shizuku)", style = MaterialTheme.typography.titleMedium)
            Text("Eksperimental, keyboard saja (mouse di dalam game belum). F12 untuk aktif/jeda.")
            Text(ShizukuController.status, color = MaterialTheme.colorScheme.secondary)
            val profile = s.active
            Button({ profile?.let { ShizukuController.start(context, it) } }, enabled = profile != null) {
                Text("Muat profil aktif")
            }
            TextButton({ ShizukuController.stop(context) }) { Text("Hentikan") }
        }
    }
}
