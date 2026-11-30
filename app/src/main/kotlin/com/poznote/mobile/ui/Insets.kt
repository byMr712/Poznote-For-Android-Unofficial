package com.poznote.mobile.ui

import android.content.res.Configuration
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration

/**
 * Edge-to-edge insets for the app. In landscape the status bar is hidden and
 * its inset would otherwise leave a dead strip above every screen, so the top
 * inset is dropped there while the display cutout and navigation insets stay.
 */
@Composable
fun Modifier.appSafeDrawingPadding(): Modifier {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val insets = if (landscape) {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    } else {
        WindowInsets.safeDrawing
    }
    return windowInsetsPadding(insets)
}
