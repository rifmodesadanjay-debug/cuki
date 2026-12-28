package app.novamouse.presentation.profiles

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.components.NovaCard
import app.novamouse.components.NovaScreen
import app.novamouse.domain.Profile
import app.novamouse.presentation.MainViewModel

@Composable
fun ProfilesScreen(viewModel: MainViewModel, onEdit: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    var renaming by remember { mutableStateOf<Profile?>(null) }
    var deleting by remember { mutableStateOf<Profile?>(null) }
    var name by remember { mutableStateOf("") }
    NovaScreen("Profiles") {
        Button({ viewModel.addProfile("Profil ${s.profiles.size + 1}") }) { Text("Profil baru") }
        s.profiles.forEach { p ->
            NovaCard(onClick = { viewModel.update { it.copy(activeId = p.id) } }) {
                Text(p.name, style = MaterialTheme.typography.titleMedium)
                if (p.id == s.activeId) Text("Sedang dipakai", color = MaterialTheme.colorScheme.secondary)
                Row {
                    TextButton({ viewModel.update { it.copy(activeId = p.id) }; onEdit() }) { Text("Edit") }
                    TextButton({ renaming = p; name = p.name }) { Text("Nama") }
                    TextButton({ deleting = p }) { Text("Hapus") }
                }
            }
        }
    }
    renaming?.let { target ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Ubah nama") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = {
                TextButton({
                    val new = name.trim()
                    viewModel.update { s ->
                        s.copy(profiles = s.profiles.map { if (it.id == target.id) it.copy(name = new) else it })
                    }
                    renaming = null
                }, enabled = name.isNotBlank()) { Text("Simpan") }
            },
        )
    }
    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Hapus ${target.name}?") },
            confirmButton = {
                TextButton({
                    viewModel.update { s -> s.copy(profiles = s.profiles.filter { it.id != target.id }) }
                    deleting = null
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ deleting = null }) { Text("Batal") } },
        )
    }
}
