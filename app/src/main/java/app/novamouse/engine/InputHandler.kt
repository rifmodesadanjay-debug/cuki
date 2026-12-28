package app.novamouse.engine

sealed interface InputEvent {
    data class Button(val code: String, val down: Boolean) : InputEvent
    data class Move(val dx: Float, val dy: Float) : InputEvent
    data class Scroll(val amount: Float) : InputEvent
    data object Reset : InputEvent

    companion object {
        fun scrollCode(amount: Float) = when {
            amount > 0 -> "S:1"
            amount < 0 -> "S:-1"
            else -> null
        }
    }
}

/** Menyaring pengulangan, melacak status tombol, lalu meneruskan hasil ke backend. */
class InputHandler(private val engine: MappingEngine, private val backend: InputBackend) {
    private val held = mutableSetOf<String>()

    val pressed: Set<String> get() = held.toSet()

    val modifiers: Set<String>
        get() = buildSet {
            if ("K:59" in held || "K:60" in held) add("Shift")
            if ("K:113" in held || "K:114" in held) add("Ctrl")
            if ("K:57" in held || "K:58" in held) add("Alt")
        }

    fun tick(ms: Float) {
        val commands = engine.tick(ms)
        if (commands.isNotEmpty()) backend.send(commands)
    }

    fun handle(event: InputEvent) {
        val commands = when (event) {
            is InputEvent.Button -> {
                val changed = if (event.down) held.add(event.code) else held.remove(event.code)
                if (changed) engine.onButton(event.code, event.down) else emptyList()
            }
            is InputEvent.Move -> engine.onMouseMove(event.dx, event.dy)
            // Scroll tidak punya status tahan: satu ketukan.
            is InputEvent.Scroll -> InputEvent.scrollCode(event.amount)
                ?.let { engine.onButton(it, true) + engine.onButton(it, false) }.orEmpty()
            InputEvent.Reset -> {
                held.clear()
                engine.releaseAll()
            }
        }
        if (commands.isNotEmpty()) backend.send(commands)
    }
}
