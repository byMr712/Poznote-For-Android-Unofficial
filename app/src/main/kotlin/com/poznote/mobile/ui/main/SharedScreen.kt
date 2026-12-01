package com.poznote.mobile.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.poznote.mobile.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.Mention
import com.poznote.mobile.data.SharedItem
import com.poznote.mobile.data.SharedWorkspace
import com.poznote.mobile.ui.absoluteShareUrl
import com.poznote.mobile.ui.iconForNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.selectionChipColors
import com.poznote.mobile.ui.theme.selectionChipElevation
import com.poznote.mobile.util.DiaryDates

@Composable
fun SharedScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        vm.loadMentions()
        vm.loadSharedWithMe()
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Group, contentDescription = null, tint = palette.accent, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Общее",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.text,
                )
                Text(
                    "Упоминания и доступы из общих пространств",
                    color = palette.textSubtle,
                    fontSize = 11.sp,
                )
            }
            IconButton(onClick = {
                if (tab == 0) vm.loadMentions() else vm.loadSharedWithMe()
            }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Обновить", tint = palette.textMuted)
            }
        }

        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            FilterChip(
                selected = tab == 0,
                onClick = { tab = 0 },
                colors = selectionChipColors(),
                elevation = selectionChipElevation(tab == 0),
                label = {
                    Text(
                        if (state.mentionsOpen > 0) "Упоминания · ${state.mentionsOpen}" else "Упоминания",
                        fontSize = 12.sp,
                    )
                },
                leadingIcon = {
                    Icon(Icons.Outlined.AlternateEmail, contentDescription = null, modifier = Modifier.size(15.dp))
                },
            )
            FilterChip(
                selected = tab == 1,
                onClick = { tab = 1 },
                colors = selectionChipColors(),
                elevation = selectionChipElevation(tab == 1),
                label = { Text("Со мной", fontSize = 12.sp) },
                leadingIcon = {
                    Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                },
            )
        }

        Box(Modifier.weight(1f)) {
            if (tab == 0) {
                MentionsTab(state, vm)
            } else {
                SharedTab(state, vm)
            }
        }
    }
}

@Composable
private fun MentionsTab(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current

    when {
        state.mentionsLoading && state.mentions.isEmpty() -> LoadingBox()
        state.mentionsError != null && state.mentions.isEmpty() -> ErrorBox(state.mentionsError) { vm.loadMentions() }
        state.mentions.isEmpty() -> EmptyBox(
            icon = Icons.Outlined.AlternateEmail,
            title = "Тебя пока не упоминают",
            text = "Когда в общей рабочей области напишут @${state.session?.username ?: "username"}, заметка появится здесь.",
        )
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.mentions, key = { "${it.ownerUserId}-${it.noteId}" }) { mention ->
                    MentionCard(
                        mention = mention,
                        onHandled = { vm.setMentionHandled(mention, !mention.handled) },
                        onOpen = {
                            openUrl(context, webNoteUrl(state.session?.server, mention.workspace, mention.noteId))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MentionCard(mention: Mention, onHandled: () -> Unit, onOpen: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (mention.handled) palette.surfaceAlt.copy(alpha = 0.65f) else palette.surfaceAlt,
        ),
        shape = RoundedCornerShape(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.AlternateEmail,
                    contentDescription = null,
                    tint = if (mention.handled) palette.textSubtle else palette.accent,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(7.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        mention.title.ifBlank { "Без названия" },
                        color = if (mention.handled) palette.textMuted else palette.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        listOfNotNull(
                            mention.ownerUsername?.let { "@$it" },
                            mention.workspace?.takeIf { it.isNotBlank() },
                            DiaryDates.displayDateTime(mention.updated),
                        ).joinToString(" · "),
                        color = palette.textSubtle,
                        fontSize = 10.sp,
                    )
                }
                if (mention.handled) {
                    Surface(color = palette.success.copy(alpha = 0.12f), shape = RoundedCornerShape(6.dp)) {
                        Row(
                            Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.success, modifier = Modifier.size(10.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("обработано", color = palette.success, fontSize = 9.sp)
                        }
                    }
                } else {
                    Text(
                        "${mention.count} ${pluralMentions(mention.count)}",
                        color = palette.accent,
                        fontSize = 9.sp,
                        modifier = Modifier
                            .background(palette.accentSoft, RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
            mention.excerpt?.takeIf { it.isNotBlank() }?.let { excerpt ->
                Surface(
                    color = palette.surfaceSunken,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp),
                ) {
                    Text(
                        excerpt,
                        color = palette.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onOpen) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Открыть", fontSize = 11.sp)
                }
                TextButton(onClick = onHandled) {
                    Text(
                        if (mention.handled) "Вернуть" else "Обработать",
                        fontSize = 11.sp,
                        color = if (mention.handled) palette.textMuted else palette.accent,
                    )
                }
            }
        }
    }
}

@Composable
private fun SharedTab(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current

    when {
        state.sharedLoading && state.sharedItems.isEmpty() && state.sharedWorkspaces.isEmpty() -> LoadingBox()
        state.sharedError != null && state.sharedItems.isEmpty() -> ErrorBox(state.sharedError) { vm.loadSharedWithMe() }
        state.sharedItems.isEmpty() && state.sharedWorkspaces.isEmpty() -> EmptyBox(
            icon = Icons.Outlined.Share,
            title = "С тобой пока не поделились",
            text = "Заметки, папки и рабочие пространства, которыми поделился другой аккаунт, появятся здесь.",
        )
        else -> {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.sharedItems.isNotEmpty()) {
                    item { SectionTitle("Заметки и папки", state.sharedItems.size) }
                    items(state.sharedItems, key = { "${it.itemType}-${it.noteId ?: it.folderId}-${it.url}" }) { item ->
                        SharedItemCard(item = item, server = state.session?.server) {
                            val url = absoluteShareUrl(state.session?.server, item.url).ifBlank {
                                if (item.noteId != null) webNoteUrl(state.session?.server, item.workspace, item.noteId)
                                else state.session?.server.orEmpty()
                            }
                            openUrl(context, url)
                        }
                    }
                }
                if (state.sharedWorkspaces.isNotEmpty()) {
                    item { SectionTitle("Рабочие пространства", state.sharedWorkspaces.size) }
                    items(state.sharedWorkspaces, key = { "${it.ownerId}-${it.workspace}" }) { workspace ->
                        SharedWorkspaceCard(workspace) {
                            openUrl(context, webWorkspaceUrl(state.session?.server, workspace.workspace))
                        }
                    }
                    item {
                        Text(
                            "Рабочие пространства других аккаунтов открываются в веб-версии Poznote: REST API даёт доступ только к своему профилю.",
                            color = palette.textSubtle,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 2.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SharedItemCard(item: SharedItem, server: String?, onOpen: () -> Unit) {
    val palette = LocalPoznotePalette.current
    val isFolder = item.itemType.contains("folder")
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceAlt),
        shape = RoundedCornerShape(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (isFolder) Icons.Outlined.Folder else iconForNote("note", null),
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    (item.heading ?: item.name).orEmpty().ifBlank { "Без названия" },
                    color = palette.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        item.ownerName?.let { "от $it" },
                        item.workspace?.takeIf { it.isNotBlank() },
                        if (isFolder) "папка" else "заметка",
                    ).joinToString(" · "),
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                )
            }
            Icon(Icons.Outlined.OpenInNew, contentDescription = "Открыть", tint = palette.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SharedWorkspaceCard(workspace: SharedWorkspace, onOpen: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceAlt),
        shape = RoundedCornerShape(11.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Group, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    workspace.workspace.ifBlank { "Пространство" },
                    color = palette.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(workspace.ownerName?.let { "владелец: $it" }, if (workspace.readOnly) "только чтение" else "можно редактировать")
                        .joinToString(" · "),
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                )
            }
            Icon(Icons.Outlined.OpenInNew, contentDescription = "Открыть", tint = palette.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LoadingBox() {
    val palette = LocalPoznotePalette.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
    }
}

@Composable
private fun ErrorBox(message: String, retry: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, color = palette.danger, fontSize = 13.sp)
        TextButton(onClick = retry) { Text("Повторить") }
    }
}

@Composable
private fun EmptyBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    text: String,
) {
    val palette = LocalPoznotePalette.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = palette.textSubtle, modifier = Modifier.size(46.dp))
        Spacer(Modifier.height(10.dp))
        Text(title, color = palette.text, fontWeight = FontWeight.SemiBold)
        Text(
            text,
            color = palette.textMuted,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}

@Composable
private fun SectionTitle(title: String, count: Int) {
    val palette = LocalPoznotePalette.current
    Text(
        "$title ($count)",
        color = palette.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
    )
}

private fun openUrl(context: Context, url: String) {
    if (url.isBlank()) return
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
}

private fun webNoteUrl(server: String?, workspace: String?, noteId: Int): String {
    val root = server.orEmpty().trimEnd('/')
    val workspacePart = workspace?.takeIf { it.isNotBlank() }?.let { "&workspace=${Uri.encode(it)}" }.orEmpty()
    return "$root/index.php?note=$noteId$workspacePart"
}

private fun webWorkspaceUrl(server: String?, workspace: String): String {
    val root = server.orEmpty().trimEnd('/')
    return "$root/index.php?workspace=${Uri.encode(workspace)}"
}

private fun pluralMentions(count: Int): String = when {
    count % 10 == 1 && count % 100 != 11 -> "упоминание"
    count % 10 in 2..4 && count % 100 !in 12..14 -> "упоминания"
    else -> "упоминаний"
}
