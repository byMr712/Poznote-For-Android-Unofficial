package com.poznote.mobile.util

import android.app.UiModeManager
import android.content.Context
import android.content.res.Configuration

/**
 * Dark mode of the phone.
 *
 * The configuration is the normal source, but some devices report
 * UI_MODE_NIGHT_UNDEFINED or keep a light configuration for apps that use a
 * platform Light theme. The system wide night setting is used as a fallback so
 * "Same as phone" does not silently fall back to the day theme there.
 */
object SystemTheme {
    fun isDark(context: Context): Boolean {
        val mode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (mode == Configuration.UI_MODE_NIGHT_YES) return true
        val manager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        return manager?.nightMode == UiModeManager.MODE_NIGHT_YES
    }
}
