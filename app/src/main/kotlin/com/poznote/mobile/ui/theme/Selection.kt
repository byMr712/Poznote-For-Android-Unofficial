package com.poznote.mobile.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared look for selected/active controls: a soft theme-tinted container
 * (the same one the side rail uses) plus accent content, instead of a solid
 * accent fill.
 */
fun Modifier.selectedSurface(
    selected: Boolean,
    color: Color,
    shape: Shape = RoundedCornerShape(10.dp),
    elevation: Dp = 2.dp,
): Modifier = if (selected) {
    shadow(elevation, shape, clip = false).clip(shape).background(color)
} else {
    this
}

@Composable
fun selectionChipElevation(selected: Boolean) = FilterChipDefaults.filterChipElevation(
    elevation = if (selected) 2.dp else 0.dp,
    pressedElevation = 4.dp,
)

@Composable
fun selectionChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    labelColor = LocalPoznotePalette.current.text,
    iconColor = LocalPoznotePalette.current.textMuted,
    selectedContainerColor = LocalPoznotePalette.current.railSelected,
    selectedLabelColor = LocalPoznotePalette.current.accent,
    selectedLeadingIconColor = LocalPoznotePalette.current.accent,
)
