package app.novamouse

import app.novamouse.data.decodeMouse
import app.novamouse.data.decodeProfiles
import app.novamouse.data.encodeMouse
import app.novamouse.data.encodeProfiles
import app.novamouse.domain.Profile
import app.novamouse.engine.Control
import app.novamouse.engine.ControlType
import app.novamouse.engine.MouseSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class MouseStorageTest {
    @Test fun mouseSettingsSurviveRoundTrip() {
        val settings = MouseSettings(
            pointerSensitivity = 1.7f, horizontal = 2.2f, vertical = .8f, acceleration = .6f,
            smoothing = .4f, scrollSpeed = 2.5f, invertHorizontal = true, invertVertical = false,
        )
        assertEquals(settings, decodeMouse(encodeMouse(settings)))
    }

    @Test fun missingMouseFieldsUseDefaults() {
        assertEquals(MouseSettings(), decodeMouse("{}"))
    }

    @Test fun outOfRangeValuesAreClampedOnLoad() {
        val s = decodeMouse("""{"ptr": 99, "smo": 5, "scr": 0}""")
        assertEquals(3f, s.pointerSensitivity, 0f)
        assertEquals(MouseSettings.MAX_SMOOTHING, s.smoothing, 0f)
        assertEquals(.5f, s.scrollSpeed, 0f)
    }

    @Test fun cameraSmoothingIsSavedInProfiles() {
        val cam = Control(0, ControlType.CAMERA, .7f, .45f, .5f, sensX = 1.3f, smooth = .35f)
        val list = listOf(Profile(1, "FPS", "com.example", listOf(cam)))
        assertEquals(list, decodeProfiles(encodeProfiles(list)))
    }

    /** Profil dari versi 0.6.0 tidak punya field "sm"; harus tetap terbaca dengan smoothing nol. */
    @Test fun oldProfilesWithoutSmoothingStillLoad() {
        val old = """[{"id":1,"name":"Lama","controls":[{"id":0,"type":"CAMERA","x":0.7,"y":0.45,
            "size":0.5,"keys":[],"sx":1.0,"sy":1.0,"accel":0.0,"resp":0}]}]"""
        val loaded = decodeProfiles(old).single().controls.single()
        assertEquals(ControlType.CAMERA, loaded.type)
        assertEquals(0f, loaded.smooth, 0f)
    }
}
