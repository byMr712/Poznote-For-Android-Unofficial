package com.poznote.mobile.ui.main

import com.poznote.mobile.ui.AppToast

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import com.poznote.mobile.i18n.I18n
import com.poznote.mobile.i18n.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.AppPasswordEntry
import com.poznote.mobile.data.BackupFile
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.PoznoteSurface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ServerToolsScreen(state: AppUiState, vm: AppViewModel, onClose: () -> Unit) {
    val palette = LocalPoznotePalette.current
    val context = LocalContext.current
    var openCard by rememberSaveable { mutableStateOf<String?>(null) }
    var showOfflineDialog by remember { mutableStateOf(false) }
    fun toggleCard(title: String) {
        openCard = if (openCard == title) null else title
    }
    fun requireServer(action: () -> Unit) {
        if (state.offline) {
            showOfflineDialog = true
        } else {
            action()
        }
    }
    var restoreTarget by remember { mutableStateOf<BackupFile?>(null) }
    var deleteTarget by remember { mutableStateOf<BackupFile?>(null) }
    var appPasswordLabel by remember { mutableStateOf("") }
    var appPasswordExpires by remember { mutableStateOf("") }
    var appPasswordAccountPassword by remember { mutableStateOf("") }
    var appPasswordOtp by remember { mutableStateOf("") }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var gitProvider by remember { mutableStateOf("github") }
    var gitRepo by remember { mutableStateOf("") }
    var gitToken by remember { mutableStateOf("") }
    var gitBranch by remember { mutableStateOf("main") }
    var gitAuthorName by remember { mutableStateOf("") }
    var gitAuthorEmail by remember { mutableStateOf("") }
    var profileUsername by remember { mutableStateOf("") }
    var profileFirst by remember { mutableStateOf("") }
    var profileLast by remember { mutableStateOf("") }

    val uploadLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val copied = copyUriToCache(context, uri)
            if (copied != null) vm.uploadBackup(copied)
        }
    }
    val exportDir = remember(context) { File(context.cacheDir, "exports").apply { mkdirs() } }
    val needsAccountPassword = state.session?.password?.startsWith("pzn_") == true
    val appPasswordCredentialsReady =
        !needsAccountPassword || appPasswordAccountPassword.isNotBlank()

    BackHandler(onBack = onClose)
    LaunchedEffect(Unit) {
        if (state.offline) return@LaunchedEffect
        vm.loadBackups()
        vm.loadGitStatus()
        vm.loadProfile()
    }
    LaunchedEffect(state.tools.profile?.username, state.tools.profile?.firstName, state.tools.profile?.lastName) {
        val profile = state.tools.profile ?: return@LaunchedEffect
        profileUsername = profile.username
        profileFirst = profile.firstName.orEmpty()
        profileLast = profile.lastName.orEmpty()
    }
    LaunchedEffect(state.tools.git?.provider, state.tools.git?.repo, state.tools.git?.branch) {
        val git = state.tools.git ?: return@LaunchedEffect
        git.provider?.takeIf { it.isNotBlank() }?.let { gitProvider = it }
        git.repo?.let { gitRepo = it }
        git.branch?.let { gitBranch = it }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(palette.background),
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
            Icon(Icons.Outlined.Settings, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Инструменты сервера", style = MaterialTheme.typography.titleLarge, color = palette.text)
                Text("Копии, экспорт, Git и аккаунт", color = palette.textMuted, fontSize = 11.sp)
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ToolsCard("Резервные копии", Icons.Outlined.Backup, expanded = openCard == "Резервные копии", onToggle = { requireServer { toggleCard("Резервные копии") } }) {
                    Text(
                        "Полные ZIP-архивы базы, заметок и вложений. Восстановление заменяет данные текущего аккаунта.",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                    Column(Modifier.padding(top = 4.dp)) {
                        TextButton(
                            onClick = { requireServer { vm.createBackup() } },
                            enabled = !state.tools.backupsBusy,
                        ) {
                            if (state.tools.backupsBusy) {
                                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(5.dp))
                            }
                            Text("Создать копию", fontSize = 12.sp)
                        }
                        TextButton(onClick = { requireServer { uploadLauncher.launch(arrayOf("application/zip", "application/octet-stream")) } }) {
                            Text("Загрузить ZIP", fontSize = 12.sp)
                        }
                        TextButton(onClick = { requireServer { vm.loadBackups() } }) { Text("Обновить", fontSize = 12.sp) }
                    }
                    if (state.tools.backupsLoading && state.tools.backups.isEmpty()) {
                        Box(Modifier.fillMaxWidth().height(50.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                        }
                    }
                    state.tools.backups.forEach { backup ->
                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = palette.borderLight)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    backup.filename,
                                    color = palette.text,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    listOfNotNull(
                                        "${"%.1f".format(backup.sizeMb)} МБ",
                                        backup.createdAt?.replace('T', ' ')?.take(16),
                                    ).joinToString(" · "),
                                    color = palette.textSubtle,
                                    fontSize = 10.sp,
                                )
                            }
                            IconButton(
                                onClick = {
                                    requireServer {
                                        vm.downloadBackup(backup.filename, File(exportDir, backup.filename)) { file ->
                                            if (file != null) shareFile(context, file, "application/zip")
                                        }
                                    }
                                },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.Download, contentDescription = I18n.translate("Скачать"), tint = palette.textMuted, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { requireServer { restoreTarget = backup } }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.Restore, contentDescription = I18n.translate("Восстановить"), tint = palette.warning, modifier = Modifier.size(17.dp))
                            }
                            IconButton(onClick = { requireServer { deleteTarget = backup } }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.Delete, contentDescription = I18n.translate("Удалить"), tint = palette.danger, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                    state.tools.backupsError?.let {
                        Text(it, color = palette.danger, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }

            item {
                ToolsCard("Экспорт", Icons.Outlined.CloudDownload, expanded = openCard == "Экспорт", onToggle = { requireServer { toggleCard("Экспорт") } }) {
                    Text(
                        "Скачать заметки или вложения ZIP-архивом. Ссылки на файлы появятся в меню «Поделиться» Android.",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                    Column(Modifier.padding(top = 4.dp)) {
                        TextButton(
                            onClick = {
                                requireServer {
                                    vm.exportAllNotes(File(exportDir, "notes-${timestamp()}.zip"), structured = false) { file ->
                                        if (file != null) shareFile(context, file, "application/zip")
                                    }
                                }
                            },
                            enabled = !state.tools.exportBusy,
                        ) { Text("Все заметки", fontSize = 12.sp) }
                        TextButton(
                            onClick = {
                                requireServer {
                                    vm.exportAllNotes(File(exportDir, "notes-tree-${timestamp()}.zip"), structured = true) { file ->
                                        if (file != null) shareFile(context, file, "application/zip")
                                    }
                                }
                            },
                            enabled = !state.tools.exportBusy,
                        ) { Text("С папками", fontSize = 12.sp) }
                        TextButton(
                            onClick = {
                                requireServer {
                                    vm.exportAttachments(File(exportDir, "attachments-${timestamp()}.zip")) { file ->
                                        if (file != null) shareFile(context, file, "application/zip")
                                    }
                                }
                            },
                            enabled = !state.tools.exportBusy,
                        ) { Text("Вложения", fontSize = 12.sp) }
                    }
                    if (state.tools.exportBusy) {
                        Text("Готовим архив…", color = palette.accent, fontSize = 11.sp)
                    }
                    state.tools.exportMessage?.let {
                        Text(it, color = palette.textMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            item {
                ToolsCard("Git-синхронизация", Icons.Outlined.Sync, expanded = openCard == "Git-синхронизация", onToggle = { requireServer { toggleCard("Git-синхронизация") } }) {
                    val git = state.tools.git
                    if (state.tools.gitLoading) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else if (git != null && !git.enabled) {
                        Text(
                            "Git sync выключен на сервере. Включите его в настройках Poznote (нужны права владельца аккаунта).",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                        )
                    } else {
                        Text(
                            listOfNotNull(
                                git?.provider,
                                git?.repo,
                                git?.branch?.let { I18n.tr("ветка {0}", it) },
                                git?.lastSync?.let { I18n.tr("последний sync: {0}", it) },
                            ).joinToString(" · ").ifBlank { "Настройки ещё не сохранены" },
                            color = palette.textMuted,
                            fontSize = 11.sp,
                        )
                        Field("Провайдер", gitProvider, { gitProvider = it }, "github / gitlab / forgejo")
                        Field("Репозиторий", gitRepo, { gitRepo = it }, "owner/repo")
                        Field("Токен", gitToken, { gitToken = it }, "PAT; оставьте пустым, чтобы не менять", password = true)
                        Field("Ветка", gitBranch, { gitBranch = it }, "main")
                        Field("Автор коммита", gitAuthorName, { gitAuthorName = it }, "Имя")
                        Field("Email автора", gitAuthorEmail, { gitAuthorEmail = it }, "name@example.com")
                        Column(Modifier.padding(top = 4.dp)) {
                            TextButton(
                                onClick = {
                                    requireServer {
                                        vm.saveGitConfig(gitProvider, gitRepo, gitToken, gitBranch, gitAuthorName, gitAuthorEmail)
                                    }
                                },
                                enabled = !state.tools.gitBusy,
                            ) { Text("Сохранить", fontSize = 12.sp) }
                            TextButton(onClick = { requireServer { vm.testGit() } }, enabled = !state.tools.gitBusy) { Text("Проверить", fontSize = 12.sp) }
                            TextButton(onClick = { requireServer { vm.pushGit() } }, enabled = !state.tools.gitBusy) { Text("Push", fontSize = 12.sp) }
                            TextButton(onClick = { requireServer { vm.pullGit() } }, enabled = !state.tools.gitBusy) { Text("Pull", fontSize = 12.sp) }
                        }
                    }
                    state.tools.gitMessage?.let {
                        Text(it, color = palette.success, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    state.tools.gitError?.let {
                        Text(it, color = palette.danger, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            item {
                ToolsCard("Профиль", Icons.Outlined.Person, expanded = openCard == "Профиль", onToggle = { requireServer { toggleCard("Профиль") } }) {
                    val profile = state.tools.profile
                    if (profile == null) {
                        Text(
                            state.tools.profileError ?: "Загрузка профиля…",
                            color = if (state.tools.profileError != null) palette.danger else palette.textMuted,
                            fontSize = 11.sp,
                        )
                    } else {
                        Text(
                            "${profile.username} · ID ${profile.id}" + if (profile.isAdmin) " · администратор" else "",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                        )
                        Field("Имя пользователя", profileUsername, { profileUsername = it }, "username")
                        Field("Имя", profileFirst, { profileFirst = it }, "first name")
                        Field("Фамилия", profileLast, { profileLast = it }, "last name")
                        TextButton(
                            onClick = { requireServer { vm.saveProfile(profileUsername, profileFirst, profileLast) } },
                            enabled = !state.tools.profileSaving,
                        ) { Text("Сохранить профиль", fontSize = 12.sp) }
                    }
                    state.tools.profileMessage?.let {
                        Text(it, color = palette.success, fontSize = 11.sp)
                    }
                    state.tools.profileError?.let {
                        Text(it, color = palette.danger, fontSize = 11.sp)
                    }

                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                    Text(
                        if (state.tools.hasCustomPassword == true) "Пароль аккаунта задан" else "Пароль берётся из конфигурации сервера",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                    Field("Текущий пароль", currentPassword, { currentPassword = it }, "текущий пароль", password = true)
                    Field("Новый пароль", newPassword, { newPassword = it }, "минимум 4 символа", password = true)
                    Field("Повтор пароля", confirmPassword, { confirmPassword = it }, "ещё раз", password = true)
                    TextButton(
                        onClick = {
                            requireServer {
                                vm.changePassword(currentPassword, newPassword, confirmPassword)
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                            }
                        },
                        enabled = !state.tools.profileSaving &&
                            currentPassword.isNotBlank() && newPassword.length >= 4 && newPassword == confirmPassword,
                    ) { Text("Сменить пароль", fontSize = 12.sp) }
                }
            }

            item {
                ToolsCard("App passwords", Icons.Outlined.Key, expanded = openCard == "App passwords", onToggle = { requireServer { toggleCard("App passwords") } }) {
                    Text(
                        "Список доступен только при входе по обычному паролю, не по app password. Секрет показывается один раз.",
                        color = palette.textMuted,
                        fontSize = 11.sp,
                    )
                    if (needsAccountPassword) {
                        Text(
                            "Сейчас вход выполнен по app password. Введите пароль аккаунта, чтобы управлять app password.",
                            color = palette.textMuted,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        Field(
                            "Пароль аккаунта",
                            appPasswordAccountPassword,
                            { appPasswordAccountPassword = it },
                            "••••••••",
                            password = true,
                        )
                        if (state.tools.appPasswordsOtpRequired) {
                            Text(
                                "Аккаунт защищён двухфакторной аутентификацией. Введите текущий код из приложения-аутентификатора или резервный код.",
                                color = palette.success,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                            Field(
                                "Код 2FA",
                                appPasswordOtp,
                                { appPasswordOtp = it },
                                "123456",
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        TextButton(
                            onClick = {
                                requireServer {
                                    vm.loadAppPasswords(
                                        password = appPasswordAccountPassword.takeIf { needsAccountPassword },
                                        otp = appPasswordOtp.takeIf { needsAccountPassword },
                                    )
                                }
                            },
                            enabled = !state.tools.appPasswordsLoading && appPasswordCredentialsReady,
                        ) {
                            Text("Показать список", fontSize = 12.sp)
                        }
                    }
                    state.tools.appPasswords.forEach { item ->
                        AppPasswordRow(
                            item = item,
                            revokeEnabled = appPasswordCredentialsReady,
                        ) {
                            requireServer {
                                vm.revokeAppPassword(
                                    item.id,
                                    appPasswordAccountPassword.takeIf { needsAccountPassword },
                                    appPasswordOtp.takeIf { needsAccountPassword },
                                )
                            }
                        }
                    }
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = palette.borderLight)
                    Field("Название", appPasswordLabel, { appPasswordLabel = it }, "например, Android")
                    Field("Срок, дней", appPasswordExpires, { appPasswordExpires = it }, "пусто — без срока")
                    TextButton(
                        onClick = {
                            requireServer {
                                vm.createAppPassword(
                                    label = appPasswordLabel.trim(),
                                    expiresInDays = appPasswordExpires.toIntOrNull(),
                                    password = appPasswordAccountPassword.takeIf { needsAccountPassword },
                                    otp = appPasswordOtp.takeIf { needsAccountPassword },
                                )
                                appPasswordLabel = ""
                                appPasswordExpires = ""
                            }
                        },
                        enabled = appPasswordLabel.isNotBlank() &&
                            !state.tools.appPasswordsLoading &&
                            appPasswordCredentialsReady,
                    ) { Text("Создать app password", fontSize = 12.sp) }
                    state.tools.newAppPasswordSecret?.let { secret ->
                        Surface(
                            color = palette.accentSoft,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text("Секрет (сохраните сейчас)", color = palette.text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                SelectionContainer {
                                    Text(
                                        secret,
                                        color = palette.accent,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(top = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    state.tools.appPasswordsError?.let {
                        Text(it, color = palette.danger, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            item {
                ToolsCard("Сервер", Icons.Outlined.CloudUpload, expanded = openCard == "Сервер", onToggle = { requireServer { toggleCard("Сервер") } }) {
                    Text("Проверить наличие новой версии Poznote на GitHub.", color = palette.textMuted, fontSize = 11.sp)
                    TextButton(onClick = { requireServer { vm.checkServerUpdate() } }, enabled = !state.tools.updateLoading) {
                        Text("Проверить обновления", fontSize = 12.sp)
                    }
                    state.tools.updateMessage?.let {
                        Text(it, color = palette.text, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showOfflineDialog) {
        ServerAccessDialog(onDismiss = { showOfflineDialog = false })
    }

    restoreTarget?.let { backup ->
        AlertDialog(
            onDismissRequest = { restoreTarget = null },
            title = { Text("Восстановить копию?") },
            text = {
                Text(
                    I18n.tr(
                        "Файл «{0}» заменит текущие заметки, папки, теги и настройки аккаунта. " +
                            "Это действие нельзя отменить.",
                        backup.filename,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    restoreTarget = null
                    requireServer { vm.restoreBackup(backup.filename) }
                }) { Text("Восстановить", color = palette.danger) }
            },
            dismissButton = { TextButton(onClick = { restoreTarget = null }) { Text("Отмена") } },
        )
    }

    deleteTarget?.let { backup ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Удалить копию?") },
            text = { Text("Файл «${backup.filename}» будет удалён с сервера.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    requireServer { vm.deleteBackup(backup.filename) }
                }) { Text("Удалить", color = palette.danger) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun ToolsCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    PoznoteSurface(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.animateContentSize()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(color = palette.accentSoft, shape = RoundedCornerShape(7.dp)) {
                    Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.padding(6.dp).size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.text,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.Outlined.KeyboardArrowRight,
                    contentDescription = if (expanded) I18n.translate("Свернуть") else I18n.translate("Развернуть"),
                    tint = palette.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
            if (expanded) {
                Column(Modifier.padding(start = 13.dp, end = 13.dp, bottom = 13.dp)) {
                    Spacer(Modifier.height(8.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    hint: String,
    password: Boolean = false,
) {
    val palette = LocalPoznotePalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label, fontSize = 11.sp) },
        placeholder = { Text(hint, fontSize = 11.sp, color = palette.textSubtle) },
        singleLine = true,
        visualTransformation = if (password) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        textStyle = MaterialTheme.typography.bodySmall,
        modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
    )
}

@Composable
private fun AppPasswordRow(item: AppPasswordEntry, revokeEnabled: Boolean = true, onRevoke: () -> Unit) {
    val palette = LocalPoznotePalette.current
    Row(
        Modifier.fillMaxWidth().padding(top = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(item.label, color = palette.text, fontSize = 12.sp)
            Text(
                listOfNotNull(item.hint, item.lastUsedAt?.let { I18n.tr("использован {0}", it) }, if (item.expired) "истёк" else null)
                    .joinToString(" · "),
                color = if (item.expired) palette.danger else palette.textSubtle,
                fontSize = 10.sp,
            )
        }
        TextButton(onClick = onRevoke, enabled = revokeEnabled) {
            Text("Отозвать", fontSize = 11.sp, color = if (revokeEnabled) palette.danger else palette.textSubtle)
        }
    }
}

private fun timestamp(): String =
    com.poznote.mobile.util.ExportNames.stamp()

private fun shareFile(context: Context, file: File, mime: String) {
    runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Сохранить или поделиться"))
    }.onFailure {
        AppToast.show(com.poznote.mobile.i18n.I18n.tr("Не удалось открыть файл: {0}", it.message ?: ""))
    }
}

private fun copyUriToCache(context: Context, uri: Uri): File? = runCatching {
    var name = "backup.zip"
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (index >= 0 && cursor.moveToFirst()) name = cursor.getString(index) ?: name
    }
    val file = File(context.cacheDir, "uploads/${System.currentTimeMillis()}_${name.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
    file.parentFile?.mkdirs()
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    } ?: return null
    file
}.getOrNull()
