package com.poznote.mobile.data

import com.google.crypto.tink.subtle.XChaCha20Poly1305
import java.security.GeneralSecurityException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

/** The cipher used by [LocalCrypto] must round-trip and reject tampered data. */
class LocalCryptoTest {
    private val key = ByteArray(32) { index -> index.toByte() }

    @Test
    fun encryptsAndDecryptsWithAssociatedData() {
        val aead = XChaCha20Poly1305(key)
        val plaintext = "Заметка с секретом".toByteArray(Charsets.UTF_8)
        val aad = "poznote".toByteArray(Charsets.UTF_8)
        val encrypted = aead.encrypt(plaintext, aad)
        assertNotEquals(plaintext.toList(), encrypted.toList())
        assertArrayEquals(plaintext, aead.decrypt(encrypted, aad))
    }

    @Test
    fun rejectsTamperedCiphertext() {
        val aead = XChaCha20Poly1305(key)
        val encrypted = aead.encrypt("hello".toByteArray(), ByteArray(0))
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertThrows(GeneralSecurityException::class.java) {
            aead.decrypt(encrypted, ByteArray(0))
        }
    }

    @Test
    fun rejectsAnotherKey() {
        val encrypted = XChaCha20Poly1305(key).encrypt("hello".toByteArray(), ByteArray(0))
        val other = ByteArray(32) { index -> (index + 1).toByte() }
        assertThrows(GeneralSecurityException::class.java) {
            XChaCha20Poly1305(other).decrypt(encrypted, ByteArray(0))
        }
    }
}
