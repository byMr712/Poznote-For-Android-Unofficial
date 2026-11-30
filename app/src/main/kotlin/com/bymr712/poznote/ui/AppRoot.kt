package com.bymr712.poznote.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bymr712.poznote.AppViewModel
import com.bymr712.poznote.R
import com.bymr712.poznote.ui.main.DashboardScreen
import com.bymr712.poznote.ui.main.Destination
import com.bymr712.poznote.ui.main.DiaryScreen
import com.bymr712.poznote.ui.main.IconRail
import com.bymr712.poznote.ui.main.KanbanScreen
import com.bymr712.poznote.ui.main.NotesScreen
import com.bymr712.poznote.ui.main.RemindersScreen
import com.bymr712.poznote.ui.main.SettingsScreen
import com.bymr712.poznote.ui.main.SharedScreen
import com.bymr712.poznote.ui.main.SpeedDialScreen
import com.bymr712.poznote.ui.main.TagsScreen
import com.bymr712.poznote.ui.main.TasksScreen
import com.bymr712.poznote.ui.main.TrashScreen
import com.bymr712.poznote.ui.theme.AppTheme
import com.bymr712.poznote.ui.theme.LocalPoznotePalette

@Composable
fun AppRoot(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    when {
        !state.restored -> SplashScreen()
        state.session == null -> LoginScreen(
            busy = state.loginBusy,
            error = state.loginError,
            onLogin = vm::login,
        )
        state.selectedNote != null -> NoteScreen(state, vm)
        state.boardFolderId != null -> KanbanScreen(state, vm)
        state.draftsOpen -> DraftsScreen(state, vm)
        else -> MainShell(state, vm)
    }
}

@Composable
private fun SplashScreen() {
    val palette = LocalPoznotePalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.poznote_logo),
            contentDescription = "Poznote",
            modifier = Modifier.width(240.dp),
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.height(26.dp))
        CircularProgressIndicator(
            color = palette.accent,
            strokeWidth = 2.dp,
            modifier = Modifier.size(26.dp),
        )
        Spacer(Modifier.height(10.dp))
        Text("Подключаюсь…", color = palette.textMuted, fontSize = 13.sp)
    }
}

@Composable
private fun MainShell(state: com.bymr712.poznote.AppUiState, vm: AppViewModel) {
    val palette = LocalPoznotePalette.current
    var destination by rememberSaveable { mutableStateOf(Destination.NOTES) }
    var showGraph by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(destination) {
        when (destination) {
            Destination.TASKS, Destination.DASHBOARD -> vm.loadTasks()
            Destination.TRASH -> vm.loadTrash()
            Destination.DIARY -> vm.loadDiarySettings()
            Destination.REMINDERS -> vm.loadReminders()
            Destination.SPEED_DIAL -> vm.loadSpeedDial()
            else -> Unit
        }
    }

    LaunchedEffect(Unit) { vm.loadMentions() }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
    ) {
        IconRail(
            destination = destination,
            theme = state.theme,
            reminderUnread = state.reminderUnread,
            mentionUnread = state.mentionsOpen,
            onSelect = {
                showGraph = false
                destination = it
            },
            onTheme = {
                val values = AppTheme.entries
                vm.setTheme(values[(state.theme.ordinal + 1) % values.size])
            },
            onLogout = vm::logout,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        ) {
            if (showGraph) {
                GraphScreen(
                    state = state,
                    vm = vm,
                    onOpenNote = { vm.openNote(it) },
                    onClose = { showGraph = false },
                )
            } else {
                when (destination) {
                    Destination.DASHBOARD -> DashboardScreen(state, vm) { destination = Destination.NOTES }
                    Destination.NOTES -> NotesScreen(state, vm, onOpenGraph = { showGraph = true })
                    Destination.SPEED_DIAL -> SpeedDialScreen(state, vm)
                    Destination.TASKS -> TasksScreen(state, vm)
                    Destination.DIARY -> DiaryScreen(state, vm)
                    Destination.REMINDERS -> RemindersScreen(state, vm)
                    Destination.SHARED -> SharedScreen(state, vm)
                    Destination.TAGS -> TagsScreen(state, vm)
                    Destination.TRASH -> TrashScreen(state, vm)
                    Destination.SETTINGS -> SettingsScreen(state, vm)
                }
            }
        }
    }
}
