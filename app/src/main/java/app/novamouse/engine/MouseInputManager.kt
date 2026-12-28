package app.novamouse.engine

import kotlin.math.abs

/** Posisi pointer dalam koordinat view, saat mouse tidak ditangkap. */
data class PointerPosition(val x: Float, val y: Float)

/**
 * Membaca status tombol dan wheel dari MotionEvent. Tidak bergantung pada Android,
 * sehingga bisa diuji di JVM.
 */
class MouseInputManager(var scrollSpeed: Float = 1f) {
    private var buttons = 0
    private var wheel = 0f

    /** Mengubah buttonState Android menjadi peristiwa tekan/lepas, tanpa duplikat. */
    fun buttonChanges(state: Int): List<InputEvent.Button> {
        val changes = MouseKeys.buttonBits.filter { (state and it) != (buttons and it) }
            .map { InputEvent.Button("M:$it", state and it != 0) }
        buttons = state
        return changes
    }

    /**
     * Putaran wheel dikali kecepatan scroll. Nilai pecahan disimpan sampai menjadi satu
     * notch penuh, sehingga putaran kecil tidak hilang dan tidak memicu scroll ganda.
     */
    fun wheelTicks(amount: Float): List<InputEvent.Scroll> {
        if (amount == 0f || amount.isNaN()) return emptyList()
        wheel += amount * scrollSpeed
        val whole = wheel.toInt()
        wheel -= whole
        val count = minOf(abs(whole), MAX_NOTCHES)
        val direction = if (whole > 0) 1f else -1f
        return List(count) { InputEvent.Scroll(direction) }
    }

    fun reset() {
        buttons = 0
        wheel = 0f
    }

    private companion object {
        /** Batas agar satu event besar tidak membanjiri antrean tap. */
        const val MAX_NOTCHES = 10
    }
}
