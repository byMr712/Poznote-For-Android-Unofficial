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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.NoteSummary
import com.poznote.mobile.ui.iconForNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.PoznoteSurface
import com.poznote.mobile.util.DiaryDates

@Composable
fun DashboardScreen(
    state: AppUiState,
    vm: AppViewModel,
    onOpenNotes: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFolders: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val recent = remember(state.notes) {
        state.notes.sortedByDescending { it.updated ?: "" }.take(10)
    }
    val favorites = remember(state.notes) { state.notes.filter { it.isFavorite }.take(6) }
    val openTasks = remember(state.tasks) {
        state.tasks.sumOf { note -> note.tasks.count { !it.completed } }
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
            Column(Modifier.weight(1f)) {
                Text("Обзор", style = MaterialTheme.typography.headlineSmall)
                Text(
                    state.workspace ?: "",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                )
            }
            TextButton(onClick = onOpenNotes) { Text("Все заметки") }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatCard("Заметки", state.notes.size.toString(), onClick = onOpenNotes, modifier = Modifier.weight(1f))
            StatCard("Избранное", favorites.size.toString(), onClick = onOpenFavorites, modifier = Modifier.weight(1f))
            StatCard("Задачи", openTasks.toString(), onClick = onOpenTasks, modifier = Modifier.weight(1f))
            StatCard("Папки", state.folders.size.toString(), onClick = onOpenFolders, modifier = Modifier.weight(1f))
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (favorites.isNotEmpty()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Избранное",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
                items(favorites, key = { "fav-${it.id}" }) { note ->
                    NoteCard(note, onClick = { vm.openNote(note.id) })
                }
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                Text(
                    "Недавние",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textSecondary,
                    modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                )
            }
            items(recent, key = { "recent-${it.id}" }) { note ->
                NoteCard(note, onClick = { vm.openNote(note.id) })
            }
            if (state.notes.isEmpty()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
                    Text(
                        "Здесь появятся карточки заметок.",
                        color = palette.textMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalPoznotePalette.current
    PoznoteSurface(
        modifier = modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    value,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.accent,
                    textAlign = TextAlign.Center,
                )
                Text(
                    label,
                    modifier = Modifier.fillMaxWidth(),
                    color = palette.textMuted,
                    fontSize = 10.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun NoteCard(note: NoteSummary, onClick: () -> Unit) {
    val palette = LocalPoznotePalette.current
    val icon = iconForNote(note.type, note.icon)
    PoznoteSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = parseColor(note.iconColor, palette.isDark) ?: palette.icon,
                    modifier = Modifier.size(18.dp),
                )
                if (note.isFavorite) {
                    Icon(
                        Icons.Outlined.Star,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .size(14.dp),
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                note.heading.ifBlank { "Без названия" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = palette.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                listOfNotNull(note.folder, DiaryDates.displayDate(note.updated)).joinToString(" · "),
                color = palette.textSubtle,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
