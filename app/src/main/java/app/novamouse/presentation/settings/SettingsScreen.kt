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
import app.novamouse.engine.MouseSettings
import app.novamouse.presentation.MainViewModel
import app.novamouse.presentation.theme.Spacing
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: MainViewModel) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    val m = s.mouse
    fun mouse(f: (MouseSettings) -> MouseSettings) = viewModel.update { it.copy(mouse = f(it.mouse).clamped()) }
    val number: (Float) -> String = { "%.1f".format(it) }
    val percent: (Float) -> String = { "${(it * 100).roundToInt()}%" }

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
        NovaCard {
            Text("Mouse", style = MaterialTheme.typography.titleMedium)
            Text(
                "Disimpan permanen. Sensitivitas dan akselerasi di sini menjadi default kontrol Kamera baru; " +
                    "tiap profil bisa mengubahnya di Mapping Editor.",
                style = MaterialTheme.typography.bodySmall,
            )
            SettingSlider("Pointer sensitivity (semua gerak)", m.pointerSensitivity, .2f..3f, number) { v ->
                mouse { it.copy(pointerSensitivity = v) }
            }
            SettingSlider("Default sensitivitas horizontal", m.horizontal, .1f..3f, number) { v ->
                mouse { it.copy(horizontal = v) }
            }
            SettingSlider("Default sensitivitas vertikal", m.vertical, .1f..3f, number) { v ->
                mouse { it.copy(vertical = v) }
            }
            SettingSlider("Default akselerasi", m.acceleration, 0f..2f, number) { v ->
                mouse { it.copy(acceleration = v) }
            }
            SettingSlider("Default smoothing", m.smoothing, 0f..MouseSettings.MAX_SMOOTHING, percent) { v ->
                mouse { it.copy(smoothing = v) }
            }
            SettingSlider("Kecepatan scroll", m.scrollSpeed, .5f..3f, number) { v ->
                mouse { it.copy(scrollSpeed = v) }
            }
            SwitchRow("Balik arah horizontal", m.invertHorizontal) { v -> mouse { it.copy(invertHorizontal = v) } }
            SwitchRow("Balik arah vertikal", m.invertVertical) { v -> mouse { it.copy(invertVertical = v) } }
            TextButton({ mouse { MouseSettings() } }) { Text("Kembalikan default mouse") }
        }
        Text("Versi ${BuildConfig.VERSION_NAME}")
    }
}
