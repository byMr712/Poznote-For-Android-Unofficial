package com.poznote.mobile.ui

import com.poznote.mobile.i18n.I18n

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUpdateState
import com.poznote.mobile.BuildConfig
import com.poznote.mobile.data.AppRelease
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@Composable
fun AppUpdateDialog(
    release: AppRelease,
    update: AppUpdateState,
    onDismiss: () -> Unit,
    onDownload: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val uriHandler = LocalUriHandler.current
    BackHandler {
        if (!update.downloading) onDismiss()
    }
    AlertDialog(
        onDismissRequest = { if (!update.downloading) onDismiss() },
        title = {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Доступно обновление",
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDismiss,
                    enabled = !update.downloading,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = I18n.translate("Закрыть"),
                        tint = palette.textMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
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
                UpdateChangelog(release.notes)
                update.downloadError?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        it,
                        color = palette.danger,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        },
        confirmButton = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismiss,
                    enabled = !update.downloading,
                ) {
                    Text("Позже")
                }
                if (release.apkUrl != null) {
                    UpdateDownloadButton(
                        update = update,
                        onDownload = onDownload,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    TextButton(
                        onClick = {
                            runCatching { uriHandler.openUri(release.pageUrl) }
                            onDismiss()
                        },
                        enabled = !update.downloading,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Открыть на GitHub")
                    }
                }
            }
        },
    )
}

@Composable
internal fun UpdateChangelog(notes: String?) {
    val palette = LocalPoznotePalette.current
    val changes = remember(notes) { changelogItems(notes) }
    if (changes.isEmpty()) return
    Spacer(Modifier.height(10.dp))
    Surface(
        color = palette.surfaceAlt,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, palette.borderLight),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 250.dp),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(changes) { change ->
                Row(
                    modifier = Modifier.heightIn(min = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "•",
                        color = palette.accent,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(end = 6.dp),
                    )
                    Text(
                        change,
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun UpdateDownloadButton(
    update: AppUpdateState,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPoznotePalette.current
    val progress = update.downloadProgress.coerceIn(0f, 1f)
    Box(modifier) {
        Button(
            onClick = onDownload,
            enabled = !update.downloading,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
                disabledContainerColor = palette.accent,
                disabledContentColor = palette.onAccent,
            ),
            contentPadding = PaddingValues(horizontal = 10.dp),
        ) {
            Icon(
                Icons.Outlined.Download,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                if (update.downloading) "${(progress * 100).toInt()}%" else "Скачать обновление",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        if (update.downloading) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)),
                color = palette.onAccent,
                trackColor = palette.onAccent.copy(alpha = 0.25f),
            )
        }
    }
}

@Composable
internal fun UpdateInfoRow(label: String, value: String) {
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

private fun changelogItems(notes: String?): List<String> =
    notes.orEmpty()
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { line ->
            line.replace(Regex("^#{1,6}\\s*"), "")
                .replace(Regex("^[-*+•]\\s+"), "")
                .replace(Regex("^\\d+[.)]\\s+"), "")
                .trim()
        }
        .filter { it.isNotEmpty() }
        .toList()
