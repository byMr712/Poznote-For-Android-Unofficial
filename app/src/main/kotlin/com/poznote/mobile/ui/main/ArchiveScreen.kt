package com.poznote.mobile.ui.main

import com.poznote.mobile.i18n.I18n

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.components.AppTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.NoteSummary
import com.poznote.mobile.ui.components.AppConfirmDialog
import com.poznote.mobile.ui.components.AppEmptyState
import com.poznote.mobile.ui.components.AppErrorState
import com.poznote.mobile.ui.components.AppLoadingState
import com.poznote.mobile.ui.components.AppScreenHeader
import com.poznote.mobile.ui.components.AppSearchField
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.Plurals

@Composable
fun ArchiveScreen(state: AppUiState, vm: AppViewModel, onClose: () -> Unit) {
    val palette = LocalPoznotePalette.current
    var restoreTarget by remember { mutableStateOf<NoteSummary?>(null) }
    var query by remember { mutableStateOf("") }
    val visibleNotes = remember(state.archiveNotes, query) {
        if (query.isBlank()) {
            state.archiveNotes
        } else {
            state.archiveNotes.filter { note ->
                note.heading.contains(query.trim(), ignoreCase = true) ||
                    note.folder?.contains(query.trim(), ignoreCase = true) == true
            }
        }
    }
    val targetWorkspace = state.workspaces.firstOrNull { it.name != "Archives" }?.name
    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) { vm.loadArchive() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        AppScreenHeader(
            title = "Архив",
            subtitle = Plurals.notes(state.archiveNotes.size),
            icon = Icons.Outlined.Archive,
            actions = {
                IconButton(onClick = vm::loadArchive) {
                    Icon(Icons.Outlined.Refresh, contentDescription = I18n.translate("Обновить"), tint = palette.textMuted)
                }
            },
        )

        AppSearchField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Поиск по архиву...",
        )

        when {
            state.archiveLoading && state.archiveNotes.isEmpty() -> {
                AppLoadingState(modifier = Modifier.fillMaxSize().padding(28.dp))
            }
            state.archiveError != null && state.archiveNotes.isEmpty() -> {
                AppErrorState(
                    message = "Не удалось загрузить архив: ${state.archiveError}",
                    onRetry = vm::loadArchive,
                )
            }
            state.archiveNotes.isEmpty() -> {
                AppEmptyState(
                    title = "Архив пуст",
                    text = "Заметки, отправленные в архив, появятся здесь.",
                    icon = Icons.Outlined.Archive,
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                if (visibleNotes.isEmpty()) {
                    item {
                        AppEmptyState(
                            title = "Ничего не найдено",
                            text = "По этому запросу заметок в архиве нет.",
                            icon = Icons.Outlined.Search,
                        )
                    }
                }
                items(visibleNotes, key = { it.id }) { note ->
                    NoteRow(
                        note = note,
                        onClick = { vm.openNote(note.id) },
                        showFolder = true,
                        onMenu = { restoreTarget = note },
                    )
                }
            }
        }
    }

    restoreTarget?.let { note ->
        AppConfirmDialog(
            title = "Вернуть из архива?",
            text = if (targetWorkspace != null) {
                "Заметка «${note.heading.ifBlank { "Без названия" }}» будет перемещена в пространство «$targetWorkspace»."
            } else {
                "Не найдено пространство, в которое можно вернуть заметку."
            },
            confirmText = "Вернуть",
            confirmEnabled = targetWorkspace != null,
            onConfirm = {
                restoreTarget = null
                if (targetWorkspace != null) vm.restoreFromArchive(note, targetWorkspace)
            },
            onDismiss = { restoreTarget = null },
        )
    }
}
