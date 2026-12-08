package app.anchor

import app.anchor.security.Pin
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PinTest {
    @Test fun `pin must be 4 to 6 digits`() {
        assertTrue(Pin.isValid("1234")); assertTrue(Pin.isValid("123456"))
        assertFalse(Pin.isValid("123")); assertFalse(Pin.isValid("1234567")); assertFalse(Pin.isValid("12a4"))
    }

    @Test fun `verify accepts the right pin only`() {
        val salt = Pin.newSalt()
        val h = Pin.hash("2580", salt)
        assertTrue(Pin.verify("2580", salt, h))
        assertFalse(Pin.verify("2581", salt, h))
    }

    @Test fun `same pin with different salt hashes differently`() {
        assertNotEquals(Pin.hash("2580", Pin.newSalt()), Pin.hash("2580", Pin.newSalt()))
    }
}
