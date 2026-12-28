package app.novamouse

import app.novamouse.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MouseMappingTest {
    private fun tap(id: Int, vararg keys: String, x: Float = .5f, y: Float = .5f) =
        Control(id, ControlType.TAP, x, y, keys = keys.toList())

    private fun handler(vararg controls: Control, mouse: MouseSettings = MouseSettings()): Pair<InputHandler, MutableList<TouchCommand>> {
        val sent = mutableListOf<TouchCommand>()
        val engine = MappingEngine(MappingConfiguration(controls.toList()), 1f, mouse)
        return InputHandler(engine) { sent += it } to sent
    }

    @Test fun leftRightMiddleClickEachTapTheirPoint() {
        val controls = arrayOf(
            tap(0, MouseKeys.LEFT, x = .1f), tap(1, MouseKeys.RIGHT, x = .2f), tap(2, MouseKeys.MIDDLE, x = .3f),
        )
        val (h, sent) = handler(*controls)
        listOf(MouseKeys.LEFT to 0, MouseKeys.RIGHT to 1, MouseKeys.MIDDLE to 2).forEach { (code, id) ->
            sent.clear()
            h.handle(InputEvent.Button(code, true))
            h.handle(InputEvent.Button(code, false))
            assertEquals(listOf(TouchAction.DOWN, TouchAction.UP), sent.map { it.action })
            assertEquals(controls[id].x, sent.first().x, .0001f)
        }
    }

    @Test fun customMouseButtonBindingWorks() {
        val (h, sent) = handler(tap(0, MouseKeys.BACK))
        h.handle(InputEvent.Button(MouseKeys.BACK, true))
        assertEquals(TouchAction.DOWN, sent.single().action)
        h.handle(InputEvent.Button(MouseKeys.BACK, false))
        assertEquals(TouchAction.UP, sent.last().action)
    }

    @Test fun wheelMappedToTapPerNotch() {
        val (h, sent) = handler(tap(0, MouseKeys.WHEEL_UP))
        h.handle(InputEvent.Scroll(1f))
        h.handle(InputEvent.Scroll(1f))
        assertEquals(listOf(TouchAction.DOWN, TouchAction.UP, TouchAction.DOWN, TouchAction.UP), sent.map { it.action })
    }

    @Test fun cameraIdlesAndReleasesAfterMouseStops() {
        val camera = Control(0, ControlType.CAMERA, .7f, .45f, .5f)
        val engine = MappingEngine(MappingConfiguration(listOf(camera)), 1f)
        engine.onMouseMove(20f, 0f)
        assertTrue(engine.tick(50f).isEmpty())            // masih dalam jeda, belum dilepas
        val released = engine.tick(60f)                  // lewat 100 ms tanpa gerak
        assertEquals(listOf(TouchAction.UP), released.map { it.action })
    }

    @Test fun invertedMouseMovesCameraTheOtherWay() {
        val camera = Control(0, ControlType.CAMERA, .5f, .5f, .2f)
        val normal = MappingEngine(MappingConfiguration(listOf(camera)), 1f)
        val inverted = MappingEngine(MappingConfiguration(listOf(camera)), 1f, MouseSettings(invertHorizontal = true))
        val nx = normal.onMouseMove(50f, 0f).last().x
        val ix = inverted.onMouseMove(50f, 0f).last().x
        assertTrue(nx > .5f)
        assertTrue(ix < .5f)
    }

    /** Keyboard, kamera mouse, dan klik dalam satu engine: tiap sumber punya pointer sendiri. */
    @Test fun keyboardCameraAndClickCoexistWithoutSharingPointers() {
        val stick = Control(0, ControlType.JOYSTICK, .18f, .7f, .32f, KeyBindingManager.wasd)
        val camera = Control(1, ControlType.CAMERA, .7f, .45f, .5f)
        val click = tap(2, MouseKeys.LEFT, x = .9f, y = .9f)
        val engine = MappingEngine(MappingConfiguration(listOf(stick, camera, click)), 1f)

        val down = mutableSetOf<Int>()
        fun apply(commands: List<TouchCommand>) = commands.forEach {
            when (it.action) {
                TouchAction.UP -> down.remove(it.pointer)
                else -> down += it.pointer
            }
        }
        apply(engine.onButton("K:51", true))            // W: stick ke atas
        apply(engine.onMouseMove(30f, 10f))             // kamera bergerak
        apply(engine.onButton(MouseKeys.LEFT, true))    // klik kiri

        assertEquals(setOf(0, 1, 2), down)
        apply(engine.onButton(MouseKeys.LEFT, false))
        assertEquals(setOf(0, 1), down)
    }

    @Test fun sameMouseButtonOnTwoControlsIsReportedAsConflict() {
        var config = MappingConfiguration(listOf(tap(0, MouseKeys.LEFT), tap(1)))
        config = KeyBindingManager.bind(config, 1, MouseKeys.LEFT)
        assertEquals(mapOf(MouseKeys.LEFT to listOf(0, 1)), KeyBindingManager.conflicts(config))
    }

    @Test fun releaseAllResetsCameraState() {
        val camera = Control(0, ControlType.CAMERA, .5f, .5f, .2f, smooth = .5f)
        val engine = MappingEngine(MappingConfiguration(listOf(camera)), 1f)
        engine.onMouseMove(100f, 0f)
        engine.releaseAll()
        assertTrue(engine.tick(16f).isEmpty())
    }
}
