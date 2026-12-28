package app.novamouse.engine

import kotlin.math.hypot

object JoystickMappingController {
    /** Titik tujuan stick, atau null bila netral (termasuk arah berlawanan). */
    fun target(c: Control, held: Set<String>, aspect: Float): Pair<Float, Float>? {
        fun on(i: Int) = c.keys.getOrNull(i)?.let { it in held } == true
        val dx = (if (on(3)) 1f else 0f) - (if (on(1)) 1f else 0f)
        val dy = (if (on(2)) 1f else 0f) - (if (on(0)) 1f else 0f)
        if (dx == 0f && dy == 0f) return null
        val reach = c.size / 2 * c.sensX.coerceIn(.2f, 1f) / hypot(dx, dy)
        return (c.x + dx * reach / aspect).coerceIn(0f, 1f) to (c.y + dy * reach).coerceIn(0f, 1f)
    }
}
