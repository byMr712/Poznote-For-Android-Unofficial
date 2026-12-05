package com.poznote.mobile.ui.main

import com.poznote.mobile.i18n.I18n

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import com.poznote.mobile.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.R
import com.poznote.mobile.ui.theme.AppTheme
import com.poznote.mobile.ui.theme.LocalPoznotePalette

enum class Destination(val label: String, val icon: ImageVector) {
    DASHBOARD("Обзор", Icons.Outlined.Dashboard),
    NOTES("Заметки", Icons.Outlined.StickyNote2),
    SPEED_DIAL("Быстрый", Icons.Outlined.Bolt),
    TASKS("Задачи", Icons.Outlined.Checklist),
    DIARY("Дневник", Icons.Outlined.MenuBook),
    REMINDERS("Напоминания", Icons.Outlined.Notifications),
    SHARED("Общее", Icons.Outlined.Group),
    TAGS("Теги", Icons.Outlined.Sell),
    ARCHIVE("Архив", Icons.Outlined.Archive),
    TRASH("Корзина", Icons.Outlined.DeleteOutline),
    SETTINGS("Настройки", Icons.Outlined.Settings),
}

@Composable
fun IconRail(
    destination: Destination,
    theme: AppTheme,
    reminderUnread: Int,
    mentionUnread: Int,
    localMode: Boolean = false,
    showRichText: Boolean = true,
    canCreate: Boolean = true,
    onSelect: (Destination) -> Unit,
    onTheme: () -> Unit,
    onAccounts: () -> Unit,
    onCreateNote: () -> Unit,
    onCreateNoteType: (String) -> Unit,
    onOpenTemplates: () -> Unit,
    onCreateFolder: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val baseViewConfiguration = LocalViewConfiguration.current
    val holdViewConfiguration = remember(baseViewConfiguration) {
        object : ViewConfiguration by baseViewConfiguration {
            override val longPressTimeoutMillis: Long = 1_000L
        }
    }
    var createMenu by remember { mutableStateOf(false) }
    Surface(
        color = palette.rail,
        modifier = Modifier
            .width(64.dp)
            .fillMaxHeight(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier.size(46.dp),
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalViewConfiguration provides holdViewConfiguration) {
                    Image(
                        painter = painterResource(R.drawable.poznote_icon),
                        contentDescription = I18n.translate("Создать заметку"),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .combinedClickable(
                                onClick = { if (canCreate) onCreateNote() },
                                onLongClick = { if (canCreate) createMenu = true },
                            ),
                        contentScale = ContentScale.Fit,
                    )
                }
                if (createMenu && canCreate) {
                    CreateNoteSheet(
                        onDismissRequest = { createMenu = false },
                        onCreateNote = onCreateNoteType,
                        onOpenTemplates = onOpenTemplates,
                        onCreateFolder = onCreateFolder,
                        showRichText = showRichText,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .width(34.dp)
                    .height(1.dp)
                    .background(palette.borderLight),
            )
            Spacer(Modifier.height(10.dp))

            RailItem(Destination.DASHBOARD, destination, onSelect)
            RailItem(Destination.NOTES, destination, onSelect)
            RailItem(Destination.SPEED_DIAL, destination, onSelect)
            RailItem(Destination.TASKS, destination, onSelect)
            RailItem(Destination.DIARY, destination, onSelect)
            RailItem(Destination.REMINDERS, destination, onSelect, badge = reminderUnread)
            if (!localMode) {
                RailItem(Destination.SHARED, destination, onSelect, badge = mentionUnread)
            }
            RailItem(Destination.TAGS, destination, onSelect)
            RailItem(Destination.ARCHIVE, destination, onSelect)
            RailItem(Destination.TRASH, destination, onSelect)

            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .width(34.dp)
                    .height(1.dp)
                    .background(palette.borderLight),
            )
            Spacer(Modifier.height(6.dp))
            IconButton(onClick = onTheme, modifier = Modifier.size(46.dp)) {
                Icon(
                    Icons.Outlined.BrightnessMedium,
                    contentDescription = I18n.translate("Тема") + ": " + I18n.translate(theme.label),
                    tint = palette.textSubtle,
                )
            }
            RailItem(Destination.SETTINGS, destination, onSelect)
            IconButton(onClick = onAccounts, modifier = Modifier.size(46.dp)) {
                Icon(
                    Icons.Outlined.AccountCircle,
                    contentDescription = I18n.translate("Аккаунты"),
                    tint = palette.accent,
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun RailItem(
    item: Destination,
    selected: Destination,
    onSelect: (Destination) -> Unit,
    badge: Int = 0,
) {
    val palette = LocalPoznotePalette.current
    val isSelected = item == selected
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .padding(vertical = 2.dp)
            .size(46.dp)
            .then(if (isSelected) Modifier.shadow(3.dp, shape, clip = false) else Modifier)
            .clip(shape)
            .background(if (isSelected) palette.selection else androidx.compose.ui.graphics.Color.Transparent)
            .clickable { onSelect(item) },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                // Leave room above the icon for the notification badge so it
                // sits centered over the icon instead of covering it.
                .padding(top = if (badge > 0) 14.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                item.icon,
                contentDescription = I18n.translate(item.label),
                tint = if (isSelected) palette.accent else palette.textSubtle,
                modifier = Modifier.size(22.dp),
            )
            Text(
                when (item) {
                    Destination.NOTES -> "Заметки"
                    Destination.SPEED_DIAL -> "Быстрый"
                    Destination.TASKS -> "Задачи"
                    Destination.DIARY -> "Дневник"
                    Destination.REMINDERS -> "Напом."
                    Destination.SHARED -> "Общее"
                    Destination.TAGS -> "Теги"
                    Destination.ARCHIVE -> "Архив"
                    Destination.TRASH -> "Корзина"
                    Destination.SETTINGS -> "Настр."
                    Destination.DASHBOARD -> "Обзор"
                },
                fontSize = 7.sp,
                lineHeight = 8.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) palette.accent else palette.textSubtle,
                maxLines = 2,
            )
        }
        if (badge > 0) {
            val badgeText = if (badge > 999) "999+" else badge.toString()
            val badgeShape = if (badgeText.length == 1) CircleShape else RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 1.dp)
                    .then(
                        if (badgeText.length == 1) {
                            Modifier.size(13.dp)
                        } else {
                            Modifier.height(13.dp)
                        },
                    )
                    .clip(badgeShape)
                    .background(palette.danger)
                    .then(
                        if (badgeText.length == 1) {
                            Modifier
                        } else {
                            Modifier.padding(horizontal = 5.dp)
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    badgeText,
                    color = androidx.compose.ui.graphics.Color.White,
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}
