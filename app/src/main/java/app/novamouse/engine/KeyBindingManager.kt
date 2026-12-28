package app.novamouse.engine

object KeyBindingManager {
    val wasd = listOf("K:51", "K:29", "K:47", "K:32")

    /** slot null menambah tombol; slot 0..3 mengganti satu arah joystick. */
    fun bind(config: MappingConfiguration, id: Int, code: String, slot: Int? = null) = edit(config, id) { c ->
        when {
            c.type == ControlType.CAMERA -> c
            c.type == ControlType.TAP -> c.copy(keys = (c.keys + code).distinct())
            slot != null && slot in 0..3 ->
                c.copy(keys = List(4) { if (it == slot) code else c.keys.getOrElse(it) { i -> wasd[i] } })
            else -> c
        }
    }

    fun clear(config: MappingConfiguration, id: Int) = edit(config, id) { it.copy(keys = emptyList()) }

    fun remove(config: MappingConfiguration, id: Int) =
        MappingConfiguration(config.controls.filter { it.id != id })

    /** Kode yang dipakai lebih dari sekali, beserta id kontrol pemakainya. */
    fun conflicts(config: MappingConfiguration): Map<String, List<Int>> =
        config.controls.flatMap { c -> c.keys.map { it to c.id } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size > 1 }

    private fun edit(config: MappingConfiguration, id: Int, f: (Control) -> Control) =
        MappingConfiguration(config.controls.map { if (it.id == id) f(it) else it })
}
