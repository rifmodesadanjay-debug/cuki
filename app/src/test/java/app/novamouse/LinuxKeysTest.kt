package app.novamouse

import app.novamouse.engine.LinuxKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LinuxKeysTest {
    @Test fun wasdSpaceAndDigits() {
        assertEquals(listOf("K:51", "K:29", "K:47", "K:32"), listOf(17, 30, 31, 32).map { LinuxKeys.code(it) })
        assertEquals("K:62", LinuxKeys.code(57))
        assertEquals("K:8", LinuxKeys.code(2))
        assertNull(LinuxKeys.code(330)) // sentuhan layar
    }
}
