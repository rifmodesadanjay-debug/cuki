package app.novamouse

import app.novamouse.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InputTest {
    private val sent = mutableListOf<TouchAction>()
    private fun handler(vararg keys: String) = InputHandler(
        MappingEngine(MappingConfiguration(listOf(Control(0, ControlType.TAP, keys = keys.toList()))), 1f),
    ) { list -> sent += list.map { it.action } }

    @Test fun keyboardPressRepeatRelease() {
        val h = handler("K:29")
        h.handle(InputEvent.Button("K:29", true))
        h.handle(InputEvent.Button("K:29", true))
        h.handle(InputEvent.Button("K:29", false))
        h.handle(InputEvent.Button("K:29", false))
        assertEquals(listOf(TouchAction.DOWN, TouchAction.UP), sent)
    }

    @Test fun modifiersAndReset() {
        val h = handler("K:59")
        h.handle(InputEvent.Button("K:59", true))
        assertEquals(setOf("Shift"), h.modifiers)
        h.handle(InputEvent.Reset)
        assertTrue(h.pressed.isEmpty())
        assertEquals(listOf(TouchAction.DOWN, TouchAction.UP), sent)
    }

    @Test fun scrollIsOneTap() {
        handler("S:-1").handle(InputEvent.Scroll(-1f))
        assertEquals(listOf(TouchAction.DOWN, TouchAction.UP), sent)
    }

    @Test fun mouseButtonsReportChangesOnce() {
        val mouse = MouseInputManager()
        assertEquals(listOf(InputEvent.Button("M:1", true)), mouse.buttonChanges(1))
        assertTrue(mouse.buttonChanges(1).isEmpty())
        assertEquals(
            listOf(InputEvent.Button("M:1", false), InputEvent.Button("M:2", true)),
            mouse.buttonChanges(2),
        )
    }

    @Test fun bindingAndConflicts() {
        var config = MappingConfiguration(listOf(Control(0, ControlType.TAP), Control(1, ControlType.TAP)))
        config = KeyBindingManager.bind(config, 0, "K:62")
        config = KeyBindingManager.bind(config, 0, "K:62")
        assertEquals(listOf("K:62"), config.controls[0].keys)
        assertTrue(KeyBindingManager.conflicts(config).isEmpty())
        config = KeyBindingManager.bind(config, 1, "K:62")
        assertEquals(mapOf("K:62" to listOf(0, 1)), KeyBindingManager.conflicts(config))
        assertTrue(KeyBindingManager.conflicts(KeyBindingManager.clear(config, 1)).isEmpty())
        assertEquals(1, KeyBindingManager.remove(config, 1).controls.size)
    }
}
