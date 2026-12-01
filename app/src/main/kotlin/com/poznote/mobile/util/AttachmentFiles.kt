package com.poznote.mobile.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import coil.ImageLoader
import coil.decode.SvgDecoder
import coil.request.ImageRequest
import com.poznote.mobile.data.Attachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object AttachmentFiles {
    fun isSvg(attachment: Attachment): Boolean =
        attachment.fileType?.equals("image/svg+xml", ignoreCase = true) == true ||
            attachment.displayName.endsWith(".svg", ignoreCase = true)

    /**
     * Android viewers cannot render SVG attachments, and Excalidraw SVGs have a
     * transparent background, so a gallery would show a black screen. Rasterize
     * them to a white-backed PNG before opening or saving.
     */
    suspend fun rasterizeSvg(context: Context, source: File): File? = withContext(Dispatchers.IO) {
        val loader = ImageLoader.Builder(context)
            .components { add(SvgDecoder.Factory()) }
            .build()
        try {
            val request = ImageRequest.Builder(context)
                .data(source)
                .allowHardware(false)
                .build()
            val drawable = loader.execute(request).drawable ?: return@withContext null
            val sourceWidth = drawable.intrinsicWidth.takeIf { it > 0 } ?: 1200
            val sourceHeight = drawable.intrinsicHeight.takeIf { it > 0 } ?: 800
            val scale = minOf(1f, 2400f / maxOf(sourceWidth, sourceHeight))
            val width = (sourceWidth * scale).toInt().coerceAtLeast(1)
            val height = (sourceHeight * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            try {
                val canvas = Canvas(bitmap)
                canvas.drawColor(Color.WHITE)
                drawable.setBounds(0, 0, width, height)
                drawable.draw(canvas)
                val target = File(source.parentFile, source.nameWithoutExtension + ".png")
                FileOutputStream(target).use { output ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
                }
                target
            } finally {
                bitmap.recycle()
            }
        } catch (_: Exception) {
            null
        } finally {
            loader.shutdown()
        }
    }

    fun downloadName(attachment: Attachment): String =
        if (isSvg(attachment)) {
            attachment.displayName.substringBeforeLast('.', attachment.displayName) + ".png"
        } else {
            attachment.displayName.ifBlank { attachment.filename }
        }

    fun downloadMime(attachment: Attachment): String =
        if (isSvg(attachment)) "image/png" else attachment.fileType ?: "application/octet-stream"

    suspend fun saveToDownloads(
        context: Context,
        source: File,
        displayName: String,
        mime: String,
    ): Uri? = withContext(Dispatchers.IO) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, mime)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext null
                try {
                    resolver.openOutputStream(uri)?.use { output ->
                        source.inputStream().use { input -> input.copyTo(output) }
                    } ?: error("empty output stream")
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    uri
                } catch (_: Exception) {
                    resolver.delete(uri, null, null)
                    null
                }
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                dir.mkdirs()
                val target = uniqueFile(dir, displayName)
                source.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                Uri.fromFile(target)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun uniqueFile(dir: File, name: String): File {
        val base = name.substringBeforeLast('.', name)
        val extension = name.substringAfterLast('.', "")
        var file = File(dir, name)
        var index = 1
        while (file.exists()) {
            val candidate = if (extension.isBlank()) "$base-$index" else "$base-$index.$extension"
            file = File(dir, candidate)
            index++
        }
        return file
    }
}
