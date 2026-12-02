package com.poznote.mobile.util

/**
 * A small, dependency-free Markdown subset for GitHub release notes.
 *
 * It understands headings, bullet and numbered lists (including nesting),
 * paragraphs, quotes, horizontal rules, fenced code and blank lines. Inline
 * formatting is left in the text and rendered by the UI layer.
 */
sealed interface ChangelogBlock {
    data class Heading(val level: Int, val text: String) : ChangelogBlock
    data class Bullet(val text: String, val depth: Int) : ChangelogBlock
    data class Numbered(val text: String, val depth: Int, val number: Int) : ChangelogBlock
    data class Paragraph(val text: String) : ChangelogBlock
    data class Quote(val text: String) : ChangelogBlock
    data class Code(val text: String) : ChangelogBlock
    data object Divider : ChangelogBlock
    data object Spacer : ChangelogBlock
}

private val headingPattern = Regex("^(#{1,6})\\s+(.*)$")
private val bulletPattern = Regex("^(\\s*)[-*+]\\s+(.*)$")
private val numberedPattern = Regex("^(\\s*)(\\d+)[.)]\\s+(.*)$")
private val quotePattern = Regex("^\\s*>\\s?(.*)$")
private val dividerPattern = Regex("^\\s*([-*_])(?:\\s*\\1){2,}\\s*$")

fun parseReleaseNotes(markdown: String?): List<ChangelogBlock> {
    if (markdown.isNullOrBlank()) return emptyList()

    val lines = markdown
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .replace("\t", "    ")
        .lines()
    val blocks = mutableListOf<ChangelogBlock>()
    val paragraph = StringBuilder()
    val code = StringBuilder()
    var inCode = false
    var blankPending = false

    fun appendSpacer() {
        if (blankPending && blocks.isNotEmpty() && blocks.last() != ChangelogBlock.Spacer) {
            blocks += ChangelogBlock.Spacer
        }
        blankPending = false
    }

    fun flushParagraph() {
        if (paragraph.isNotBlank()) {
            blocks += ChangelogBlock.Paragraph(paragraph.toString().trim())
            paragraph.clear()
        }
    }

    fun appendToLast(extra: String) {
        val text = extra.trim()
        if (text.isEmpty()) return
        when (val last = blocks.lastOrNull()) {
            is ChangelogBlock.Bullet -> blocks[blocks.lastIndex] = last.copy(text = "${last.text} $text")
            is ChangelogBlock.Numbered -> blocks[blocks.lastIndex] = last.copy(text = "${last.text} $text")
            is ChangelogBlock.Paragraph -> blocks[blocks.lastIndex] = last.copy(text = "${last.text} $text")
            is ChangelogBlock.Quote -> blocks[blocks.lastIndex] = last.copy(text = "${last.text} $text")
            else -> Unit
        }
    }

    for (raw in lines) {
        val line = raw.trimEnd()
        val trimmed = line.trim()

        if (trimmed.startsWith("```")) {
            if (inCode) {
                blocks += ChangelogBlock.Code(code.toString().trimEnd())
                code.clear()
                inCode = false
            } else {
                flushParagraph()
                appendSpacer()
                inCode = true
            }
            continue
        }
        if (inCode) {
            code.appendLine(raw)
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            blankPending = true
            continue
        }

        appendSpacer()

        val heading = headingPattern.matchEntire(trimmed)
        if (heading != null) {
            flushParagraph()
            val level = heading.groupValues[1].length
            val title = heading.groupValues[2].trim().trimEnd('#').trim()
            if (title.isNotEmpty()) blocks += ChangelogBlock.Heading(level, title)
            continue
        }

        if (dividerPattern.matches(trimmed)) {
            flushParagraph()
            blocks += ChangelogBlock.Divider
            continue
        }

        val bullet = bulletPattern.matchEntire(line)
        if (bullet != null) {
            flushParagraph()
            val depth = indentationDepth(bullet.groupValues[1])
            val text = bullet.groupValues[2].trim()
            if (text.isNotEmpty()) blocks += ChangelogBlock.Bullet(normalizeTask(text), depth)
            continue
        }

        val numbered = numberedPattern.matchEntire(line)
        if (numbered != null) {
            flushParagraph()
            val depth = indentationDepth(numbered.groupValues[1])
            val number = numbered.groupValues[2].toIntOrNull() ?: 1
            val text = numbered.groupValues[3].trim()
            if (text.isNotEmpty()) blocks += ChangelogBlock.Numbered(normalizeTask(text), depth, number)
            continue
        }

        val quote = quotePattern.matchEntire(line)
        if (quote != null) {
            flushParagraph()
            val text = quote.groupValues[1].trim()
            if (text.isNotEmpty()) {
                val last = blocks.lastOrNull()
                if (last is ChangelogBlock.Quote) {
                    blocks[blocks.lastIndex] = last.copy(text = "${last.text} $text")
                } else {
                    blocks += ChangelogBlock.Quote(text)
                }
            }
            continue
        }

        // A wrapped line under the previous list item or paragraph belongs to it.
        val leading = line.length - line.trimStart().length
        if (leading > 0 && blocks.lastOrNull() is ChangelogBlock.Paragraph) {
            appendToLast(trimmed)
            continue
        }
        if (leading > 0 && (
                blocks.lastOrNull() is ChangelogBlock.Bullet ||
                    blocks.lastOrNull() is ChangelogBlock.Numbered ||
                    blocks.lastOrNull() is ChangelogBlock.Quote
                )
        ) {
            appendToLast(trimmed)
            continue
        }

        if (paragraph.isNotEmpty()) paragraph.append(' ')
        paragraph.append(trimmed)
    }

    flushParagraph()
    if (inCode && code.isNotEmpty()) blocks += ChangelogBlock.Code(code.toString().trimEnd())
    return blocks.dropWhile { it == ChangelogBlock.Spacer }.dropLastWhile { it == ChangelogBlock.Spacer }
}

private fun indentationDepth(prefix: String): Int = (prefix.length / 2).coerceIn(0, 6)

private fun normalizeTask(text: String): String = when {
    text.startsWith("[ ] ") -> "☐ " + text.removePrefix("[ ] ")
    text.startsWith("[x] ", ignoreCase = true) -> "☑ " + text.substring(4)
    else -> text
}
