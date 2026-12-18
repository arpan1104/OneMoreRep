package com.jimmyjim.ironsync.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jimmyjim.ironsync.IronSyncApp

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? IronSyncApp ?: return Result.success()
        ReminderScheduler.checkAndFireDailyCatchUp(applicationContext)
        app.container.appUpdater.checkAndNotifyBackground()
        app.container.appUpdater.checkAnnouncementsAndNotify()
        return Result.success()
    }
}
