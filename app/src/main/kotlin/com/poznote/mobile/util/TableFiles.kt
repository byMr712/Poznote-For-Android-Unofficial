package com.poznote.mobile.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object TableFiles {
    fun fileName(noteTitle: String, tableIndex: Int): String {
        val base = noteTitle.trim().ifBlank { "Таблица" }
        return sanitize("$base - таблица ${tableIndex + 1}") + ".png"
    }

    suspend fun renderPng(
        context: Context,
        data: TableData,
        displayName: String,
        backgroundColor: Int,
        textColor: Int,
        headerColor: Int,
        borderColor: Int,
    ): File? = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "tables").apply { mkdirs() }
        val target = File(directory, displayName)
        val html = buildHtml(context, data, backgroundColor, textColor, headerColor, borderColor)
        WebRasterizer.render(
            context = context,
            html = html,
            width = 2400,
            height = 8000,
            backgroundColor = backgroundColor,
            target = target,
            autoSize = true,
            maxHeight = 8000,
            beforeCapture = "window.pzTableFormulas && window.pzTableFormulas.recomputeTable(document.querySelector('table'));",
        )
    }

    private fun buildHtml(
        context: Context,
        data: TableData,
        backgroundColor: Int,
        textColor: Int,
        headerColor: Int,
        borderColor: Int,
    ): String {
        val table = data.normalized()
        val columns = table.rows.firstOrNull()?.size ?: 0
        val builder = StringBuilder()
        builder.append("<!DOCTYPE html><html><head><meta charset=\"utf-8\"><style>")
        builder.append("html,body{margin:0;padding:0;background:${hex(backgroundColor)};}")
        builder.append(
            "body{padding:28px;box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont," +
                "'Segoe UI',Roboto,'Noto Sans',sans-serif;color:${hex(textColor)};font-size:16px;line-height:1.4;}",
        )
        builder.append("table{border-collapse:collapse;width:auto;max-width:100%;table-layout:auto;font-size:16px;line-height:1.4;}")
        builder.append(
            "th,td{border:1px solid ${hex(borderColor)};padding:12px 14px;vertical-align:top;" +
                "word-wrap:break-word;overflow-wrap:anywhere;}",
        )
        builder.append("th{background:${hex(headerColor)};font-weight:600;}")
        builder.append("</style></head><body><table>")
        table.rows.forEachIndexed { rowIndex, row ->
            val header = rowIndex == 0
            val tag = if (header) "th" else "td"
            builder.append("<tr>")
            for (column in 0 until columns) {
                builder.append(cell(tag, row.getOrElse(column) { "" }, table.alignments.getOrElse(column) { "" }, header))
            }
            builder.append("</tr>")
        }
        builder.append("</table>")
        builder.append("<script>")
        builder.append(runCatching {
            context.assets.open("editor/table-formulas.js").bufferedReader().use { it.readText() }
        }.getOrDefault(""))
        builder.append("</script>")
        builder.append(
            "<script>window.pzTableFormulas && " +
                "window.pzTableFormulas.recomputeTable(document.querySelector('table'));</script>",
        )
        builder.append("</body></html>")
        return builder.toString()
    }

    private fun cell(tag: String, value: String, alignment: String, header: Boolean): String {
        val style = if (alignment.isNotEmpty()) " style=\"text-align: $alignment;\"" else ""
        if (!header) {
            val token = formulaToken.matchEntire(value.trim())
            if (token != null) {
                val kind = when (token.groupValues[2].lowercase()) {
                    "average" -> "avg"
                    "product" -> "prod"
                    else -> token.groupValues[2].lowercase()
                }
                val axis = if (token.groupValues[3].equals("column", ignoreCase = true)) "col" else "row"
                return "<$tag data-formula=\"$kind-$axis\"$style></$tag>"
            }
        }
        return "<$tag$style>${escape(value)}</$tag>"
    }

    private fun escape(value: String): String = value
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("\r", "")
        .replace("\n", "<br>")

    private fun hex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)

    private fun sanitize(name: String): String =
        name.replace(Regex("""[\\/:*?"<>|\r\n]"""), "_").trim().take(80)

    private val formulaToken = Regex(
        """^([*_~]*)=\s*(sum|avg|average|min|max|count|prod|product)\s*\(\s*(col|column|row)\s*\)([*_~]*)$""",
        RegexOption.IGNORE_CASE,
    )
}
