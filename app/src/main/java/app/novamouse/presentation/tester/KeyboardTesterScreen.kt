package app.novamouse.presentation.tester

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import app.novamouse.components.NovaCard
import app.novamouse.components.NovaScreen
import app.novamouse.engine.InputEvent
import app.novamouse.input.InputCaptureView
import app.novamouse.input.labelOf
import app.novamouse.input.rememberInputDevices
import app.novamouse.presentation.theme.Spacing

private val rows = listOf(
    listOf("Esc" to listOf(111), "W" to listOf(51), "↑" to listOf(19), "Enter" to listOf(66, 160)),
    listOf("A" to listOf(29), "S" to listOf(47), "D" to listOf(32), "←" to listOf(21), "↓" to listOf(20), "→" to listOf(22)),
    listOf("Shift" to listOf(59, 60), "Ctrl" to listOf(113, 114), "Alt" to listOf(57, 58), "Space" to listOf(62)),
)

@Composable
fun KeyboardTesterScreen() {
    val devices = rememberInputDevices()
    var pressed by remember { mutableStateOf(emptySet<String>()) }
    var last by remember { mutableStateOf("-") }
    var repeats by remember { mutableIntStateOf(0) }

    NovaScreen("Keyboard Tester") {
        NovaCard {
            Text("Perangkat", style = MaterialTheme.typography.titleMedium)
            if (devices.names.isEmpty()) Text("Keyboard eksternal tidak terdeteksi.")
            devices.names.forEach { Text(it) }
        }
        NovaCard {
            Text(
                if (pressed.isEmpty()) "Menunggu input" else "Menerima input",
                color = MaterialTheme.colorScheme.secondary,
                style = MaterialTheme.typography.titleMedium,
            )
            Text("Ditekan: " + pressed.joinToString { labelOf(it) }.ifEmpty { "-" })
            Text("Terakhir: $last")
            Text("Pengulangan diabaikan: $repeats")
        }
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                row.forEach { (label, keys) ->
                    val on = keys.any { "K:$it" in pressed }
                    val color by animateColorAsState(
                        if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                        label = "key",
                    )
                    Box(
                        Modifier.weight(1f).height(48.dp).background(color, RoundedCornerShape(10.dp)),
                        Alignment.Center,
                    ) {
                        Text(
                            label, maxLines = 1, style = MaterialTheme.typography.labelMedium,
                            color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        // View tak terlihat yang menerima tombol.
        AndroidView(
            factory = { InputCaptureView(it) },
            modifier = Modifier.size(1.dp),
            update = { view ->
                view.onRepeat = { repeats++ }
                view.onEvent = { event ->
                    if (event is InputEvent.Button) {
                        if (event.down) {
                            last = labelOf(event.code)
                            pressed = pressed + event.code
                        } else {
                            pressed = pressed - event.code
                        }
                    } else if (event == InputEvent.Reset) {
                        pressed = emptySet<String>()
                    }
                }
            },
        )
    }
}
