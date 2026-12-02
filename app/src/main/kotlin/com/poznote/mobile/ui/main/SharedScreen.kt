package com.poznote.mobile.ui.main

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.i18n.I18n
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.LinkShare
import com.poznote.mobile.data.Folder
import com.poznote.mobile.data.Mention
import com.poznote.mobile.data.SharedItem
import com.poznote.mobile.data.SharedWorkspace
import com.poznote.mobile.ui.AppToast
import com.poznote.mobile.ui.absoluteShareUrl
import com.poznote.mobile.ui.iconForNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.PoznoteSurface
import com.poznote.mobile.ui.theme.selectedSurface
import com.poznote.mobile.ui.theme.selectionChipColors
import com.poznote.mobile.ui.theme.selectionChipElevation
import com.poznote.mobile.util.DiaryDates

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SharedScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val isServer = !state.localMode
    val mentionsTab = if (isServer) 1 else 0
    val sharedTab = if (isServer) 2 else 1
    var workspaceMenu by remember { mutableStateOf(false) }
    // On a server account the section opens on "Links", in local mode on
    // "Mentions". Entering the section always starts from that default.
    var tab by remember(state.localMode, state.session?.server) { mutableIntStateOf(0) }

    LaunchedEffect(
        state.session?.server,
        state.session?.username,
        state.localMode,
        state.workspace,
        tab,
    ) {
        when {
            isServer && tab == 0 -> vm.loadSharedLinks()
            tab == mentionsTab -> vm.loadMentions()
            else -> vm.loadSharedWithMe()
        }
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
            Box(Modifier.weight(1f)) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { workspaceMenu = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                ) {
                    Text(
                        "Общее",
                        color = palette.textSubtle,
                        fontSize = 10.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            state.workspace ?: "Пространство",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.text,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            Icons.Outlined.KeyboardArrowDown,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
                DropdownMenu(expanded = workspaceMenu, onDismissRequest = { workspaceMenu = false }) {
                    state.workspaces.forEach { workspace ->
                        val isCurrent = workspace.name == state.workspace
                        DropdownMenuItem(
                            modifier = Modifier.selectedSurface(isCurrent, palette.selection),
                            text = {
                                Text(
                                    workspace.name,
                                    color = if (isCurrent) palette.accent else palette.text,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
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
                            trailingIcon = {
                                if (isCurrent) {
                                    Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accent)
                                }
                            },
                        )
                    }
                }
            }
            IconButton(onClick = {
                when {
                    isServer && tab == 0 -> vm.loadSharedLinks()
                    tab == mentionsTab -> vm.loadMentions()
                    else -> vm.loadSharedWithMe()
                }
            }) {
                Icon(Icons.Outlined.Refresh, contentDescription = I18n.translate("Обновить"), tint = palette.textMuted)
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (isServer) {
                FilterChip(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    colors = selectionChipColors(),
                    elevation = selectionChipElevation(tab == 0),
                    label = {
                        val linkCount = state.linkShares.count { !it.viaFolder }
                        Text(
                            if (linkCount > 0) "Ссылки · $linkCount" else "Ссылки",
                            fontSize = 12.sp,
                        )
                    },
                    leadingIcon = {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                )
            }
            FilterChip(
                selected = tab == mentionsTab,
                onClick = { tab = mentionsTab },
                colors = selectionChipColors(),
                elevation = selectionChipElevation(tab == mentionsTab),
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
            if (isServer) {
                FilterChip(
                    selected = tab == sharedTab,
                    onClick = { tab = sharedTab },
                    colors = selectionChipColors(),
                    elevation = selectionChipElevation(tab == sharedTab),
                    label = { Text("Со мной", fontSize = 12.sp) },
                    leadingIcon = {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                    },
                )
            }
        }

        Box(Modifier.weight(1f)) {
            when {
                isServer && tab == 0 -> LinksTab(state, vm)
                tab == mentionsTab -> MentionsTab(state, vm)
                else -> SharedTab(state, vm)
            }
        }
    }
}

private val linkSortOptions = listOf(
    "updated_desc" to "По изменению",
    "created_desc" to "По созданию",
    "heading_asc" to "По имени",
    "type_asc" to "По типу",
    "manual" to "Вручную",
)

private data class LinkFolderNode(
    val id: Int,
    val name: String,
    val folderLink: LinkShare?,
    val noteLinks: List<LinkShare>,
    val children: List<LinkFolderNode>,
) {
    val linkCount: Int
        get() = noteLinks.size + (if (folderLink != null) 1 else 0) +
            children.sumOf { it.linkCount }
    /** The server's note count for a shared folder, otherwise the links it contains. */
    val displayCount: Int
        get() = folderLink?.noteCount ?: linkCount
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun LinksTab(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var active by remember { mutableStateOf<LinkShare?>(null) }
    var deleteTarget by remember { mutableStateOf<LinkShare?>(null) }
    var searchOpen by remember(state.workspace) { mutableStateOf(false) }
    var query by remember(state.workspace) { mutableStateOf("") }
    var sort by remember(state.workspace) { mutableStateOf("updated_desc") }
    var sortMenu by remember { mutableStateOf(false) }
    var expandedSections by remember(state.workspace) { mutableStateOf(setOf("recent")) }
    var expandedFolders by remember(state.workspace) { mutableStateOf(emptySet<Int>()) }

    val noteMeta = remember(state.notes) { state.notes.associateBy { it.id } }
    val folderMeta = remember(state.folders) { state.folders.associateBy { it.id } }
    fun isFavorite(link: LinkShare): Boolean =
        if (link.isFolder) folderMeta[link.folderId]?.favorite == 1
        else noteMeta[link.noteId]?.isFavorite == true

    fun isPinned(link: LinkShare): Boolean =
        if (link.isFolder) folderMeta[link.folderId]?.pinned == 1
        else noteMeta[link.noteId]?.pinned == 1

    val visibleLinks = state.linkShares.filter { link -> matchesLinkQuery(link, query) }
    val sortedLinks = sortLinks(visibleLinks, sort)
    val recentLinks = sortedLinks
        .filter { !it.viaFolder }
        .sortedByDescending { (it.updated ?: it.sharedDate).orEmpty() }
        .take(5)
    val pinnedLinks = sortedLinks.filter { !it.viaFolder && isPinned(it) }
    val favoriteLinks = sortedLinks.filter { !it.viaFolder && isFavorite(it) }
    val rootLinks = sortedLinks.filter {
        !it.isFolder && !it.viaFolder && (it.folderId == null || !folderMeta.containsKey(it.folderId))
    }
    val folderTree = buildLinkFolderTree(state.folders, sortedLinks)
    val folderIds = collectLinkFolderIds(folderTree)

    val sectionKeys = buildList {
        if (pinnedLinks.isNotEmpty()) add("pinned")
        if (recentLinks.isNotEmpty()) add("recent")
        if (favoriteLinks.isNotEmpty()) add("favorites")
        if (rootLinks.isNotEmpty()) add("root")
        if (folderTree.isNotEmpty()) add("folders")
    }
    val allExpanded = sectionKeys.isNotEmpty() &&
        sectionKeys.all { it in expandedSections } &&
        folderIds.all { it in expandedFolders }

    fun toggleSection(key: String) {
        expandedSections = if (key in expandedSections) expandedSections - key else expandedSections + key
    }

    // Notes that are only reachable through a shared folder have no link of
    // their own: the folder row manages that link.
    fun menuFor(link: LinkShare): (() -> Unit)? =
        if (link.viaFolder) null else ({ active = link })

    Column(Modifier.fillMaxSize()) {
        if (state.linkShares.isNotEmpty()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = {
                    if (searchOpen) {
                        searchOpen = false
                        query = ""
                    } else {
                        searchOpen = true
                    }
                }) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = I18n.translate("Поиск"),
                        tint = if (searchOpen) palette.accent else palette.textMuted,
                    )
                }
                Box {
                    IconButton(onClick = { sortMenu = true }) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = I18n.translate("Сортировка"), tint = palette.textMuted)
                    }
                    DropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                        linkSortOptions.forEach { (id, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                leadingIcon = {
                                    if (sort == id) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accent)
                                    }
                                },
                                onClick = {
                                    sort = id
                                    sortMenu = false
                                },
                            )
                        }
                    }
                }
                IconButton(onClick = {
                    if (allExpanded) {
                        expandedSections = setOf("recent")
                        expandedFolders = emptySet()
                    } else {
                        expandedSections = sectionKeys.toSet()
                        expandedFolders = folderIds.toSet()
                    }
                }) {
                    Icon(
                        if (allExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                        contentDescription = I18n.translate(
                            if (allExpanded) "Свернуть все" else "Развернуть все",
                        ),
                        tint = if (allExpanded) palette.accent else palette.textMuted,
                    )
                }
            }
            if (searchOpen) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    placeholder = {
                        Text("Поиск по названию или папке", color = palette.textMuted, fontSize = 12.sp)
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = I18n.translate("Очистить"),
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.borderLight,
                        focusedTextColor = palette.text,
                        unfocusedTextColor = palette.text,
                        cursorColor = palette.accent,
                        focusedContainerColor = palette.surfaceAlt,
                        unfocusedContainerColor = palette.surfaceAlt,
                    ),
                )
            }
        }

        when {
            state.linksLoading && state.linkShares.isEmpty() -> LoadingBox()
            state.linksError != null && state.linkShares.isEmpty() -> ErrorBox(state.linksError) { vm.loadSharedLinks() }
            state.linkShares.isEmpty() -> EmptyBox(
                icon = Icons.Outlined.Link,
                title = "Ссылок пока нет",
                text = "Создайте ссылку в меню заметки или папки — она появится здесь.",
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (state.linksError != null) {
                        item {
                            Text(
                                state.linksError,
                                color = palette.danger,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (query.isNotBlank()) {
                        item(key = "search-header") {
                            LinkSectionHeader(
                                title = "Результаты поиска",
                                icon = Icons.Outlined.Search,
                                count = sortedLinks.size,
                                expanded = true,
                                onToggle = {},
                            )
                        }
                        items(sortedLinks, key = { "search-${it.key}" }) { link ->
                            LinkCard(
                                link = link,
                                onClick = { openShareUrl(context, state.session?.server, link.url) },
                                onMenu = menuFor(link),
                            )
                        }
                        if (sortedLinks.isEmpty()) {
                            item { LinkEmptyHint("Ничего не найдено") }
                        }
                    } else {
                        if (pinnedLinks.isNotEmpty()) {
                            item(key = "section-pinned") {
                                LinkSectionHeader(
                                    "Закреплённые",
                                    Icons.Outlined.PushPin,
                                    pinnedLinks.size,
                                    "pinned" in expandedSections,
                                ) { toggleSection("pinned") }
                            }
                            if ("pinned" in expandedSections) {
                                items(pinnedLinks, key = { "pinned-${it.key}" }) { link ->
                                    LinkCard(
                                        link = link,
                                        onClick = { openShareUrl(context, state.session?.server, link.url) },
                                        onMenu = menuFor(link),
                                    )
                                }
                            }
                        }
                        item(key = "section-recent") {
                            LinkSectionHeader(
                                "Недавние",
                                Icons.Outlined.Refresh,
                                0,
                                "recent" in expandedSections,
                            ) { toggleSection("recent") }
                        }
                        if ("recent" in expandedSections) {
                            items(recentLinks, key = { "recent-${it.key}" }) { link ->
                                LinkCard(
                                    link = link,
                                    onClick = { openShareUrl(context, state.session?.server, link.url) },
                                    onMenu = menuFor(link),
                                )
                            }
                        }
                        if (favoriteLinks.isNotEmpty()) {
                            item(key = "section-favorites") {
                                LinkSectionHeader(
                                    "Избранные",
                                    Icons.Outlined.Star,
                                    favoriteLinks.size,
                                    "favorites" in expandedSections,
                                ) { toggleSection("favorites") }
                            }
                            if ("favorites" in expandedSections) {
                                items(favoriteLinks, key = { "fav-${it.key}" }) { link ->
                                    LinkCard(
                                        link = link,
                                        onClick = { openShareUrl(context, state.session?.server, link.url) },
                                        onMenu = menuFor(link),
                                    )
                                }
                            }
                        }
                        if (rootLinks.isNotEmpty()) {
                            item(key = "section-root") {
                                LinkSectionHeader(
                                    "Без папки",
                                    Icons.Outlined.Description,
                                    rootLinks.size,
                                    "root" in expandedSections,
                                ) { toggleSection("root") }
                            }
                            if ("root" in expandedSections) {
                                items(rootLinks, key = { "root-${it.key}" }) { link ->
                                    LinkCard(
                                        link = link,
                                        onClick = { openShareUrl(context, state.session?.server, link.url) },
                                        onMenu = menuFor(link),
                                    )
                                }
                            }
                        }
                        if (folderTree.isNotEmpty()) {
                            item(key = "section-folders") {
                                LinkSectionHeader(
                                    "Папки",
                                    Icons.Outlined.Folder,
                                    folderIds.size,
                                    "folders" in expandedSections,
                                ) { toggleSection("folders") }
                            }
                            if ("folders" in expandedSections) {
                                folderTree.forEach { node ->
                                    addLinkFolderNode(
                                        node = node,
                                        depth = 0,
                                        expandedFolders = expandedFolders,
                                        onToggleFolder = { id ->
                                            expandedFolders = if (id in expandedFolders) {
                                                expandedFolders - id
                                            } else {
                                                expandedFolders + id
                                            }
                                        },
                                        onOpenMenu = { active = it },
                                        onOpenLink = {
                                            openShareUrl(context, state.session?.server, it.url)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    active?.let { link ->
        LinkShareSheet(
            link = link,
            onDismiss = { active = null },
            onOpen = {
                active = null
                openShareUrl(context, state.session?.server, link.url)
            },
            onCopy = {
                active = null
                val url = absoluteShareUrl(state.session?.server, link.url)
                if (url.isNotBlank()) {
                    clipboard.setText(AnnotatedString(url))
                    AppToast.show(I18n.translate("Ссылка скопирована"))
                }
            },
            onShare = {
                active = null
                val url = absoluteShareUrl(state.session?.server, link.url)
                if (url.isNotBlank()) {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, link.title)
                        putExtra(Intent.EXTRA_TEXT, "${link.title}\n\n$url")
                    }
                    context.startActivity(Intent.createChooser(intent, I18n.translate("Поделиться ссылкой")))
                }
            },
            onToggleDisabled = {
                active = null
                vm.setLinkShareDisabled(link, !link.disabled)
            },
            onDelete = {
                active = null
                deleteTarget = link
            },
        )
    }

    deleteTarget?.let { link ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = palette.surfaceAlt,
            titleContentColor = palette.text,
            textContentColor = palette.textSecondary,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Удалить ссылку?", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    I18n.tr(
                        "Ссылка на «{0}» перестанет работать. Это действие нельзя отменить.",
                        link.title.ifBlank { "Без названия" },
                    ),
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.revokeLinkShare(link)
                    deleteTarget = null
                }) {
                    Text("Удалить", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Отмена") }
            },
        )
    }

    if (state.linksAuthExpired) {
        AlertDialog(
            onDismissRequest = vm::dismissLinksAuthExpired,
            containerColor = palette.surfaceAlt,
            titleContentColor = palette.text,
            textContentColor = palette.textSecondary,
            shape = RoundedCornerShape(12.dp),
            title = { Text("Доступ к ссылкам закрыт", fontWeight = FontWeight.SemiBold) },
            text = {
                Text(
                    "Срок действия доступа истёк или app password был отозван. " +
                        "Войдите в аккаунт заново, чтобы снова просматривать ссылки и вносить изменения.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.dismissLinksAuthExpired()
                    vm.logout()
                }) {
                    Text("Войти заново", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::dismissLinksAuthExpired) { Text("Понятно") }
            },
        )
    }
}

@Composable
private fun LinkSectionHeader(
    title: String,
    icon: ImageVector,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(4.dp))
        Icon(icon, contentDescription = null, tint = palette.textSubtle, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(6.dp))
        Text(
            title,
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
        )
        if (count > 0) {
            Text("$count", color = palette.textMuted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun LinkEmptyHint(text: String) {
    val palette = LocalPoznotePalette.current
    Text(
        text,
        color = palette.textMuted,
        fontSize = 12.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 20.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkCard(
    link: LinkShare,
    onClick: () -> Unit,
    onMenu: (() -> Unit)?,
    indent: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val palette = LocalPoznotePalette.current
    PoznoteSurface(
        color = if (link.disabled) palette.surfaceAlt.copy(alpha = 0.65f) else palette.surfaceAlt,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 14.dp + indent, end = 14.dp, top = 2.dp, bottom = 2.dp)
            .combinedClickable(onClick = onClick, onLongClick = onMenu),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                if (link.isFolder) Icons.Outlined.Folder else iconForNote(link.noteType ?: "note", null),
                contentDescription = null,
                tint = if (link.disabled) palette.textSubtle else palette.accent,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    link.title.ifBlank { "Без названия" },
                    color = if (link.disabled) palette.textMuted else palette.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    linkSubtitle(link, includeFolderPath = indent == 0.dp),
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            link.token?.takeIf { it.isNotBlank() }?.let { token ->
                Text(
                    token,
                    color = palette.textSubtle,
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .widthIn(max = 92.dp)
                        .padding(horizontal = 4.dp),
                )
            }
            if (onMenu != null) {
                IconButton(onClick = onMenu, modifier = Modifier.size(32.dp)) {
                    Icon(
                        Icons.Outlined.MoreVert,
                        contentDescription = I18n.translate("Управление ссылкой"),
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            } else {
                Spacer(Modifier.width(32.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LinkFolderRow(
    node: LinkFolderNode,
    depth: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onMenu: (() -> Unit)?,
) {
    val palette = LocalPoznotePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onToggle, onLongClick = { onMenu?.invoke() })
            .padding(
                start = 14.dp + (depth * 14).dp,
                end = 14.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(17.dp),
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            Icons.Outlined.Folder,
            contentDescription = null,
            tint = if (node.folderLink != null) palette.accent else palette.textMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            node.name.ifBlank { "Папка" },
            color = palette.text,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (node.folderLink != null) {
            Icon(
                Icons.Outlined.Link,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            "${node.displayCount}",
            color = palette.textMuted,
            fontSize = 10.sp,
            modifier = Modifier
                .background(palette.surfaceSunken, RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
        )
        if (onMenu != null) {
            IconButton(onClick = onMenu, modifier = Modifier.size(30.dp)) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = I18n.translate("Управление ссылкой"),
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Spacer(Modifier.width(30.dp))
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.addLinkFolderNode(
    node: LinkFolderNode,
    depth: Int,
    expandedFolders: Set<Int>,
    onToggleFolder: (Int) -> Unit,
    onOpenMenu: (LinkShare) -> Unit,
    onOpenLink: (LinkShare) -> Unit,
) {
    val expanded = node.id in expandedFolders
    item(key = "link-folder-${node.id}") {
        LinkFolderRow(
            node = node,
            depth = depth,
            expanded = expanded,
            onToggle = { onToggleFolder(node.id) },
            onMenu = node.folderLink?.let { link -> { onOpenMenu(link) } },
        )
    }
    if (!expanded) return
    node.noteLinks.forEach { link ->
        item(key = "link-folder-${node.id}-note-${link.key}") {
            LinkCard(
                link = link,
                onClick = { onOpenLink(link) },
                onMenu = if (link.viaFolder) null else ({ onOpenMenu(link) }),
                indent = ((depth + 1) * 14).dp,
            )
        }
    }
    node.children.forEach { child ->
        addLinkFolderNode(child, depth + 1, expandedFolders, onToggleFolder, onOpenMenu, onOpenLink)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LinkShareSheet(
    link: LinkShare,
    onDismiss: () -> Unit,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onToggleDisabled: () -> Unit,
    onDelete: () -> Unit,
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
            contentPadding = PaddingValues(bottom = 10.dp),
        ) {
            item {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Text(
                        link.title.ifBlank { "Без названия" },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(linkSubtitle(link), color = palette.textMuted, fontSize = 11.sp)
                }
            }
            item { HorizontalDivider(color = palette.borderLight) }
            item { LinkActionRow(Icons.Outlined.OpenInNew, "Открыть", onClick = onOpen) }
            item { LinkActionRow(Icons.Outlined.ContentCopy, "Копировать ссылку", onClick = onCopy) }
            item { LinkActionRow(Icons.Outlined.Share, "Поделиться", onClick = onShare) }
            item {
                LinkActionRow(
                    if (link.disabled) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                    if (link.disabled) "Включить ссылку" else "Отключить ссылку",
                    onClick = onToggleDisabled,
                )
            }
            item { HorizontalDivider(color = palette.borderLight) }
            item {
                LinkActionRow(
                    Icons.Outlined.DeleteOutline,
                    "Удалить ссылку",
                    danger = true,
                    onClick = onDelete,
                )
            }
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
private fun LinkActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = if (danger) palette.danger else palette.textMuted,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            title,
            color = if (danger) palette.danger else palette.text,
            fontSize = 16.sp,
        )
    }
}

private fun matchesLinkQuery(link: LinkShare, query: String): Boolean {
    val needle = query.trim()
    if (needle.isEmpty()) return true
    return link.title.contains(needle, ignoreCase = true) ||
        link.folderPath?.contains(needle, ignoreCase = true) == true ||
        link.token?.contains(needle, ignoreCase = true) == true
}

private fun sortLinks(links: List<LinkShare>, sort: String): List<LinkShare> = when (sort) {
    "heading_asc" -> links.sortedBy { it.title.lowercase() }
    "type_asc" -> links.sortedWith(compareBy({ it.itemType }, { it.title.lowercase() }))
    "created_desc" -> links.sortedByDescending { it.sharedDate.orEmpty() }
    "updated_desc" -> links.sortedByDescending { (it.updated ?: it.sharedDate).orEmpty() }
    else -> links
}

private fun collectLinkFolderIds(nodes: List<LinkFolderNode>): List<Int> =
    nodes.flatMap { listOf(it.id) + collectLinkFolderIds(it.children) }

private fun buildLinkFolderTree(folders: List<Folder>, links: List<LinkShare>): List<LinkFolderNode> {
    val folderById = folders.associateBy { it.id }.toMutableMap()
    links.filter { it.isFolder && it.folderId != null }.forEach { link ->
        val id = link.folderId ?: return@forEach
        if (folderById[id] == null) {
            folderById[id] = Folder(id = id, name = link.title)
        }
    }
    val notesByFolder = links
        .filter { !it.isFolder && it.folderId != null }
        .groupBy { it.folderId!! }
    val folderLinks = links
        .filter { it.isFolder && it.folderId != null }
        .associateBy { it.folderId!! }
    val relevant = mutableSetOf<Int>()
    fun markWithAncestors(id: Int?) {
        var current = id
        var guard = 0
        while (current != null && guard++ < 100) {
            if (!relevant.add(current)) break
            current = folderById[current]?.parentId
        }
    }
    notesByFolder.keys.forEach { markWithAncestors(it) }
    folderLinks.keys.forEach { markWithAncestors(it) }

    fun node(id: Int): LinkFolderNode? {
        val folder = folderById[id] ?: return null
        val children = folderById.values
            .filter { it.parentId == id && it.id in relevant }
            .sortedWith(compareBy({ it.displayOrder }, { it.name.lowercase() }))
            .mapNotNull { node(it.id) }
        return LinkFolderNode(
            id = id,
            name = folder.name,
            folderLink = folderLinks[id],
            noteLinks = notesByFolder[id].orEmpty(),
            children = children,
        )
    }

    return folderById.values
        .filter { it.id in relevant && (it.parentId == null || it.parentId !in relevant) }
        .sortedWith(compareBy({ it.displayOrder }, { it.name.lowercase() }))
        .mapNotNull { node(it.id) }
}

private fun linkSubtitle(link: LinkShare, includeFolderPath: Boolean = true): String = buildList {
    if (includeFolderPath) {
        link.folderPath?.takeIf { it.isNotBlank() }?.let { add(it) }
    }
    if (link.isFolder) {
        add(I18n.tr("папка, заметок: {0}", link.noteCount))
    } else {
        add(I18n.translate("заметка"))
    }
    if (link.viaFolder) add(I18n.translate("через папку"))
    add(accessLabel(link.accessMode))
    if (link.hasPassword) add(I18n.translate("пароль"))
    if (link.disabled) add(I18n.translate("отключена"))
}.joinToString(" · ")

private fun accessLabel(mode: String?): String = when (mode) {
    "edit", "full" -> I18n.translate("можно редактировать")
    "check_only" -> I18n.translate("можно отмечать")
    else -> I18n.translate("только чтение")
}

private fun openShareUrl(context: Context, server: String?, url: String?) {
    val absolute = absoluteShareUrl(server, url)
    if (absolute.isNotBlank()) openUrl(context, absolute)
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
            text = I18n.tr(
                "Когда в общей рабочей области напишут @{0}, заметка появится здесь.",
                state.session?.username ?: "username",
            ),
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
    PoznoteSurface(
        color = if (mention.handled) palette.surfaceAlt.copy(alpha = 0.65f) else palette.surfaceAlt,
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
    PoznoteSurface(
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
                    (item.heading ?: item.folderName ?: item.name).orEmpty().ifBlank { "Без названия" },
                    color = palette.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOfNotNull(
                        item.ownerName?.let { I18n.tr("от {0}", it) },
                        item.workspace?.takeIf { it.isNotBlank() },
                        if (isFolder) "папка" else "заметка",
                    ).joinToString(" · "),
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                )
            }
            Icon(Icons.Outlined.OpenInNew, contentDescription = I18n.translate("Открыть"), tint = palette.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SharedWorkspaceCard(workspace: SharedWorkspace, onOpen: () -> Unit) {
    val palette = LocalPoznotePalette.current
    PoznoteSurface(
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
                    listOfNotNull(workspace.ownerName?.let { I18n.tr("владелец: {0}", it) }, if (workspace.readOnly) "только чтение" else "можно редактировать")
                        .joinToString(" · "),
                    color = palette.textSubtle,
                    fontSize = 10.sp,
                )
            }
            Icon(Icons.Outlined.OpenInNew, contentDescription = I18n.translate("Открыть"), tint = palette.textMuted, modifier = Modifier.size(16.dp))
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
