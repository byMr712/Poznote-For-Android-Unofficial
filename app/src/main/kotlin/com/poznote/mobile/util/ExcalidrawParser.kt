package com.poznote.mobile.util

/** One embedded Excalidraw drawing found in a note's HTML/Markdown source. */
data class ExcalidrawDiagram(
    val id: String,
    val json: String,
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
            result += ExcalidrawDiagram(id = id, json = json)
        }
        return result
    }

    private fun decodeEntities(value: String): String = value
        .replace("&quot;", "\"")
        .replace("&#34;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
}
