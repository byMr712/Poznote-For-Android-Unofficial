package com.poznote.mobile.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.data.Folder
import com.poznote.mobile.data.NoteSummary
import com.poznote.mobile.data.Workspace
import com.poznote.mobile.ui.notePaletteColors
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@Composable
fun ManagementTextDialog(
    title: String,
    label: String,
    initial: String = "",
    confirmText: String = "Сохранить",
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = value.isNotBlank(),
            ) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun PaletteColorDialog(
    title: String,
    onDismiss: () -> Unit,
    onPick: (String?) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                val rows = notePaletteColors.chunked(5)
                rows.forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        row.forEach { color ->
                            Box(
                                Modifier
                                    .size(34.dp)
                                    .background(parseColor(color.hex) ?: palette.accent, CircleShape)
                                    .clickable { onPick(color.hex) },
                            )
                        }
                    }
                }
                TextButton(
                    onClick = { onPick(null) },
                    modifier = Modifier.padding(top = 6.dp),
                ) { Text("Без цвета", color = palette.textMuted) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Закрыть") } },
    )
}

@Composable
fun FolderMoveDialog(
    folder: Folder,
    folders: List<Folder>,
    workspaces: List<Workspace>,
    currentWorkspace: String?,
    onDismiss: () -> Unit,
    onMove: (Int?, String?) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val forbidden = remember(folder.id, folders) {
        val result = mutableSetOf<Int>()
        fun walk(id: Int) {
            folders.filter { it.parentId == id }.forEach { child ->
                if (result.add(child.id)) walk(child.id)
            }
        }
        walk(folder.id)
        result
    }
    val candidates = folders.filter { it.id != folder.id && it.id !in forbidden }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Переместить папку") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                item {
                    Text("Внутри «${currentWorkspace ?: ""}»", color = palette.textMuted, fontSize = 11.sp)
                }
                item {
                    MoveTargetRow("Корень пространства", 0, onClick = { onMove(null, currentWorkspace) })
                }
                items(candidates, key = { it.id }) { target ->
                    MoveTargetRow(
                        target.path ?: target.name,
                        0,
                        onClick = { onMove(target.id, currentWorkspace) },
                    )
                }
                if (workspaces.size > 1) {
                    item {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                        Text("В другое пространство", color = palette.textMuted, fontSize = 11.sp)
                    }
                    items(workspaces.filter { it.name != currentWorkspace }, key = { "ws-${it.name}" }) { workspace ->
                        MoveTargetRow(workspace.name, 0, onClick = { onMove(null, workspace.name) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun MoveTargetRow(label: String, depth: Int, onClick: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Text(
        label,
        color = palette.text,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = (8 + depth * 14).dp, top = 9.dp, bottom = 9.dp),
    )
}

@Composable
fun WorkspaceCreateDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, tags: String, color: String?) -> Unit,
) {
    WorkspaceFormDialog(
        title = "Новое пространство",
        initialName = "",
        initialTags = "",
        initialColor = null,
        onDismiss = onDismiss,
        onSave = { name, tags, color -> onCreate(name, tags, color) },
    )
}

@Composable
fun WorkspaceEditDialog(
    workspace: Workspace,
    onDismiss: () -> Unit,
    onSave: (newName: String, tags: String, color: String?) -> Unit,
    onDelete: () -> Unit,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    WorkspaceFormDialog(
        title = "Пространство",
        initialName = workspace.name,
        initialTags = workspace.tags.joinToString(", "),
        initialColor = workspace.color,
        onDismiss = onDismiss,
        onSave = { name, tags, color -> onSave(name, tags, color) },
        extraAction = {
            TextButton(onClick = { confirmDelete = true }) {
                Text("Удалить пространство", color = LocalPoznotePalette.current.danger)
            }
        },
    )
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить пространство?") },
            text = { Text("Папки пространства «${workspace.name}» будут удалены. Заметки не пропадут: сервер перенесёт их в другое пространство.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text("Удалить", color = LocalPoznotePalette.current.danger) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun WorkspaceFormDialog(
    title: String,
    initialName: String,
    initialTags: String,
    initialColor: String?,
    onDismiss: () -> Unit,
    onSave: (name: String, tags: String, color: String?) -> Unit,
    extraAction: (@Composable () -> Unit)? = null,
) {
    val palette = LocalPoznotePalette.current
    var name by remember { mutableStateOf(initialName) }
    var tags by remember { mutableStateOf(initialTags) }
    var color by remember { mutableStateOf(initialColor) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Теги через запятую") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Text("Цвет", color = palette.textMuted, fontSize = 11.sp)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    notePaletteColors.take(10).forEach { item ->
                        Box(
                            Modifier
                                .size(28.dp)
                                .background(parseColor(item.hex) ?: palette.accent, CircleShape)
                                .clickable { color = item.hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (color == item.hex) {
                                Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                TextButton(onClick = { color = null }, modifier = Modifier.padding(top = 4.dp)) {
                    Text("Без цвета", color = palette.textMuted)
                }
                if (extraAction != null) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                    extraAction()
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name.trim(), tags.trim(), color) },
                enabled = name.isNotBlank(),
            ) { Text("Сохранить") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
fun TemplatesDialog(
    templates: List<NoteSummary>,
    loading: Boolean,
    onDismiss: () -> Unit,
    onPick: (NoteSummary) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Из шаблона") },
        text = {
            if (loading) {
                Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                }
            } else if (templates.isEmpty()) {
                Text(
                    "Шаблонов пока нет. Создай заметку в папке или пространстве «Templates» — она появится здесь.",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                )
            } else {
                LazyColumn(Modifier.heightIn(max = 400.dp)) {
                    items(templates, key = { it.id }) { template ->
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onPick(template) }
                                .padding(vertical = 9.dp),
                        ) {
                            Text(template.heading.ifBlank { "Без названия" }, color = palette.text, fontSize = 14.sp)
                            Text(
                                listOfNotNull(template.folder, template.workspace).joinToString(" · "),
                                color = palette.textSubtle,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
