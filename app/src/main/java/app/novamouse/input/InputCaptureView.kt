package app.novamouse.input

import android.content.Context
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import app.novamouse.engine.InputEvent
import app.novamouse.engine.MouseInputManager
import app.novamouse.engine.MouseKeys
import app.novamouse.engine.PointerPosition

/**
 * Menerima keyboard dan mouse fisik selama view ini fokus di dalam NOVA MOUSE.
 *
 * Dua mode mouse:
 * - Ditangkap (pointer capture): gerak berupa delta relatif di [onCapturedPointerEvent].
 * - Tidak ditangkap: posisi absolut lewat hover, dan klik/wheel tetap dibaca di
 *   [onGenericMotionEvent] agar tombol tetap bisa dipetakan sebelum mouse ditangkap.
 */
class InputCaptureView(context: Context) : View(context) {
    var onEvent: (InputEvent) -> Unit = {}
    var onRepeat: () -> Unit = {}
    var onPointer: (PointerPosition) -> Unit = {}
    private val mouse = MouseInputManager()

    /** Kecepatan scroll dari Mouse Settings; berlaku segera pada event berikutnya. */
    var scrollSpeed: Float
        get() = mouse.scrollSpeed
        set(value) { mouse.scrollSpeed = value }

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        setOnClickListener { capture() }
    }

    fun capture() {
        if (requestFocus()) requestPointerCapture()
    }

    /** Dipanggil dari Activity, sehingga tidak bergantung pada fokus view. */
    fun handleKey(event: KeyEvent): Boolean {
        val code = event.keyCode
        // Tombol sistem tetap diteruskan ke Android.
        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_VOLUME_UP ||
            code == KeyEvent.KEYCODE_VOLUME_DOWN || code == KeyEvent.KEYCODE_VOLUME_MUTE
        ) return false
        // Esc tetap bisa dipetakan, sekaligus melepas mouse.
        if (code == KeyEvent.KEYCODE_ESCAPE) releasePointerCapture()
        when {
            event.action == KeyEvent.ACTION_UP -> onEvent(InputEvent.Button("K:$code", false))
            event.action != KeyEvent.ACTION_DOWN -> return false
            event.repeatCount == 0 -> onEvent(InputEvent.Button("K:$code", true))
            else -> onRepeat()
        }
        return true
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        KeyRouter.target = this
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean {
        handleMouse(event, captured = true)
        return true
    }

    override fun onGenericMotionEvent(event: MotionEvent): Boolean {
        if (!event.isFromSource(InputDevice.SOURCE_MOUSE)) return super.onGenericMotionEvent(event)
        handleMouse(event, captured = false)
        return true
    }

    private fun handleMouse(event: MotionEvent, captured: Boolean) {
        mouse.buttonChanges(event.buttonState).forEach { onEvent(it) }
        when (event.actionMasked) {
            MotionEvent.ACTION_SCROLL ->
                mouse.wheelTicks(event.getAxisValue(MotionEvent.AXIS_VSCROLL)).forEach { onEvent(it) }
            MotionEvent.ACTION_MOVE -> if (captured) {
                // Delta relatif: nilai utama ditambah gerak yang sudah dikumpulkan di historis.
                var dx = event.x
                var dy = event.y
                for (i in 0 until event.historySize) {
                    dx += event.getHistoricalX(i)
                    dy += event.getHistoricalY(i)
                }
                onEvent(InputEvent.Move(dx, dy))
            }
            MotionEvent.ACTION_HOVER_MOVE -> if (!captured) onPointer(PointerPosition(event.x, event.y))
        }
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) reset()
    }

    override fun onDetachedFromWindow() {
        if (KeyRouter.target === this) KeyRouter.target = null
        releasePointerCapture()
        reset()
        super.onDetachedFromWindow()
    }

    private fun reset() {
        mouse.reset()
        onEvent(InputEvent.Reset)
    }
}

/** Penerima tombol yang sedang aktif (tester, uji, atau binding). */
object KeyRouter {
    var target: InputCaptureView? = null
}

fun labelOf(code: String): String {
    val value = code.substringAfter(':').toInt()
    if (code.startsWith("S:")) return if (value > 0) "Scroll naik" else "Scroll turun"
    if (MouseKeys.isMouseButton(code)) return when (code) {
        MouseKeys.LEFT -> "LMB"
        MouseKeys.RIGHT -> "RMB"
        MouseKeys.MIDDLE -> "MMB"
        MouseKeys.BACK -> "Mouse back"
        else -> "Mouse maju"
    }
    return KeyEvent.keyCodeToString(value).removePrefix("KEYCODE_").replace('_', ' ')
}
