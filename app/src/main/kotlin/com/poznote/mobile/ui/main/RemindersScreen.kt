package com.poznote.mobile.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.i18n.I18n
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.ReminderNotification
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.PoznoteSurface
import com.poznote.mobile.util.DiaryDates

@Composable
fun RemindersScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    LaunchedEffect(Unit) { vm.loadReminders() }

    val fired = state.reminders.filter { it.state == "fired" }
    val upcoming = state.reminders.filter { it.state == "upcoming" }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(23.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("Напоминания", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        if (state.reminderUnread > 0) "${state.reminderUnread} непрочитанных" else "Всё прочитано",
                        color = palette.textMuted,
                        fontSize = 12.sp,
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = vm::loadReminders) {
                    Icon(Icons.Outlined.Refresh, contentDescription = I18n.translate("Обновить"), tint = palette.textMuted)
                }
                if (fired.isNotEmpty()) {
                    TextButton(onClick = vm::dismissAllReminders) {
                        Text("Скрыть все", color = palette.textMuted, fontSize = 12.sp)
                    }
                }
            }
        }

        if (state.reminders.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    Icons.Outlined.Notifications,
                    contentDescription = null,
                    tint = palette.textSubtle,
                    modifier = Modifier.size(46.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text("Напоминаний нет", color = palette.text, fontWeight = FontWeight.SemiBold)
                Text(
                    "Поставь напоминание в меню заметки — оно появится здесь и придёт уведомлением.",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (fired.isNotEmpty()) {
                    item { SectionLabel("Сработавшие") }
                    items(fired, key = { "fired-${it.id}" }) { item ->
                        ReminderCard(
                            item = item,
                            onOpen = {
                                vm.markReminderRead(item.id)
                                item.noteId?.let(vm::openNote)
                            },
                            onRead = { vm.markReminderRead(item.id) },
                            onDismiss = { vm.dismissReminder(item.id) },
                        )
                    }
                }
                if (upcoming.isNotEmpty()) {
                    item { SectionLabel("Предстоящие") }
                    items(upcoming, key = { "upcoming-${it.id}" }) { item ->
                        ReminderCard(
                            item = item,
                            onOpen = { item.noteId?.let(vm::openNote) },
                            onRead = { vm.markReminderRead(item.id) },
                            onDismiss = { vm.dismissReminder(item.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalPoznotePalette.current
    Text(
        text,
        color = palette.textSecondary,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun ReminderCard(
    item: ReminderNotification,
    onOpen: () -> Unit,
    onRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    PoznoteSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
    ) {
        Row(
            Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!item.isRead && item.state == "fired") {
                        Text(
                            "●",
                            color = palette.accent,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(end = 5.dp),
                        )
                    }
                    Text(
                        item.displayTitle,
                        color = palette.text,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    listOfNotNull(
                        item.workspace,
                        DiaryDates.formatReminderTime(item.triggerAt).takeIf { it.isNotBlank() },
                    ).joinToString(" · "),
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 3.dp),
                )
                if (!item.recurrence.isNullOrBlank()) {
                    Text(
                        I18n.tr("Повтор: {0}", item.recurrence),
                        color = palette.textSubtle,
                        fontSize = 10.sp,
                    )
                }
            }
            if (!item.isRead && item.state == "fired") {
                IconButton(onClick = onRead) {
                    Icon(Icons.Outlined.Check, contentDescription = I18n.translate("Прочитано"), tint = palette.success)
                }
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Outlined.Close, contentDescription = I18n.translate("Скрыть"), tint = palette.textSubtle)
            }
        }
    }
}
