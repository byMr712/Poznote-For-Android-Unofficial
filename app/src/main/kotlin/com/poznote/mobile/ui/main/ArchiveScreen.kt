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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import androidx.compose.material3.TextButton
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
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.util.Plurals

@Composable
fun ArchiveScreen(state: AppUiState, vm: AppViewModel, onClose: () -> Unit) {
    val palette = LocalPoznotePalette.current
    var restoreTarget by remember { mutableStateOf<NoteSummary?>(null) }
    val targetWorkspace = state.workspaces.firstOrNull { it.name != "Archives" }?.name
    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) { vm.loadArchive() }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Archive, contentDescription = null, tint = palette.accent, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Архив", style = MaterialTheme.typography.headlineSmall, color = palette.text)
                Text("${Plurals.notes(state.archiveNotes.size)}", color = palette.textMuted, fontSize = 12.sp)
            }
            IconButton(onClick = vm::loadArchive) {
                Icon(Icons.Outlined.Refresh, contentDescription = I18n.translate("Обновить"), tint = palette.textMuted)
            }
        }

        when {
            state.archiveLoading && state.archiveNotes.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
            }
            state.archiveError != null && state.archiveNotes.isEmpty() -> Column(
                Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Не удалось загрузить архив", color = palette.text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(state.archiveError, color = palette.textMuted, fontSize = 12.sp)
                TextButton(onClick = vm::loadArchive) { Text("Повторить") }
            }
            state.archiveNotes.isEmpty() -> Column(
                Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Архив пуст", color = palette.text, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                Text(
                    "Заметки, отправленные в архив, появятся здесь.",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                items(state.archiveNotes, key = { it.id }) { note ->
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
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text("Вернуть из архива?") },
            text = {
                Text(
                    if (targetWorkspace != null) {
                        "Заметка «${note.heading.ifBlank { "Без названия" }}» будет перемещена в пространство «$targetWorkspace»."
                    } else {
                        "Не найдено пространство, в которое можно вернуть заметку."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        restoreTarget = null
                        if (targetWorkspace != null) vm.restoreFromArchive(note, targetWorkspace)
                    },
                    enabled = targetWorkspace != null,
                ) { Text("Вернуть") }
            },
            dismissButton = { TextButton(onClick = { restoreTarget = null }) { Text("Отмена") } },
        )
    }
}
