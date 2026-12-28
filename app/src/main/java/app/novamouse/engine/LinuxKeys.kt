package app.novamouse.engine

/** Scancode Linux (/dev/input) ke kode "K:<keyCode Android>". Keyboard saja. */
object LinuxKeys {
    const val TOGGLE = 88 // F12: aktif/jeda

    private val map: Map<Int, Int> = buildMap {
        listOf(16 to "QWERTYUIOP", 30 to "ASDFGHJKL", 44 to "ZXCVBNM").forEach { (start, row) ->
            row.forEachIndexed { i, letter -> put(start + i, 29 + (letter - 'A')) }
        }
        for (i in 2..10) put(i, i + 6) // angka 1..9
        for (i in 59..68) put(i, i + 72) // F1..F10
        put(87, 141) // F11
        putAll(
            mapOf(
                // Esc, Backspace, tanda baca, Caps, Meta, navigasi.
                1 to 111, 14 to 67, 12 to 69, 13 to 70, 26 to 71, 27 to 72, 39 to 74, 40 to 75,
                41 to 68, 43 to 73, 51 to 55, 52 to 56, 53 to 76, 58 to 115, 125 to 117, 126 to 118,
                102 to 122, 104 to 92, 107 to 123, 109 to 93, 110 to 124, 111 to 112,
                // Numpad.
                82 to 144, 79 to 145, 80 to 146, 81 to 147, 75 to 148, 76 to 149, 77 to 150,
                71 to 151, 72 to 152, 73 to 153, 98 to 154, 55 to 155, 74 to 156, 78 to 157,
                83 to 158, 96 to 160,
            ),
        )
        put(11, 7) // angka 0
        putAll(
            mapOf(
                57 to 62, 42 to 59, 54 to 60, 29 to 113, 97 to 114, 56 to 57, 100 to 58,
                15 to 61, 28 to 66, 103 to 19, 108 to 20, 105 to 21, 106 to 22,
            ),
        )
    }

    /** Semua tombol yang dikenali backend, untuk daftar pilihan. */
    val all: List<String> get() = map.values.sorted().map { "K:$it" }

    fun code(scancode: Int) = map[scancode]?.let { "K:$it" }
}
