package app.novamouse.presentation.editor

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.backend.landscapeSize
import app.novamouse.components.*
import app.novamouse.engine.*
import app.novamouse.input.InputCaptureView
import app.novamouse.input.labelOf
import app.novamouse.input.rememberInputDevices
import app.novamouse.presentation.MappingViewModel
import app.novamouse.presentation.theme.Spacing
import kotlin.math.roundToInt

private val directions = listOf("Atas", "Kiri", "Bawah", "Kanan")

@Composable
fun EditorScreen(viewModel: MappingViewModel) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    val saved = s.active
    if (saved == null) {
        NovaScreen("Mapping Editor") { Text("Pilih atau buat profil di Profiles atau My Games.") }
        return
    }
    LaunchedEffect(saved.id) { if (viewModel.draft?.id != saved.id) viewModel.draft = saved }
    val draft = viewModel.draft?.takeIf { it.id == saved.id } ?: return
    // Rasio preview mengikuti layar perangkat agar posisi relatif cocok.
    val screen = landscapeSize(LocalContext.current)
    val aspect = screen.first.toFloat() / screen.second
    val mouse = s.mouse
    val devices = rememberInputDevices()
    val tick = rememberTick(s.haptic)
    var selected by remember(draft.id) { mutableStateOf<Int?>(null) }
    var testing by remember { mutableStateOf(false) }
    // Indeks tombol yang menunggu input; -1 berarti tambah tombol.
    var binding by remember { mutableStateOf<Int?>(null) }

    fun edit(controls: List<Control>) { viewModel.draft = draft.copy(controls = controls) }
    fun change(id: Int, f: (Control) -> Control) {
        val current = viewModel.draft ?: return
        viewModel.draft = current.copy(controls = current.controls.map { if (it.id == id) f(it) else it })
    }
    fun add(type: ControlType, keys: List<String> = emptyList()) {
        val id = (draft.controls.maxOfOrNull { it.id } ?: -1) + 1
        val control = when (type) {
            ControlType.TAP -> Control(id, type, keys = keys)
            ControlType.JOYSTICK -> Control(id, type, .18f, .7f, .32f, keys.ifEmpty { KeyBindingManager.wasd })
            // Kamera baru memakai default dari Mouse Settings; setelah itu nilainya per profil.
            ControlType.CAMERA -> Control(
                id, type, .7f, .45f, .5f,
                sensX = mouse.horizontal, sensY = mouse.vertical,
                accel = mouse.acceleration, smooth = mouse.smoothing,
            )
        }
        edit(draft.controls + control)
        selected = id
    }

    val touches = remember { mutableStateMapOf<Int, TouchCommand>() }
    var lastInput by remember { mutableStateOf("-") }
    // Tombol mouse yang sedang ditekan, untuk indikator visual.
    var mouseDown by remember { mutableStateOf(emptySet<String>()) }
    var pointer by remember { mutableStateOf<PointerPosition?>(null) }
    // Backend pratinjau: hanya menggambar titik sentuh di layar ini.
    val preview = InputBackend { commands ->
        commands.forEach {
            if (it.action == TouchAction.UP) {
                touches.remove(it.pointer)
            } else {
                touches[it.pointer] = it
            }
        }
    }

    val handler = remember(draft.controls, testing, mouse) {
        InputHandler(MappingEngine(MappingConfiguration(draft.controls), aspect, mouse), preview)
    }
    DisposableEffect(handler) { onDispose { touches.clear() } }
    LaunchedEffect(handler, testing) {
        if (testing) {
            var last = withFrameMillis { it }
            while (true) {
                val now = withFrameMillis { it }
                handler.tick((now - last).toFloat())
                last = now
            }
        }
    }
    var picking by remember { mutableStateOf<Int?>(null) }
    val conflicts = KeyBindingManager.conflicts(MappingConfiguration(draft.controls))

    NovaScreen("Mapping Editor") {
        Text(draft.name, color = MaterialTheme.colorScheme.secondary)
        SwitchRow("Mode uji input", testing) { testing = it; binding = null; selected = null }
        if (testing) Text("Input terakhir: $lastInput")
        if (conflicts.isNotEmpty()) {
            Text("Konflik tombol: " + conflicts.keys.joinToString { labelOf(it) }, color = MaterialTheme.colorScheme.error)
        }
        BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(aspect)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
        ) {
            val w = constraints.maxWidth.toFloat()
            val h = constraints.maxHeight.toFloat()
            val density = LocalDensity.current
            draft.controls.forEach { c ->
                key(c.id) {
                    val side = with(density) { (c.size * h).toDp() }
                    val color = if (c.id == selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    Box(
                        Modifier.offset {
                            IntOffset((c.x * w - c.size * h / 2).roundToInt(), (c.y * h - c.size * h / 2).roundToInt())
                        }.size(side).border(2.dp, color, CircleShape)
                            .background(
                                animateColorAsState(
                                    if (c.id in touches) color.copy(alpha = .45f) else Color.Transparent, label = "active",
                                ).value,
                                CircleShape,
                            )
                            .clickable(enabled = !testing) { selected = c.id }
                            .pointerInput(c.id, testing, w, h) {
                                if (!testing) detectDragGestures(onDragStart = { selected = c.id }) { event, drag ->
                                    event.consume()
                                    change(c.id) {
                                        it.copy(x = (it.x + drag.x / w).coerceIn(0f, 1f), y = (it.y + drag.y / h).coerceIn(0f, 1f))
                                    }
                                }
                            },
                        Alignment.Center,
                    ) {
                        Text(
                            when (c.type) {
                                ControlType.JOYSTICK -> "Stick"
                                ControlType.CAMERA -> "Kamera"
                                ControlType.TAP -> c.keys.firstOrNull()?.let { labelOf(it) } ?: "?"
                            },
                            style = MaterialTheme.typography.labelSmall, maxLines = 1,
                        )
                    }
                }
            }
            val dot = MaterialTheme.colorScheme.secondary
            touches.values.forEach { t ->
                Box(
                    Modifier.offset {
                        IntOffset((t.x * w - 8.dp.toPx()).roundToInt(), (t.y * h - 8.dp.toPx()).roundToInt())
                    }.size(16.dp).background(dot, CircleShape),
                )
            }
        }

        if (testing || binding != null) {
            if (binding != null) TextButton({ binding = null }) { Text("Batal binding") }
            Text(
                if (testing) "Ketuk bar di bawah, lalu pakai keyboard/mouse. Esc melepas mouse."
                else "Tekan tombol keyboard atau klik mouse (ketuk bar dulu untuk mouse).",
            )
            Text(
                devices.mouseNames.firstOrNull()?.let { "Mouse: $it" } ?: "Mouse belum terdeteksi",
                style = MaterialTheme.typography.labelMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                MouseIndicator("LMB", MouseKeys.LEFT in mouseDown)
                MouseIndicator("RMB", MouseKeys.RIGHT in mouseDown)
                MouseIndicator("MMB", MouseKeys.MIDDLE in mouseDown)
            }
            pointer?.let { Text("Posisi pointer: ${it.x.roundToInt()}, ${it.y.roundToInt()}", style = MaterialTheme.typography.labelMedium) }
            AndroidView(
                factory = { InputCaptureView(it).apply { post { capture() } } },
                modifier = Modifier.fillMaxWidth().height(56.dp)
                    .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp)),
                update = { view ->
                    view.scrollSpeed = mouse.scrollSpeed
                    view.onPointer = { pointer = it }
                    view.onEvent = { event ->
                        val code = when (event) {
                            is InputEvent.Button -> event.code.takeIf { event.down }
                            is InputEvent.Scroll -> InputEvent.scrollCode(event.amount)
                            else -> null
                        }
                        if (event is InputEvent.Button && MouseKeys.isMouseButton(event.code)) {
                            mouseDown = if (event.down) mouseDown + event.code else mouseDown - event.code
                        }
                        // Jendela kehilangan fokus: semua tombol dianggap lepas, indikator ikut dibersihkan.
                        if (event == InputEvent.Reset) mouseDown = emptySet<String>()
                        if (testing) {
                            handler.handle(event)
                            if (code != null) lastInput = (handler.modifiers + labelOf(code)).distinct().joinToString(" + ")
                        } else if (code != null) {
                            val slot = binding
                            val id = selected
                            if (slot != null && id != null) {
                                viewModel.bind(id, code, slot.takeIf { it >= 0 })
                                tick()
                                binding = null
                            }
                        }
                    }
                },
            )
        }

        if (!testing) {
            Text("Preset tombol", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Spacing.s)) {
                listOf("Space" to 62, "Enter" to 66, "Esc" to 111, "Shift" to 59, "Ctrl" to 113).forEach { (label, key) ->
                    AssistChip({ add(ControlType.TAP, listOf("K:$key")) }, { Text(label) })
                }
                AssistChip({ add(ControlType.JOYSTICK, listOf("K:19", "K:21", "K:20", "K:22")) }, { Text("Stick panah") })
            }
            Text("Preset mouse", style = MaterialTheme.typography.labelLarge)
            Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Spacing.s)) {
                listOf(
                    "LMB" to MouseKeys.LEFT, "RMB" to MouseKeys.RIGHT, "MMB" to MouseKeys.MIDDLE,
                    "Mouse back" to MouseKeys.BACK, "Wheel naik" to MouseKeys.WHEEL_UP, "Wheel turun" to MouseKeys.WHEEL_DOWN,
                ).forEach { (label, code) ->
                    AssistChip({ add(ControlType.TAP, listOf(code)) }, { Text(label) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                OutlinedButton({ add(ControlType.TAP) }, Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("+ Tombol") }
                OutlinedButton({ add(ControlType.JOYSTICK) }, Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) { Text("+ Stick") }
                OutlinedButton(
                    { add(ControlType.CAMERA) }, Modifier.weight(1f),
                    enabled = draft.controls.none { it.type == ControlType.CAMERA }, contentPadding = PaddingValues(4.dp),
                ) { Text("+ Kamera") }
            }
            draft.controls.find { it.id == selected }?.let { c ->
                NovaCard {
                    SettingSlider("Ukuran", c.size, .06f..0.8f, { "${(it * 100).roundToInt()}%" }) { v -> change(c.id) { it.copy(size = v) } }
                    when (c.type) {
                        ControlType.TAP -> {
                            Text("Tombol: " + c.keys.joinToString { labelOf(it) }.ifEmpty { "belum ada" })
                            TextButton({ binding = -1 }) { Text("Tekan tombol untuk menambah") }
                            TextButton({ picking = -1 }) { Text("Pilih dari daftar") }
                            TextButton({ viewModel.clearBinding(c.id) }) { Text("Kosongkan tombol") }
                        }
                        ControlType.JOYSTICK -> {
                            directions.forEachIndexed { i, direction ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton({ binding = i }, Modifier.weight(1f)) { Text("$direction: ${c.keys.getOrNull(i)?.let { labelOf(it) } ?: "?"}") }
                                    TextButton({ picking = i }) { Text("Daftar") }
                                }
                            }
                            SettingSlider("Sensitivitas gerak", c.sensX, .2f..1f, { "${(it * 100).roundToInt()}%" }) { v -> change(c.id) { it.copy(sensX = v) } }
                            SettingSlider("Response (0 = langsung)", c.responseMs.toFloat(), 0f..300f, { "${it.roundToInt()} ms" }) { v -> change(c.id) { it.copy(responseMs = v.roundToInt()) } }
                        }
                        ControlType.CAMERA -> CameraCard(c, mouse) { transform -> change(c.id, transform) }
                    }
                    if (c.type != ControlType.CAMERA) {
                        TextButton({
                            binding = null
                            change(c.id) {
                                if (it.type == ControlType.TAP) it.copy(type = ControlType.JOYSTICK, size = .32f, keys = KeyBindingManager.wasd)
                                else it.copy(type = ControlType.TAP, size = .14f, keys = emptyList())
                            }
                        }) { Text(if (c.type == ControlType.TAP) "Ubah fungsi ke Stick" else "Ubah fungsi ke Tombol") }
                    }
                    TextButton({ viewModel.remove(c.id); selected = null; binding = null }) { Text("Hapus kontrol") }
                }
            }
            Text("Perubahan tersimpan otomatis.", style = MaterialTheme.typography.labelMedium)
        }
    }

    picking?.let { slot ->
        AlertDialog(
            onDismissRequest = { picking = null },
            title = { Text("Pilih tombol") },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(LinuxKeys.all) { code ->
                        TextButton({
                            selected?.let { viewModel.bind(it, code, slot.takeIf { n -> n >= 0 }) }
                            picking = null
                        }, Modifier.fillMaxWidth()) { Text(labelOf(code)) }
                    }
                }
            },
            confirmButton = { TextButton({ picking = null }) { Text("Batal") } },
        )
    }
}

/** Kartu pengaturan kamera: preset, nilai kustom, dan kembali ke default Mouse Settings. */
@Composable
private fun CameraCard(c: Control, mouse: MouseSettings, change: ((Control) -> Control) -> Unit) {
    val number: (Float) -> String = { "%.1f".format(it) }
    val preset = CameraPreset.matching(c)
    Text("Preset: " + (preset?.label ?: "Kustom"), style = MaterialTheme.typography.labelLarge)
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(Spacing.s)) {
        CameraPreset.entries.forEach { p ->
            FilterChip(
                selected = preset == p,
                onClick = { change { it.copy(sensX = p.sensX, sensY = p.sensY, accel = p.accel, smooth = p.smooth) } },
                label = { Text(p.label) },
            )
        }
    }
    SettingSlider("Sensitivitas horizontal", c.sensX, .1f..3f, number) { v -> change { it.copy(sensX = v) } }
    SettingSlider("Sensitivitas vertikal", c.sensY, .1f..3f, number) { v -> change { it.copy(sensY = v) } }
    SettingSlider("Akselerasi mouse", c.accel, 0f..2f, number) { v -> change { it.copy(accel = v) } }
    SettingSlider("Smoothing", c.smooth, 0f..MouseSettings.MAX_SMOOTHING, { "${(it * 100).roundToInt()}%" }) { v ->
        change { it.copy(smooth = v) }
    }
    TextButton({
        change { it.copy(sensX = mouse.horizontal, sensY = mouse.vertical, accel = mouse.acceleration, smooth = mouse.smoothing) }
    }) { Text("Pakai default Mouse Settings") }
}

@Composable
private fun MouseIndicator(label: String, active: Boolean) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp))
            .background(if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
