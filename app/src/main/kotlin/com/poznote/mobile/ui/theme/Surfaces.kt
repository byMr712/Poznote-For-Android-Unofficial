package com.poznote.mobile.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The bordered card surface used by the update windows, shared by the rest of the app. */
@Composable
fun PoznoteSurface(
    modifier: Modifier = Modifier,
    color: Color? = null,
    content: @Composable () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Surface(
        color = color ?: palette.surfaceAlt,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, palette.borderLight),
        modifier = modifier,
        content = content,
    )
}
