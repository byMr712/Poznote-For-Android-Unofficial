package com.poznote.mobile.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.LabelOff
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.data.NoteSummary
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteContextSheet(
    note: NoteSummary,
    isOffline: Boolean,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onFavorite: () -> Unit,
    onAddTags: () -> Unit,
    onClearTags: () -> Unit,
    onSpeedDial: () -> Unit,
    onOffline: () -> Unit,
    onDuplicate: () -> Unit,
    onShortcut: () -> Unit,
    onMove: () -> Unit,
    onTransfer: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isFavorite = note.isFavorite
    val isSpeedDial = note.tagList.any { it.equals("speed-dial", ignoreCase = true) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = palette.surface,
        contentColor = palette.text,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 10.dp),
        ) {
            NoteContextRow(Icons.Outlined.OpenInNew, "Открыть во вкладке", onClick = onOpen)
            NoteContextRow(Icons.Outlined.Edit, "Переименовать заметку", onClick = onRename)
            NoteContextRow(Icons.Outlined.Share, "Поделиться заметкой", onClick = onShare)
            NoteContextRow(
                if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                if (isFavorite) "Убрать из избранного" else "Добавить в избранное",
                onClick = onFavorite,
            )
            NoteContextRow(Icons.Outlined.Label, "Добавить теги", onClick = onAddTags)
            NoteContextRow(Icons.Outlined.LabelOff, "Удалить теги", onClick = onClearTags)
            NoteContextRow(
                Icons.Outlined.Bolt,
                if (isSpeedDial) "Убрать из быстрого доступа" else "Добавить в быстрый доступ",
                onClick = onSpeedDial,
            )
            NoteContextRow(
                if (isOffline) Icons.Outlined.Cloud else Icons.Outlined.CloudOff,
                if (isOffline) "Больше не хранить офлайн" else "Хранить офлайн",
                onClick = onOffline,
            )
            HorizontalDivider(color = palette.borderLight)
            NoteContextRow(Icons.Outlined.ContentCopy, "Дублировать", onClick = onDuplicate)
            NoteContextRow(Icons.Outlined.Link, "Создать ярлык", onClick = onShortcut)
            NoteContextRow(Icons.Outlined.DriveFileMove, "Переместить заметку", onClick = onMove)
            NoteContextRow(Icons.Outlined.Send, "Отправить на другой аккаунт", onClick = onTransfer)
            NoteContextRow(Icons.Outlined.ContentCopy, "Копировать", hint = "Ctrl+C", onClick = onCopy)
            NoteContextRow(Icons.Outlined.ContentCut, "Вырезать", hint = "Ctrl+X", onClick = onCut)
            HorizontalDivider(color = palette.borderLight)
            NoteContextRow(Icons.Outlined.Archive, "Архивировать заметку", onClick = onArchive)
            NoteContextRow(
                Icons.Outlined.DeleteOutline,
                "Удалить заметку",
                danger = true,
                onClick = onDelete,
            )
            HorizontalDivider(color = palette.borderLight, modifier = Modifier.padding(top = 6.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                Text("Отмена", color = palette.textMuted)
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun NoteContextRow(
    icon: ImageVector,
    label: String,
    hint: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val color = if (danger) palette.danger else palette.text
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) palette.danger else palette.textSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(16.dp))
        Text(
            label,
            color = color,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        if (hint != null) {
            Text(
                hint,
                color = palette.textSubtle,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}
