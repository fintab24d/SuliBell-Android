package com.sulibell.app.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sulibell.app.SuliBellApp
import com.sulibell.app.notifications.BellAlarmScheduler
import com.sulibell.app.widget.SuliBellWidgetProvider
import java.util.concurrent.TimeUnit

class SchoolSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SuliBellApp ?: return Result.success()
        val syncResult = app.container.repository.syncSchoolData()
        if (syncResult.isSuccess) {
            SuliBellWidgetProvider.updateAllWidgets(applicationContext)
            BellAlarmScheduler.scheduleAll(applicationContext)
            return Result.success()
        }
        return Result.retry()
    }

    companion object {
        private const val WORK_NAME = "sulibell_periodic_sync"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SchoolSyncWorker>(3, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
