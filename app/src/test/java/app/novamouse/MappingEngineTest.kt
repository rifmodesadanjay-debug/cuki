package app.novamouse

import app.novamouse.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MappingEngineTest {
    private fun config(c: Control) = MappingConfiguration(listOf(c))
    private fun actions(list: List<TouchCommand>) = list.map { it.action }

    @Test fun multipleKeysShareOneTouch() {
        val e = MappingEngine(config(Control(0, ControlType.TAP, keys = listOf("a", "b"))), 16f / 9f)
        assertEquals(listOf(TouchAction.DOWN), actions(e.onButton("a", true)))
        assertTrue(e.onButton("b", true).isEmpty())
        assertTrue(e.onButton("a", false).isEmpty())
        assertEquals(listOf(TouchAction.UP), actions(e.onButton("b", false)))
    }

    @Test fun joystickMovesUpThenReleases() {
        val e = MappingEngine(config(Control(0, ControlType.JOYSTICK, size = .2f, keys = listOf("w", "a", "s", "d"))), 2f)
        val move = e.onButton("w", true).last()
        assertEquals(.4f, move.y, .001f)
        assertEquals(.5f, move.x, .001f)
        assertEquals(listOf(TouchAction.UP), actions(e.onButton("w", false)))
    }

    @Test fun cameraRecentersOutsideArea() {
        val e = MappingEngine(config(Control(0, ControlType.CAMERA, size = .2f)), 1f)
        e.onMouseMove(80f, 0f)
        assertEquals(
            listOf(TouchAction.UP, TouchAction.DOWN, TouchAction.MOVE),
            actions(e.onMouseMove(80f, 0f)),
        )
    }
}
