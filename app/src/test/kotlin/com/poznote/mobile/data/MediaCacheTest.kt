package com.poznote.mobile.data

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MediaCacheTest {
    @Test
    fun readsAttachmentIdFromServerUrls() {
        assertEquals(
            "abc123",
            MediaCache.idFromUrl("https://example.test/api/v1/notes/42/attachments/abc123"),
        )
        assertEquals(
            "abc123",
            MediaCache.idFromUrl("http://poznote.local/attachments/abc123"),
        )
        assertEquals(
            "abc123",
            MediaCache.idFromUrl("https://example.test/api/v1/notes/42/attachments/abc123?download=1"),
        )
        assertNull(MediaCache.idFromUrl("https://example.test/api/v1/notes/42"))
    }

    @Test
    fun savesAndFindsAttachmentBytes() {
        val cacheDir = createTempDir("media-cache")
        try {
            val source = File(cacheDir, "source.bin").apply { writeBytes(byteArrayOf(1, 2, 3)) }

            assertEquals(true, MediaCache.save(cacheDir, "abc123", "image/png", source))

            val found = MediaCache.find(cacheDir, "abc123")
            assertNotNull(found)
            assertEquals("image/png", found!!.second)
            assertArrayEquals(byteArrayOf(1, 2, 3), found.first.readBytes())
            assertNull(MediaCache.find(cacheDir, "missing"))
        } finally {
            cacheDir.deleteRecursively()
        }
    }

    private fun createTempDir(prefix: String): File =
        java.nio.file.Files.createTempDirectory(prefix).toFile()
}
