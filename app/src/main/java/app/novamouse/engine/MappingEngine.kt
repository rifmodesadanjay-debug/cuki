package app.novamouse.engine

import kotlin.math.hypot

/** Kode input: "K:<keyCode>" untuk keyboard, "M:<bit tombol>" untuk mouse. */
enum class ControlType { TAP, JOYSTICK, CAMERA }

/**
 * x, y: pusat (0..1 terhadap lebar/tinggi layar). size: diameter terhadap tinggi layar.
 * JOYSTICK memakai keys berurutan atas, kiri, bawah, kanan; sensX = jarak dorong (0..1).
 */
data class Control(
    val id: Int,
    val type: ControlType,
    val x: Float = .5f,
    val y: Float = .5f,
    val size: Float = .14f,
    val keys: List<String> = emptyList(),
    val sensX: Float = 1f,
    val sensY: Float = 1f,
    val accel: Float = 0f,
)

enum class TouchAction { DOWN, MOVE, UP }
data class TouchCommand(val action: TouchAction, val pointer: Int, val x: Float, val y: Float)

/** Tujuan sentuhan. Implementasi injeksi ke sistem belum ada. */
fun interface InputBackend { fun send(commands: List<TouchCommand>) }

class MappingEngine(private val controls: List<Control>, private val aspect: Float) {
    private val held = mutableSetOf<String>()
    private val active = mutableMapOf<Int, Pair<Float, Float>>()

    fun uses(code: String) = controls.any { code in it.keys }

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

    /** dx, dy: gerak relatif mouse dalam count. */
    fun onMouseMove(dx: Float, dy: Float): List<TouchCommand> {
        val c = controls.firstOrNull { it.type == ControlType.CAMERA } ?: return emptyList()
        if (dx == 0f && dy == 0f) return emptyList()
        val out = mutableListOf<TouchCommand>()
        val gain = (1f + c.accel * hypot(dx, dy) / 50f) / 1000f
        val moveX = dx * c.sensX * gain / aspect
        val moveY = dy * c.sensY * gain
        press(c.id, c.x, c.y, out)
        var (x, y) = active.getValue(c.id)
        // Di luar area kamera: angkat jari lalu mulai lagi dari pusat.
        if (hypot((x + moveX - c.x) * aspect, y + moveY - c.y) > c.size / 2) {
            release(c.id, out)
            press(c.id, c.x, c.y, out)
            x = c.x
            y = c.y
        }
        move(c.id, (x + moveX).coerceIn(0f, 1f), (y + moveY).coerceIn(0f, 1f), out)
        return out
    }

    fun releaseAll(): List<TouchCommand> {
        val out = mutableListOf<TouchCommand>()
        active.keys.toList().forEach { release(it, out) }
        held.clear()
        return out
    }

    private fun joystick(c: Control, out: MutableList<TouchCommand>) {
        fun on(i: Int) = c.keys.getOrNull(i)?.let { it in held } == true
        val dx = (if (on(3)) 1f else 0f) - (if (on(1)) 1f else 0f)
        val dy = (if (on(2)) 1f else 0f) - (if (on(0)) 1f else 0f)
        if (dx == 0f && dy == 0f) return release(c.id, out)
        val reach = c.size / 2 * c.sensX.coerceIn(.2f, 1f) / hypot(dx, dy)
        press(c.id, c.x, c.y, out)
        move(c.id, c.x + dx * reach / aspect, c.y + dy * reach, out)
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
        val (x, y) = active.remove(id) ?: return
        out += TouchCommand(TouchAction.UP, id, x, y)
    }
}
