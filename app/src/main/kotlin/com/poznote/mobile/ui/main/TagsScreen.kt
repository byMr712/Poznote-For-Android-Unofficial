package com.poznote.mobile.ui.main

import com.poznote.mobile.i18n.I18n

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.poznote.mobile.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.ui.resolvePaletteHex
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.Plurals

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var menuTag by remember { mutableStateOf<String?>(null) }
    var renameTag by remember { mutableStateOf<String?>(null) }
    var deleteTag by remember { mutableStateOf<String?>(null) }
    var colorTag by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = selectedTag != null) { selectedTag = null }
    val counts = remember(state.notes) {
        state.notes
            .flatMap { it.tagList }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }
    }
    val visibleNotes = remember(state.notes, selectedTag) {
        selectedTag?.let { tag ->
            state.notes.filter { note -> note.tagList.any { it.equals(tag, ignoreCase = true) } }
        }.orEmpty()
    }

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
            if (selectedTag != null) {
                IconButton(onClick = { selectedTag = null }) {
                    Icon(Icons.Outlined.ArrowBack, contentDescription = I18n.translate("Назад"), tint = palette.textMuted)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    selectedTag ?: "Теги",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    if (selectedTag == null) "${counts.size} тегов" else Plurals.notes(visibleNotes.size),
                    color = palette.textMuted,
                    fontSize = 12.sp,
                )
            }
        }

        if (selectedTag == null) {
            if (counts.isEmpty()) {
                EmptyTags()
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    counts.forEach { (tag, count) ->
                        val tagColor = parseColor(
                            resolvePaletteHex(state.tagColors[tag] ?: state.tagColors[tag.lowercase()]),
                            palette.isDark,
                        )
                        Surface(
                            color = tagColor?.copy(alpha = 0.18f) ?: palette.tagBackground,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.pointerInput(tag) {
                                detectTapGestures(
                                    onTap = { selectedTag = tag },
                                    onLongPress = { menuTag = tag },
                                )
                            },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Sell,
                                    contentDescription = null,
                                    tint = tagColor ?: palette.accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(tag, color = palette.text, fontSize = 13.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(count.toString(), color = palette.textSubtle, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp),
            ) {
                items(visibleNotes, key = { it.id }) { note ->
                    NoteRow(note, onClick = { vm.openNote(note.id) }, showFolder = true)
                }
            }
        }
    }

    menuTag?.let { tag ->
        TagActionsDialog(
            tag = tag,
            onDismiss = { menuTag = null },
            onRename = { menuTag = null; renameTag = tag },
            onDelete = { menuTag = null; deleteTag = tag },
            onColor = { menuTag = null; colorTag = tag },
        )
    }

    renameTag?.let { tag ->
        ManagementTextDialog(
            title = "Переименовать тег",
            label = "Новое имя",
            initial = tag,
            onDismiss = { renameTag = null },
            onConfirm = { name ->
                renameTag = null
                if (name.isNotBlank() && name != tag) vm.renameTag(tag, name)
            },
        )
    }

    deleteTag?.let { tag ->
        AlertDialog(
            onDismissRequest = { deleteTag = null },
            title = { Text("Удалить тег?") },
            text = { Text("Тег «$tag» будет удалён со всех заметок этого пространства.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTag = null
                    vm.deleteTag(tag)
                }) { Text("Удалить", color = palette.danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTag = null }) { Text("Отмена") } },
        )
    }

    colorTag?.let { tag ->
        PaletteColorDialog(
            title = "Цвет тега «$tag»",
            onDismiss = { colorTag = null },
            onPick = { color ->
                colorTag = null
                vm.setTagColor(tag, color)
            },
        )
    }
}

@Composable
private fun TagActionsDialog(
    tag: String,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onColor: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tag) },
        text = {
            Column {
                TagActionRow("Переименовать", palette.text, onRename)
                TagActionRow("Цвет", palette.text, onColor)
                TagActionRow("Удалить тег со всех заметок", palette.danger, onDelete)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}

@Composable
private fun TagActionRow(label: String, color: Color, onClick: () -> Unit) {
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

@Composable
private fun EmptyTags() {
    val palette = LocalPoznotePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.Sell,
            contentDescription = null,
            tint = palette.textSubtle,
            modifier = Modifier.size(42.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text("Тегов пока нет", color = palette.text, fontWeight = FontWeight.SemiBold)
        Text(
            "Добавь теги к заметке, чтобы быстро её находить.",
            color = palette.textMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
