package com.poznote.mobile.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

/** One swatch of the Poznote colour palette, with its light and dark values. */
data class PoznoteColorOption(
    val id: String,
    val lightHex: String,
    val darkHex: String,
)

/**
 * The 15 colours Poznote offers for notes, folders, tags and icons. The light
 * values are the canonical ones stored by the server; the dark values are the
 * same `--pz-color-*` variables from Poznote's dark theme.
 */
object NoteColors {
    val choices = listOf(
        PoznoteColorOption("red", "#dc2626", "#f87171"),
        PoznoteColorOption("orange", "#ea580c", "#fb923c"),
        PoznoteColorOption("amber", "#d97706", "#fbbf24"),
        PoznoteColorOption("yellow", "#eab308", "#facc15"),
        PoznoteColorOption("lime", "#84cc16", "#a3e635"),
        PoznoteColorOption("green", "#16a34a", "#4ade80"),
        PoznoteColorOption("teal", "#0d9488", "#2dd4bf"),
        PoznoteColorOption("cyan", "#0891b2", "#22d3ee"),
        PoznoteColorOption("blue", "#2563eb", "#60a5fa"),
        PoznoteColorOption("indigo", "#4f46e5", "#818cf8"),
        PoznoteColorOption("purple", "#9333ea", "#c084fc"),
        PoznoteColorOption("magenta", "#c026d3", "#e879f9"),
        PoznoteColorOption("pink", "#db2777", "#f472b6"),
        PoznoteColorOption("brown", "#92400e", "#c8a27a"),
        PoznoteColorOption("gray", "#6b7280", "#9ca3af"),
    )

    private val byId = choices.associateBy { it.id }
    private val byLight = choices.associateBy { hexColor(it.lightHex).toArgb() }
    private val byDark = choices.associateBy { hexColor(it.darkHex).toArgb() }

    // Colours written by older versions of this app, and the legacy tokens from
    // js/color-palette.js. They render as the matching canonical swatch.
    private val legacy = mapOf(
        "#ef4444" to "red",
        "#f97316" to "orange",
        "#f59e0b" to "amber",
        "#22c55e" to "green",
        "#10b981" to "green",
        "#14b8a6" to "teal",
        "#06b6d4" to "cyan",
        "#0ea5e9" to "cyan",
        "#3b82f6" to "blue",
        "#6366f1" to "indigo",
        "#8b5cf6" to "purple",
        "#a855f7" to "purple",
        "#d946ef" to "magenta",
        "#ec4899" to "pink",
        "#f43f5e" to "red",
        "#64748b" to "gray",
        "#78716c" to "gray",
        "#a16207" to "brown",
        "#111827" to "gray",
    )

    fun option(value: String?): PoznoteColorOption? {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        if (raw.startsWith("#")) {
            val normalized = normalizeHex(raw) ?: return null
            val argb = hexColor(normalized).toArgb()
            byLight[argb]?.let { return it }
            byDark[argb]?.let { return it }
            legacy[normalized.lowercase()]?.let { return byId[it] }
            return null
        }
        return byId[raw.lowercase()]
    }

    fun color(value: String?, dark: Boolean): Color? {
        val option = option(value) ?: return null
        return hexColor(if (dark) option.darkHex else option.lightHex)
    }

    fun lightHex(value: String?): String? = option(value)?.lightHex

    fun id(value: String?): String? = option(value)?.id

    fun swatch(option: PoznoteColorOption, dark: Boolean): Color =
        hexColor(if (dark) option.darkHex else option.lightHex)

    private fun normalizeHex(raw: String): String? {
        val hex = raw.removePrefix("#")
        return when (hex.length) {
            3 -> "#" + hex.map { "$it$it" }.joinToString("")
            6 -> "#$hex"
            8 -> "#${hex.take(6)}"
            else -> null
        }
    }

    private fun hexColor(hex: String): Color = Color(AndroidColor.parseColor(hex))
}
