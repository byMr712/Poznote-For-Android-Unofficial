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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.components.AppTextButton as TextButton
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
import com.poznote.mobile.ui.components.AppConfirmDialog
import com.poznote.mobile.ui.components.AppEmptyState
import com.poznote.mobile.ui.components.AppScreenHeader
import com.poznote.mobile.ui.components.AppSearchField
import com.poznote.mobile.ui.resolvePaletteHex
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.Plurals

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var tagQuery by rememberSaveable { mutableStateOf("") }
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
    val visibleCounts = remember(counts, tagQuery) {
        if (tagQuery.isBlank()) {
            counts
        } else {
            counts.filter { (tag, _) -> tag.contains(tagQuery.trim(), ignoreCase = true) }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        AppScreenHeader(
            title = selectedTag ?: "Теги",
            subtitle = if (selectedTag == null) {
                Plurals.tags(visibleCounts.size)
            } else {
                Plurals.notes(visibleNotes.size)
            },
            onBack = selectedTag?.let { { selectedTag = null } },
        )

        if (selectedTag == null) {
            AppSearchField(
                value = tagQuery,
                onValueChange = { tagQuery = it },
                placeholder = "Поиск по тегам...",
            )
            if (visibleCounts.isEmpty()) {
                if (tagQuery.isBlank()) {
                    EmptyTags()
                } else {
                    AppEmptyState(
                        title = "Ничего не найдено",
                        text = "По этому запросу тегов нет.",
                        icon = Icons.Outlined.Sell,
                    )
                }
            } else {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    visibleCounts.forEach { (tag, count) ->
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
        AppConfirmDialog(
            title = "Удалить тег?",
            text = "Тег «$tag» будет удалён со всех заметок этого пространства.",
            confirmText = "Удалить",
            danger = true,
            onConfirm = {
                deleteTag = null
                vm.deleteTag(tag)
            },
            onDismiss = { deleteTag = null },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TagActionsDialog(
    tag: String,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onColor: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surface,
        contentColor = palette.text,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 10.dp),
        ) {
            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Sell, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(tag, color = palette.text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
            }
            item { HorizontalDivider(color = palette.borderLight) }
            item { TagActionRow(Icons.Outlined.Edit, "Переименовать", palette.text, onRename) }
            item { TagActionRow(Icons.Outlined.Palette, "Цвет", palette.text, onColor) }
            item { TagActionRow(Icons.Outlined.DeleteOutline, "Удалить тег со всех заметок", palette.danger, onDelete) }
            item { HorizontalDivider(color = palette.borderLight) }
            item {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                ) {
                    Text("Отмена", color = palette.textMuted)
                }
            }
            item { Spacer(Modifier.height(6.dp)) }
        }
    }
}

@Composable
private fun TagActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, color = color, fontSize = 16.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun EmptyTags() {
    AppEmptyState(
        title = "Тегов пока нет",
        text = "Добавь теги к заметке, чтобы быстро её находить.",
        icon = Icons.Outlined.Sell,
    )
}
