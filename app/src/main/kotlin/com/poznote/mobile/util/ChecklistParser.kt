package com.poznote.mobile.util

import android.text.Html
import com.poznote.mobile.data.TaskItem
import java.math.BigDecimal

/**
 * Checkboxes that live inside ordinary rich-text and Markdown notes. They
 * appear on the Tasks page alongside real task-list notes, as in Poznote.
 *
 * The id is a negative occurrence index: -1 for the first checkbox, -2 for the
 * second, and so on. Toggling uses the same occurrence order in the source.
 */
object ChecklistParser {
    private val markdownItem = Regex("""^([ \t]*(?:[-*+]|\d+[.)])\s+\[)([ xX])(\]\s+)(.*)$""")
    private val markdownMarker = Regex("""\[([ xX])]""")
    private val htmlItem = Regex("""(?is)<li\b[^>]*>.*?</li>""")
    private val htmlCheckbox = Regex("""(?is)<input\b[^>]*\btype\s*=\s*["']checkbox["'][^>]*>""")
    private val checkedAttribute = Regex("""(?i)\s+checked(?:\s*=\s*(?:"[^"]*"|'[^']*'|[^\s>]+))?""")

    fun items(type: String, content: String): List<TaskItem> = when (type) {
        "markdown" -> markdownItems(content)
        "note" -> htmlItems(content)
        else -> emptyList()
    }

    fun toggle(type: String, content: String, index: Int): String = when (type) {
        "markdown" -> toggleMarkdown(content, index)
        "note" -> toggleHtml(content, index)
        else -> content
    }

    private fun markdownItems(content: String): List<TaskItem> {
        val tasks = mutableListOf<TaskItem>()
        var inFence = false
        content.split('\n').forEach { line ->
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                inFence = !inFence
                return@forEach
            }
            if (inFence) return@forEach
            val match = markdownItem.find(line) ?: return@forEach
            val text = SearchText.visibleText("markdown", match.groupValues[4]).trim()
            if (text.isBlank()) return@forEach
            tasks += TaskItem(
                id = BigDecimal.valueOf(-(tasks.size + 1).toLong()),
                text = text,
                completed = match.groupValues[2].equals("x", ignoreCase = true),
            )
        }
        return tasks
    }

    private fun htmlItems(content: String): List<TaskItem> {
        val tasks = mutableListOf<TaskItem>()
        htmlItem.findAll(content).forEach { li ->
            val box = htmlCheckbox.find(li.value) ?: return@forEach
            val text = Html.fromHtml(
                li.value.replace(box.value, " "),
                Html.FROM_HTML_MODE_LEGACY,
            ).toString().trim()
            if (text.isBlank()) return@forEach
            tasks += TaskItem(
                id = BigDecimal.valueOf(-(tasks.size + 1).toLong()),
                text = text,
                completed = checkedAttribute.containsMatchIn(box.value),
            )
        }
        return tasks
    }

    private fun toggleMarkdown(content: String, index: Int): String {
        if (index < 0) return content
        var taskIndex = 0
        var inFence = false
        val lines = content.split('\n').toMutableList()
        for (lineIndex in lines.indices) {
            val line = lines[lineIndex]
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                inFence = !inFence
                continue
            }
            if (inFence) continue
            val match = markdownItem.find(line) ?: continue
            if (taskIndex == index) {
                val marker = markdownMarker.find(line) ?: return content
                val next = if (marker.groupValues[1].equals("x", ignoreCase = true)) " " else "x"
                lines[lineIndex] = line.replaceRange(
                    marker.range.first + 1,
                    marker.range.last,
                    next,
                )
                return lines.joinToString("\n")
            }
            taskIndex++
        }
        return content
    }

    private fun toggleHtml(content: String, index: Int): String {
        if (index < 0) return content
        val boxes = htmlCheckbox.findAll(content).toList()
        val match = boxes.getOrNull(index) ?: return content
        val checked = checkedAttribute.containsMatchIn(match.value)
        val next = if (checked) {
            match.value.replace(checkedAttribute, "")
        } else if (match.value.contains(Regex("/\\s*>$"))) {
            match.value.replace(Regex("/\\s*>$"), " checked=\"\"/>")
        } else {
            match.value.replace(Regex(">$"), " checked=\"\">")
        }
        return content.replaceRange(match.range, next)
    }
}
