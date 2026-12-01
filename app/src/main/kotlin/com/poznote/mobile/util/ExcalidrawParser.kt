package com.poznote.mobile.util

/** One embedded Excalidraw drawing found in a note's HTML/Markdown source. */
data class ExcalidrawDiagram(
    val id: String,
    val json: String,
    val attachmentId: String? = null,
)

/**
 * Extracts the embedded Excalidraw drawings the Poznote web editor writes into
 * a note: a div with class "excalidraw-container", an id and a data-excalidraw
 * attribute holding the scene JSON (HTML-escaped).
 */
object ExcalidrawParser {
    private val container = Regex(
        """(?is)<div\b[^>]*class\s*=\s*["'][^"']*excalidraw-container[^"']*["'][^>]*>""",
    )
    private val idAttribute = Regex(
        """(?is)(?:data-diagram-id|id)\s*=\s*["']([^"']+)["']""",
    )
    private val jsonSingleQuoted = Regex("""(?is)data-excalidraw\s*=\s*'([^']*)'""")
    private val jsonDoubleQuoted = Regex("""(?is)data-excalidraw\s*=\s*"([^"]*)"""")
    private val attachmentPath = Regex("""(?i)attachments/([^/"'\s?#]+)""")

    fun diagrams(content: String): List<ExcalidrawDiagram> {
        if (content.isBlank() || !content.contains("excalidraw-container", ignoreCase = true)) {
            return emptyList()
        }
        val result = mutableListOf<ExcalidrawDiagram>()
        container.findAll(content).forEach { match ->
            val tag = match.value
            val rawJson = jsonSingleQuoted.find(tag)?.groupValues?.get(1)
                ?: jsonDoubleQuoted.find(tag)?.groupValues?.get(1)
                ?: return@forEach
            val json = decodeEntities(rawJson).trim()
            if (!json.startsWith("{")) return@forEach
            val id = idAttribute.find(tag)?.groupValues?.get(1)
                ?: "excalidraw-${result.size + 1}"
            val blockEnd = content.indexOf("</div>", match.range.last + 1)
                .let { if (it < 0) content.length else it }
            val inner = content.substring(match.range.last + 1, blockEnd)
            val attachmentId = attachmentPath.find(inner)?.groupValues?.get(1)
            result += ExcalidrawDiagram(id = id, json = json, attachmentId = attachmentId)
        }
        return result
    }

    /**
     * Removes the [index]-th embedded Excalidraw container together with its
     * rendered preview. Poznote writes a flat container (a div holding an img
     * and the scene JSON attribute), so the first closing div after the opening
     * tag ends the block.
     */
    fun removeDiagramAt(content: String, index: Int): String {
        if (index < 0) return content
        val opening = container.findAll(content).elementAtOrNull(index) ?: return content
        val end = content.indexOf("</div>", opening.range.last + 1)
        if (end < 0) return content
        val next = end + "</div>".length
        return content.removeRange(opening.range.first, next)
    }

    /**
     * Inserts or replaces one embedded diagram. The preview image URL must be
     * something the note WebView can load (a file:// URL in local mode).
     */
    fun upsertDiagram(
        content: String,
        diagramId: String,
        json: String,
        previewUrl: String,
    ): String {
        val block = buildString {
            append("<div class=\"excalidraw-container\" id=\"")
            append(escapeAttribute(diagramId))
            append("\" data-diagram-id=\"")
            append(escapeAttribute(diagramId))
            append("\" data-excalidraw=\"")
            append(escapeAttribute(json))
            append("\"><img src=\"")
            append(escapeAttribute(previewUrl))
            append("\" alt=\"")
            append(escapeAttribute(diagramId))
            append("\"></div>")
        }
        if (content.contains("excalidraw-container", ignoreCase = true)) {
            container.findAll(content).forEach { match ->
                val id = idAttribute.find(match.value)?.groupValues?.get(1)
                if (id == diagramId) {
                    val end = content.indexOf("</div>", match.range.last + 1)
                    if (end >= 0) {
                        return content.replaceRange(match.range.first, end + "</div>".length, block)
                    }
                }
            }
        }
        return if (content.isBlank()) block else content.trimEnd() + "\n" + block
    }

    private fun escapeAttribute(value: String): String = value
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    private fun decodeEntities(value: String): String = value
        .replace("&quot;", "\"")
        .replace("&#34;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
}
