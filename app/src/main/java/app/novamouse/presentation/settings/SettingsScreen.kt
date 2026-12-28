package app.novamouse.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.BuildConfig
import app.novamouse.components.*
import app.novamouse.domain.Accent
import app.novamouse.presentation.MainViewModel
import app.novamouse.presentation.theme.Spacing

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    NovaScreen("Settings") {
        NovaCard {
            Text("Theme", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Accent.entries.forEach { accent ->
                    FilterChip(
                        selected = s.accent == accent,
                        onClick = { viewModel.update { it.copy(accent = accent) } },
                        label = { Text(accent.label) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            SwitchRow("Hitam pekat (AMOLED)", s.pureBlack) { v -> viewModel.update { it.copy(pureBlack = v) } }
            SwitchRow("Haptic feedback", s.haptic) { v -> viewModel.update { it.copy(haptic = v) } }
        }
        Text("Versi ${BuildConfig.VERSION_NAME}")
    }
}
