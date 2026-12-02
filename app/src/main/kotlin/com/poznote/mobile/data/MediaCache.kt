package com.poznote.mobile.data

import java.io.File

/**
 * Durable copies of note attachments for offline use. Both the full sync and
 * the note editor use these files, so a synced image opens with no network and
 * an image opened once is kept for later.
 */
object MediaCache {
    private const val ROOT = "poznote-cache/attachments"

    fun idFromUrl(url: String): String? {
        val path = url.substringBefore('?').substringBefore('#')
        return Regex("""/attachments/([A-Za-z0-9._-]+)/?$""")
            .find(path)
            ?.groupValues
            ?.get(1)
            ?.takeIf { it.isNotBlank() }
    }

    fun file(cacheDir: File?, id: String): File? =
        cacheDir?.let { File(File(it, ROOT), id) }

    fun find(cacheDir: File?, id: String): Pair<File, String>? {
        if (id.isBlank()) return null
        val file = file(cacheDir, id) ?: return null
        if (!file.isFile || file.length() == 0L) return null
        val mime = runCatching { File(file.path + ".mime").readText().trim() }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: "application/octet-stream"
        return file to mime
    }

    fun findForUrl(cacheDir: File?, url: String): Pair<File, String>? =
        idFromUrl(url)?.let { find(cacheDir, it) }

    fun save(cacheDir: File?, id: String, mime: String?, source: File): Boolean {
        if (id.isBlank() || !source.isFile || source.length() == 0L) return false
        val target = file(cacheDir, id) ?: return false
        return runCatching {
            target.parentFile?.mkdirs()
            val temp = File(target.parentFile, target.name + ".part")
            source.copyTo(temp, overwrite = true)
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            File(target.path + ".mime").writeText(mime?.takeIf { it.isNotBlank() } ?: "application/octet-stream")
            true
        }.getOrDefault(false)
    }
}
