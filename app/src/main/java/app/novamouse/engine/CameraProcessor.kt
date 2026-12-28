package app.novamouse.engine

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow

/**
 * Preset kamera. Menimpa sensitivitas, akselerasi, dan smoothing satu kontrol Kamera.
 * Nilai yang tidak cocok dengan preset mana pun berarti "Kustom".
 */
enum class CameraPreset(val label: String, val sensX: Float, val sensY: Float, val accel: Float, val smooth: Float) {
    PRECISION("Presisi", .6f, .6f, 0f, .25f),
    STANDARD("Standar", 1f, 1f, 0f, 0f),
    FAST("Cepat", 1.5f, 1.5f, .5f, 0f),
    SMOOTH("Halus", 1f, 1f, .3f, .5f);

    fun matches(c: Control) =
        near(c.sensX, sensX) && near(c.sensY, sensY) && near(c.accel, accel) && near(c.smooth, smooth)

    companion object {
        fun matching(c: Control) = entries.firstOrNull { it.matches(c) }
        private fun near(a: Float, b: Float) = abs(a - b) < .001f
    }
}

/**
 * Pemrosesan input kamera, terpisah dari pengiriman sentuhan ke game.
 *
 * Alur: gerak mentah mouse (count) -> sensitivitas, akselerasi, invert, pointer sensitivity
 * -> antrean -> [take] yang mengeluarkan gerak layar ternormalisasi per frame.
 * Smoothing membagi gerak ke beberapa frame: bagian yang ditahan tetap di antrean dan
 * meluruh secara eksponensial terhadap waktu, sehingga total gerak tidak hilang.
 */
class CameraProcessor(
    private val control: Control,
    private val mouse: MouseSettings,
    private val aspect: Float,
) {
    private var pendingX = 0f
    private var pendingY = 0f

    fun add(dx: Float, dy: Float) {
        if (dx == 0f && dy == 0f) return
        // Akselerasi: gerakan cepat mendapat faktor lebih besar.
        val gain = (1f + control.accel.coerceAtLeast(0f) * hypot(dx, dy) / 50f) / 1000f
        val scale = mouse.pointerSensitivity * gain
        val flipX = if (mouse.invertHorizontal) -1f else 1f
        val flipY = if (mouse.invertVertical) -1f else 1f
        pendingX += dx * control.sensX * scale * flipX / aspect
        pendingY += dy * control.sensY * scale * flipY
    }

    /** Gerak yang dikeluarkan untuk [ms] milidetik. ms = 0 mengeluarkan semua gerak tanpa smoothing. */
    fun take(ms: Float): Pair<Float, Float> {
        val keep = retained(ms)
        val x = pendingX * (1f - keep)
        val y = pendingY * (1f - keep)
        pendingX -= x
        pendingY -= y
        return x to y
    }

    /** True bila tidak ada gerak yang masih menunggu, sehingga kamera aman dilepas. */
    fun settled() = abs(pendingX) < SETTLED && abs(pendingY) < SETTLED

    fun reset() {
        pendingX = 0f
        pendingY = 0f
    }

    /** Porsi gerak yang tetap antre setelah [ms]. Tanpa smoothing selalu 0. */
    private fun retained(ms: Float): Float {
        val s = control.smooth.coerceIn(0f, MouseSettings.MAX_SMOOTHING)
        return if (s <= 0f) 0f else s.pow(ms / FRAME_MS)
    }

    private companion object {
        const val FRAME_MS = 16f
        const val SETTLED = 1e-5f
    }
}
