package com.example.lumina.core.database

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.security.SecureRandom
import javax.crypto.spec.SecretKeySpec

class SecurityUtilsTest {

    @Test
    fun generateRandomKeyBytes_returns32NonEmptyBytes() {
        val k1 = SecurityUtils.generateRandomKeyBytes(SecureRandom())
        val k2 = SecurityUtils.generateRandomKeyBytes(SecureRandom())
        assertEquals(32, k1.size)
        assertEquals(32, k2.size)
        assertFalse(k1.contentEquals(k2))
    }

    @Test
    fun wrapAndUnwrapKey_roundTripsSecretBytes() {
        val masterBytes = ByteArray(32) { (it + 1).toByte() }
        val masterKey = SecretKeySpec(masterBytes, "AES")
        val rawKey = SecurityUtils.generateRandomKeyBytes()

        val (ciphertext, iv) = SecurityUtils.wrapKey(masterKey, rawKey)
        val unwrapped = SecurityUtils.unwrapKey(masterKey, ciphertext, iv)

        assertArrayEquals(rawKey, unwrapped)
    }
}
