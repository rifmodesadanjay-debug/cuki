package app.novamouse.presentation.profiles

import androidx.compose.foundation.layout.Row
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.components.NovaCard
import app.novamouse.components.NovaScreen
import app.novamouse.domain.Profile
import app.novamouse.presentation.MappingViewModel

@Composable
fun ProfilesScreen(viewModel: MappingViewModel, onEdit: () -> Unit) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    var renaming by remember { mutableStateOf<Profile?>(null) }
    var deleting by remember { mutableStateOf<Profile?>(null) }
    var name by remember { mutableStateOf("") }
    NovaScreen("Profiles") {
        Button({ viewModel.create("Profil ${s.profiles.size + 1}") }) { Text("Profil baru") }
        s.profiles.forEach { p ->
            NovaCard(onClick = { viewModel.select(p.id) }) {
                Text(p.name, style = MaterialTheme.typography.titleMedium)
                if (p.id == s.activeId) Text("Sedang dipakai", color = MaterialTheme.colorScheme.secondary)
                Row {
                    TextButton({ viewModel.select(p.id); onEdit() }) { Text("Edit") }
                    TextButton({ renaming = p; name = p.name }) { Text("Nama") }
                }
                Row {
                    TextButton({ viewModel.duplicate(p.id) }) { Text("Duplikat") }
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
                    viewModel.rename(target.id, name)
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
                    viewModel.delete(target.id)
                    deleting = null
                }) { Text("Hapus") }
            },
            dismissButton = { TextButton({ deleting = null }) { Text("Batal") } },
        )
    }
}
