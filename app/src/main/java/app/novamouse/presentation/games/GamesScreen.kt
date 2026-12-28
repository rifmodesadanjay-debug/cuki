package app.novamouse.presentation.games

import android.content.Intent
import android.content.pm.ApplicationInfo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.components.NovaCard
import app.novamouse.components.NovaScreen
import app.novamouse.components.SwitchRow
import app.novamouse.presentation.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class Game(val name: String, val pkg: String, val isGame: Boolean)

@Composable
fun GamesScreen(viewModel: MainViewModel, onEdit: () -> Unit) {
    val context = LocalContext.current
    val s by viewModel.settings.collectAsStateWithLifecycle()
    var showAll by remember { mutableStateOf(false) }
    val apps by produceState<List<Game>?>(null) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(launcher, 0).map {
                val info = it.activityInfo.applicationInfo
                Game(info.loadLabel(pm).toString(), info.packageName, info.category == ApplicationInfo.CATEGORY_GAME)
            }.filter { it.pkg != context.packageName }.distinctBy { it.pkg }.sortedBy { it.name.lowercase() }
        }
    }
    NovaScreen("My Games") {
        SwitchRow("Tampilkan semua aplikasi", showAll) { showAll = it }
        val list = apps?.filter { app -> showAll || app.isGame || s.profiles.any { it.gamePackage == app.pkg } }
        if (list == null) CircularProgressIndicator()
        else if (list.isEmpty()) Text("Tidak ada game terdeteksi. Aktifkan \"semua aplikasi\".")
        list?.forEach { app ->
            val profile = s.profiles.find { it.gamePackage == app.pkg }
            NovaCard {
                Text(app.name, style = MaterialTheme.typography.titleMedium)
                TextButton({
                    if (profile == null) viewModel.addProfile(app.name, app.pkg)
                    else viewModel.update { it.copy(activeId = profile.id) }
                    onEdit()
                }) { Text(if (profile == null) "Buat profil" else "Edit profil") }
                TextButton({
                    context.packageManager.getLaunchIntentForPackage(app.pkg)?.let { context.startActivity(it) }
                }) { Text("Buka game (tanpa mapping)") }
            }
        }
    }
}
