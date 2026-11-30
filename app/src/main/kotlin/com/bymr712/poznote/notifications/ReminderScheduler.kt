package com.bymr712.poznote.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bymr712.poznote.MainActivity
import com.bymr712.poznote.R

object ReminderNotifier {
    const val CHANNEL_ID = "poznote_reminders"
    const val EXTRA_NOTE_ID = "poznote_note_id"
    const val EXTRA_NOTE_TITLE = "poznote_note_title"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Напоминания Poznote",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Напоминания по заметкам"
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, noteId: Int, title: String, body: String? = null) {
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTE_TITLE, title)
        }
        val pending = PendingIntent.getActivity(
            context,
            noteId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title.ifBlank { "Напоминание Poznote" })
            .setContentText(body.orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.orEmpty()))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(noteId, notification)
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getIntExtra(ReminderNotifier.EXTRA_NOTE_ID, 0)
        if (noteId <= 0) return
        val title = intent.getStringExtra(ReminderNotifier.EXTRA_NOTE_TITLE).orEmpty()
        ReminderNotifier.show(context, noteId, title.ifBlank { "Напоминание Poznote" })
    }
}

object ReminderScheduler {
    fun schedule(context: Context, noteId: Int, title: String, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderNotifier.EXTRA_NOTE_ID, noteId)
            putExtra(ReminderNotifier.EXTRA_NOTE_TITLE, title)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            noteId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val whenAt = if (triggerAtMillis <= System.currentTimeMillis()) {
            System.currentTimeMillis() + 1_000L
        } else {
            triggerAtMillis
        }
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, pending)
        }
    }

    fun cancel(context: Context, noteId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            noteId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pending)
        pending.cancel()
    }
}
