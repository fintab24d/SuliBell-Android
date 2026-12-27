package com.sulibell.app

import android.app.Application
import com.sulibell.app.data.SuliBellCacheStore
import com.sulibell.app.data.SuliBellRepository
import com.sulibell.app.notifications.BellAlarmScheduler
import com.sulibell.app.notifications.NotificationHelper
import com.sulibell.app.work.SchoolSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val cacheStore = SuliBellCacheStore(application)
    val repository = SuliBellRepository(cacheStore)
    val notificationHelper = NotificationHelper(application)
}

class SuliBellApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.notificationHelper.ensureChannels()
            SchoolSyncWorker.schedulePeriodic(this@SuliBellApp)
            BellAlarmScheduler.scheduleAll(this@SuliBellApp)
        }
    }
}
