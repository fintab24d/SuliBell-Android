package com.sulibell.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.widget.SuliBellWidgetProvider

class BellAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action.orEmpty()

        if (action == BellAlarmScheduler.ACTION_PRE_BELL_NOTIFY) {
            val cache = SuliBellCacheStore(context)
            val prefs = cache.readFastPreferences()
            if (prefs.notificationsEnabled) {
                val title = intent?.getStringExtra(BellAlarmScheduler.EXTRA_TITLE) ?: "Hamarosan csengetés!"
                val body = intent?.getStringExtra(BellAlarmScheduler.EXTRA_BODY) ?: "Készülj a következő csengetésre."
                NotificationHelper(context).showPreBellNotification(
                    title = title,
                    body = body,
                    alertMode = prefs.alertMode
                )
            }
        }

        // Update all widgets and re-arm the next bell & pre-bell alarms
        SuliBellWidgetProvider.updateAllWidgets(context)
        BellAlarmScheduler.scheduleAll(context)
    }
}
