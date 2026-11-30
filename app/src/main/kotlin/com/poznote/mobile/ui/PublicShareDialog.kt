package com.poznote.mobile.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.Note
import com.poznote.mobile.data.ShareState
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PublicShareDialog(
    note: Note,
    state: AppUiState,
    vm: AppViewModel,
    onDismiss: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val share = state.share
    val server = state.session?.server

    var theme by remember { mutableStateOf("light") }
    var creationAccess by remember { mutableStateOf(if (note.type == "tasklist") "full" else "read_only") }
    var creationPassword by remember { mutableStateOf("") }
    var creationIndexable by remember { mutableStateOf(false) }
    var creationToken by remember { mutableStateOf("") }
    var tokenDraft by remember(share?.url) { mutableStateOf("") }
    var confirmRevoke by remember { mutableStateOf(false) }
    var passwordDraft by remember(share?.passwordValue) { mutableStateOf(share?.passwordValue.orEmpty()) }

    LaunchedEffect(note.id) { vm.loadShare(note.id) }

    val link = absoluteShareUrl(server, share?.url)
    val isPublic = share?.public == true
    val busy = state.shareLoading || state.shareSaving

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Public, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("Публичная ссылка", modifier = Modifier.weight(1f))
                if (busy) {
                    CircularProgressIndicator(
                        color = palette.accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        },
        text = {
            Column(
                Modifier
                    .heightIn(max = 540.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (share == null && state.shareLoading) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                    }
                } else if (!isPublic) {
                    Text(
                        "Заметка «${note.heading.ifBlank { "Без названия" }}» станет доступна по ссылке без входа в Poznote.",
                        color = palette.textMuted,
                        fontSize = 12.sp,
                    )
                    SectionLabel("Тема страницы")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("light" to "Светлая", "dark" to "Тёмная", "black" to "Чёрная").forEach { (id, label) ->
                            FilterChip(
                                selected = theme == id,
                                onClick = { theme = id },
                                label = { Text(label, fontSize = 12.sp) },
                                enabled = !busy,
                            )
                        }
                    }
                    SectionLabel("Доступ")
                    AccessChips(
                        type = note.type,
                        selected = creationAccess,
                        enabled = !busy,
                        onSelect = { creationAccess = it },
                    )
                    SectionLabel("Пароль (необязательно)")
                    ShareTextField(
                        value = creationPassword,
                        onValueChange = { creationPassword = it },
                        placeholder = "Без пароля",
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                    )
                    SectionLabel("Короткий адрес (необязательно)")
                    ShareTextField(
                        value = creationToken,
                        onValueChange = { creationToken = it },
                        placeholder = "my-note",
                        keyboardType = KeyboardType.Text,
                        isPassword = false,
                    )
                    SwitchRow(
                        title = "Индексировать в поисковиках",
                        checked = creationIndexable,
                        enabled = !busy,
                        onCheckedChange = { creationIndexable = it },
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            vm.createShare(
                                noteId = note.id,
                                theme = theme,
                                indexable = creationIndexable,
                                password = creationPassword.trim(),
                                accessMode = creationAccess,
                                customToken = creationToken.trim(),
                            )
                        },
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Link, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Создать ссылку")
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StatusDot(active = share?.disabled == 0)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (share?.disabled == 0) "Ссылка активна" else "Ссылка отключена",
                            color = if (share?.disabled == 0) palette.success else palette.danger,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Surface(
                        color = palette.surfaceAlt,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                    ) {
                        SelectionContainer {
                            Text(
                                link,
                                color = palette.accent,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            )
                        }
                    }
                    FlowRow(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TextButton(onClick = {
                            clipboard.setText(AnnotatedString(link))
                            Toast.makeText(context, com.poznote.mobile.i18n.I18n.translate("Ссылка скопирована"), Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Копировать", fontSize = 12.sp)
                        }
                        TextButton(onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link))) }
                        }, enabled = link.isNotBlank()) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Открыть", fontSize = 12.sp)
                        }
                        TextButton(onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, note.heading)
                                putExtra(Intent.EXTRA_TEXT, "${note.heading}\n\n$link")
                            }
                            context.startActivity(Intent.createChooser(intent, "Поделиться ссылкой"))
                        }, enabled = link.isNotBlank()) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Поделиться", fontSize = 12.sp)
                        }
                    }

                    if (share?.disabled != 0) {
                        Text(
                            "Посетители увидят «страница не найдена», пока ссылка отключена.",
                            color = palette.danger,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }

                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = palette.borderLight)

                    SwitchRow(
                        title = "Показывать посетителям",
                        checked = share?.disabled == 0,
                        enabled = !busy,
                        onCheckedChange = { active -> vm.updateShare(note.id, disabled = !active) },
                    )
                    SectionLabel("Доступ")
                    AccessChips(
                        type = note.type,
                        selected = share?.accessMode ?: "read_only",
                        enabled = !busy,
                        onSelect = { vm.updateShare(note.id, accessMode = it) },
                    )
                    SwitchRow(
                        title = "Индексировать в поисковиках",
                        checked = (share?.indexable ?: 0) != 0,
                        enabled = !busy,
                        onCheckedChange = { vm.updateShare(note.id, indexable = it) },
                    )

                    SectionLabel(if (share?.hasPassword == true) "Пароль задан" else "Пароль не задан")
                    ShareTextField(
                        value = passwordDraft,
                        onValueChange = { passwordDraft = it },
                        placeholder = "Новый пароль",
                        keyboardType = KeyboardType.Password,
                        isPassword = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { vm.updateShare(note.id, password = passwordDraft.trim()) },
                            enabled = !busy && passwordDraft.isNotBlank(),
                        ) { Text("Сохранить пароль", fontSize = 12.sp) }
                        if (share?.hasPassword == true) {
                            TextButton(
                                onClick = { vm.updateShare(note.id, password = "") },
                                enabled = !busy,
                                colors = ButtonDefaults.textButtonColors(contentColor = palette.danger),
                            ) { Text("Убрать пароль", fontSize = 12.sp) }
                        }
                    }
                    if (passwordDraft.isNotBlank() && passwordDraft == share?.passwordValue) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.success, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Пароль сохранён", color = palette.success, fontSize = 11.sp)
                        }
                    }

                    SectionLabel("Короткий адрес")
                    ShareTextField(
                        value = tokenDraft,
                        onValueChange = { tokenDraft = it },
                        placeholder = "оставьте пустым, чтобы не менять",
                        keyboardType = KeyboardType.Text,
                        isPassword = false,
                    )
                    TextButton(
                        onClick = { vm.updateShare(note.id, customToken = tokenDraft.trim()) },
                        enabled = !busy && tokenDraft.isNotBlank(),
                    ) { Text("Сохранить адрес", fontSize = 12.sp) }

                    if (share?.sharedViaFolder != null && share.sharedViaFolder.isJsonNull.not()) {
                        Text(
                            "Заметка также доступна через общую папку. Удаление этой ссылки не закроет доступ к папке.",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                    TextButton(
                        onClick = { confirmRevoke = true },
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.danger),
                    ) {
                        Text("Удалить ссылку", fontSize = 12.sp)
                    }
                }

                if (state.shareError != null) {
                    Text(
                        state.shareError,
                        color = palette.danger,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Закрыть") }
        },
    )

    if (confirmRevoke) {
        AlertDialog(
            onDismissRequest = { confirmRevoke = false },
            title = { Text("Удалить ссылку?") },
            text = { Text("Ссылка перестанет работать. Это нельзя отменить.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRevoke = false
                    vm.revokeShare(note.id)
                }) { Text("Удалить", color = palette.danger) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRevoke = false }) { Text("Отмена") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccessChips(
    type: String,
    selected: String,
    enabled: Boolean,
    onSelect: (String) -> Unit,
) {
    val options = if (type == "tasklist") {
        listOf("read_only" to "Чтение", "check_only" to "Отметки", "full" to "Полный")
    } else {
        listOf("read_only" to "Чтение", "edit" to "Редактирование")
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (id, label) ->
            FilterChip(
                selected = selected == id,
                onClick = { onSelect(id) },
                label = { Text(label, fontSize = 12.sp) },
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val palette = LocalPoznotePalette.current
    Text(
        text,
        color = palette.textSecondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 12.dp, bottom = 3.dp),
    )
}

@Composable
private fun ShareTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    isPassword: Boolean,
) {
    val palette = LocalPoznotePalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text(placeholder, fontSize = 12.sp, color = palette.textSubtle) },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        textStyle = MaterialTheme.typography.bodyMedium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.text,
            unfocusedTextColor = palette.text,
            cursorColor = palette.accent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = palette.text,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
            ),
        )
    }
}

@Composable
private fun StatusDot(active: Boolean) {
    val palette = LocalPoznotePalette.current
    Box(
        Modifier
            .size(8.dp)
            .background(if (active) palette.success else palette.danger, RoundedCornerShape(4.dp)),
    )
}

fun absoluteShareUrl(server: String?, url: String?): String {
    val raw = url?.trim().orEmpty()
    if (raw.isBlank()) return ""
    return when {
        raw.startsWith("http://") || raw.startsWith("https://") -> raw
        raw.startsWith("//") -> "${server?.substringBefore("://") ?: "https"}:$raw"
        else -> server.orEmpty().trimEnd('/') + "/" + raw.trimStart('/')
    }
}
