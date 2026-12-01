package com.poznote.mobile.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import com.poznote.mobile.data.Attachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object AttachmentFiles {
    fun isSvg(attachment: Attachment): Boolean =
        attachment.fileType?.equals("image/svg+xml", ignoreCase = true) == true ||
            attachment.displayName.endsWith(".svg", ignoreCase = true)

    /**
     * Android viewers cannot render SVG attachments, and Excalidraw SVGs depend
     * on the Virgil/Cascadia fonts and on dominant-baseline text positioning,
     * which AndroidSVG does not support. Render the SVG in the WebView engine
     * used by the note preview, with the original fonts embedded, so the saved
     * PNG looks exactly like the diagram in the note.
     */
    suspend fun rasterizeSvg(
        context: Context,
        source: File,
        backgroundColor: Int = Color.WHITE,
    ): File? {
        val svg = runCatching { source.readText() }.getOrNull() ?: return null
        val cleanSvg = svg.removePrefix("\uFEFF").let { text ->
            if (text.trimStart().startsWith("<?xml")) text.substringAfter("?>", text) else text
        }
        val (svgWidth, svgHeight) = svgSize(cleanSvg)
        val scale = min(2f, MAX_SIDE / max(svgWidth, svgHeight))
        val width = (svgWidth * scale).roundToInt().coerceAtLeast(1)
        val height = (svgHeight * scale).roundToInt().coerceAtLeast(1)
        val html = buildHtml(context, cleanSvg, backgroundColor)
        val target = File(source.parentFile, source.nameWithoutExtension + ".png")
        return WebRasterizer.render(
            context = context,
            html = html,
            width = width,
            height = height,
            backgroundColor = backgroundColor,
            target = target,
        )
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

    private fun buildHtml(context: Context, svg: String, backgroundColor: Int): String {
        val color = String.format("#%06X", 0xFFFFFF and backgroundColor)
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <style>
                html, body { margin: 0; padding: 0; width: 100%; height: 100%; overflow: hidden; background: $color; }
                svg { display: block; width: 100%; height: 100%; }
              </style>
            </head>
            <body>
            ${embedFonts(context, svg)}
            </body>
            </html>
        """.trimIndent()
    }

    private fun embedFonts(context: Context, svg: String): String {
        var result = svg
        for (name in FONT_ASSETS) {
            val data = assetBase64(context, "excalidraw/excalidraw-assets/$name") ?: continue
            val pattern = Regex(
                """url\(\s*['"]?[^)'"]*${Regex.escape(name)}['"]?\s*\)""",
                RegexOption.IGNORE_CASE,
            )
            result = pattern.replace(result, "url(\"data:font/woff2;base64,$data\")")
        }
        return result
    }

    private fun assetBase64(context: Context, path: String): String? = runCatching {
        context.assets.open(path).use { input ->
            Base64.encodeToString(input.readBytes(), Base64.NO_WRAP)
        }
    }.getOrNull()

    private fun svgSize(svg: String): Pair<Float, Float> {
        val tag = Regex("""(?is)<svg\b[^>]*>""").find(svg)?.value.orEmpty()
        fun attr(name: String): String? = Regex(
            """\b${Regex.escape(name)}\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        ).find(tag)?.groupValues?.get(1)

        val viewBox = attr("viewBox")
            ?.trim()
            ?.split(Regex("[\\s,]+"))
            ?.mapNotNull { it.toFloatOrNull() }
        val width = attr("width")?.removeSuffix("px")?.toFloatOrNull()
        val height = attr("height")?.removeSuffix("px")?.toFloatOrNull()
        if (width != null && height != null && width > 1f && height > 1f) {
            return width to height
        }
        if (viewBox != null && viewBox.size == 4 && viewBox[2] > 1f && viewBox[3] > 1f) {
            return viewBox[2] to viewBox[3]
        }
        return 1200f to 800f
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

    private const val MAX_SIDE = 2400f
    private val FONT_ASSETS = listOf("Virgil.woff2", "Cascadia.woff2", "Assistant-Regular.woff2")
}
