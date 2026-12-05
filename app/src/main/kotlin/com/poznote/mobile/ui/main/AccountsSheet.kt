package com.poznote.mobile.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Person
import com.poznote.mobile.ui.components.AppPrimaryButton as Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poznote.mobile.AppUiState
import com.poznote.mobile.data.LOCAL_ACCOUNT_SERVER
import com.poznote.mobile.data.SavedAccount
import com.poznote.mobile.i18n.I18n
import com.poznote.mobile.i18n.Text
import com.poznote.mobile.ui.theme.LocalPoznotePalette
import com.poznote.mobile.ui.theme.PoznoteSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsSheet(
    state: AppUiState,
    onDismiss: () -> Unit,
    onSelect: (SavedAccount) -> Unit,
    onAdd: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentKey = if (state.localMode) {
        LOCAL_ACCOUNT_SERVER
    } else {
        state.session?.let { "${it.server}|${it.username}" }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(color = palette.accentSoft, shape = RoundedCornerShape(9.dp)) {
                    Column(Modifier.padding(8.dp)) {
                        Icon(Icons.Outlined.AccountCircle, contentDescription = null, tint = palette.accent)
                    }
                }
                Spacer(Modifier.size(10.dp))
                Text("Аккаунты", style = MaterialTheme.typography.titleLarge, color = palette.text)
            }

            state.accounts.forEach { account ->
                AccountRow(
                    account = account,
                    current = account.key == currentKey,
                    busy = state.accountSwitching,
                    onClick = { onSelect(account) },
                )
                Spacer(Modifier.height(6.dp))
            }

            if (!state.accountError.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    state.accountError,
                    color = palette.danger,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }

            Spacer(Modifier.height(10.dp))
            HorizontalDivider(color = palette.borderLight)
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onAdd,
                enabled = !state.accountSwitching,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text("Добавить аккаунт")
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Серверные аккаунты хранят свои заметки на сервере, локальный режим — только на телефоне.",
                color = palette.textMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun AccountRow(
    account: SavedAccount,
    current: Boolean,
    busy: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalPoznotePalette.current
    Surface(
        color = if (current) palette.selection else palette.surfaceAlt,
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (current) palette.accent.copy(alpha = 0.35f) else palette.borderLight,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !busy && !current, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(color = palette.accentSoft, shape = RoundedCornerShape(8.dp)) {
                Column(Modifier.padding(7.dp)) {
                    Icon(
                        if (account.isLocal) Icons.Outlined.PhoneAndroid else Icons.Outlined.Person,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (account.isLocal) I18n.translate("Работать локально") else account.username,
                    color = if (current) palette.accent else palette.text,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    if (account.isLocal) {
                        I18n.translate("Заметки на этом телефоне")
                    } else {
                        account.server.removePrefix("https://").removePrefix("http://").trimEnd('/')
                    },
                    color = palette.textMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
            when {
                current -> Icon(Icons.Outlined.Check, contentDescription = null, tint = palette.accent)
                busy -> CircularProgressIndicator(
                    color = palette.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
