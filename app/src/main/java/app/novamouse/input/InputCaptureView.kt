package app.novamouse.input

import android.content.Context
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View

/** Menerima keyboard dan mouse fisik selama view ini fokus di dalam NOVA MOUSE. */
class InputCaptureView(context: Context) : View(context) {
    var onButton: (String, Boolean) -> Unit = { _, _ -> }
    var onMove: (Float, Float) -> Unit = { _, _ -> }
    var onLost: () -> Unit = {}
    private var buttons = 0

    init {
        isFocusable = true
        isFocusableInTouchMode = true
        setOnClickListener { capture() }
    }

    fun capture() {
        if (requestFocus()) requestPointerCapture()
    }

    private fun passThrough(code: Int) = code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE ||
        code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
            releasePointerCapture()
            reset()
            return true
        }
        if (passThrough(keyCode)) return super.onKeyDown(keyCode, event)
        if (event.repeatCount == 0) onButton("K:$keyCode", true)
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (passThrough(keyCode)) return super.onKeyUp(keyCode, event)
        onButton("K:$keyCode", false)
        return true
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean {
        val now = event.buttonState
        listOf(MotionEvent.BUTTON_PRIMARY, MotionEvent.BUTTON_SECONDARY, MotionEvent.BUTTON_TERTIARY).forEach {
            if ((now and it) != (buttons and it)) onButton("M:$it", now and it != 0)
        }
        buttons = now
        if (event.actionMasked == MotionEvent.ACTION_MOVE) {
            var dx = event.x
            var dy = event.y
            for (i in 0 until event.historySize) {
                dx += event.getHistoricalX(i)
                dy += event.getHistoricalY(i)
            }
            onMove(dx, dy)
        }
        return true
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) reset()
    }

    override fun onDetachedFromWindow() {
        releasePointerCapture()
        reset()
        super.onDetachedFromWindow()
    }

    private fun reset() {
        buttons = 0
        onLost()
    }
}

fun labelOf(code: String): String {
    val value = code.substringAfter(':').toInt()
    if (code.startsWith("M:")) return when (value) { 1 -> "LMB"; 2 -> "RMB"; else -> "MMB" }
    return KeyEvent.keyCodeToString(value).removePrefix("KEYCODE_").replace('_', ' ')
}
