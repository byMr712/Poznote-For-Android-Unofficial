package com.poznote.mobile.ui.main

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.core.content.FileProvider
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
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
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sort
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
import com.poznote.mobile.i18n.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.MainActivity
import com.poznote.mobile.R
import com.poznote.mobile.data.Folder
import com.poznote.mobile.data.LOCAL_ACCOUNT_SERVER
import com.poznote.mobile.data.NoteSummary
import com.poznote.mobile.data.Workspace
import com.poznote.mobile.ui.iconForFolder
import com.poznote.mobile.ui.iconForNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.NoteColors
import com.poznote.mobile.util.DiaryDates
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private data class FolderNode(
    val folder: Folder,
    val folders: List<FolderNode>,
    val notes: List<NoteSummary>,
)

private enum class FolderAction {
    RENAME, SUBFOLDER, MOVE, MOVE_FILES, DUPLICATE, ICON, COLOR, SHARE, TRANSFER, EXPORT, OFFLINE, UP, DOWN, PIN, FAVORITE, ARCHIVE, EMPTY, DELETE,
}

enum class NotesLanding {
    TOP,
    FAVORITES,
    FOLDERS,
}

private data class FolderActionRequest(
    val folder: Folder,
    val action: FolderAction,
)

private sealed class TransferTarget {
    abstract val kind: String
    abstract val id: Int
    abstract val title: String

    data class NoteTarget(val note: NoteSummary) : TransferTarget() {
        override val kind: String = "note"
        override val id: Int = note.id
        override val title: String = note.heading.ifBlank { "Без названия" }
    }

    data class FolderTarget(val folder: Folder) : TransferTarget() {
        override val kind: String = "folder"
        override val id: Int = folder.id
        override val title: String = folder.name
    }
}

private val noteSortOptions = listOf(
    "updated_desc" to "По изменению",
    "created_desc" to "По созданию",
    "heading_asc" to "По имени",
    "type_asc" to "По типу",
    "manual" to "Вручную",
)

@Composable
fun NotesScreen(
    state: AppUiState,
    vm: AppViewModel,
    landing: NotesLanding = NotesLanding.TOP,
    onShowAll: () -> Unit = {},
    onOpenGraph: () -> Unit = {},
) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current
    var workspaceMenu by remember { mutableStateOf(false) }
    var createMenu by remember { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    BackHandler(enabled = searchOpen || landing != NotesLanding.TOP) {
        if (searchOpen) {
            searchOpen = false
            query = ""
        } else {
            onShowAll()
        }
    }
    var showFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var sortMenu by remember { mutableStateOf(false) }
    var folderRequest by remember { mutableStateOf<FolderActionRequest?>(null) }
    var workspaceCreate by remember { mutableStateOf(false) }
    var workspaceEdit by remember { mutableStateOf<Workspace?>(null) }
    var noteMenu by remember { mutableStateOf<NoteSummary?>(null) }
    var contextNote by remember { mutableStateOf<NoteSummary?>(null) }
    var moveTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var renameTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var cutTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var trashTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var tagsTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var tagsDraft by remember { mutableStateOf("") }
    var clearTagsTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var transferTarget by remember { mutableStateOf<TransferTarget?>(null) }
    val clipboard = remember {
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    }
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
    val pinnedNotes = state.notes.filter { it.pinned == 1 }
    val recentNotes = state.notes.sortedByDescending { it.updated ?: "" }.take(5)
    val tree = buildTree(state.folders, state.notes)
    val currentWorkspace = state.workspaces.firstOrNull { it.name == state.workspace }
    val onNoteLongPress: (NoteSummary) -> Unit = { contextNote = it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.surfaceAlt),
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
                                        .background(parseColor(workspace.colorHex, palette.isDark) ?: palette.accent),
                                )
                            },
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Новое пространство") },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        onClick = {
                            workspaceMenu = false
                            workspaceCreate = true
                        },
                    )
                    if (currentWorkspace != null) {
                        DropdownMenuItem(
                            text = { Text("Настройки пространства") },
                            leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                            onClick = {
                                workspaceMenu = false
                                workspaceEdit = currentWorkspace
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
                IconButton(onClick = { sortMenu = true }) {
                    Icon(Icons.Outlined.Sort, contentDescription = "Сортировка", tint = palette.textMuted)
                }
                DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    noteSortOptions.forEach { (mode, label) ->
                        DropdownMenuItem(
                            text = { Text(label, fontWeight = if (mode == state.sortMode) FontWeight.SemiBold else FontWeight.Normal) },
                            onClick = {
                                sortMenu = false
                                vm.setSortMode(mode)
                            },
                        )
                    }
                }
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
                    DropdownMenuItem(
                        text = { Text("Из шаблона") },
                        leadingIcon = { Icon(Icons.Outlined.Description, contentDescription = null) },
                        onClick = { createMenu = false; vm.openTemplates() },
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

        if (landing != NotesLanding.TOP) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (landing == NotesLanding.FAVORITES) "Избранное" else "Папки",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    (if (landing == NotesLanding.FAVORITES) favoriteNotes.size else state.folders.size).toString(),
                    color = palette.textSubtle,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onShowAll) { Text("Все заметки") }
            }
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
                    if (state.searchResults != null && landing == NotesLanding.TOP) {
                        item {
                            SectionHeader("Результаты поиска", Icons.Outlined.Search, state.searchResults.size)
                        }
                        items(state.searchResults, key = { "search-${it.id}" }) { note ->
                            NoteRow(note, onClick = { vm.openNote(note.id) }, showFolder = true, onMenu = { noteMenu = note }, onLongClick = { onNoteLongPress(note) })
                        }
                        if (state.searchResults.isEmpty()) {
                            item { EmptyHint("Ничего не найдено") }
                        }
                    } else {
                        if (landing == NotesLanding.TOP && pinnedNotes.isNotEmpty()) {
                            item { SectionHeader("Закреплённые", Icons.Outlined.PushPin, pinnedNotes.size) }
                            items(pinnedNotes, key = { "pin-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) }, showFolder = true, onMenu = { noteMenu = note }, onLongClick = { onNoteLongPress(note) })
                            }
                        }
                        if (landing == NotesLanding.TOP && favoriteNotes.isNotEmpty()) {
                            item { SectionHeader("Избранное", Icons.Outlined.Star, favoriteNotes.size) }
                            items(favoriteNotes, key = { "fav-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) }, onMenu = { noteMenu = note }, onLongClick = { onNoteLongPress(note) })
                            }
                        }
                        if (landing == NotesLanding.TOP && recentNotes.isNotEmpty()) {
                            item { SectionHeader("Недавние", Icons.Outlined.Refresh, null) }
                            items(recentNotes, key = { "recent-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) }, showFolder = true, onMenu = { noteMenu = note }, onLongClick = { onNoteLongPress(note) })
                            }
                        }
                        if (landing == NotesLanding.FAVORITES) {
                            if (favoriteNotes.isEmpty()) {
                                item { EmptyHint("Нет избранных заметок") }
                            } else {
                                items(favoriteNotes, key = { "fav-${it.id}" }) { note ->
                                    NoteRow(note, onClick = { vm.openNote(note.id) }, onMenu = { noteMenu = note }, onLongClick = { onNoteLongPress(note) })
                                }
                            }
                        }
                        if (landing != NotesLanding.FAVORITES && tree.isNotEmpty()) {
                            if (landing == NotesLanding.TOP) {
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
                            }
                            tree.forEach { node ->
                                addFolderNode(
                                    node = node,
                                    state = state,
                                    expanded = expanded,
                                    depth = 0,
                                    onOpen = vm::openNote,
                                    onOpenBoard = vm::openBoard,
                                    onFolderAction = { folder, action ->
                                        when (action) {
                                            FolderAction.PIN -> vm.setFolderPinned(folder, folder.id !in state.pinnedFolders)
                                            FolderAction.FAVORITE -> vm.setFolderFavorite(folder, folder.id !in state.favoriteFolders)
                                            FolderAction.UP -> vm.moveFolderInOrder(folder, true)
                                            FolderAction.DOWN -> vm.moveFolderInOrder(folder, false)
                                            FolderAction.TRANSFER -> transferTarget = TransferTarget.FolderTarget(folder)
                                            else -> folderRequest = FolderActionRequest(folder, action)
                                        }
                                    },
                                    onNoteMenu = { noteMenu = it },
                                    onNoteLongPress = onNoteLongPress,
                                    onTreeState = { id, open -> vm.setFolderTreeState(id, open) },
                                )
                            }
                        } else if (landing == NotesLanding.FOLDERS) {
                            item { EmptyHint("Папок пока нет") }
                        }
                        if (landing == NotesLanding.TOP && rootNotes.isNotEmpty()) {
                            item { SectionHeader("Без папки", Icons.Outlined.Description, rootNotes.size) }
                            items(rootNotes, key = { "root-${it.id}" }) { note ->
                                NoteRow(note, onClick = { vm.openNote(note.id) }, onMenu = { noteMenu = note }, onLongClick = { onNoteLongPress(note) })
                            }
                        }
                        if (landing == NotesLanding.TOP && state.notes.isEmpty() && state.folders.isEmpty() && !state.loading) {
                            item { EmptyState(onCreate = { vm.createNote("note", null) }) }
                        }
                    }
                }
            }
        }
    }

    val copyToClipboard: (String) -> Unit = { text ->
        clipboard.setPrimaryClip(ClipData.newPlainText("Poznote", text))
        Toast.makeText(context, "Скопировано", Toast.LENGTH_SHORT).show()
    }

    contextNote?.let { note ->
        NoteContextSheet(
            note = note,
            isOffline = note.id in state.offlineNoteIds,
            localMode = state.localMode,
            onDismiss = { contextNote = null },
            onOpen = {
                contextNote = null
                vm.openNote(note.id)
            },
            onRename = {
                renameDraft = note.heading
                renameTarget = note
                contextNote = null
            },
            onShare = {
                contextNote = null
                val server = state.session?.server
                val workspace = note.workspace ?: state.workspace.orEmpty()
                val link = server?.let {
                    "${it.trimEnd('/')}/index.php?workspace=${Uri.encode(workspace)}&note=${note.id}"
                }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, note.heading)
                    putExtra(
                        Intent.EXTRA_TEXT,
                        listOf(note.heading, link.orEmpty()).filter { it.isNotBlank() }.joinToString("\n"),
                    )
                }
                context.startActivity(Intent.createChooser(intent, "Поделиться заметкой"))
            },
            onFavorite = {
                vm.setNoteFavorite(note, !note.isFavorite)
                contextNote = null
            },
            onAddTags = {
                tagsDraft = note.tagList.joinToString(", ")
                tagsTarget = note
                contextNote = null
            },
            onClearTags = {
                clearTagsTarget = note
                contextNote = null
            },
            onSpeedDial = {
                vm.toggleSpeedDial(note)
                contextNote = null
            },
            onOffline = {
                vm.setNoteOffline(note.id, note.id !in state.offlineNoteIds)
                contextNote = null
            },
            onDuplicate = {
                vm.duplicateNote(note.id)
                contextNote = null
            },
            onShortcut = {
                createNoteShortcut(context, note)
                contextNote = null
            },
            onMove = {
                moveTarget = note
                contextNote = null
            },
            onTransfer = {
                transferTarget = TransferTarget.NoteTarget(note)
                contextNote = null
            },
            onCopy = {
                vm.copyNoteText(note) { text ->
                    if (text.isNullOrBlank()) {
                        Toast.makeText(context, "Не удалось скопировать заметку", Toast.LENGTH_SHORT).show()
                    } else {
                        copyToClipboard(text)
                    }
                }
                contextNote = null
            },
            onCut = {
                cutTarget = note
                contextNote = null
            },
            onArchive = {
                vm.archiveNote(note.id)
                contextNote = null
            },
            onDelete = {
                trashTarget = note
                contextNote = null
            },
        )
    }

    renameTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Переименовать заметку") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = renameDraft.trim()
                    if (name.isNotBlank()) vm.renameNote(note.id, name)
                    renameTarget = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Отмена") }
            },
        )
    }

    moveTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { moveTarget = null },
            title = { Text("Переместить заметку") },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    MoveNoteRow("Без папки", note.folderId == null) {
                        vm.moveNote(note.id, null)
                        moveTarget = null
                    }
                    state.folders.forEach { folder ->
                        MoveNoteRow(folder.name, note.folderId == folder.id) {
                            vm.moveNote(note.id, folder.id)
                            moveTarget = null
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { moveTarget = null }) { Text("Отмена") }
            },
        )
    }

    tagsTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { tagsTarget = null },
            title = { Text("Добавить теги") },
            text = {
                OutlinedTextField(
                    value = tagsDraft,
                    onValueChange = { tagsDraft = it },
                    label = { Text("Теги") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setNoteTags(note.id, tagsDraft)
                    tagsTarget = null
                }) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { tagsTarget = null }) { Text("Отмена") }
            },
        )
    }

    clearTagsTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { clearTagsTarget = null },
            title = { Text("Очистить теги?") },
            text = { Text("Все теги будут удалены из заметки.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.setNoteTags(note.id, "")
                    clearTagsTarget = null
                }) { Text("Удалить", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { clearTagsTarget = null }) { Text("Отмена") }
            },
        )
    }

    cutTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { cutTarget = null },
            title = { Text("Вырезать заметку?") },
            text = { Text("Текст будет скопирован, а заметка переместится в корзину.") },
            confirmButton = {
                TextButton(onClick = {
                    cutTarget = null
                    vm.copyNoteText(note) { text ->
                        if (text.isNullOrBlank()) {
                            Toast.makeText(context, "Не удалось скопировать заметку", Toast.LENGTH_SHORT).show()
                        } else {
                            copyToClipboard(text)
                            vm.deleteNote(note.id)
                        }
                    }
                }) { Text("Вырезать") }
            },
            dismissButton = {
                TextButton(onClick = { cutTarget = null }) { Text("Отмена") }
            },
        )
    }

    trashTarget?.let { note ->
        AlertDialog(
            onDismissRequest = { trashTarget = null },
            title = { Text("Удалить заметку?") },
            text = { Text("Заметка переместится в корзину.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteNote(note.id)
                    trashTarget = null
                }) { Text("Удалить", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { trashTarget = null }) { Text("Отмена") }
            },
        )
    }

    transferTarget?.let { target ->
        val currentAccountKey = if (state.localMode) {
            LOCAL_ACCOUNT_SERVER
        } else {
            state.session?.let { "${it.server}|${it.username}" }
        }
        TransferDialog(
            vm = vm,
            kind = target.kind,
            itemId = target.id,
            itemTitle = target.title,
            isAdmin = state.transferAdmin,
            profiles = state.transferProfiles,
            loading = state.transferLoading,
            sending = state.transferSending,
            result = state.transferResult,
            error = state.transferError,
            accounts = state.accounts.filter { it.key != currentAccountKey },
            serverAvailable = !state.localMode,
            onSendToAccount = { account -> vm.transferNoteToSavedAccount(target.id, account) },
            onDismiss = {
                transferTarget = null
                vm.cancelTransfer()
            },
        )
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

    if (workspaceCreate) {
        WorkspaceCreateDialog(
            onDismiss = { workspaceCreate = false },
            onCreate = { name, tags, color ->
                workspaceCreate = false
                vm.createWorkspace(name, tags, color)
            },
        )
    }

    workspaceEdit?.let { workspace ->
        WorkspaceEditDialog(
            workspace = workspace,
            onDismiss = { workspaceEdit = null },
            onSave = { name, tags, color ->
                vm.updateWorkspace(
                    oldName = workspace.name,
                    newName = name.takeIf { it != workspace.name },
                    tags = tags,
                    color = color,
                    clearColor = color == null,
                    onDone = { workspaceEdit = null },
                )
            },
            onDelete = {
                vm.deleteWorkspace(workspace.name) { workspaceEdit = null }
            },
        )
    }

    if (state.templatesOpen) {
        TemplatesDialog(
            templates = state.templates,
            loading = state.templatesLoading,
            error = state.templatesError,
            onDismiss = vm::closeTemplates,
            onPick = { template -> vm.createFromTemplate(template, null) },
        )
    }

    noteMenu?.let { note ->
        NoteActionsDialog(
            note = note,
            onDismiss = { noteMenu = null },
            onOpen = { noteMenu = null; vm.openNote(note.id) },
            onPin = { noteMenu = null; vm.setNotePinned(note.id, note.pinned != 1) },
            onMoveUp = { noteMenu = null; vm.moveNoteInOrder(note, true) },
            onMoveDown = { noteMenu = null; vm.moveNoteInOrder(note, false) },
            onArchive = { noteMenu = null; vm.archiveNote(note.id) },
            onDelete = { noteMenu = null; vm.deleteNote(note.id) },
        )
    }

    folderRequest?.let { request ->
        val folder = request.folder
        when (request.action) {
            FolderAction.RENAME -> ManagementTextDialog(
                title = "Переименовать папку",
                label = "Название",
                initial = folder.name,
                onDismiss = { folderRequest = null },
                onConfirm = { name ->
                    folderRequest = null
                    if (name.isNotBlank()) vm.renameFolder(folder, name)
                },
            )
            FolderAction.SUBFOLDER -> ManagementTextDialog(
                title = "Новая подпапка",
                label = "Название",
                onDismiss = { folderRequest = null },
                onConfirm = { name ->
                    folderRequest = null
                    if (name.isNotBlank()) vm.createSubfolder(folder, name)
                },
            )
            FolderAction.MOVE -> FolderMoveDialog(
                folder = folder,
                folders = state.folders,
                workspaces = state.workspaces,
                currentWorkspace = state.workspace,
                onDismiss = { folderRequest = null },
                onMove = { parentId, workspace ->
                    folderRequest = null
                    vm.moveFolder(folder, parentId, workspace)
                },
            )
            FolderAction.MOVE_FILES -> FolderFilesMoveDialog(
                folder = folder,
                folders = state.folders,
                onDismiss = { folderRequest = null },
                onMove = { targetId ->
                    folderRequest = null
                    vm.moveFolderFiles(folder, targetId)
                },
            )
            FolderAction.DUPLICATE -> ConfirmDialog(
                title = "Дублировать папку?",
                text = "Будет создана копия папки «${folder.name}» со всеми заметками и подпапками.",
                confirmText = "Дублировать",
                onDismiss = { folderRequest = null },
                onConfirm = {
                    folderRequest = null
                    vm.duplicateFolder(folder)
                },
            )
            FolderAction.ICON -> FolderIconDialog(
                initial = folder.icon,
                onDismiss = { folderRequest = null },
                onPick = { icon ->
                    folderRequest = null
                    vm.setFolderIcon(folder, icon)
                },
            )
            FolderAction.SHARE -> FolderShareDialog(
                folder = folder,
                state = state,
                vm = vm,
                onDismiss = {
                    folderRequest = null
                    vm.clearFolderShare()
                },
            )
            FolderAction.EXPORT -> {
                folderRequest = null
                val file = File(
                    context.cacheDir,
                    "exports/folder-${folder.id}-${System.currentTimeMillis()}.zip",
                )
                vm.exportFolder(folder.id, file) { exported ->
                    if (exported != null) shareFolderFile(context, exported)
                }
            }
            FolderAction.OFFLINE -> {
                folderRequest = null
                vm.setFolderOffline(folder, folder.id !in state.offlineFolderIds)
            }
            FolderAction.COLOR -> PaletteColorDialog(
                title = "Цвет папки",
                onDismiss = { folderRequest = null },
                onPick = { color ->
                    folderRequest = null
                    vm.setFolderColor(folder, color)
                },
            )
            FolderAction.ARCHIVE -> ConfirmDialog(
                title = "В архив?",
                text = "Папка «${folder.name}» вместе с подпапками и заметками будет перемещена в пространство Archives.",
                confirmText = "В архив",
                onDismiss = { folderRequest = null },
                onConfirm = {
                    folderRequest = null
                    vm.archiveFolder(folder)
                },
            )
            FolderAction.EMPTY -> ConfirmDialog(
                title = "Очистить папку?",
                text = "Все заметки внутри «${folder.name}» будут перемещены в корзину. Подпапки останутся.",
                confirmText = "Очистить",
                danger = true,
                onDismiss = { folderRequest = null },
                onConfirm = {
                    folderRequest = null
                    vm.emptyFolder(folder)
                },
            )
            FolderAction.DELETE -> ConfirmDialog(
                title = "Удалить папку?",
                text = "Папка «${folder.name}» и её подпапки будут удалены. Заметки попадут в корзину.",
                confirmText = "Удалить",
                danger = true,
                onDismiss = { folderRequest = null },
                onConfirm = {
                    folderRequest = null
                    vm.deleteFolder(folder)
                },
            )
            else -> Unit
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    danger: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmText, color = if (danger) palette.danger else palette.accent)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun NoteActionsDialog(
    note: NoteSummary,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onPin: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(note.heading.ifBlank { "Без названия" }) },
        text = {
            Column {
                NoteActionRow("Открыть", palette.text, onOpen)
                NoteActionRow(if (note.pinned == 1) "Открепить" else "Закрепить", palette.text, onPin)
                NoteActionRow("Выше в списке", palette.text, onMoveUp)
                NoteActionRow("Ниже в списке", palette.text, onMoveDown)
                NoteActionRow("В архив", palette.text, onArchive)
                NoteActionRow("Удалить", palette.danger, onDelete)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun NoteActionRow(label: String, color: Color, onClick: () -> Unit) {
    Text(
        label,
        color = color,
        fontSize = 14.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
    )
}

private fun LazyListScope.addFolderNode(
    node: FolderNode,
    state: AppUiState,
    expanded: MutableMap<Int, Boolean>,
    depth: Int,
    onOpen: (Int) -> Unit,
    onOpenBoard: (Int) -> Unit,
    onFolderAction: (Folder, FolderAction) -> Unit,
    onNoteMenu: (NoteSummary) -> Unit,
    onNoteLongPress: (NoteSummary) -> Unit,
    onTreeState: (Int, Boolean) -> Unit,
) {
    val isExpanded = expanded[node.folder.id] ?: true
    item(key = "folder-${node.folder.id}") {
        FolderRow(
            folder = node.folder,
            depth = depth,
            count = state.counts[node.folder.id] ?: node.notes.size,
            expanded = isExpanded,
            pinned = node.folder.id in state.pinnedFolders,
            favorite = node.folder.id in state.favoriteFolders,
            offline = node.folder.id in state.offlineFolderIds,
            localMode = state.localMode,
            onToggle = {
                val next = !isExpanded
                expanded[node.folder.id] = next
                onTreeState(node.folder.id, next)
            },
            onOpenBoard = { onOpenBoard(node.folder.id) },
            onAction = { action -> onFolderAction(node.folder, action) },
        )
    }
    if (isExpanded) {
        node.folders.forEach { child ->
            addFolderNode(child, state, expanded, depth + 1, onOpen, onOpenBoard, onFolderAction, onNoteMenu, onNoteLongPress, onTreeState)
        }
        items(node.notes, key = { "folder-note-${it.id}" }) { note ->
            NoteRow(note, onClick = { onOpen(note.id) }, depth = depth + 1, onMenu = { onNoteMenu(note) }, onLongClick = { onNoteLongPress(note) })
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
        Icon(icon, contentDescription = null, tint = palette.icon, modifier = Modifier.size(17.dp))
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
    pinned: Boolean,
    favorite: Boolean,
    offline: Boolean,
    localMode: Boolean,
    onToggle: () -> Unit,
    onOpenBoard: () -> Unit,
    onAction: (FolderAction) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val folderColor = parseColor(folder.colorHex ?: folder.iconColor, palette.isDark) ?: palette.icon
    var menuOpen by remember { mutableStateOf(false) }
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
            if (folder.icon.isNullOrBlank()) {
                if (expanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder
            } else {
                iconForFolder(folder.icon)
            },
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
        if (pinned) {
            Icon(Icons.Outlined.PushPin, contentDescription = "Закреплена", tint = palette.accent, modifier = Modifier.size(13.dp))
        }
        if (favorite) {
            Icon(Icons.Outlined.Star, contentDescription = "В избранном", tint = palette.accent, modifier = Modifier.size(13.dp))
        }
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
                .background(palette.surfaceSunken)
                .padding(horizontal = 6.dp, vertical = 2.dp),
        )
        Box {
            IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Outlined.MoreVert, contentDescription = "Действия с папкой", tint = palette.textMuted, modifier = Modifier.size(17.dp))
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Переименовать") },
                    onClick = { menuOpen = false; onAction(FolderAction.RENAME) },
                )
                DropdownMenuItem(
                    text = { Text("Новая подпапка") },
                    onClick = { menuOpen = false; onAction(FolderAction.SUBFOLDER) },
                )
                DropdownMenuItem(
                    text = { Text("Переместить") },
                    onClick = { menuOpen = false; onAction(FolderAction.MOVE) },
                )
                DropdownMenuItem(
                    text = { Text("Переместить заметки") },
                    onClick = { menuOpen = false; onAction(FolderAction.MOVE_FILES) },
                )
                DropdownMenuItem(
                    text = { Text("Дублировать") },
                    onClick = { menuOpen = false; onAction(FolderAction.DUPLICATE) },
                )
                DropdownMenuItem(
                    text = { Text("Иконка") },
                    onClick = { menuOpen = false; onAction(FolderAction.ICON) },
                )
                DropdownMenuItem(
                    text = { Text("Цвет") },
                    onClick = { menuOpen = false; onAction(FolderAction.COLOR) },
                )
                if (!localMode) {
                    DropdownMenuItem(
                        text = { Text("Публичная ссылка") },
                        onClick = { menuOpen = false; onAction(FolderAction.SHARE) },
                    )
                    DropdownMenuItem(
                        text = { Text("Отправить на другой аккаунт") },
                        onClick = { menuOpen = false; onAction(FolderAction.TRANSFER) },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Экспорт ZIP") },
                    onClick = { menuOpen = false; onAction(FolderAction.EXPORT) },
                )
                if (!localMode) {
                    DropdownMenuItem(
                        text = { Text(if (offline) "Убрать из офлайна" else "Хранить офлайн") },
                        onClick = { menuOpen = false; onAction(FolderAction.OFFLINE) },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Выше в списке") },
                    onClick = { menuOpen = false; onAction(FolderAction.UP) },
                )
                DropdownMenuItem(
                    text = { Text("Ниже в списке") },
                    onClick = { menuOpen = false; onAction(FolderAction.DOWN) },
                )
                DropdownMenuItem(
                    text = { Text(if (pinned) "Открепить" else "Закрепить") },
                    onClick = { menuOpen = false; onAction(FolderAction.PIN) },
                )
                DropdownMenuItem(
                    text = { Text(if (favorite) "Убрать из избранного" else "В избранное") },
                    onClick = { menuOpen = false; onAction(FolderAction.FAVORITE) },
                )
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("В архив") },
                    onClick = { menuOpen = false; onAction(FolderAction.ARCHIVE) },
                )
                DropdownMenuItem(
                    text = { Text("Очистить") },
                    onClick = { menuOpen = false; onAction(FolderAction.EMPTY) },
                )
                DropdownMenuItem(
                    text = { Text("Удалить", color = palette.danger) },
                    onClick = { menuOpen = false; onAction(FolderAction.DELETE) },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteRow(
    note: NoteSummary,
    onClick: () -> Unit,
    showFolder: Boolean = false,
    depth: Int = 0,
    onMenu: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val palette = LocalPoznotePalette.current
    val icon = iconForNote(note.type, note.icon)
    val iconColor = parseColor(note.iconColor, palette.isDark) ?: palette.icon
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (12 + depth * 16).dp, end = 12.dp, top = 1.dp, bottom = 1.dp)
            .clip(RoundedCornerShape(7.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 8.dp, horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val noteColor = parseColor(note.colorHex, palette.isDark)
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
                    listOfNotNull(note.folder?.takeIf { it.isNotBlank() }, DiaryDates.displayDateTime(note.updated))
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
        if (note.pinned == 1) {
            Icon(
                Icons.Outlined.PushPin,
                contentDescription = "Закреплена",
                tint = palette.accent,
                modifier = Modifier.size(14.dp),
            )
        }
        if (note.isFavorite) {
            Icon(
                Icons.Outlined.Star,
                contentDescription = "В избранном",
                tint = palette.accent,
                modifier = Modifier.size(15.dp),
            )
        }
        if (onMenu != null) {
            IconButton(onClick = onLongClick ?: onMenu, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = "Действия",
                    tint = palette.textMuted,
                    modifier = Modifier.size(17.dp),
                )
            }
        } else {
            Icon(
                Icons.Outlined.MoreVert,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(17.dp),
            )
        }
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

fun parseColor(value: String?, dark: Boolean = false): Color? {
    NoteColors.color(value, dark)?.let { return it }
    val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (!raw.startsWith("#")) return null
    return runCatching {
        val hex = raw.removePrefix("#")
        val color = when (hex.length) {
            3 -> "#" + hex.map { "$it$it" }.joinToString("")
            6 -> "#$hex"
            8 -> "#${hex.take(6)}"
            else -> return@runCatching null
        }
        Color(android.graphics.Color.parseColor(color))
    }.getOrNull()
}

@Composable
private fun MoveNoteRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = palette.text,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                Icons.Outlined.Check,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun createNoteShortcut(context: Context, note: NoteSummary) {
    val label = note.heading.ifBlank { "Заметка" }
    val shortcut = ShortcutInfoCompat.Builder(context, "note-${note.id}")
        .setShortLabel(label)
        .setLongLabel(label)
        .setIcon(IconCompat.createWithResource(context, R.drawable.poznote_icon))
        .setIntent(
            Intent(context, MainActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                putExtra("open_note_id", note.id)
            },
        )
        .build()
    val requested = runCatching {
        if (ShortcutManagerCompat.isRequestPinShortcutSupported(context)) {
            ShortcutManagerCompat.requestPinShortcut(context, shortcut, null)
        } else {
            false
        }
    }.getOrDefault(false)
    Toast.makeText(
        context,
        if (requested) "Запрос на создание ярлыка отправлен" else "Не удалось создать ярлык",
        Toast.LENGTH_SHORT,
    ).show()
}

private fun shareFolderFile(context: Context, file: File) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/zip"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Сохранить или поделиться"))
    }
}
