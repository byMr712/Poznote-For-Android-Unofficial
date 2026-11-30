package com.poznote.mobile.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.ViewKanban
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.Folder
import com.poznote.mobile.data.NoteSummary
import com.poznote.mobile.ui.iconForNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import kotlinx.coroutines.delay

private data class FolderNode(
    val folder: Folder,
    val folders: List<FolderNode>,
    val notes: List<NoteSummary>,
)

@Composable
fun NotesScreen(state: AppUiState, vm: AppViewModel, onOpenGraph: () -> Unit = {}) {
    val palette = LocalPoznotePalette.current
    var workspaceMenu by remember { mutableStateOf(false) }
    var createMenu by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    val expanded = remember(state.workspace) { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            vm.clearSearch()
        } else {
            delay(350)
            vm.search(query)
        }
    }

    val foldersById = state.folders.associateBy { it.id }
    val rootNotes = state.notes.filter { it.folderId == null || !foldersById.containsKey(it.folderId) }
    val favoriteNotes = state.notes.filter { it.isFavorite }
    val recentNotes = state.notes.sortedByDescending { it.updated ?: "" }.take(5)
    val tree = buildTree(state.folders, state.notes)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { workspaceMenu = true }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = state.workspace ?: "Пространство",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${state.notes.size} заметок",
                            color = palette.textSubtle,
                            fontSize = 11.sp,
                        )
                    }
                    Icon(
                        Icons.Outlined.KeyboardArrowDown,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
                DropdownMenu(expanded = workspaceMenu, onDismissRequest = { workspaceMenu = false }) {
                    state.workspaces.forEach { workspace ->
                        DropdownMenuItem(
                            text = { Text(workspace.name, fontWeight = if (workspace.name == state.workspace) FontWeight.SemiBold else FontWeight.Normal) },
                            onClick = {
                                workspaceMenu = false
                                vm.selectWorkspace(workspace.name)
                            },
                            leadingIcon = {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(parseColor(workspace.colorHex) ?: palette.accent),
                                )
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onOpenGraph) {
                Icon(Icons.Outlined.Hub, contentDescription = "Граф заметок", tint = palette.textMuted)
            }
            IconButton(onClick = { searchOpen = !searchOpen; if (!searchOpen) { query = "" } }) {
                Icon(Icons.Outlined.Search, contentDescription = "Поиск", tint = palette.textMuted)
            }
            Box {
                IconButton(onClick = { createMenu = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Создать", tint = palette.accent)
                }
                DropdownMenu(expanded = createMenu, onDismissRequest = { createMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Новая заметка") },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        onClick = { createMenu = false; vm.createNote("note", null) },
                    )
                    DropdownMenuItem(
                        text = { Text("Markdown-заметка") },
                        leadingIcon = { Icon(Icons.Outlined.Code, contentDescription = null) },
                        onClick = { createMenu = false; vm.createNote("markdown", null) },
                    )
                    DropdownMenuItem(
                        text = { Text("Список задач") },
                        leadingIcon = { Icon(Icons.Outlined.Checklist, contentDescription = null) },
                        onClick = { createMenu = false; vm.createNote("tasklist", null) },
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Новая папка") },
                        leadingIcon = { Icon(Icons.Outlined.CreateNewFolder, contentDescription = null) },
                        onClick = { createMenu = false; showFolderDialog = true },
                    )
                }
            }
            IconButton(onClick = { vm.refresh() }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Обновить", tint = palette.textMuted)
            }
        }

        if (searchOpen) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по заметкам…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Очистить")
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            )
        }

        if (state.listError != null && state.notes.isEmpty()) {
            ErrorBanner(state.listError, onRetry = vm::refresh)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
        ) {
            if (state.loading && state.notes.isEmpty()) {
                Column(
                    Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                    Spacer(Modifier.height(10.dp))
                    Text("Загружаю заметки…", color = palette.textMuted, fontSize = 13.sp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
                ) {
                    if (state.searchResults != null) {
                        item {
                            SectionHeader("Результаты поиска", Icons.Outlined.Search, state.searchResults.size)
                        }
                        items(state.searchResults, key = { "search-${it.id}" }) { note ->
                            NoteRow(note, onClick = { vm.openNote(note.id) }, showFolder = true)
                        }
                        if (state.searchResults.isEmpty()) {
                            item { EmptyHint("Ничего не найдено") }
                        }
                    } else {
                        if (favoriteNotes.isNotEmpty()) {
                            item { SectionHeader("Избранное", Icons.Outlined.Star, favoriteNotes.size) }
                            items(favoriteNotes, key = { "fav-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) })
                            }
                        }
                        if (recentNotes.isNotEmpty()) {
                            item { SectionHeader("Недавние", Icons.Outlined.Refresh, null) }
                            items(recentNotes, key = { "recent-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) }, showFolder = true)
                            }
                        }
                        if (tree.isNotEmpty()) {
                            item {
                                Row(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 18.dp, end = 10.dp, top = 16.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "Папки",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textSecondary,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        "${state.folders.size}",
                                        color = palette.textSubtle,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                            tree.forEach { node ->
                                addFolderNode(
                                    node = node,
                                    state = state,
                                    expanded = expanded,
                                    depth = 0,
                                    onOpen = vm::openNote,
                                    onOpenBoard = vm::openBoard,
                                )
                            }
                        }
                        if (rootNotes.isNotEmpty()) {
                            item { SectionHeader("Без папки", Icons.Outlined.Description, rootNotes.size) }
                            items(rootNotes, key = { "root-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) })
                            }
                        }
                        if (state.notes.isEmpty() && state.folders.isEmpty() && !state.loading) {
                            item { EmptyState(onCreate = { vm.createNote("note", null) }) }
                        }
                    }
                }
            }
        }
    }

    if (showFolderDialog) {
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            title = { Text("Новая папка") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Название") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newFolderName.isNotBlank()) {
                            vm.createFolder(newFolderName.trim())
                            newFolderName = ""
                            showFolderDialog = false
                        }
                    },
                ) { Text("Создать") }
            },
            dismissButton = { TextButton(onClick = { showFolderDialog = false }) { Text("Отмена") } },
        )
    }
}

private fun LazyListScope.addFolderNode(
    node: FolderNode,
    state: AppUiState,
    expanded: MutableMap<Int, Boolean>,
    depth: Int,
    onOpen: (Int) -> Unit,
    onOpenBoard: (Int) -> Unit,
) {
    val isExpanded = expanded[node.folder.id] ?: true
    item(key = "folder-${node.folder.id}") {
        FolderRow(
            folder = node.folder,
            depth = depth,
            count = state.counts[node.folder.id] ?: node.notes.size,
            expanded = isExpanded,
            onToggle = { expanded[node.folder.id] = !isExpanded },
            onOpenBoard = { onOpenBoard(node.folder.id) },
        )
    }
    if (isExpanded) {
        node.folders.forEach { child ->
            addFolderNode(child, state, expanded, depth + 1, onOpen, onOpenBoard)
        }
        items(node.notes, key = { "folder-note-${it.id}" }) { note ->
            NoteRow(note, onClick = { onOpen(note.id) }, depth = depth + 1)
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector, count: Int?) {
    val palette = LocalPoznotePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = palette.textSecondary,
            fontWeight = FontWeight.SemiBold,
        )
        if (count != null) {
            Spacer(Modifier.width(7.dp))
            Text("($count)", color = palette.textSubtle, fontSize = 11.sp)
        }
    }
}

@Composable
private fun FolderRow(
    folder: Folder,
    depth: Int,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenBoard: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val folderColor = parseColor(folder.iconColor) ?: palette.textMuted
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (12 + depth * 16).dp, end = 12.dp)
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textSubtle,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(6.dp))
        Icon(
            if (expanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder,
            contentDescription = null,
            tint = folderColor,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            folder.name,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = onOpenBoard,
            modifier = Modifier.size(28.dp),
        ) {
            Icon(
                Icons.Outlined.ViewKanban,
                contentDescription = "Kanban",
                tint = palette.textSubtle,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            count.toString(),
            color = palette.textSubtle,
            fontSize = 11.sp,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(palette.surfaceAlt)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun NoteRow(
    note: NoteSummary,
    onClick: () -> Unit,
    showFolder: Boolean = false,
    depth: Int = 0,
) {
    val palette = LocalPoznotePalette.current
    val icon = iconForNote(note.type, note.icon)
    val iconColor = parseColor(note.iconColor) ?: when (note.type) {
        "markdown" -> Color(0xFFF97316)
        "tasklist" -> Color(0xFF22C55E)
        else -> palette.accent
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (12 + depth * 16).dp, end = 12.dp, top = 1.dp, bottom = 1.dp)
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val noteColor = parseColor(note.colorHex)
        if (noteColor != null) {
            Box(
                Modifier
                    .width(3.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(noteColor),
            )
            Spacer(Modifier.width(5.dp))
        }
        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                note.heading.ifBlank { "Без названия" },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showFolder) {
                Text(
                    listOfNotNull(note.folder?.takeIf { it.isNotBlank() }, note.updated?.take(16))
                        .joinToString(" · "),
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (note.id < 0) {
            Icon(
                Icons.Outlined.CloudOff,
                contentDescription = "Ждёт отправки на сервер",
                tint = palette.warning,
                modifier = Modifier.size(15.dp),
            )
        }
        if (note.isFavorite) {
            Icon(
                Icons.Outlined.Star,
                contentDescription = "В избранном",
                tint = Color(0xFFF472B6),
                modifier = Modifier.size(15.dp),
            )
        }
        Icon(
            Icons.Outlined.MoreVert,
            contentDescription = null,
            tint = palette.textSubtle,
            modifier = Modifier
                .padding(start = 4.dp)
                .size(17.dp),
        )
    }
}

@Composable
private fun EmptyHint(text: String) {
    val palette = LocalPoznotePalette.current
    Text(
        text,
        color = palette.textMuted,
        fontSize = 13.sp,
        modifier = Modifier.padding(horizontal = 22.dp, vertical = 18.dp),
    )
}

@Composable
private fun EmptyState(onCreate: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.Description,
            contentDescription = null,
            tint = palette.textSubtle,
            modifier = Modifier.size(42.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text("Пока нет заметок", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(Modifier.height(4.dp))
        Text(
            "Создай первую заметку — она появится здесь.",
            color = palette.textMuted,
            fontSize = 13.sp,
        )
        Spacer(Modifier.height(14.dp))
        androidx.compose.material3.Button(onClick = onCreate) { Text("Создать заметку") }
    }
}

@Composable
private fun ErrorBanner(message: String, onRetry: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Surface(
        color = palette.danger.copy(alpha = 0.12f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                message,
                color = palette.danger,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onRetry) { Text("Повторить") }
        }
    }
}

private fun buildTree(folders: List<Folder>, notes: List<NoteSummary>): List<FolderNode> {
    val byParent = folders.groupBy { it.parentId }
    fun build(folder: Folder): FolderNode {
        val children = byParent[folder.id].orEmpty().sortedBy { it.name.lowercase() }
        return FolderNode(
            folder = folder,
            folders = children.map { build(it) },
            notes = notes.filter { it.folderId == folder.id }.sortedByDescending { it.updated ?: "" },
        )
    }
    return byParent[null].orEmpty().sortedBy { it.name.lowercase() }.map { build(it) }
}

private fun noteIcon(type: String, icon: String?): ImageVector {
    val name = icon.orEmpty()
    return when {
        name.contains("list") || type == "tasklist" -> Icons.Outlined.Checklist
        name.contains("code") || name.contains("terminal") -> Icons.Outlined.Code
        name.contains("folder") -> Icons.Outlined.Folder
        type == "markdown" -> Icons.Outlined.Code
        else -> Icons.Outlined.Description
    }
}

fun parseColor(value: String?): Color? {
    val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return runCatching {
        if (raw.startsWith("#")) {
            val hex = raw.removePrefix("#")
            val color = when (hex.length) {
                3 -> "#" + hex.map { "$it$it" }.joinToString("")
                6 -> "#$hex"
                8 -> "#${hex.take(6)}"
                else -> return@runCatching null
            }
            Color(android.graphics.Color.parseColor(color))
        } else {
            when (raw.lowercase()) {
                "red" -> Color(0xFFDC2626)
                "orange" -> Color(0xFFF97316)
                "amber" -> Color(0xFFF59E0B)
                "yellow" -> Color(0xFFEAB308)
                "lime" -> Color(0xFF84CC16)
                "green" -> Color(0xFF22C55E)
                "teal" -> Color(0xFF14B8A6)
                "cyan" -> Color(0xFF06B6D4)
                "blue" -> Color(0xFF3B82F6)
                "indigo" -> Color(0xFF6366F1)
                "purple" -> Color(0xFFA855F7)
                "magenta" -> Color(0xFFD946EF)
                "pink" -> Color(0xFFEC4899)
                "brown" -> Color(0xFFA16207)
                "gray" -> Color(0xFF6B7280)
                else -> null
            }
        }
    }.getOrNull()
}
