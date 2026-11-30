package com.bymr712.poznote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.bymr712.poznote.R

enum class AppTheme(val label: String) {
    LIGHT("Светлая"),
    DARK("Тёмная"),
    BLACK("Чёрная"),
    SEPIA("Сепия");

    companion object {
        fun fromName(value: String?): AppTheme =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: LIGHT
    }
}

val Inter = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_semibold, FontWeight.Bold),
)

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 42.sp, lineHeight = 48.sp),
    displayMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    headlineSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 25.sp),
    bodyMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    labelMedium = TextStyle(fontFamily = Inter, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp),
)

@Immutable
data class PoznotePalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val surfaceSunken: Color,
    val text: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val border: Color,
    val borderLight: Color,
    val accent: Color,
    val accentHover: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val rail: Color,
    val railSelected: Color,
    val icon: Color,
    val chip: Color,
    val codeBackground: Color,
    val codeText: Color,
    val tagBackground: Color,
)

private val LightPalette = PoznotePalette(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF8F9FA),
    surfaceSunken = Color(0xFFE9ECEF),
    text = Color(0xFF333333),
    textSecondary = Color(0xFF4B5563),
    textMuted = Color(0xFF6B7280),
    textSubtle = Color(0xFF9CA3AF),
    border = Color(0xFFE0E0E0),
    borderLight = Color(0xFFEEEEEE),
    accent = Color(0xFF007DB8),
    accentHover = Color(0xFF005A8A),
    accentSoft = Color(0xFFE3F2FD),
    onAccent = Color.White,
    danger = Color(0xFFDC3545),
    success = Color(0xFF28A745),
    warning = Color(0xFFFFC107),
    rail = Color(0xFFFAFBFC),
    railSelected = Color(0xFFE3F2FD),
    icon = Color(0xFF808080),
    chip = Color(0xFFF1F3F5),
    codeBackground = Color(0xFFF3F4F6),
    codeText = Color(0xFF24292F),
    tagBackground = Color(0xFFF1F3F5),
)

private val DarkPalette = PoznotePalette(
    isDark = true,
    background = Color(0xFF252526),
    surface = Color(0xFF333333),
    surfaceAlt = Color(0xFF2E2E2F),
    surfaceSunken = Color(0xFF3A3A3A),
    text = Color(0xFFBEBEBE),
    textSecondary = Color(0xFFA0A0A0),
    textMuted = Color(0xFFA0A0A0),
    textSubtle = Color(0xFF888888),
    border = Color(0xFF444444),
    borderLight = Color(0xFF3A3A3A),
    accent = Color(0xFF4A9EFF),
    accentHover = Color(0xFF6AB3FF),
    accentSoft = Color(0xFF334155),
    onAccent = Color(0xFF07111F),
    danger = Color(0xFFFF6B6B),
    success = Color(0xFF4ADE80),
    warning = Color(0xFFFFC107),
    rail = Color(0xFF202021),
    railSelected = Color(0xFF334155),
    icon = Color(0xFFCCCCCC),
    chip = Color(0xFF3A3A3A),
    codeBackground = Color(0xFF1E1E1E),
    codeText = Color(0xFFD4D4D4),
    tagBackground = Color(0xFF3A3A3A),
)

private val BlackPalette = DarkPalette.copy(
    background = Color(0xFF141821),
    surface = Color(0xFF171A21),
    surfaceAlt = Color(0xFF11141B),
    surfaceSunken = Color(0xFF202532),
    text = Color(0xFFAAB3C0),
    textSecondary = Color(0xFF9BA6B5),
    textMuted = Color(0xFF9BA6B5),
    textSubtle = Color(0xFF818A96),
    border = Color(0xFF252B35),
    borderLight = Color(0xFF394150),
    accent = Color(0xFF5F94F7),
    accentHover = Color(0xFF83ACFA),
    accentSoft = Color(0xFF15243A),
    rail = Color(0xFF0B0D12),
    railSelected = Color(0xFF15243A),
    icon = Color(0xFFB9C2CF),
    chip = Color(0xFF202532),
    codeBackground = Color(0xFF090B10),
    codeText = Color(0xFFDDE3EC),
    tagBackground = Color(0xFF202532),
)

private val SepiaPalette = LightPalette.copy(
    background = Color(0xFFF6ECD8),
    surface = Color(0xFFF6ECD8),
    surfaceAlt = Color(0xFFEFE0C4),
    surfaceSunken = Color(0xFFE6D2AD),
    text = Color(0xFF3B2C1A),
    textSecondary = Color(0xFF56412A),
    textMuted = Color(0xFF6D573C),
    textSubtle = Color(0xFF7A6449),
    border = Color(0xFFD4BD94),
    borderLight = Color(0xFFE6D2AD),
    accent = Color(0xFF8A4B12),
    accentHover = Color(0xFF6D3A0C),
    accentSoft = Color(0xFFF2DCC0),
    icon = Color(0xFF6D573C),
    chip = Color(0xFFEFE0C4),
    codeBackground = Color(0xFFEFE0C4),
    codeText = Color(0xFF3B2C1A),
    tagBackground = Color(0xFFEFE0C4),
)

val LocalPoznotePalette = staticCompositionLocalOf { LightPalette }

fun paletteFor(theme: AppTheme, systemDark: Boolean = false): PoznotePalette = when (theme) {
    AppTheme.LIGHT -> LightPalette
    AppTheme.DARK -> DarkPalette
    AppTheme.BLACK -> BlackPalette
    AppTheme.SEPIA -> SepiaPalette
}

@Composable
fun PoznoteTheme(
    theme: AppTheme = if (isSystemInDarkTheme()) AppTheme.DARK else AppTheme.LIGHT,
    content: @Composable () -> Unit,
) {
    val palette = paletteFor(theme)
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.text,
            secondary = palette.textSecondary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderLight,
            error = palette.danger,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = palette.onAccent,
            primaryContainer = palette.accentSoft,
            onPrimaryContainer = palette.text,
            secondary = palette.textSecondary,
            background = palette.background,
            onBackground = palette.text,
            surface = palette.surface,
            onSurface = palette.text,
            surfaceVariant = palette.surfaceAlt,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            outlineVariant = palette.borderLight,
            error = palette.danger,
            onError = Color.White,
        )
    }

    val view = LocalView.current
    SideEffect {
        if (!view.isInEditMode) {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !palette.isDark
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    CompositionLocalProvider(LocalPoznotePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
