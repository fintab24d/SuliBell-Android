package com.sulibell.app

import android.app.Application
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.data.SuliBellRepository
import com.sulibell.app.notifications.BellAlarmScheduler
import com.sulibell.app.notifications.NotificationHelper
import com.sulibell.app.work.SchoolSyncWorker

class AppContainer(application: Application) {
    val cacheStore = SuliBellCacheStore(application)
    val repository = SuliBellRepository(cacheStore)
    val notificationHelper = NotificationHelper(application)
}

class SuliBellApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.notificationHelper.ensureChannels()
        SchoolSyncWorker.schedulePeriodic(this)
        BellAlarmScheduler.scheduleAll(this)
    }
}
