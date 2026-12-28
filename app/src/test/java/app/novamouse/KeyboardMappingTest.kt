package app.novamouse

import app.novamouse.data.decodeProfiles
import app.novamouse.data.encodeProfiles
import app.novamouse.domain.Profile
import app.novamouse.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardMappingTest {
    private val stick = Control(0, ControlType.JOYSTICK, size = .2f, keys = KeyBindingManager.wasd)

    @Test fun everyKnownKeyPressesAndReleases() {
        assertEquals(LinuxKeys.all.size, LinuxKeys.all.distinct().size)
        LinuxKeys.all.forEach { code ->
            val engine = MappingEngine(MappingConfiguration(listOf(Control(0, ControlType.TAP, keys = listOf(code)))), 1f)
            assertEquals(TouchAction.DOWN, engine.onButton(code, true).single().action)
            assertEquals(TouchAction.UP, engine.onButton(code, false).single().action)
        }
    }

    @Test fun wasdDirections() {
        val expected = listOf(.5f to .4f, .4f to .5f, .5f to .6f, .6f to .5f)
        KeyBindingManager.wasd.forEachIndexed { i, key ->
            val (x, y) = JoystickMappingController.target(stick, setOf(key), 1f)!!
            assertEquals(expected[i].first, x, .001f)
            assertEquals(expected[i].second, y, .001f)
        }
        assertEquals(null, JoystickMappingController.target(stick, setOf("K:51", "K:47"), 1f))
    }

    @Test fun responseRampsTowardTarget() {
        val engine = MappingEngine(MappingConfiguration(listOf(stick.copy(responseMs = 100))), 1f)
        assertEquals(TouchAction.DOWN, engine.onButton("K:51", true).single().action)
        assertEquals(.45f, engine.tick(50f).single().y, .001f)
        assertEquals(.4f, engine.tick(60f).single().y, .001f)
        assertTrue(engine.tick(10f).isEmpty())
    }

    @Test fun responseIsSaved() {
        val profiles = listOf(Profile(1, "A", null, listOf(stick.copy(responseMs = 120))))
        assertEquals(profiles, decodeProfiles(encodeProfiles(profiles)))
    }
}
