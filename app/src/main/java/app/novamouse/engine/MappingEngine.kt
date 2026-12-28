package app.novamouse.engine

import kotlin.math.hypot

/**
 * Satu mesin mapping untuk keyboard dan mouse. Tombol (K:, M:, S:) dan gerak mouse
 * masuk lewat jalur yang sama, lalu keluar sebagai [TouchCommand] yang disuntikkan backend.
 */
class MappingEngine(
    config: MappingConfiguration,
    private val aspect: Float,
    private val mouse: MouseSettings = MouseSettings(),
) {
    private val controls = config.controls
    private val held = mutableSetOf<String>()
    private val active = mutableMapOf<Int, Pair<Float, Float>>()

    private val goals = mutableMapOf<Int, Pair<Float, Float>>()

    private val camera = controls.firstOrNull { it.type == ControlType.CAMERA }
    private val cameraInput = camera?.let { CameraProcessor(it, mouse, aspect) }
    private var cameraIdleMs = 0f

    /** Menggerakkan stick yang memakai response, serta kamera yang memakai smoothing. */
    fun tick(ms: Float): List<TouchCommand> {
        val out = mutableListOf<TouchCommand>()
        goals.keys.toList().forEach { id ->
            val c = controls.first { it.id == id }
            val (x, y) = active[id] ?: return@forEach
            val goal = goals.getValue(id)
            val dx = (goal.first - x) * aspect
            val dy = goal.second - y
            val distance = hypot(dx, dy)
            val step = c.size / 2 * ms / c.responseMs
            if (distance <= step) {
                move(id, goal.first, goal.second, out)
                goals.remove(id)
            } else {
                move(id, x + dx / distance * step / aspect, y + dy / distance * step, out)
            }
        }
        tickCamera(ms, out)
        return out
    }

    fun onButton(code: String, down: Boolean): List<TouchCommand> {
        if (down) { if (!held.add(code)) return emptyList() } else if (!held.remove(code)) return emptyList()
        val out = mutableListOf<TouchCommand>()
        controls.filter { code in it.keys }.forEach { c ->
            when (c.type) {
                ControlType.TAP ->
                    if (c.keys.any { it in held }) press(c.id, c.x, c.y, out) else release(c.id, out)
                ControlType.JOYSTICK -> joystick(c, out)
                ControlType.CAMERA -> Unit
            }
        }
        return out
    }

    /**
     * Gerak relatif mouse (count). Hanya mengantrekan gerak ke [CameraProcessor];
     * sentuhan keluar di sini bila smoothing nol, selain itu di [tick].
     */
    fun onMouseMove(dx: Float, dy: Float): List<TouchCommand> {
        val c = camera ?: return emptyList()
        val input = cameraInput ?: return emptyList()
        if (dx == 0f && dy == 0f) return emptyList()
        cameraIdleMs = 0f
        input.add(dx, dy)
        val out = mutableListOf<TouchCommand>()
        val (mx, my) = input.take(0f)
        if (mx != 0f || my != 0f) moveCamera(c, mx, my, out)
        return out
    }

    fun releaseAll(): List<TouchCommand> {
        val out = mutableListOf<TouchCommand>()
        active.keys.toList().forEach { release(it, out) }
        held.clear()
        cameraInput?.reset()
        cameraIdleMs = 0f
        return out
    }

    private fun tickCamera(ms: Float, out: MutableList<TouchCommand>) {
        val c = camera ?: return
        val input = cameraInput ?: return
        val (mx, my) = input.take(ms)
        if (mx != 0f || my != 0f) moveCamera(c, mx, my, out)
        cameraIdleMs = minOf(cameraIdleMs + ms, CAMERA_IDLE_MS)
        // Lepas jari kamera setelah mouse diam, agar tidak ada sentuhan yang tertinggal.
        if (c.id in active && cameraIdleMs >= CAMERA_IDLE_MS && input.settled()) release(c.id, out)
    }

    private fun moveCamera(c: Control, mx: Float, my: Float, out: MutableList<TouchCommand>) {
        press(c.id, c.x, c.y, out)
        var (x, y) = active.getValue(c.id)
        // Di luar area kamera: angkat jari lalu mulai lagi dari pusat.
        if (hypot((x + mx - c.x) * aspect, y + my - c.y) > c.size / 2) {
            release(c.id, out)
            press(c.id, c.x, c.y, out)
            x = c.x
            y = c.y
        }
        move(c.id, (x + mx).coerceIn(0f, 1f), (y + my).coerceIn(0f, 1f), out)
    }

    private fun joystick(c: Control, out: MutableList<TouchCommand>) {
        val (x, y) = JoystickMappingController.target(c, held, aspect) ?: return release(c.id, out)
        press(c.id, c.x, c.y, out)
        if (c.responseMs > 0) goals[c.id] = x to y else move(c.id, x, y, out)
    }

    private fun press(id: Int, x: Float, y: Float, out: MutableList<TouchCommand>) {
        if (id in active) return
        active[id] = x to y
        out += TouchCommand(TouchAction.DOWN, id, x, y)
    }

    private fun move(id: Int, x: Float, y: Float, out: MutableList<TouchCommand>) {
        active[id] = x to y
        out += TouchCommand(TouchAction.MOVE, id, x, y)
    }

    private fun release(id: Int, out: MutableList<TouchCommand>) {
        goals.remove(id)
        val (x, y) = active.remove(id) ?: return
        out += TouchCommand(TouchAction.UP, id, x, y)
    }

    private companion object {
        const val CAMERA_IDLE_MS = 100f
    }
}
