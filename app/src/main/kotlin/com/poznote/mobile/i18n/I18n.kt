package com.poznote.mobile.i18n

import android.content.Context
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text as MaterialText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

data class AppLanguage(val code: String, val label: String)

object I18n {
    val languages = listOf(
        AppLanguage("en", "English"),
        AppLanguage("fr", "Français"),
        AppLanguage("de", "Deutsch"),
        AppLanguage("de-ch", "Deutsch (Schweiz)"),
        AppLanguage("es", "Español"),
        AppLanguage("pt", "Português"),
        AppLanguage("ca", "Català"),
        AppLanguage("nl", "Nederlands"),
        AppLanguage("ja", "日本語"),
        AppLanguage("ko", "한국어"),
        AppLanguage("zh-cn", "简体中文"),
        AppLanguage("ru", "Русский"),
    )

    var currentLanguage by mutableStateOf("en")
        private set

    private var context: Context? = null
    private var catalog: Map<String, String> = emptyMap()
    private var english: Map<String, String> = emptyMap()
    private val cache = HashMap<String, String>()
    private val gson = Gson()
    private val dynamicPattern = Regex("«([^»]*)»|\\[\\[([^\\]]*)\\]\\]|(\\d+)")

    fun init(context: Context) {
        this.context = context.applicationContext
        english = loadCatalog("en")
        catalog = if (currentLanguage == "en") english else loadCatalog(currentLanguage)
    }

    fun normalize(code: String?): String {
        val raw = code?.trim()?.lowercase()?.replace('_', '-').orEmpty()
        return when {
            raw.isBlank() -> "en"
            raw == "zh" || raw == "zh-cn" || raw == "zh-hans" || raw == "zh-sg" -> "zh-cn"
            raw == "de-ch" || raw == "de-ch" -> "de-ch"
            raw.startsWith("de") -> "de"
            raw.startsWith("pt") -> "pt"
            raw.startsWith("fr") -> "fr"
            raw.startsWith("es") -> "es"
            raw.startsWith("ca") -> "ca"
            raw.startsWith("nl") -> "nl"
            raw.startsWith("ja") -> "ja"
            raw.startsWith("ko") -> "ko"
            raw.startsWith("ru") -> "ru"
            raw.startsWith("en") -> "en"
            else -> languages.firstOrNull { it.code == raw }?.code ?: "en"
        }
    }

    fun setLanguage(code: String?) {
        val normalized = normalize(code)
        if (normalized == currentLanguage && catalog.isNotEmpty()) return
        currentLanguage = normalized
        cache.clear()
        catalog = when (normalized) {
            "en" -> english.ifEmpty { loadCatalog("en") }
            "ru" -> emptyMap()
            else -> loadCatalog(normalized).ifEmpty { english }
        }
    }

    fun translate(source: String): String {
        if (source.isBlank()) return source
        if (currentLanguage == "ru") return source
        cache[source]?.let { return it }

        var result = catalog[source]
        if (result == null) {
            val (template, values) = dynamicTemplate(source)
            if (values.isNotEmpty()) {
                catalog[template]?.let { translated -> result = fill(translated, values) }
            }
            if (result == null && currentLanguage != "en") {
                result = english[source]
                if (result == null && values.isNotEmpty()) {
                    english[template]?.let { translated -> result = fill(translated, values) }
                }
            }
        }
        val value = result ?: source
        cache[source] = value
        return value
    }

    /**
     * Translates a template with `{0}`, `{1}` placeholders and fills it with
     * runtime values. Use this for strings that embed names or dates, where
     * matching the finished string against the catalog would not work.
     */
    fun tr(source: String, vararg args: Any?): String {
        var result = translate(source)
        args.forEachIndexed { index, arg ->
            result = result.replace("{$index}", arg?.toString().orEmpty())
        }
        return result
    }

    private fun dynamicTemplate(text: String): Pair<String, List<String>> {
        val values = mutableListOf<String>()
        val template = dynamicPattern.replace(text) { match ->
            val value = match.groupValues.drop(1).firstOrNull { it.isNotEmpty() }.orEmpty()
            values += value
            "{${values.lastIndex}}"
        }
        return template to values
    }

    private fun fill(template: String, values: List<String>): String {
        var result = template
        values.forEachIndexed { index, value ->
            result = result.replace("{$index}", value)
        }
        return result
    }

    private fun loadCatalog(code: String): Map<String, String> {
        val ctx = context ?: return emptyMap()
        return runCatching {
            val text = ctx.assets.open("i18n/$code.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
            val type = object : TypeToken<Map<String, String>>() {}.type
            gson.fromJson<Map<String, String>>(text, type).orEmpty()
        }.getOrDefault(emptyMap())
    }
}

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: ((TextLayoutResult) -> Unit)? = null,
    style: TextStyle = LocalTextStyle.current,
) {
    MaterialText(
        text = I18n.translate(text),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style,
    )
}

@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    inlineContent: Map<String, InlineTextContent> = emptyMap(),
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
) {
    val translated = if (text.spanStyles.isEmpty() && text.paragraphStyles.isEmpty()) {
        AnnotatedString(I18n.translate(text.text))
    } else {
        AnnotatedString(I18n.translate(text.text), text.spanStyles, text.paragraphStyles)
    }
    MaterialText(
        text = translated,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        inlineContent = inlineContent,
        onTextLayout = onTextLayout,
        style = style,
    )
}
