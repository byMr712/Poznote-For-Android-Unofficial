package com.poznote.mobile.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.BuildConfig
import com.poznote.mobile.data.AppRelease
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@Composable
fun AppUpdateDialog(release: AppRelease, onDismiss: () -> Unit) {
    val palette = LocalPoznotePalette.current
    val uriHandler = LocalUriHandler.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Доступно обновление") },
        text = {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    "PozNote Mobile",
                    color = palette.text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                UpdateInfoRow("Текущая версия", BuildConfig.VERSION_NAME)
                UpdateInfoRow("Новая версия", release.version)
                release.name?.takeIf { it.isNotBlank() && it != release.tag }?.let {
                    Text(
                        it,
                        color = palette.textMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                release.notes?.trim()?.takeIf { it.isNotBlank() }?.let {
                    Text(
                        it.take(2500),
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    runCatching { uriHandler.openUri(release.apkUrl ?: release.pageUrl) }
                    onDismiss()
                },
            ) {
                Text(if (release.apkUrl != null) "Скачать APK" else "Открыть на GitHub")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Позже") }
        },
    )
}

@Composable
private fun UpdateInfoRow(label: String, value: String) {
    val palette = LocalPoznotePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = palette.textMuted,
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            value,
            color = palette.text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
