package app.novamouse.backend

import android.os.SystemClock
import android.view.InputDevice
import android.view.InputEvent
import android.view.MotionEvent
import app.novamouse.engine.InputBackend
import app.novamouse.engine.TouchAction
import app.novamouse.engine.TouchCommand

/** Menyuntikkan multi-touch. Hanya berjalan di proses UserService (identitas shell). */
class TouchInjector(private val width: Int, private val height: Int) : InputBackend {
    private class Finger(val slot: Int, var x: Float, var y: Float)

    private val fingers = LinkedHashMap<Int, Finger>()
    private var downTime = 0L

    private val manager: Any
    private val inject: java.lang.reflect.Method

    init {
        // Android 14+ memindahkan injeksi ke InputManagerGlobal.
        val type = runCatching { Class.forName("android.hardware.input.InputManagerGlobal") }
            .getOrElse { Class.forName("android.hardware.input.InputManager") }
        manager = type.getDeclaredMethod("getInstance").invoke(null)!!
        inject = type.getMethod("injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType)
    }

    override fun send(commands: List<TouchCommand>) = commands.forEach { c ->
        val x = c.x * (width - 1)
        val y = c.y * (height - 1)
        when (c.action) {
            TouchAction.DOWN -> {
                val used = fingers.values.map { it.slot }
                val finger = Finger((0..31).first { it !in used }, x, y)
                if (fingers.isEmpty()) downTime = SystemClock.uptimeMillis()
                fingers[c.pointer] = finger
                emit(if (fingers.size == 1) MotionEvent.ACTION_DOWN else pointerAction(MotionEvent.ACTION_POINTER_DOWN, c.pointer))
            }
            TouchAction.MOVE -> fingers[c.pointer]?.let {
                it.x = x
                it.y = y
                emit(MotionEvent.ACTION_MOVE)
            }
            TouchAction.UP -> if (c.pointer in fingers) {
                emit(if (fingers.size == 1) MotionEvent.ACTION_UP else pointerAction(MotionEvent.ACTION_POINTER_UP, c.pointer))
                fingers.remove(c.pointer)
            }
        }
    }

    private fun pointerAction(action: Int, id: Int) =
        action or (fingers.keys.indexOf(id) shl MotionEvent.ACTION_POINTER_INDEX_SHIFT)

    private fun emit(action: Int) {
        val list = fingers.values.toList()
        val properties = Array(list.size) { i ->
            MotionEvent.PointerProperties().apply {
                id = list[i].slot
                toolType = MotionEvent.TOOL_TYPE_FINGER
            }
        }
        val coords = Array(list.size) { i ->
            MotionEvent.PointerCoords().apply {
                x = list[i].x
                y = list[i].y
                pressure = 1f
                size = 1f
            }
        }
        val event = MotionEvent.obtain(
            downTime, SystemClock.uptimeMillis(), action, list.size, properties, coords,
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0,
        )
        inject.invoke(manager, event, 0) // 0 = asinkron
        event.recycle()
    }
}
