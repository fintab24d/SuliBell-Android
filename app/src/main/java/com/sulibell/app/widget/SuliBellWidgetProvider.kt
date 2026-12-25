package com.sulibell.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.sulibell.app.MainActivity
import com.sulibell.app.R
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.domain.BellPhase
import com.sulibell.app.domain.BellScheduleEngine
import com.sulibell.app.domain.BellSnapshot
import com.sulibell.app.notifications.BellAlarmReceiver
import com.sulibell.app.notifications.BellAlarmScheduler
import java.time.Instant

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

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateSingleWidget(context, appWidgetManager, appWidgetId)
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
            val prefs = cache.readFastPreferences()
            val now = System.currentTimeMillis()
            val snapshot = BellScheduleEngine.computeSnapshot(
                nowMillis = now,
                bundle = bundle,
                mySchedule = mySchedule,
                prefs = prefs
            )
            val zone = BellScheduleEngine.zoneId(bundle)
            val weekday = Instant.ofEpochMilli(now).atZone(zone).dayOfWeek.value
            val isWeekend = weekday >= 6
            val isUnsynced = bundle.schoolId.isBlank()

            val compactViews = buildRemoteViews(
                context = context,
                layoutRes = R.layout.widget_sulibell_compact,
                snapshot = snapshot,
                isWeekend = isWeekend,
                isUnsynced = isUnsynced,
                isCompact = true
            )
            val mediumViews = buildRemoteViews(
                context = context,
                layoutRes = R.layout.widget_sulibell,
                snapshot = snapshot,
                isWeekend = isWeekend,
                isUnsynced = isUnsynced,
                isCompact = false
            )

            val finalViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RemoteViews(
                    mapOf(
                        SizeF(120f, 64f) to compactViews,
                        SizeF(230f, 110f) to mediumViews
                    )
                )
            } else {
                val opts = appWidgetManager.getAppWidgetOptions(appWidgetId)
                val minW = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250)
                val minH = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                if (minW < 220 || minH < 105) compactViews else mediumViews
            }

            appWidgetManager.updateAppWidget(appWidgetId, finalViews)
        }

        private fun buildRemoteViews(
            context: Context,
            layoutRes: Int,
            snapshot: BellSnapshot,
            isWeekend: Boolean,
            isUnsynced: Boolean,
            isCompact: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, layoutRes)

            val pillText: String
            val idleHeadline: String
            val detailText: String
            when (snapshot.phase) {
                BellPhase.CLOSED -> {
                    pillText = if (isWeekend) "Hétvége" else "Szünet"
                    idleHeadline = if (isWeekend) "Pihenőidő" else "Nincs tanítás"
                    detailText = when {
                        isWeekend -> "Jó pihenést!"
                        isUnsynced -> "${snapshot.detailText} • Koppints a frissítéshez"
                        else -> snapshot.detailText
                    }
                }
                BellPhase.AFTER -> {
                    pillText = "Tanítás vége"
                    idleHeadline = "Szabadidő"
                    detailText = if (isUnsynced) {
                        "Alapértelmezett rend • Koppints a frissítéshez"
                    } else {
                        "Véget értek a mai órák"
                    }
                }
                else -> {
                    pillText = snapshot.statusTitle
                    idleHeadline = ""
                    detailText = snapshot.detailText
                }
            }

            val (cardBg, pillBg, accentColor) = when (snapshot.phase) {
                BellPhase.LESSON -> Triple(
                    R.drawable.widget_bg_lesson,
                    R.drawable.widget_pill_lesson,
                    0xFFFF4FC3.toInt()
                )
                BellPhase.BREAK -> Triple(
                    R.drawable.widget_bg_break,
                    R.drawable.widget_pill_break,
                    0xFF2DE2FF.toInt()
                )
                BellPhase.BEFORE -> Triple(
                    R.drawable.widget_bg_before,
                    R.drawable.widget_pill_before,
                    0xFFFFB02E.toInt()
                )
                BellPhase.AFTER, BellPhase.CLOSED -> Triple(
                    R.drawable.widget_bg,
                    R.drawable.widget_pill_idle,
                    0xFF9CA6CC.toInt()
                )
            }

            views.setInt(R.id.widget_root, "setBackgroundResource", cardBg)
            views.setInt(R.id.widget_status_pill, "setBackgroundResource", pillBg)
            views.setTextViewText(R.id.widget_status_pill, pillText)
            views.setTextColor(R.id.widget_status_pill, accentColor)
            views.setTextColor(R.id.widget_chronometer, accentColor)
            views.setTextViewText(R.id.widget_next_bell, snapshot.nextBellLabel)

            if (!isCompact) {
                views.setTextViewText(R.id.widget_brand, "SuliBell")
                views.setTextViewText(R.id.widget_phase_detail, detailText)

                val pct = (snapshot.progress * 100f).toInt().coerceIn(0, 100)
                when (snapshot.phase) {
                    BellPhase.LESSON -> {
                        views.setViewVisibility(R.id.widget_progress_lesson, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_progress_break, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_before, View.GONE)
                        views.setProgressBar(R.id.widget_progress_lesson, 100, pct, false)
                    }
                    BellPhase.BREAK -> {
                        views.setViewVisibility(R.id.widget_progress_lesson, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_break, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_progress_before, View.GONE)
                        views.setProgressBar(R.id.widget_progress_break, 100, pct, false)
                    }
                    BellPhase.BEFORE -> {
                        views.setViewVisibility(R.id.widget_progress_lesson, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_break, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_before, View.VISIBLE)
                        views.setProgressBar(R.id.widget_progress_before, 100, pct, false)
                    }
                    BellPhase.AFTER, BellPhase.CLOSED -> {
                        views.setViewVisibility(R.id.widget_progress_lesson, View.VISIBLE)
                        views.setViewVisibility(R.id.widget_progress_break, View.GONE)
                        views.setViewVisibility(R.id.widget_progress_before, View.GONE)
                        views.setProgressBar(
                            R.id.widget_progress_lesson,
                            100,
                            if (snapshot.phase == BellPhase.AFTER) 100 else 0,
                            false
                        )
                    }
                }
            }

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

            if (!isCompact) {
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
            }

            return views
        }
    }
}
