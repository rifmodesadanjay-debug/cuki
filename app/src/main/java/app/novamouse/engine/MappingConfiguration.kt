package app.novamouse.engine

/** Kode input: "K:<keyCode>", "M:<bit tombol>", "S:<1 naik | -1 turun>". */
enum class ControlType { TAP, JOYSTICK, CAMERA }

/**
 * Koordinat relatif: x, y pusat (0..1); size diameter terhadap tinggi layar.
 * JOYSTICK: keys berurutan atas, kiri, bawah, kanan; sensX = jarak dorong.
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
    /** Waktu stick mencapai tujuan; 0 = langsung. */
    val responseMs: Int = 0,
    /** CAMERA: smoothing 0..0.9; 0 = gerak langsung, makin besar makin halus dan lambat. */
    val smooth: Float = 0f,
)

data class MappingConfiguration(val controls: List<Control> = emptyList())

enum class TouchAction { DOWN, MOVE, UP }
data class TouchCommand(val action: TouchAction, val pointer: Int, val x: Float, val y: Float)

/** Batas antara pemrosesan input dan integrasi sistem. Backend injeksi belum ada. */
fun interface InputBackend { fun send(commands: List<TouchCommand>) }
