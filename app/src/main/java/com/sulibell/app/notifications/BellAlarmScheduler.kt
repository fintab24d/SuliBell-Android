package com.sulibell.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.domain.BellEventKind
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine

object BellAlarmScheduler {

    const val ACTION_WIDGET_TRANSITION = "com.sulibell.app.ACTION_WIDGET_TRANSITION"
    const val ACTION_PRE_BELL_NOTIFY = "com.sulibell.app.ACTION_PRE_BELL_NOTIFY"
    const val ACTION_MUTE_REMINDER = "com.sulibell.app.ACTION_MUTE_REMINDER"
    const val ACTION_MANUAL_REFRESH = "com.sulibell.app.ACTION_MANUAL_REFRESH"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_LESSON_LABEL = "extra_lesson_label"
    const val EXTRA_TIME_TEXT = "extra_time_text"
    const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"

    private const val REQ_WIDGET_TRANSITION = 2001
    private const val REQ_PRE_BELL = 2002
    private const val REQ_MUTE_REMINDER = 2003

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

        val snap = BellScheduleEngine.computeSnapshot(now, bundle, mySchedule, prefs)
        val nextBell = BellScheduleEngine.nextUpcomingBellForAlarm(now, bundle, mySchedule, prefs)
        val nextBellIn = BellScheduleEngine.nextUpcomingBellInForAlarm(now, bundle, mySchedule, prefs)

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
            val inActiveSchoolWindow = snap.phase == BellPhase.LESSON || snap.phase == BellPhase.BREAK
            val exactTransition = nextBell.triggerEpochMillis + 300L
            val nextTrigger = if (inActiveSchoolWindow) {
                minOf(exactTransition, now + 5 * 60_000L)
            } else {
                exactTransition
            }
            scheduleAt(am, nextTrigger, widgetPending)
        }

        // Pre-bell notification alarm
        val preIntent = Intent(context, BellAlarmReceiver::class.java).apply {
            action = ACTION_PRE_BELL_NOTIFY
        }
        PendingIntent.getBroadcast(
            context,
            REQ_PRE_BELL,
            preIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { am.cancel(it) }

        var preBellWillCoverMuteAtSameMinute = false
        if (prefs.notificationsEnabled && nextBell != null) {
            val leadMin = prefs.leadMinutes.coerceIn(1, 10)
            val preTime = nextBell.triggerEpochMillis - leadMin * 60_000L
            if (preTime > now + 1000L) {
                val actionVerb = if (nextBell.kind == BellEventKind.BELL_IN) "becsengetés" else "kicsengetés"
                val sameMinuteMute = prefs.muteReminderEnabled &&
                    nextBell.kind == BellEventKind.BELL_IN &&
                    leadMin == prefs.muteReminderLeadMinutes
                if (sameMinuteMute) {
                    preBellWillCoverMuteAtSameMinute = true
                }
                val title = "Hamarosan $actionVerb (${nextBell.timeText})"
                val body = buildString {
                    append("$leadMin perc múlva $actionVerb: ${nextBell.lessonLabel}")
                    if (sameMinuteMute) append(" • Némítsd le a telefont!")
                }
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

        // Dedicated pre-lesson mute phone reminder
        val muteIntent = Intent(context, BellAlarmReceiver::class.java).apply {
            action = ACTION_MUTE_REMINDER
        }
        PendingIntent.getBroadcast(
            context,
            REQ_MUTE_REMINDER,
            muteIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let { am.cancel(it) }

        if (prefs.muteReminderEnabled && !preBellWillCoverMuteAtSameMinute && nextBellIn != null) {
            val muteLead = prefs.muteReminderLeadMinutes.coerceIn(1, 5)
            val muteTime = nextBellIn.triggerEpochMillis - muteLead * 60_000L
            if (muteTime > now + 1000L) {
                val armedMuteIntent = Intent(context, BellAlarmReceiver::class.java).apply {
                    action = ACTION_MUTE_REMINDER
                    putExtra(EXTRA_LESSON_LABEL, nextBellIn.lessonLabel)
                    putExtra(EXTRA_TIME_TEXT, nextBellIn.timeText)
                    putExtra(EXTRA_LEAD_MINUTES, muteLead)
                }
                val mutePending = PendingIntent.getBroadcast(
                    context,
                    REQ_MUTE_REMINDER,
                    armedMuteIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                scheduleAt(am, muteTime, mutePending)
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
