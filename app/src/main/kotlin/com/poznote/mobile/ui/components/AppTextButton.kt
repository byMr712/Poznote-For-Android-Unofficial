package com.poznote.mobile.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonElevation
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.poznote.mobile.ui.theme.LocalPoznotePalette

/**
 * The app-wide text button. Material's TextButton is only a label; Poznote uses
 * a compact, rounded chip instead so every action stays recognisable as a
 * button. Accent actions get a soft accent fill, destructive actions a soft red
 * outline, and muted actions an outlined neutral surface.
 *
 * Files import this as `TextButton` so the whole UI shares one look.
 */
@Composable
fun AppTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(9.dp),
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    elevation: ButtonElevation? = null,
    border: BorderStroke? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
    interactionSource: MutableInteractionSource? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val danger = colors.contentColor == palette.danger
    val muted = colors.contentColor == palette.textMuted
    val container = when {
        !enabled -> Color.Transparent
        danger -> palette.danger.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    val contentColor = when {
        !enabled -> palette.textSubtle
        danger -> palette.danger
        muted -> palette.textSecondary
        else -> palette.accent
    }
    val buttonBorder = border ?: when {
        !enabled -> BorderStroke(1.dp, palette.border)
        danger -> BorderStroke(1.dp, palette.danger.copy(alpha = 0.45f))
        muted -> BorderStroke(1.dp, palette.border)
        else -> BorderStroke(1.dp, palette.accent.copy(alpha = 0.42f))
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = shape,
        color = container,
        contentColor = contentColor,
        border = buttonBorder,
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 34.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
