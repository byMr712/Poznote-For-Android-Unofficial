package com.poznote.mobile.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.poznote.mobile.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.TaskItem
import com.poznote.mobile.data.TaskNote
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.selectionChipColors
import com.poznote.mobile.ui.theme.selectionChipElevation
import com.poznote.mobile.ui.theme.NoteColors
import java.time.LocalDate

private enum class TaskFilter(val label: String) {
    OPEN("Открытые"),
    DONE("Готовые"),
    ALL("Все"),
    IMPORTANT("Важные"),
    OVERDUE("Просроченные"),
    DATED("Со сроком"),
    HIGH("Высокий"),
    MEDIUM("Средний"),
    LOW("Низкий"),
}

@Composable
fun TasksScreen(state: AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var filter by rememberSaveable { mutableStateOf(TaskFilter.OPEN) }

    val allTasks = remember(state.tasks) { state.tasks.flatMap { note -> note.tasks } }
    val completed = remember(allTasks) { allTasks.count { it.completed } }
    val total = allTasks.size
    val progress = if (total == 0) 0f else completed.toFloat() / total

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
                Text("Задачи", style = MaterialTheme.typography.headlineSmall)
                Text(
                    if (total == 0) "Нет задач" else "$completed из $total выполнено",
                    color = palette.textMuted,
                    fontSize = 12.sp,
                )
            }
            IconButton(onClick = vm::loadTasks) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Обновить", tint = palette.textMuted)
            }
        }

        if (total > 0) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = palette.accent,
                trackColor = palette.surfaceSunken,
            )
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TaskFilter.entries.forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    colors = selectionChipColors(),
                    elevation = selectionChipElevation(filter == item),
                    label = { Text(item.label, fontSize = 12.sp) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (state.tasks.isEmpty()) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = palette.textSubtle,
                            modifier = Modifier.size(42.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Списков задач пока нет", color = palette.text)
                        Text(
                            "Создай заметку типа «Список задач» и добавь пункты.",
                            color = palette.textMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
            items(state.tasks, key = { "tasknote-${it.id}" }) { note ->
                val visible = note.tasks.filter {
                    when (filter) {
                        TaskFilter.OPEN -> !it.completed
                        TaskFilter.DONE -> it.completed
                        TaskFilter.ALL -> true
                        TaskFilter.IMPORTANT -> it.important || it.priority == "high"
                        TaskFilter.OVERDUE -> !it.completed && isOverdue(it.dueAt)
                        TaskFilter.DATED -> !it.dueAt.isNullOrBlank()
                        TaskFilter.HIGH -> it.priority == "high"
                        TaskFilter.MEDIUM -> it.priority == "medium"
                        TaskFilter.LOW -> it.priority == "low"
                    }
                }
                if (visible.isNotEmpty()) {
                    TaskNoteCard(note, visible, onClickNote = { vm.openNote(note.id) }, vm = vm)
                }
            }
        }
    }
}

@Composable
private fun TaskNoteCard(note: TaskNote, visible: List<TaskItem>, onClickNote: () -> Unit, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val done = note.tasks.count { it.completed }
    val total = note.tasks.size
    Card(
        colors = CardDefaults.cardColors(containerColor = palette.surfaceAlt),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(vertical = 8.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onClickNote)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = palette.success,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    note.heading.ifBlank { "Список задач" },
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    "$done / $total",
                    color = palette.textSubtle,
                    fontSize = 11.sp,
                )
            }
            if (total > 0) {
                LinearProgressIndicator(
                    progress = { done.toFloat() / total },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = palette.accent,
                    trackColor = palette.surfaceSunken,
                )
            }
            visible.forEach { task ->
                TaskRow(note.id, task, vm)
            }
        }
    }
}

@Composable
private fun TaskRow(noteId: Int, task: TaskItem, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    val priorityColor = when (task.priority) {
        "high" -> palette.danger
        "medium" -> NoteColors.color("orange", palette.isDark) ?: palette.warning
        "low" -> palette.success
        else -> Color.Transparent
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = 11.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = task.completed,
            onCheckedChange = { vm.toggleTask(noteId, task) },
            modifier = Modifier.size(34.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                task.text,
                color = if (task.completed) palette.textSubtle else palette.text,
                fontSize = 13.sp,
                textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (task.priority != null) {
                    Icon(
                        Icons.Outlined.Flag,
                        contentDescription = null,
                        tint = priorityColor,
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(3.dp))
                }
                if (!task.dueAt.isNullOrBlank()) {
                    Icon(
                        Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = palette.textSubtle,
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        " ${task.dueAt}",
                        color = palette.textSubtle,
                        fontSize = 10.sp,
                    )
                }
            }
        }
    }
}

private fun isOverdue(dueAt: String?): Boolean {
    if (dueAt.isNullOrBlank()) return false
    return runCatching {
        val date = LocalDate.parse(dueAt.take(10))
        date.isBefore(LocalDate.now())
    }.getOrDefault(false)
}
