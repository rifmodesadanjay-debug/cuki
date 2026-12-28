package app.novamouse.engine

/** Kode input mouse. Memakai format yang sama dengan binding tombol keyboard. */
object MouseKeys {
    const val LEFT = "M:1"
    const val RIGHT = "M:2"
    const val MIDDLE = "M:4"
    const val BACK = "M:8"
    const val FORWARD = "M:16"
    const val WHEEL_UP = "S:1"
    const val WHEEL_DOWN = "S:-1"

    /** Bit tombol MotionEvent: BUTTON_PRIMARY, SECONDARY, TERTIARY, BACK, FORWARD. */
    val buttonBits = listOf(1, 2, 4, 8, 16)

    fun isMouseButton(code: String) = code.startsWith("M:")
}
