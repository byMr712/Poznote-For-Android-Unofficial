package com.poznote.mobile.util

import android.text.Html
import org.json.JSONArray
import java.text.Normalizer
import java.util.Locale

/**
 * Text normalization shared by local search, [[links]] and title uniqueness.
 * It follows the original Poznote rules: accents and case are ignored, and
 * only the visible text of a note is searched, not its HTML or Markdown
 * plumbing.
 */
object SearchText {
    private val quotedOrWord = Regex("\"([^\"]+)\"|\\S+")
    private val combiningMarks = Regex("\\p{M}+")

    fun terms(query: String): List<String> = quotedOrWord.findAll(query.trim())
        .map { match ->
            match.groupValues[1].ifBlank { match.value }.trim()
        }
        .filter { it.isNotBlank() }
        .toList()

    fun fold(value: String): String {
        if (value.isEmpty()) return value
        // NFD turns й into и + breve, and dropping the breve would make "мой"
        // match "мои". Protect that one full Cyrillic letter while still
        // folding ё, ї, Latin accents and other combining marks.
        val protected = value.replace('й', '\u0001').replace('Й', '\u0001')
        val decomposed = Normalizer.normalize(protected, Normalizer.Form.NFD)
        return decomposed
            .replace(combiningMarks, "")
            .lowercase(Locale.ROOT)
            .replace('\u0001', 'й')
    }

    fun matches(haystack: String, query: String): Boolean {
        val folded = fold(haystack)
        return terms(query).all { folded.contains(fold(it)) }
    }

    fun haystack(type: String, heading: String, tags: String, content: String): String =
        heading + "\n" + tags + "\n" + visibleText(type, content)

    fun visibleText(type: String, content: String): String = when (type) {
        "tasklist" -> tasklistText(content)
        "markdown" -> markdownText(content)
        else -> htmlText(content)
    }

    private fun tasklistText(content: String): String {
        if (content.isBlank()) return ""
        val fromJson = runCatching {
            val array = JSONArray(content)
            buildString {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    append(item.optString("text")).append(' ')
                    val subtasks = item.optJSONArray("subtasks") ?: continue
                    for (subIndex in 0 until subtasks.length()) {
                        val subtask = subtasks.optJSONObject(subIndex) ?: continue
                        append(subtask.optString("text")).append(' ')
                    }
                }
            }
        }.getOrNull()
        return fromJson?.takeIf { it.isNotBlank() } ?: stripMarkup(content)
    }

    private fun markdownText(content: String): String {
        var text = content
            .replace(Regex("(?m)^[ \\t]*```.*$"), " ")
            .replace(Regex("(?s)<!--.*?-->"), " ")
            .replace(Regex("!\\[[^\\]]*\\]\\((?:[^()]|\\([^()]*\\))*\\)"), " ")
            .replace(Regex("\\[([^\\]]*)\\]\\((?:[^()]|\\([^()]*\\))*\\)"), "$1")
            .replace(Regex("(?m)^[ \\t]{0,3}\\[[^\\]]+\\]:[ \\t]*\\S.*$"), " ")
            .replace(Regex("<((?:https?|mailto):[^>\\s]+)>", RegexOption.IGNORE_CASE), "$1")
            .replace(Regex("`+"), "")
        text = stripMarkup(text)
        return text
    }

    private fun htmlText(content: String): String {
        var text = content
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?s)<!--.*?-->"), " ")
            .replace(Regex("(?is)<div[^>]*class=[\"'][^\"']*excalidraw-container[^\"']*[\"'][^>]*>.*?</div>"), " ")
        text = runCatching {
            Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
        }.getOrDefault(text)
        return text
    }

    private fun stripMarkup(value: String): String {
        var text = value
            .replace(Regex("(?is)<(script|style)[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?s)<[^>]+>"), " ")
        text = runCatching {
            Html.fromHtml(text, Html.FROM_HTML_MODE_LEGACY).toString()
        }.getOrDefault(text)
        return text.replace(Regex("\\s+"), " ").trim()
    }
}
