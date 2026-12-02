package com.poznote.mobile.ui.main

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.CacheSyncState
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@Composable
fun CacheSyncDialog(
    sync: CacheSyncState,
    onCancelRequest: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPoznotePalette.current

    when {
        sync.completed -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = palette.surfaceAlt,
            titleContentColor = palette.text,
            textContentColor = palette.textSecondary,
            shape = RoundedCornerShape(12.dp),
            icon = {
                Surface(
                    color = palette.success.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = palette.success,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(28.dp),
                    )
                }
            },
            title = {
                Text("Загрузка завершена", fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(
                    "Все данные, включая заметки, папки, вложения, задачи, корзину и напоминания, сохранены в кеш. " +
                        "Автоматическая синхронизация включена.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Хорошо")
                }
            },
        )

        sync.error != null -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = palette.surfaceAlt,
            titleContentColor = palette.text,
            textContentColor = palette.textSecondary,
            shape = RoundedCornerShape(12.dp),
            icon = {
                Surface(
                    color = palette.danger.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Icon(
                        Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = palette.danger,
                        modifier = Modifier
                            .padding(12.dp)
                            .size(28.dp),
                    )
                }
            },
            title = {
                Text("Не удалось синхронизировать данные", fontWeight = FontWeight.SemiBold)
            },
            text = {
                Text(
                    sync.error ?: "Проверьте подключение к серверу и попробуйте снова.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("Закрыть")
                }
            },
        )

        sync.running -> {
            val transition = rememberInfiniteTransition(label = "cache-sync")
            val angle by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1200, easing = LinearEasing),
                ),
                label = "cache-sync-angle",
            )
            val progress = sync.progress.coerceIn(0f, 1f)
            AlertDialog(
                onDismissRequest = {},
                containerColor = palette.surfaceAlt,
                titleContentColor = palette.text,
                textContentColor = palette.textSecondary,
                shape = RoundedCornerShape(12.dp),
                icon = {
                    Surface(
                        color = palette.accentSoft,
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            Icons.Outlined.Sync,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(30.dp)
                                .rotate(angle),
                        )
                    }
                },
                title = {
                    Text("Синхронизация данных", fontWeight = FontWeight.SemiBold)
                },
                text = {
                    Column(Modifier.fillMaxWidth()) {
                        Text(
                            sync.status.ifBlank { "Скачивание заметок" },
                            color = palette.text,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.accent,
                            trackColor = palette.borderLight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "${(progress * 100).toInt()}%",
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.End),
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = onCancelRequest) {
                        Text("Отменить загрузку")
                    }
                },
            )
        }
    }
}
