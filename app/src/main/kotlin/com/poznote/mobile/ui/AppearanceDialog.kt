package com.poznote.mobile.ui

import com.poznote.mobile.i18n.I18n

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CallMerge
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.components.AppTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.data.Note
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.NoteColors

data class NoteIconChoice(
    val id: String,
    val icon: ImageVector,
    val label: String,
)

data class NotePaletteColor(
    val id: String,
    val hex: String,
    val label: String,
)

val noteIconChoices = listOf(
    NoteIconChoice("lucide-file-text", Icons.Outlined.Description, "Заметка"),
    NoteIconChoice("lucide-list-todo", Icons.Outlined.Checklist, "Задачи"),
    NoteIconChoice("lucide-lightbulb", Icons.Outlined.Lightbulb, "Идея"),
    NoteIconChoice("lucide-star", Icons.Outlined.Star, "Важное"),
    NoteIconChoice("lucide-book-open", Icons.Outlined.MenuBook, "Книга"),
    NoteIconChoice("lucide-code", Icons.Outlined.Code, "Код"),
    NoteIconChoice("lucide-folder", Icons.Outlined.Folder, "Папка"),
    NoteIconChoice("lucide-palette", Icons.Outlined.Palette, "Творчество"),
    NoteIconChoice("lucide-zap", Icons.Outlined.Bolt, "Быстрое"),
    NoteIconChoice("lucide-heart", Icons.Outlined.Favorite, "Любимое"),
    NoteIconChoice("lucide-flag", Icons.Outlined.Flag, "Флаг"),
    NoteIconChoice("lucide-pencil", Icons.Outlined.Edit, "Черновик"),
    NoteIconChoice("lucide-globe", Icons.Outlined.Public, "Сеть"),
    NoteIconChoice("lucide-newspaper", Icons.Outlined.Newspaper, "Статья"),
    NoteIconChoice("lucide-wrench", Icons.Outlined.Build, "Работа"),
    NoteIconChoice("lucide-home", Icons.Outlined.Home, "Дом"),
    NoteIconChoice("lucide-calendar", Icons.Outlined.CalendarMonth, "Календарь"),
    NoteIconChoice("lucide-image", Icons.Outlined.Image, "Изображение"),
    NoteIconChoice("lucide-music", Icons.Outlined.MusicNote, "Музыка"),
    NoteIconChoice("lucide-user", Icons.Outlined.Person, "Личное"),
    NoteIconChoice("lucide-tag", Icons.Outlined.LocalOffer, "Метка"),
)

private val paletteLabels = mapOf(
    "red" to "Красный",
    "orange" to "Оранжевый",
    "amber" to "Янтарный",
    "yellow" to "Жёлтый",
    "lime" to "Лайм",
    "green" to "Зелёный",
    "teal" to "Бирюзовый",
    "cyan" to "Голубой",
    "blue" to "Синий",
    "indigo" to "Индиго",
    "purple" to "Фиолетовый",
    "magenta" to "Магента",
    "pink" to "Розовый",
    "brown" to "Коричневый",
    "gray" to "Серый",
)

val notePaletteColors = NoteColors.choices.map { option ->
    NotePaletteColor(option.id, option.lightHex, paletteLabels[option.id] ?: option.id)
}

fun resolvePaletteHex(value: String?): String? {
    val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return NoteColors.lightHex(raw) ?: raw
}

fun iconForFolder(icon: String?): ImageVector =
    noteIconChoices.firstOrNull { it.id == icon }?.icon ?: Icons.Outlined.Folder

fun iconForNote(type: String, icon: String?): ImageVector {
    val name = icon.orEmpty().lowercase()
    noteIconChoices.firstOrNull { it.id == name }?.let { return it.icon }
    return when {
        name.contains("list") || name.contains("check") -> Icons.Outlined.Checklist
        name.contains("code") || name.contains("terminal") -> Icons.Outlined.Code
        name.contains("git-pull") || name.contains("merge") -> Icons.Outlined.CallMerge
        name.contains("pencil") || name.contains("edit") -> Icons.Outlined.Edit
        name.contains("globe") || name.contains("world") || name.contains("public") -> Icons.Outlined.Public
        name.contains("newspaper") || name.contains("article") -> Icons.Outlined.Newspaper
        name.contains("wrench") || name.contains("tool") -> Icons.Outlined.Build
        name.contains("heart") -> Icons.Outlined.Favorite
        name.contains("star") -> Icons.Outlined.Star
        name.contains("bookmark") -> Icons.Outlined.Bookmark
        name.contains("folder") -> Icons.Outlined.Folder
        name.contains("book") -> Icons.Outlined.MenuBook
        name.contains("home") || name.contains("house") -> Icons.Outlined.Home
        name.contains("calendar") -> Icons.Outlined.CalendarMonth
        name.contains("clock") || name.contains("time") -> Icons.Outlined.Schedule
        name.contains("image") || name.contains("photo") || name.contains("picture") -> Icons.Outlined.Image
        name.contains("music") || name.contains("audio") -> Icons.Outlined.MusicNote
        name.contains("user") && !name.contains("users") -> Icons.Outlined.Person
        name.contains("users") || name.contains("group") -> Icons.Outlined.Group
        name.contains("tag") || name.contains("label") -> Icons.Outlined.LocalOffer
        name.contains("mail") || name.contains("envelope") -> Icons.Outlined.Email
        name.contains("lock") || name.contains("key") || name.contains("shield") -> Icons.Outlined.Lock
        name.contains("bell") || name.contains("notification") -> Icons.Outlined.Notifications
        name.contains("cloud") -> Icons.Outlined.Cloud
        name.contains("download") -> Icons.Outlined.Download
        name.contains("upload") -> Icons.Outlined.Upload
        name.contains("archive") || name.contains("box") -> Icons.Outlined.Archive
        name.contains("rocket") -> Icons.Outlined.RocketLaunch
        name.contains("graduation") || name.contains("school") -> Icons.Outlined.School
        name.contains("briefcase") || name.contains("work") -> Icons.Outlined.Work
        name.contains("map") || name.contains("pin") || name.contains("plane") -> Icons.Outlined.Place
        name.contains("tree") -> Icons.Outlined.Park
        name.contains("leaf") || name.contains("sprout") -> Icons.Outlined.Eco
        name.contains("coffee") || name.contains("pizza") || name.contains("utensil") -> Icons.Outlined.Coffee
        name.contains("cake") || name.contains("gift") -> Icons.Outlined.Cake
        name.contains("settings") || name.contains("cog") || name.contains("gear") -> Icons.Outlined.Settings
        name.contains("lightbulb") || name.contains("idea") -> Icons.Outlined.Lightbulb
        name.contains("palette") || name.contains("brush") -> Icons.Outlined.Palette
        name.contains("flag") -> Icons.Outlined.Flag
        name.contains("zap") || name.contains("bolt") || name.contains("flash") || name.contains("fire") -> Icons.Outlined.Bolt
        type == "tasklist" -> Icons.Outlined.Checklist
        type == "markdown" -> Icons.Outlined.Description
        else -> Icons.Outlined.Description
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceDialog(
    note: Note,
    onDismiss: () -> Unit,
    onSave: (icon: String, iconColor: String?, color: String?, titleColor: String?, titleSize: Int?, contentWidth: Int?) -> Unit,
    onApplyTitleSizeAll: (Int?) -> Unit = {},
) {
    val palette = LocalPoznotePalette.current
    val dark = palette.isDark
    var selectedIcon by remember { mutableStateOf(note.icon.orEmpty()) }
    var selectedIconColor by remember { mutableStateOf(note.iconColor) }
    var selectedNoteColor by remember { mutableStateOf(note.colorHex ?: note.color) }
    var selectedTitleColor by remember { mutableStateOf(note.titleColor) }
    var selectedTitleSize by remember { mutableStateOf(note.titleSize) }
    var selectedWidth by remember { mutableStateOf(note.contentWidth) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Иконка и цвет") },
        text = {
            Column(
                Modifier
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        iconForNote(note.type, selectedIcon),
                        contentDescription = null,
                        tint = parseHexColor(selectedIconColor, dark) ?: palette.icon,
                        modifier = Modifier.size(30.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(note.heading.ifBlank { "Заметка" }, fontWeight = FontWeight.SemiBold, color = palette.text)
                        Text(
                            note.type,
                            color = palette.textMuted,
                            fontSize = 11.sp,
                        )
                    }
                }
                Spacer(Modifier.padding(top = 6.dp))
                Text("Иконка", color = palette.textSecondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    noteIconChoices.forEach { choice ->
                        Surface(
                            color = if (selectedIcon == choice.id) palette.selection else palette.surfaceAlt,
                            shape = RoundedCornerShape(8.dp),
                            border = if (selectedIcon == choice.id) {
                                androidx.compose.foundation.BorderStroke(2.dp, palette.accent)
                            } else {
                                null
                            },
                            shadowElevation = if (selectedIcon == choice.id) 2.dp else 0.dp,
                            modifier = Modifier
                                .size(42.dp)
                                .clickable { selectedIcon = choice.id },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    choice.icon,
                                    contentDescription = I18n.translate(choice.label),
                                    tint = if (selectedIcon == choice.id) palette.accent else palette.textMuted,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    "Цвет иконки",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 12.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    notePaletteColors.forEach { color ->
                        val swatch = NoteColors.color(color.id, dark) ?: palette.surfaceSunken
                        val isSelected = NoteColors.id(selectedIconColor) == color.id
                        Box(
                            Modifier
                                .size(27.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(2.dp, if (isSelected) palette.accent else Color.Transparent, CircleShape)
                                .clickable { selectedIconColor = color.hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = I18n.translate("Выбран"),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    "Цвет заметки",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 12.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    Box(
                        Modifier
                            .size(27.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceSunken)
                            .border(2.dp, if (selectedNoteColor == null) palette.accent else Color.Transparent, CircleShape)
                            .clickable { selectedNoteColor = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selectedNoteColor == null) {
                            Text("—", color = palette.text, fontSize = 12.sp)
                        }
                    }
                    notePaletteColors.forEach { color ->
                        val swatch = NoteColors.color(color.id, dark) ?: palette.surfaceSunken
                        val isSelected = NoteColors.id(selectedNoteColor) == color.id
                        Box(
                            Modifier
                                .size(27.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(2.dp, if (isSelected) palette.accent else Color.Transparent, CircleShape)
                                .clickable { selectedNoteColor = color.hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = I18n.translate("Выбран"),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    "Цвет заголовка",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 12.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    Box(
                        Modifier
                            .size(27.dp)
                            .clip(CircleShape)
                            .background(palette.surfaceSunken)
                            .border(2.dp, if (selectedTitleColor == null) palette.accent else Color.Transparent, CircleShape)
                            .clickable { selectedTitleColor = null },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selectedTitleColor == null) {
                            Text("—", color = palette.text, fontSize = 12.sp)
                        }
                    }
                    notePaletteColors.forEach { color ->
                        val swatch = NoteColors.color(color.id, dark) ?: palette.surfaceSunken
                        val isSelected = NoteColors.id(selectedTitleColor) == color.id
                        Box(
                            Modifier
                                .size(27.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(2.dp, if (isSelected) palette.accent else Color.Transparent, CircleShape)
                                .clickable { selectedTitleColor = color.hex },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = I18n.translate("Выбран"),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }

                Text(
                    "Размер заголовка",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 12.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    val sizes = listOf(18, 22, 26, 30, 36, 44)
                    AppearanceChip(
                        label = "По умолчанию",
                        selected = selectedTitleSize == null,
                        onClick = { selectedTitleSize = null },
                    )
                    sizes.forEach { value ->
                        AppearanceChip(
                            label = "$value",
                            selected = selectedTitleSize == value,
                            onClick = { selectedTitleSize = value },
                        )
                    }
                }
                TextButton(
                    onClick = { onApplyTitleSizeAll(selectedTitleSize) },
                    enabled = selectedTitleSize != null,
                ) {
                    Text("Применить размер ко всем заметкам", fontSize = 11.sp)
                }

                Text(
                    "Ширина содержимого",
                    color = palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 5.dp),
                ) {
                    AppearanceChip(
                        label = "Как в настройках",
                        selected = selectedWidth == null,
                        onClick = { selectedWidth = null },
                    )
                    listOf(50, 60, 70, 80, 90, 100).forEach { value ->
                        AppearanceChip(
                            label = "$value%",
                            selected = selectedWidth == value,
                            onClick = { selectedWidth = value },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(
                    selectedIcon,
                    selectedIconColor,
                    selectedNoteColor,
                    selectedTitleColor,
                    selectedTitleSize,
                    selectedWidth,
                )
            }) { Text("Сохранить") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    selectedIcon = ""
                    selectedIconColor = null
                    selectedNoteColor = null
                    selectedTitleColor = null
                    selectedTitleSize = null
                    selectedWidth = null
                }) { Text("Сбросить", color = palette.textMuted) }
                TextButton(onClick = onDismiss) { Text("Отмена") }
            }
        },
    )
}

@Composable
private fun AppearanceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Surface(
        color = if (selected) palette.selection else palette.surfaceAlt,
        shape = RoundedCornerShape(7.dp),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            label,
            color = if (selected) palette.accent else palette.text,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
        )
    }
}

fun parseHexColor(value: String?, dark: Boolean = false): Color? {
    NoteColors.color(value, dark)?.let { return it }
    val raw = value?.trim()?.takeIf { it.startsWith("#") } ?: return null
    return runCatching { Color(android.graphics.Color.parseColor(raw)) }.getOrNull()
}
