package com.bymr712.poznote.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bymr712.poznote.AppUiState
import com.bymr712.poznote.AppViewModel
import com.bymr712.poznote.data.Folder
import com.bymr712.poznote.data.NoteSummary
import com.bymr712.poznote.ui.theme.LocalPoznotePalette

@Composable
fun KanbanScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val board = state.folders.firstOrNull { it.id == state.boardFolderId } ?: return
    val columns = state.folders
        .filter { it.parentId == board.id }
        .sortedWith(compareBy({ if (it.displayOrder > 0) it.displayOrder else Int.MAX_VALUE }, { it.name.lowercase() }))
    val rootNotes = state.notes.filter { it.folderId == board.id }
    var showAddColumn by remember { mutableStateOf(false) }
    var newColumnName by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = vm::closeBoard) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад", tint = palette.text)
            }
            Icon(
                Icons.Outlined.Checklist,
                contentDescription = null,
                tint = parseColor(board.iconColor) ?: palette.accent,
                modifier = Modifier.size(21.dp),
            )
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    board.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "Kanban · ${columns.size} колонок",
                    color = palette.textMuted,
                    fontSize = 11.sp,
                )
            }
            IconButton(onClick = vm::refresh) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Обновить", tint = palette.textMuted)
            }
            IconButton(onClick = { showAddColumn = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Добавить колонку", tint = palette.accent)
            }
        }

        Row(
            Modifier
                .fillMaxSize()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (rootNotes.isNotEmpty()) {
                KanbanColumn(
                    title = "Без колонки",
                    notes = rootNotes,
                    columns = columns,
                    rootFolderId = board.id,
                    onOpen = vm::openNote,
                    onCreate = { vm.createNote("note", board.id) },
                    onMove = { noteId, folderId -> vm.moveNote(noteId, folderId) },
                )
            }
            columns.forEach { column ->
                KanbanColumn(
                    title = column.name,
                    notes = state.notes.filter { it.folderId == column.id },
                    columns = columns,
                    rootFolderId = board.id,
                    onOpen = vm::openNote,
                    onCreate = { vm.createNote("note", column.id) },
                    onMove = { noteId, folderId -> vm.moveNote(noteId, folderId) },
                )
            }
            if (columns.isEmpty()) {
                Column(
                    Modifier
                        .width(270.dp)
                        .fillMaxHeight()
                        .padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "В этой папке ещё нет колонок.",
                        color = palette.textMuted,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { showAddColumn = true }) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Добавить колонку")
                    }
                }
            }
        }
    }

    if (showAddColumn) {
        AlertDialog(
            onDismissRequest = { showAddColumn = false },
            title = { Text("Новая колонка") },
            text = {
                OutlinedTextField(
                    value = newColumnName,
                    onValueChange = { newColumnName = it },
                    label = { Text("Название") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newColumnName.isNotBlank()) {
                        vm.createFolder(newColumnName.trim(), parentId = board.id)
                        newColumnName = ""
                        showAddColumn = false
                    }
                }) { Text("Создать") }
            },
            dismissButton = { TextButton(onClick = { showAddColumn = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun KanbanColumn(
    title: String,
    notes: List<NoteSummary>,
    columns: List<Folder>,
    rootFolderId: Int,
    onOpen: (Int) -> Unit,
    onCreate: () -> Unit,
    onMove: (Int, Int?) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Column(
        Modifier
            .width(272.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.surfaceAlt)
            .padding(8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text("${notes.size}", color = palette.textSubtle, fontSize = 11.sp)
            IconButton(onClick = onCreate, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Outlined.Add, contentDescription = "Новая заметка", tint = palette.accent, modifier = Modifier.size(17.dp))
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp),
        ) {
            items(notes, key = { it.id }) { note ->
                KanbanCard(note, columns, rootFolderId, onOpen, onMove)
            }
            if (notes.isEmpty()) {
                item {
                    Text(
                        "Пусто",
                        color = palette.textSubtle,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun KanbanCard(
    note: NoteSummary,
    columns: List<Folder>,
    rootFolderId: Int,
    onOpen: (Int) -> Unit,
    onMove: (Int, Int?) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    var menu by remember { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surface),
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen(note.id) },
    ) {
        Column(Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (note.type == "tasklist") Icons.Outlined.Checklist else Icons.Outlined.Description,
                    contentDescription = null,
                    tint = parseColor(note.iconColor) ?: palette.accent,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    note.heading.ifBlank { "Без названия" },
                    color = palette.text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = null, tint = palette.textSubtle, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Открыть") },
                            onClick = { menu = false; onOpen(note.id) },
                        )
                        DropdownMenuItem(
                            text = { Text("Переместить в…") },
                            onClick = { menu = false },
                            enabled = false,
                        )
                        columns.filter { it.id != note.folderId }.forEach { column ->
                            DropdownMenuItem(
                                text = { Text(column.name) },
                                onClick = {
                                    menu = false
                                    onMove(note.id, column.id)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Без колонки") },
                            onClick = {
                                menu = false
                                onMove(note.id, rootFolderId)
                            },
                        )
                    }
                }
            }
            if (note.tags.isNotBlank()) {
                Text(
                    note.tagList.joinToString(" · ") { "#$it" },
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp, end = 6.dp),
                )
            }
            Text(
                note.updated?.take(16).orEmpty(),
                color = palette.textSubtle,
                fontSize = 9.sp,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}
