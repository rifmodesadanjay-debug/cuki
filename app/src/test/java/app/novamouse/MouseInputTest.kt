package app.novamouse

import app.novamouse.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MouseInputTest {
    @Test fun leftRightMiddleBackForwardButtonsAreReported() {
        val m = MouseInputManager()
        // Bit MotionEvent: BUTTON_PRIMARY = 1 (kiri), BUTTON_SECONDARY = 2 (kanan).
        assertEquals(listOf(InputEvent.Button("M:1", true)), m.buttonChanges(1))
        assertEquals(listOf(InputEvent.Button("M:2", true)), m.buttonChanges(3))
        val released = m.buttonChanges(0)
        assertEquals(setOf("M:1", "M:2"), released.map { it.code }.toSet())
        assertTrue(released.all { !it.down })
        assertEquals(
            listOf(InputEvent.Button("M:4", true), InputEvent.Button("M:8", true), InputEvent.Button("M:16", true)),
            m.buttonChanges(4 or 8 or 16),
        )
    }

    @Test fun wheelWithFractionalAmountWaitsForFullNotch() {
        val m = MouseInputManager(scrollSpeed = 1f)
        assertTrue(m.wheelTicks(.5f).isEmpty())
        assertEquals(listOf(InputEvent.Scroll(1f)), m.wheelTicks(.5f))
    }

    @Test fun scrollSpeedMultipliesNotches() {
        val m = MouseInputManager(scrollSpeed = 2f)
        assertEquals(2, m.wheelTicks(1f).size)
        val slow = MouseInputManager(scrollSpeed = .5f)
        assertTrue(slow.wheelTicks(1f).isEmpty())
        assertEquals(1, slow.wheelTicks(1f).size)
    }

    @Test fun wheelDirectionFollowsSign() {
        val m = MouseInputManager()
        assertEquals(listOf(InputEvent.Scroll(-1f)), m.wheelTicks(-1f))
        assertEquals(listOf(InputEvent.Scroll(1f)), m.wheelTicks(1f))
    }

    @Test fun hugeWheelDeltaIsCapped() {
        assertEquals(10, MouseInputManager().wheelTicks(500f).size)
    }

    @Test fun wheelScrollBecomesTapCodes() {
        assertEquals("S:1", InputEvent.scrollCode(1f))
        assertEquals("S:-1", InputEvent.scrollCode(-1f))
        assertEquals(null, InputEvent.scrollCode(0f))
    }

    @Test fun resetClearsPendingState() {
        val m = MouseInputManager()
        m.buttonChanges(1)
        m.wheelTicks(.9f)
        m.reset()
        assertEquals(listOf(InputEvent.Button("M:1", true)), m.buttonChanges(1))
        assertTrue(m.wheelTicks(.2f).isEmpty())
    }
}
