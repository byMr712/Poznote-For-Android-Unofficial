package com.poznote.mobile.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material3.AlertDialog
import com.poznote.mobile.ui.components.AppPrimaryButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import com.poznote.mobile.ui.components.AppSecondaryButton as OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.AppViewModel
import com.poznote.mobile.data.Workspace
import com.poznote.mobile.i18n.I18n
import com.poznote.mobile.ui.theme.LocalPoznotePalette

@Composable
fun WorkspaceShareDialog(
    state: AppUiState,
    vm: AppViewModel,
    workspace: Workspace,
    onDismiss: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    var selected by remember(workspace.name) { mutableStateOf<Set<Int>>(emptySet()) }
    var readOnly by remember(workspace.name) { mutableStateOf<Set<Int>>(emptySet()) }

    LaunchedEffect(workspace.name) { vm.loadWorkspaceShares(workspace.name) }
    LaunchedEffect(state.workspaceShares) {
        val shares = state.workspaceShares ?: return@LaunchedEffect
        selected = shares.allowedUsers.toSet()
        readOnly = shares.readOnlyUsers.toSet()
    }

    val shares = state.workspaceShares
    val busy = state.workspaceSharesLoading || state.workspaceSharesSaving

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Поделиться пространством") },
        text = {
            Column {
                Text(workspace.name, color = palette.textMuted, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = palette.borderLight)
                if (state.workspaceSharesLoading && shares == null) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp)
                    }
                } else {
                    LazyColumn(Modifier.heightIn(max = 390.dp)) {
                        items(
                            state.workspaceShareProfiles
                                .filterNot { it.id == state.session?.userId }
                                .sortedBy { it.username.lowercase() },
                            key = { "workspace-share-${it.id}" },
                        ) { profile ->
                            val isSelected = profile.id in selected
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !busy) {
                                        selected = if (isSelected) selected - profile.id else selected + profile.id
                                        if (!isSelected) readOnly = readOnly - profile.id
                                    }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        selected = if (checked) selected + profile.id else selected - profile.id
                                        if (!checked) readOnly = readOnly - profile.id
                                    },
                                    enabled = !busy,
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(profile.username, fontSize = 14.sp)
                                    if (isSelected) {
                                        Text(
                                            if (profile.id in readOnly) "только чтение" else "можно редактировать",
                                            color = palette.textMuted,
                                            fontSize = 10.sp,
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Switch(
                                        checked = profile.id in readOnly,
                                        onCheckedChange = { value ->
                                            readOnly = if (value) readOnly + profile.id else readOnly - profile.id
                                        },
                                        enabled = !busy,
                                    )
                                }
                            }
                        }
                        if (state.workspaceShareProfiles.isEmpty() && !state.workspaceSharesLoading) {
                            item {
                                Text(
                                    "Других аккаунтов на сервере нет.",
                                    color = palette.textMuted,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
                if (state.workspaceSharesError != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(state.workspaceSharesError, color = palette.danger, fontSize = 11.sp)
                }
                if (!shares?.allowedUsers.isNullOrEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = palette.borderLight)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { vm.clearWorkspaceShares(workspace.name) },
                        enabled = !busy,
                        border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.danger),
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp),
                    ) {
                        Icon(
                            Icons.Outlined.LinkOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(I18n.translate("Закрыть доступ"), fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    vm.saveWorkspaceShares(
                        workspace = workspace.name,
                        allowedUsers = selected.toList(),
                        readOnlyUsers = readOnly.filter { it in selected },
                    )
                },
                enabled = !busy && shares != null,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(40.dp),
            ) {
                if (state.workspaceSharesSaving) {
                    CircularProgressIndicator(
                        color = palette.onAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    if (state.workspaceSharesSaving) "Сохранение…" else "Сохранить",
                    fontSize = 12.sp,
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, palette.border),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.textSecondary),
                shape = RoundedCornerShape(9.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.height(40.dp),
            ) {
                Text("Отмена", fontSize = 12.sp)
            }
        },
    )
}
