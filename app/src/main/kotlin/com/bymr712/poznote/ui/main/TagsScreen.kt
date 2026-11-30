package com.bymr712.poznote.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bymr712.poznote.AppUiState
import com.bymr712.poznote.AppViewModel
import com.bymr712.poznote.ui.theme.LocalPoznotePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    val counts = state.notes
        .flatMap { it.tagList }
        .groupingBy { it }
        .eachCount()
        .toList()
        .sortedByDescending { it.second }
    val visibleNotes = selectedTag?.let { tag ->
        state.notes.filter { note -> note.tagList.any { it.equals(tag, ignoreCase = true) } }
    }.orEmpty()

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
                    Icon(Icons.Outlined.ArrowBack, contentDescription = "Назад", tint = palette.textMuted)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    selectedTag ?: "Теги",
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    if (selectedTag == null) "${counts.size} тегов" else "${visibleNotes.size} заметок",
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
                        Surface(
                            color = palette.tagBackground,
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier.clickable { selectedTag = tag },
                        ) {
                            Row(
                                Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Outlined.Sell,
                                    contentDescription = null,
                                    tint = palette.accent,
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
