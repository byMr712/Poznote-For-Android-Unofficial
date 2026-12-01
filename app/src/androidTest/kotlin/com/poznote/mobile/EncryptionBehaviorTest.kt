package com.poznote.mobile

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.poznote.mobile.data.FileCache
import com.poznote.mobile.data.LocalCrypto
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EncryptionBehaviorTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun cacheAndDraftFilesAreEncryptedAtRest() {
        LocalCrypto.setEnabled(context, true)
        val cache = FileCache(context)
        val id = (System.currentTimeMillis() % 1_000_000).toInt() + 900_000
        val heading = "Encrypted draft"
        val content = "Top secret content $id"

        cache.saveDraft(id, heading, content, "tag", null)

        val file = File(context.filesDir, "poznote-cache/drafts/draft-$id.json")
        try {
            assertTrue(file.exists())
            assertTrue(file.readText().startsWith(LocalCrypto.PREFIX))
            assertEquals(content, cache.loadDraft(id)?.content)
        } finally {
            cache.clearDraft(id)
        }
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        LocalCrypto.setEnabled(context, true)
        val encoded = LocalCrypto.encode(context, "secret payload")
        assertTrue(encoded.startsWith(LocalCrypto.PREFIX))
        assertEquals("secret payload", LocalCrypto.decode(context, encoded))

        val tampered = encoded.dropLast(4) + "AAAA"
        assertNull(LocalCrypto.decode(context, tampered))
    }

    @Test
    fun disabledEncryptionWritesPlaintextButStillReadsOldCiphertext() {
        LocalCrypto.setEnabled(context, true)
        val encrypted = LocalCrypto.encode(context, "old secret")
        LocalCrypto.setEnabled(context, false)
        try {
            assertEquals("plain", LocalCrypto.encode(context, "plain"))
            assertEquals("old secret", LocalCrypto.decode(context, encrypted))
        } finally {
            LocalCrypto.setEnabled(context, true)
        }
    }
}
