package com.poznote.mobile.notifications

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
import com.poznote.mobile.MainActivity
import com.poznote.mobile.R
import org.json.JSONObject
import java.util.Calendar

object ReminderNotifier {
    const val CHANNEL_ID = "poznote_reminders"
    const val EXTRA_NOTE_ID = "poznote_note_id"
    const val EXTRA_NOTE_TITLE = "poznote_note_title"
    const val EXTRA_RECURRENCE = "poznote_recurrence"
    const val EXTRA_KEY = "poznote_reminder_key"
    const val EXTRA_REQUEST_CODE = "poznote_request_code"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            com.poznote.mobile.i18n.I18n.translate("Напоминания Poznote"),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = com.poznote.mobile.i18n.I18n.translate("Напоминания по заметкам")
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
            .setContentTitle(title.ifBlank { com.poznote.mobile.i18n.I18n.translate("Напоминание Poznote") })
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
        ReminderNotifier.show(context, noteId, title.ifBlank { com.poznote.mobile.i18n.I18n.translate("Напоминание Poznote") })
        val recurrence = intent.getStringExtra(ReminderNotifier.EXTRA_RECURRENCE)
        val key = intent.getStringExtra(ReminderNotifier.EXTRA_KEY)
        val requestCode = intent.getIntExtra(ReminderNotifier.EXTRA_REQUEST_CODE, noteId)
        if (!recurrence.isNullOrBlank() && !key.isNullOrBlank()) {
            val next = ReminderScheduler.nextTrigger(System.currentTimeMillis(), recurrence) ?: return
            ReminderScheduler.scheduleRaw(context, key, requestCode, noteId, title, next, recurrence)
        } else if (!key.isNullOrBlank()) {
            ReminderScheduler.completed(context, key)
        }
    }
}

class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            ReminderScheduler.rescheduleStored(context)
        }
    }
}

object ReminderScheduler {
    const val SERVER_SCOPE = "server"
    const val LOCAL_SCOPE = "local"

    private const val PREFS = "poznote.reminders"
    private const val NAMESPACED_FLAG = "reminders_namespaced_v2"

    data class StoredReminder(
        val key: String,
        val requestCode: Int,
        val noteId: Int,
        val title: String,
        val triggerAt: Long,
        val recurrence: String?,
    )

    private fun noteKey(scope: String, noteId: Int): String = "${scope}_note_$noteId"

    private fun taskKey(scope: String, noteId: Int, taskId: String): String =
        "${scope}_task_${noteId}_$taskId"

    private fun localNoteRequestCode(noteId: Int): Int =
        1_000_000_000 + (noteId and 0x00FFFFFF)

    private fun localTaskRequestCode(key: String): Int =
        1_200_000_000 + (key.hashCode() and 0x0FFFFFFF)

    fun stored(context: Context, scope: String? = null): List<StoredReminder> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return prefs.all.mapNotNull { (key, value) ->
            if (scope != null && !key.startsWith("${scope}_")) return@mapNotNull null
            val raw = value as? String ?: return@mapNotNull null
            runCatching {
                val obj = JSONObject(raw)
                val noteId = obj.optInt("noteId")
                if (noteId <= 0) return@mapNotNull null
                StoredReminder(
                    key = key,
                    requestCode = obj.optInt("requestCode", noteId),
                    noteId = noteId,
                    title = obj.optString("title"),
                    triggerAt = obj.optLong("trigger"),
                    recurrence = obj.optString("recurrence").takeIf { it.isNotBlank() },
                )
            }.getOrNull()
        }.sortedBy { it.triggerAt }
    }

    /**
     * Moves pre-namespace reminders to the mode that is being restored. Called
     * once per install; after this local and server reminders never share keys.
     */
    fun migrateLegacy(context: Context, scope: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(NAMESPACED_FLAG, false)) return
        val legacy = prefs.all.entries.map { it.key to it.value }
        val edit = prefs.edit()
        legacy.forEach { (key, value) ->
            if (!key.startsWith("note_") && !key.startsWith("task_")) return@forEach
            val raw = value as? String ?: return@forEach
            val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return@forEach
            val noteId = obj.optInt("noteId")
            if (noteId <= 0) return@forEach
            val title = obj.optString("title")
            val trigger = obj.optLong("trigger")
            val recurrence = obj.optString("recurrence").takeIf { it.isNotBlank() }
            val oldRequest = obj.optInt("requestCode", noteId)
            edit.remove(key)
            cancelRequest(context, oldRequest)
            if (key.startsWith("task_")) {
                val taskId = key.removePrefix("task_${noteId}_")
                if (taskId.isNotBlank() && taskId != key) {
                    scheduleTask(context, noteId, taskId, title, trigger, recurrence, scope)
                }
            } else {
                schedule(context, noteId, title, trigger, recurrence, scope)
            }
        }
        edit.putBoolean(NAMESPACED_FLAG, true).apply()
    }

    fun cancelStored(context: Context, key: String, requestCode: Int) {
        cancelRequest(context, requestCode)
        removeStored(context, key)
    }

    fun schedule(
        context: Context,
        noteId: Int,
        title: String,
        triggerAtMillis: Long,
        recurrence: String? = null,
        scope: String = SERVER_SCOPE,
    ) {
        val key = noteKey(scope, noteId)
        val requestCode = if (scope == LOCAL_SCOPE) localNoteRequestCode(noteId) else noteId
        scheduleRaw(context, key, requestCode, noteId, title, triggerAtMillis, recurrence)
    }

    fun scheduleTask(
        context: Context,
        noteId: Int,
        taskId: String,
        title: String,
        triggerAtMillis: Long,
        recurrence: String? = null,
        scope: String = SERVER_SCOPE,
    ) {
        val key = taskKey(scope, noteId, taskId)
        val requestCode = if (scope == LOCAL_SCOPE) {
            localTaskRequestCode(key)
        } else {
            100_000_000 + (taskId.hashCode() and 0x7fffffff) % 100_000_000
        }
        scheduleRaw(context, key, requestCode, noteId, title, triggerAtMillis, recurrence)
    }

    fun scheduleRaw(
        context: Context,
        key: String,
        requestCode: Int,
        noteId: Int,
        title: String,
        triggerAtMillis: Long,
        recurrence: String?,
    ) {
        val whenAt = if (triggerAtMillis <= System.currentTimeMillis()) {
            System.currentTimeMillis() + 1_000L
        } else {
            triggerAtMillis
        }
        store(context, key, noteId, title, whenAt, recurrence, requestCode)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderNotifier.EXTRA_NOTE_ID, noteId)
            putExtra(ReminderNotifier.EXTRA_NOTE_TITLE, title)
            putExtra(ReminderNotifier.EXTRA_RECURRENCE, recurrence)
            putExtra(ReminderNotifier.EXTRA_KEY, key)
            putExtra(ReminderNotifier.EXTRA_REQUEST_CODE, requestCode)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, whenAt, pending)
        }
    }

    fun cancel(context: Context, noteId: Int, scope: String = SERVER_SCOPE) {
        val key = noteKey(scope, noteId)
        val requestCode = if (scope == LOCAL_SCOPE) localNoteRequestCode(noteId) else noteId
        cancelRequest(context, requestCode)
        removeStored(context, key)
    }

    fun cancelTask(
        context: Context,
        noteId: Int,
        taskId: String,
        scope: String = SERVER_SCOPE,
    ) {
        val key = taskKey(scope, noteId, taskId)
        val requestCode = if (scope == LOCAL_SCOPE) {
            localTaskRequestCode(key)
        } else {
            100_000_000 + (taskId.hashCode() and 0x7fffffff) % 100_000_000
        }
        cancelRequest(context, requestCode)
        removeStored(context, key)
    }

    fun completed(context: Context, key: String) {
        removeStored(context, key)
    }

    private fun cancelRequest(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pending)
        pending.cancel()
    }

    fun rescheduleStored(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.all.forEach { (key, value) ->
            val raw = value as? String ?: return@forEach
            runCatching {
                val obj = JSONObject(raw)
                val noteId = obj.optInt("noteId")
                val title = obj.optString("title")
                val trigger = obj.optLong("trigger")
                val recurrence = obj.optString("recurrence").takeIf { it.isNotBlank() }
                val requestCode = obj.optInt("requestCode", noteId)
                if (noteId <= 0) return@runCatching
                var whenAt = trigger
                if (whenAt <= System.currentTimeMillis()) {
                    whenAt = recurrence?.let { nextTrigger(System.currentTimeMillis(), it) }
                        ?: (System.currentTimeMillis() + 5_000L)
                }
                scheduleRaw(context, key, requestCode, noteId, title, whenAt, recurrence)
            }
        }
    }

    fun nextTrigger(fromMillis: Long, recurrence: String): Long? {
        val unit = recurrence.lastOrNull() ?: return null
        val count = recurrence.dropLast(1).toIntOrNull() ?: 1
        val cal = Calendar.getInstance().apply { timeInMillis = fromMillis }
        when (unit) {
            'i' -> cal.add(Calendar.MINUTE, count)
            'h' -> cal.add(Calendar.HOUR_OF_DAY, count)
            'd' -> cal.add(Calendar.DAY_OF_YEAR, count)
            'w' -> cal.add(Calendar.WEEK_OF_YEAR, count)
            'm' -> cal.add(Calendar.MONTH, count)
            'y' -> cal.add(Calendar.YEAR, count)
            else -> return null
        }
        return cal.timeInMillis
    }

    private fun store(
        context: Context,
        key: String,
        noteId: Int,
        title: String,
        triggerAt: Long,
        recurrence: String?,
        requestCode: Int,
    ) {
        val obj = JSONObject().apply {
            put("noteId", noteId)
            put("title", title)
            put("trigger", triggerAt)
            put("recurrence", recurrence.orEmpty())
            put("requestCode", requestCode)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(key, obj.toString())
            .apply()
    }

    private fun removeStored(context: Context, key: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(key)
            .apply()
    }
}
