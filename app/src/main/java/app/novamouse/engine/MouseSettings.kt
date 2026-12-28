package app.novamouse.engine

/**
 * Pengaturan mouse yang disimpan permanen (global, bukan per profil).
 *
 * pointerSensitivity dan invert berlaku untuk semua gerak mouse. horizontal, vertical,
 * acceleration, dan smoothing adalah nilai awal untuk kontrol Kamera baru; setelah dibuat,
 * tiap kontrol Kamera punya nilainya sendiri di profil game.
 */
data class MouseSettings(
    val pointerSensitivity: Float = 1f,
    val horizontal: Float = 1f,
    val vertical: Float = 1f,
    val acceleration: Float = 0f,
    val smoothing: Float = 0f,
    val scrollSpeed: Float = 1f,
    val invertHorizontal: Boolean = false,
    val invertVertical: Boolean = false,
) {
    fun clamped() = copy(
        pointerSensitivity = pointerSensitivity.coerceIn(.2f, 3f),
        horizontal = horizontal.coerceIn(.1f, 3f),
        vertical = vertical.coerceIn(.1f, 3f),
        acceleration = acceleration.coerceIn(0f, 2f),
        smoothing = smoothing.coerceIn(0f, MAX_SMOOTHING),
        scrollSpeed = scrollSpeed.coerceIn(.5f, 3f),
    )

    companion object {
        const val MAX_SMOOTHING = .9f
    }
}
