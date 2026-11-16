package ir.sarmaye.manager.domain.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object PinHasher {

    private const val SALT_BYTES = 16

    fun hashPin(pin: String): String {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val digest = sha256(salt, pin)
        val encoder = Base64.getEncoder()
        return "${encoder.encodeToString(salt)}:${encoder.encodeToString(digest)}"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        return try {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(parts[0])
            val expectedHash = decoder.decode(parts[1])
            val actualHash = sha256(salt, pin)
            MessageDigest.isEqual(expectedHash, actualHash)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun sha256(salt: ByteArray, pin: String): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(salt)
        md.update(pin.toByteArray(Charsets.UTF_8))
        return md.digest()
    }
}
