package app.novamouse

import app.novamouse.engine.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraProcessorTest {
    private fun camera(sx: Float = 1f, sy: Float = 1f, accel: Float = 0f, smooth: Float = 0f) =
        Control(0, ControlType.CAMERA, sensX = sx, sensY = sy, accel = accel, smooth = smooth)

    @Test fun horizontalAndVerticalSensitivityAreIndependent() {
        val p = CameraProcessor(camera(sx = 2f, sy = .5f), MouseSettings(), aspect = 1f)
        p.add(100f, 100f)
        val (x, y) = p.take(0f)
        assertEquals(.2f, x, .0001f)
        assertEquals(.05f, y, .0001f)
    }

    @Test fun pointerSensitivityScalesEverything() {
        val p = CameraProcessor(camera(), MouseSettings(pointerSensitivity = 2f), aspect = 1f)
        p.add(100f, 0f)
        assertEquals(.2f, p.take(0f).first, .0001f)
    }

    @Test fun invertFlipsOnlyTheChosenAxis() {
        val p = CameraProcessor(camera(), MouseSettings(invertHorizontal = true), aspect = 1f)
        p.add(100f, 100f)
        val (x, y) = p.take(0f)
        assertTrue(x < 0f)
        assertTrue(y > 0f)
    }

    @Test fun horizontalIsDividedByAspectRatio() {
        val wide = CameraProcessor(camera(), MouseSettings(), aspect = 2f)
        wide.add(100f, 0f)
        assertEquals(.05f, wide.take(0f).first, .0001f)
    }

    @Test fun accelerationGivesFastMovesMoreGainPerCount() {
        val slow = CameraProcessor(camera(accel = 1f), MouseSettings(), aspect = 1f)
        slow.add(5f, 0f)
        val fast = CameraProcessor(camera(accel = 1f), MouseSettings(), aspect = 1f)
        fast.add(200f, 0f)
        val slowGain = slow.take(0f).first / 5f
        val fastGain = fast.take(0f).first / 200f
        assertTrue(fastGain > slowGain * 1.5f)
    }

    @Test fun zeroAccelerationIsLinear() {
        val p = CameraProcessor(camera(accel = 0f), MouseSettings(), aspect = 1f)
        p.add(10f, 0f)
        val a = p.take(0f).first
        p.add(200f, 0f)
        val b = p.take(0f).first / 200f
        assertEquals(a / 10f, b, .000001f)
    }

    @Test fun smoothingSpreadsMovementOverFrames() {
        val p = CameraProcessor(camera(smooth = .5f), MouseSettings(), aspect = 1f)
        p.add(100f, 0f)
        assertEquals(0f, p.take(0f).first, 0f) // gerak tidak keluar di event itu
        val firstFrame = p.take(16f).first
        assertTrue(firstFrame > 0f)
        assertTrue(firstFrame < .1f)
    }

    @Test fun smoothingNeverLosesMovement() {
        val p = CameraProcessor(camera(smooth = .8f), MouseSettings(), aspect = 1f)
        p.add(100f, -40f)
        var sumX = p.take(0f).first
        var sumY = p.take(0f).second
        repeat(500) {
            val (x, y) = p.take(8f)
            sumX += x
            sumY += y
        }
        assertEquals(.1f, sumX, .0001f)
        assertEquals(-.04f, sumY, .0001f)
        assertTrue(p.settled())
    }

    @Test fun noInputNoOutput() {
        val p = CameraProcessor(camera(smooth = .5f), MouseSettings(), aspect = 1f)
        p.add(0f, 0f)
        assertEquals(0f to 0f, p.take(16f))
    }

    @Test fun presetsMatchTheirOwnValuesOnly() {
        val fast = camera(sx = 1.5f, sy = 1.5f, accel = .5f, smooth = 0f)
        assertEquals(CameraPreset.FAST, CameraPreset.matching(fast))
        assertEquals(null, CameraPreset.matching(camera(sx = 1.23f)))
        CameraPreset.entries.forEach { p ->
            val c = camera(p.sensX, p.sensY, p.accel, p.smooth)
            assertEquals(p, CameraPreset.matching(c))
        }
    }
}
