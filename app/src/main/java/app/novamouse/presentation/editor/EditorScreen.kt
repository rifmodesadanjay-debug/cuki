package app.novamouse.presentation.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.novamouse.components.*
import app.novamouse.engine.*
import app.novamouse.input.InputCaptureView
import app.novamouse.input.labelOf
import app.novamouse.presentation.MainViewModel
import app.novamouse.presentation.theme.Spacing
import kotlin.math.roundToInt

private const val ASPECT = 16f / 9f
private val directions = listOf("Atas", "Kiri", "Bawah", "Kanan")
private val wasd = listOf("K:51", "K:29", "K:47", "K:32")

@Composable
fun EditorScreen(viewModel: MainViewModel) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    val saved = s.active
    if (saved == null) {
        NovaScreen("Mapping Editor") { Text("Pilih atau buat profil di Profiles atau My Games.") }
        return
    }
    LaunchedEffect(saved.id) { if (viewModel.draft?.id != saved.id) viewModel.draft = saved }
    val draft = viewModel.draft?.takeIf { it.id == saved.id } ?: return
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
    fun add(type: ControlType) {
        val id = (draft.controls.maxOfOrNull { it.id } ?: -1) + 1
        val control = when (type) {
            ControlType.TAP -> Control(id, type)
            ControlType.JOYSTICK -> Control(id, type, .18f, .7f, .32f, wasd)
            ControlType.CAMERA -> Control(id, type, .7f, .45f, .5f)
        }
        edit(draft.controls + control)
        selected = id
    }

    val touches = remember { mutableStateMapOf<Int, TouchCommand>() }
    val engine = remember(draft.controls, testing) { MappingEngine(draft.controls, ASPECT) }
    DisposableEffect(engine) { onDispose { touches.clear() } }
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

    NovaScreen("Mapping Editor") {
        Text(draft.name, color = MaterialTheme.colorScheme.secondary)
        SwitchRow("Mode uji input", testing) { testing = it; binding = null; selected = null }
        BoxWithConstraints(
            Modifier.fillMaxWidth().aspectRatio(ASPECT)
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
            Text(
                if (testing) "Ketuk bar di bawah, lalu pakai keyboard/mouse. Esc melepas mouse."
                else "Tekan tombol keyboard atau klik mouse (ketuk bar dulu untuk mouse).",
            )
            AndroidView(
                factory = { InputCaptureView(it).apply { post { capture() } } },
                modifier = Modifier.fillMaxWidth().height(56.dp)
                    .border(1.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(12.dp)),
                update = { view ->
                    view.onButton = { code, down ->
                        val slot = binding
                        if (testing) preview.send(engine.onButton(code, down))
                        else if (down && slot != null) {
                            selected?.let { id ->
                                change(id) { c ->
                                    val keys = if (slot < 0) (c.keys + code).distinct()
                                    else List(4) { i -> if (i == slot) code else c.keys.getOrElse(i) { wasd[i] } }
                                    c.copy(keys = keys)
                                }
                            }
                            tick()
                            binding = null
                        }
                    }
                    view.onMove = { dx, dy -> if (testing) preview.send(engine.onMouseMove(dx, dy)) }
                    view.onLost = { preview.send(engine.releaseAll()) }
                },
            )
        }

        if (!testing) {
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
                            TextButton({ binding = -1 }) { Text("Tambah tombol") }
                            TextButton({ change(c.id) { it.copy(keys = emptyList()) } }) { Text("Kosongkan tombol") }
                        }
                        ControlType.JOYSTICK -> {
                            directions.forEachIndexed { i, direction ->
                                TextButton({ binding = i }) { Text("$direction: ${c.keys.getOrNull(i)?.let { labelOf(it) } ?: "?"}") }
                            }
                            SettingSlider("Sensitivitas gerak", c.sensX, .2f..1f, { "${(it * 100).roundToInt()}%" }) { v -> change(c.id) { it.copy(sensX = v) } }
                        }
                        ControlType.CAMERA -> {
                            val number: (Float) -> String = { "%.1f".format(it) }
                            SettingSlider("Sensitivitas horizontal", c.sensX, .1f..3f, number) { v -> change(c.id) { it.copy(sensX = v) } }
                            SettingSlider("Sensitivitas vertikal", c.sensY, .1f..3f, number) { v -> change(c.id) { it.copy(sensY = v) } }
                            SettingSlider("Akselerasi mouse", c.accel, 0f..2f, number) { v -> change(c.id) { it.copy(accel = v) } }
                        }
                    }
                    TextButton({ edit(draft.controls - c); selected = null; binding = null }) { Text("Hapus kontrol") }
                }
            }
            Button(
                {
                    val result = draft
                    viewModel.update { st ->
                        st.copy(profiles = st.profiles.map { if (it.id == result.id) it.copy(controls = result.controls) else it })
                    }
                    tick()
                },
                Modifier.fillMaxWidth(),
                enabled = draft.controls != saved.controls,
            ) { Text(if (draft.controls != saved.controls) "Simpan" else "Tersimpan") }
        }
    }
}
