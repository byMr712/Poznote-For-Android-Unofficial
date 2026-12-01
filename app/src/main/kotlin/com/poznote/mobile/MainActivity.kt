package com.poznote.mobile

import android.app.Application
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.poznote.mobile.data.SessionStore
import com.poznote.mobile.notifications.ReminderNotifier
import com.poznote.mobile.notifications.ReminderScheduler
import com.poznote.mobile.ui.AppRoot
import com.poznote.mobile.ui.theme.AppTheme
import com.poznote.mobile.ui.theme.PoznoteTheme
import com.poznote.mobile.ui.theme.paletteFor

class PoznoteApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.poznote.mobile.i18n.I18n.init(this)
        ReminderNotifier.ensureChannel(this)
        ReminderScheduler.rescheduleStored(this)
    }
}

class MainActivity : FragmentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = SessionStore(this)
        val savedTheme = store.theme
        val systemDark = com.poznote.mobile.util.SystemTheme.isDark(this)
        val activeTheme = when {
            savedTheme == AppTheme.SYSTEM -> {
                if (systemDark) store.nightTheme else store.dayTheme
            }
            savedTheme == AppTheme.SERVER -> {
                when (val server = store.serverTheme) {
                    AppTheme.SYSTEM -> if (systemDark) store.nightTheme else store.dayTheme
                    AppTheme.SERVER -> AppTheme.SEPIA
                    else -> server
                }
            }
            else -> savedTheme
        }
        window.setBackgroundDrawable(ColorDrawable(paletteFor(activeTheme).background.toArgb()))
        enableEdgeToEdge()
        handleShareIntent(intent)
        handleNotificationIntent(intent)
        handleOpenNoteIntent(intent)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            LaunchedEffect(systemDark) {
                viewModel.setSystemDark(com.poznote.mobile.util.SystemTheme.isDark(this@MainActivity))
            }
            PoznoteTheme(theme = state.activeTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppRoot(viewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegrounded()
        viewModel.setSystemDark(com.poznote.mobile.util.SystemTheme.isDark(this))
    }

    override fun onStop() {
        if (!isChangingConfigurations) viewModel.onAppBackgrounded()
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
        handleNotificationIntent(intent)
        handleOpenNoteIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val noteId = intent?.getIntExtra(ReminderNotifier.EXTRA_NOTE_ID, 0) ?: 0
        if (noteId > 0) viewModel.requestOpenNote(noteId)
    }

    private fun handleOpenNoteIntent(intent: Intent?) {
        val noteId = intent?.getIntExtra("open_note_id", 0) ?: 0
        if (noteId > 0) viewModel.requestOpenNote(noteId)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT)
            val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
            if (!text.isNullOrBlank()) {
                viewModel.setSharedText(subject, text)
            }
        }
    }
}
