package com.sulibell.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.widget.SuliBellWidgetProvider

class BellAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()
        val cache = SuliBellCacheStore(context)
        val prefs = cache.readFastPreferences()
        val helper = NotificationHelper(context)

        when (action) {
            BellAlarmScheduler.ACTION_PRE_BELL_NOTIFY -> {
                if (prefs.notificationsEnabled) {
                    val title = intent?.getStringExtra(BellAlarmScheduler.EXTRA_TITLE) ?: "Hamarosan csengetés!"
                    val body = intent?.getStringExtra(BellAlarmScheduler.EXTRA_BODY) ?: "Készülj a következő csengetésre."
                    helper.showPreBellNotification(
                        title = title,
                        body = body,
                        alertMode = prefs.alertMode
                    )
                }
            }
            BellAlarmScheduler.ACTION_MUTE_REMINDER -> {
                if (prefs.muteReminderEnabled) {
                    val lesson = intent?.getStringExtra(BellAlarmScheduler.EXTRA_LESSON_LABEL) ?: "Következő óra"
                    val time = intent?.getStringExtra(BellAlarmScheduler.EXTRA_TIME_TEXT) ?: ""
                    val lead = intent?.getIntExtra(BellAlarmScheduler.EXTRA_LEAD_MINUTES, prefs.muteReminderLeadMinutes)
                        ?: prefs.muteReminderLeadMinutes
                    helper.showMutePhoneReminder(
                        lessonLabel = lesson,
                        timeText = time,
                        leadMinutes = lead,
                        alertMode = prefs.alertMode
                    )
                }
            }
        }

        val bundle = cache.readFastBundle()
        val mySchedule = cache.readFastMySchedule()
        val snap = BellScheduleEngine.computeSnapshot(
            nowMillis = System.currentTimeMillis(),
            bundle = bundle,
            mySchedule = mySchedule,
            prefs = prefs
        )
        helper.updateOrCancelOngoingNotification(snap, prefs)
        SuliBellWidgetProvider.updateAllWidgets(context)
        BellAlarmScheduler.scheduleAll(context)
    }
}
