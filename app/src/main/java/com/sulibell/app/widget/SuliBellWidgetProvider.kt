package com.sulibell.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.sulibell.app.MainActivity
import com.sulibell.app.R
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.notifications.BellAlarmReceiver
import com.sulibell.app.notifications.BellAlarmScheduler

class SuliBellWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
        BellAlarmScheduler.scheduleAll(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        BellAlarmScheduler.scheduleAll(context)
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, SuliBellWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val cache = SuliBellCacheStore(context)
            val bundle = cache.readFastBundle()
            val mySchedule = cache.readFastMySchedule()
            val snapshot = BellScheduleEngine.computeSnapshot(
                nowMillis = System.currentTimeMillis(),
                bundle = bundle,
                mySchedule = mySchedule
            )

            val views = RemoteViews(context.packageName, R.layout.widget_sulibell)

            views.setTextViewText(R.id.widget_brand, "SuliBell")
            views.setTextViewText(R.id.widget_status_pill, snapshot.statusTitle)
            views.setTextViewText(R.id.widget_phase_detail, snapshot.detailText)
            views.setTextViewText(R.id.widget_next_bell, snapshot.nextBellLabel)

            val (cardBg, pillBg, accentColor, progressDrawable) = when (snapshot.phase) {
                BellPhase.LESSON -> Quadruple(
                    R.drawable.widget_bg_lesson,
                    R.drawable.widget_pill_lesson,
                    0xFFFF4FC3.toInt(),
                    R.drawable.widget_progress_lesson
                )
                BellPhase.BREAK -> Quadruple(
                    R.drawable.widget_bg_break,
                    R.drawable.widget_pill_break,
                    0xFF2DE2FF.toInt(),
                    R.drawable.widget_progress_break
                )
                BellPhase.BEFORE -> Quadruple(
                    R.drawable.widget_bg_before,
                    R.drawable.widget_pill_before,
                    0xFFFFB02E.toInt(),
                    R.drawable.widget_progress_before
                )
                BellPhase.AFTER, BellPhase.CLOSED -> Quadruple(
                    R.drawable.widget_bg,
                    R.drawable.widget_pill_idle,
                    0xFF9CA6CC.toInt(),
                    R.drawable.widget_progress_lesson
                )
            }

            views.setInt(R.id.widget_root, "setBackgroundResource", cardBg)
            views.setInt(R.id.widget_status_pill, "setBackgroundResource", pillBg)
            views.setTextColor(R.id.widget_status_pill, accentColor)
            views.setTextColor(R.id.widget_chronometer, accentColor)
            views.setInt(R.id.widget_progress, "setProgressDrawable", progressDrawable)
            views.setProgressBar(
                R.id.widget_progress,
                100,
                (snapshot.progress * 100f).toInt().coerceIn(0, 100),
                false
            )

            val showChrono = (snapshot.phase == BellPhase.LESSON ||
                snapshot.phase == BellPhase.BREAK ||
                snapshot.phase == BellPhase.BEFORE) && snapshot.remainingSeconds > 0L

            if (showChrono) {
                val baseRealtime = SystemClock.elapsedRealtime() + snapshot.remainingSeconds * 1000L
                views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                views.setViewVisibility(R.id.widget_idle_headline, View.GONE)
                views.setChronometerCountDown(R.id.widget_chronometer, true)
                views.setChronometer(R.id.widget_chronometer, baseRealtime, null, true)
            } else {
                views.setChronometer(R.id.widget_chronometer, SystemClock.elapsedRealtime(), null, false)
                views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                views.setViewVisibility(R.id.widget_idle_headline, View.VISIBLE)
                val idleHeadline = if (snapshot.phase == BellPhase.AFTER) "Szabadidő" else "Nincs tanítás"
                views.setTextViewText(R.id.widget_idle_headline, idleHeadline)
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val launchPending = PendingIntent.getActivity(
                context,
                3001,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, launchPending)

            val refreshIntent = Intent(context, BellAlarmReceiver::class.java).apply {
                action = BellAlarmScheduler.ACTION_MANUAL_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                3002,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private data class Quadruple<A, B, C, D>(
            val first: A,
            val second: B,
            val third: C,
            val fourth: D
        )
    }
}
