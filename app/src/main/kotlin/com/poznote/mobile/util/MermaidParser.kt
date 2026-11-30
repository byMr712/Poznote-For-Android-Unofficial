package com.poznote.mobile.util

/** Replaces a fenced ```mermaid block in a Markdown note by its index. */
object MermaidParser {
    private val fence = Regex(
        """(?ims)^([ \t]*)(`{3,}|~{3,})[ \t]*mermaid[ \t]*\r?\n(.*?)\r?\n?^[ \t]*\2[ \t]*$""",
    )

    fun replaceAt(content: String, index: Int, source: String): String {
        if (index < 0) return content
        var current = -1
        return fence.replace(content) { match ->
            current += 1
            if (current != index) {
                match.value
            } else {
                val indent = match.groupValues[1]
                val marker = match.groupValues[2]
                "$indent$marker mermaid\n${source.trimEnd()}\n$indent$marker"
            }
        }
    }
}
