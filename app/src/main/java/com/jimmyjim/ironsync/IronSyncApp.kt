package com.jimmyjim.ironsync

import android.app.Application
import com.jimmyjim.ironsync.notifications.ReminderScheduler

class IronSyncApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        ReminderScheduler.scheduleAll(this)
    }
}
