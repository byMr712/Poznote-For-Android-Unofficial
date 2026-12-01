package com.poznote.mobile.ui.main

import com.poznote.mobile.i18n.I18n

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.DiaryDates

@Composable
fun TrashScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var confirmEmpty by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Корзина", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${state.trash.size} заметок",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                )
            }
            if (state.trash.isNotEmpty()) {
                TextButton(onClick = { confirmEmpty = true }) {
                    Text("Очистить", color = palette.danger)
                }
            }
        }

        if (state.trash.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = palette.textSubtle,
                    modifier = Modifier.size(42.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text("Корзина пуста", color = palette.text, fontWeight = FontWeight.SemiBold)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(state.trash, key = { it.id }) { note ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Outlined.Description,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                note.heading.ifBlank { "Без названия" },
                                color = palette.text,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                listOfNotNull(note.folder, DiaryDates.displayDateTime(note.updated)).joinToString(" · "),
                                color = palette.textSubtle,
                                fontSize = 10.sp,
                            )
                        }
                        IconButton(onClick = { vm.restoreTrashNote(note.id) }) {
                            Icon(Icons.Outlined.Restore, contentDescription = I18n.translate("Восстановить"), tint = palette.success)
                        }
                        IconButton(onClick = { vm.deleteTrashNote(note.id) }) {
                            Icon(Icons.Outlined.DeleteForever, contentDescription = I18n.translate("Удалить навсегда"), tint = palette.danger)
                        }
                    }
                }
            }
        }
    }

    if (confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("Очистить корзину?") },
            text = { Text("Все заметки в корзине будут удалены навсегда. Это действие нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmEmpty = false
                    vm.emptyTrash()
                }) { Text("Удалить", color = palette.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text("Отмена") } },
        )
    }
}
