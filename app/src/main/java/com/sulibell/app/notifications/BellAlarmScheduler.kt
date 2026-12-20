package com.sulibell.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.domain.BellEventKind
import com.sulibell.app.domain.BellScheduleEngine

object BellAlarmScheduler {

    const val ACTION_WIDGET_TRANSITION = "com.sulibell.app.ACTION_WIDGET_TRANSITION"
    const val ACTION_PRE_BELL_NOTIFY = "com.sulibell.app.ACTION_PRE_BELL_NOTIFY"
    const val ACTION_MANUAL_REFRESH = "com.sulibell.app.ACTION_MANUAL_REFRESH"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"

    private const val REQ_WIDGET_TRANSITION = 2001
    private const val REQ_PRE_BELL = 2002

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleAll(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val cache = SuliBellCacheStore(context)
        val bundle = cache.readFastBundle()
        val mySchedule = cache.readFastMySchedule()
        val prefs = cache.readFastPreferences()
        val now = System.currentTimeMillis()

        val nextBell = BellScheduleEngine.nextUpcomingBellForAlarm(now, bundle, mySchedule)

        // Cancel existing widget alarm first
        val widgetIntent = Intent(context, BellAlarmReceiver::class.java).apply {
            action = ACTION_WIDGET_TRANSITION
        }
        val widgetPending = PendingIntent.getBroadcast(
            context,
            REQ_WIDGET_TRANSITION,
            widgetIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(widgetPending)

        if (nextBell != null) {
            scheduleAt(am, nextBell.triggerEpochMillis + 250L, widgetPending)
        }

        // Pre-bell notification alarm
        val preIntent = Intent(context, BellAlarmReceiver::class.java).apply {
            action = ACTION_PRE_BELL_NOTIFY
        }
        val existingPre = PendingIntent.getBroadcast(
            context,
            REQ_PRE_BELL,
            preIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existingPre != null) {
            am.cancel(existingPre)
        }

        if (prefs.notificationsEnabled && nextBell != null) {
            val leadMin = prefs.leadMinutes.coerceIn(1, 10)
            val preTime = nextBell.triggerEpochMillis - leadMin * 60_000L
            if (preTime > now + 1000L) {
                val actionVerb = if (nextBell.kind == BellEventKind.BELL_IN) "becsengetés" else "kicsengetés"
                val title = "Hamarosan $actionVerb (${nextBell.timeText})"
                val body = "$leadMin perc múlva $actionVerb: ${nextBell.lessonLabel}"
                val armedPreIntent = Intent(context, BellAlarmReceiver::class.java).apply {
                    action = ACTION_PRE_BELL_NOTIFY
                    putExtra(EXTRA_TITLE, title)
                    putExtra(EXTRA_BODY, body)
                }
                val prePending = PendingIntent.getBroadcast(
                    context,
                    REQ_PRE_BELL,
                    armedPreIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleAt(am, preTime, prePending)
            }
        }
    }

    private fun scheduleAt(am: AlarmManager, triggerAtMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setWindow(AlarmManager.RTC_WAKEUP, triggerAtMillis, 15_000L, pendingIntent)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            am.setWindow(AlarmManager.RTC_WAKEUP, triggerAtMillis, 15_000L, pendingIntent)
        }
    }
}
