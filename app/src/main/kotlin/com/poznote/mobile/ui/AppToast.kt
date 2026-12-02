package com.poznote.mobile.ui

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.poznote.mobile.i18n.I18n
import com.poznote.mobile.ui.theme.LocalPoznotePalette

/**
 * Lightweight in-app notification shown above the bottom edge. It follows the
 * current palette instead of the platform toast style and is hosted in its own
 * popup window so it stays visible above modal sheets.
 */
object AppToast {
    private val handler = Handler(Looper.getMainLooper())
    private val hideTask = Runnable { message = null }

    var message by mutableStateOf<String?>(null)
        private set

    fun show(text: String) {
        if (text.isBlank()) return
        val localized = I18n.translate(text)
        handler.post {
            message = localized
            handler.removeCallbacks(hideTask)
            handler.postDelayed(hideTask, 2600L)
        }
    }
}

@Composable
fun AppToastHost(modifier: Modifier = Modifier) {
    val current = AppToast.message ?: return
    val palette = LocalPoznotePalette.current

    Popup(
        alignment = Alignment.BottomCenter,
        properties = PopupProperties(
            focusable = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
        ),
    ) {
        Surface(
            color = palette.surfaceAlt,
            contentColor = palette.text,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, palette.borderLight),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
        ) {
            Text(
                current,
                color = palette.text,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
