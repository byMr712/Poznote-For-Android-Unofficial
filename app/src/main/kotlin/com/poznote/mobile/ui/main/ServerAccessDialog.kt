package com.poznote.mobile.ui.main

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import com.poznote.mobile.ui.components.AppTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette

/** Shared "server unreachable" dialog for Settings and every server tool. */
@Composable
fun ServerAccessDialog(onDismiss: () -> Unit) {
    val palette = LocalPoznotePalette.current
    AlertDialog(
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
                    Icons.Outlined.WifiOff,
                    contentDescription = null,
                    tint = palette.danger,
                    modifier = Modifier
                        .padding(12.dp)
                        .size(28.dp),
                )
            }
        },
        title = {
            Text(
                "Нет доступа к серверу",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Text(
                "Серверные инструменты недоступны без подключения к серверу. " +
                    "Проверьте сеть и попробуйте снова.",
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
}
