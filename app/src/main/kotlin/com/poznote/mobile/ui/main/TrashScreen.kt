package com.poznote.mobile.ui.main

import com.poznote.mobile.i18n.I18n

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.components.AppTextButton as TextButton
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
import com.poznote.mobile.ui.components.AppConfirmDialog
import com.poznote.mobile.ui.components.AppEmptyState
import com.poznote.mobile.ui.components.AppScreenHeader
import com.poznote.mobile.ui.components.AppSearchField
import com.poznote.mobile.ui.iconForNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.DiaryDates
import com.poznote.mobile.util.Plurals

@Composable
fun TrashScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var confirmEmpty by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val visibleTrash = remember(state.trash, query) {
        if (query.isBlank()) {
            state.trash
        } else {
            state.trash.filter { note ->
                note.heading.contains(query.trim(), ignoreCase = true) ||
                    note.folder?.contains(query.trim(), ignoreCase = true) == true
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        AppScreenHeader(
            title = "Корзина",
            subtitle = Plurals.notes(state.trash.size),
            actions = {
                if (state.trash.isNotEmpty()) {
                    TextButton(onClick = { confirmEmpty = true }) {
                        Text("Очистить", color = palette.danger)
                    }
                }
            },
        )

        AppSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Поиск по корзине...",
        )

        if (state.trash.isEmpty()) {
            AppEmptyState(
                title = "Корзина пуста",
                text = "Удалённые заметки можно восстановить здесь.",
                icon = Icons.Outlined.DeleteOutline,
            )
        } else if (visibleTrash.isEmpty()) {
            AppEmptyState(
                title = "Ничего не найдено",
                text = "По этому запросу заметок в корзине нет.",
                icon = Icons.Outlined.Search,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(visibleTrash, key = { it.id }) { note ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 1.dp, bottom = 1.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .padding(vertical = 8.dp, horizontal = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            iconForNote(note.type, note.icon),
                            contentDescription = null,
                            tint = palette.icon,
                            modifier = Modifier.size(19.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                note.heading.ifBlank { "Без названия" },
                                style = MaterialTheme.typography.bodyMedium,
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
        AppConfirmDialog(
            title = "Очистить корзину?",
            text = "Все заметки в корзине будут удалены навсегда. Это действие нельзя отменить.",
            confirmText = "Удалить",
            danger = true,
            onConfirm = {
                confirmEmpty = false
                vm.emptyTrash()
            },
            onDismiss = { confirmEmpty = false },
        )
    }
}
