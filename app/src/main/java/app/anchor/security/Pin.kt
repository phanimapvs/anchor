package app.anchor.security

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** PIN stored as a salted PBKDF2 hash; the PIN itself is never saved. */
object Pin {
    private const val ITERATIONS = 60_000
    private const val BITS = 256

    fun isValid(pin: String): Boolean = pin.length in 4..6 && pin.all { it in '0'..'9' }

    fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.let(::b64)

    fun hash(pin: String, salt: String): String {
        val spec = PBEKeySpec(pin.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, BITS)
        return b64(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded)
    }

    fun verify(pin: String, salt: String, expected: String): Boolean {
        val actual = hash(pin, salt).toByteArray()
        val want = expected.toByteArray()
        if (actual.size != want.size) return false
        var diff = 0
        for (i in actual.indices) diff = diff or (actual[i].toInt() xor want[i].toInt())
        return diff == 0
    }

    private fun b64(bytes: ByteArray) = Base64.getEncoder().encodeToString(bytes)
}
