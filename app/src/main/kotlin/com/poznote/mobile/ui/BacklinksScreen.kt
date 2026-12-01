package com.poznote.mobile.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.i18n.I18n
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.Backlink
import com.poznote.mobile.data.Note
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.PoznoteSurface

@Composable
fun BacklinksScreen(
    note: Note,
    state: AppUiState,
    vm: AppViewModel,
    onOpen: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val palette = LocalPoznotePalette.current

    BackHandler(onBack = onClose)
    LaunchedEffect(note.id) { vm.loadBacklinks(note.id) }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background)
            .appSafeDrawingPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.ArrowBack, contentDescription = I18n.translate("Назад"), tint = palette.text)
            }
            Icon(Icons.Outlined.Link, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Обратные ссылки", style = MaterialTheme.typography.titleLarge, color = palette.text)
                Text(
                    note.heading.ifBlank { "Заметка #${note.id}" },
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(onClick = { vm.loadBacklinks(note.id) }) {
                Icon(Icons.Outlined.Refresh, contentDescription = I18n.translate("Обновить"), tint = palette.textMuted)
            }
        }

        when {
            state.backlinksLoading && state.backlinks.isEmpty() -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                }
            }

            state.backlinksError != null -> {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(state.backlinksError, color = palette.danger, fontSize = 13.sp)
                    TextButton(onClick = { vm.loadBacklinks(note.id) }) { Text("Повторить") }
                }
            }

            state.backlinks.isEmpty() -> {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        Icons.Outlined.Link,
                        contentDescription = null,
                        tint = palette.textSubtle,
                        modifier = Modifier.size(42.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("Пока никто не ссылается", color = palette.text, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Добавь в другую заметку ссылку [[${note.heading}]] или обычную ссылку на эту заметку — она появится здесь.",
                        color = palette.textMuted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 5.dp),
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        Text(
                            I18n.tr(
                                "{0} {1} ссылается на эту заметку",
                                state.backlinks.size,
                                pluralNotes(state.backlinks.size),
                            ),
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 2.dp, bottom = 2.dp),
                        )
                    }
                    items(state.backlinks, key = { it.id }) { backlink ->
                        BacklinkCard(backlink = backlink, onOpen = { onOpen(backlink.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun BacklinkCard(backlink: Backlink, onOpen: () -> Unit) {
    val palette = LocalPoznotePalette.current
    PoznoteSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    iconForNote("note", null),
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        backlink.heading.ifBlank { "Без названия" },
                        color = palette.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!backlink.workspace.isNullOrBlank()) {
                        Text(backlink.workspace, color = palette.textMuted, fontSize = 10.sp)
                    }
                }
                Icon(
                    Icons.Outlined.OpenInNew,
                    contentDescription = I18n.translate("Открыть"),
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
            backlink.mentions.take(3).forEach { mention ->
                Surface(
                    color = palette.surfaceSunken,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp),
                ) {
                    Text(
                        mention.preview?.takeIf { it.isNotBlank() }
                            ?: mention.text?.takeIf { it.isNotBlank() }
                            ?: "Ссылка без текста вокруг",
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                }
            }
            if (backlink.mentions.isEmpty()) {
                Text(
                    "Ссылка без текста вокруг",
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

private fun pluralNotes(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "заметка"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "заметки"
    else -> "заметок"
}
