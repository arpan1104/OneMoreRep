package com.jimmyjim.ironsync

import android.content.Context
import com.jimmyjim.ironsync.data.GymRepository
import com.jimmyjim.ironsync.data.local.ExerciseAssetSeeder
import com.jimmyjim.ironsync.data.local.IronSyncDatabase
import com.jimmyjim.ironsync.data.remote.AppUpdater
import com.jimmyjim.ironsync.data.remote.SupabaseProvider
import com.jimmyjim.ironsync.data.remote.SyncManager
import com.jimmyjim.ironsync.data.remote.UserSessionManager
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val appContext: Context = context.applicationContext

    val database: IronSyncDatabase = IronSyncDatabase.build(context)
    val supabase: SupabaseClient? = SupabaseProvider.createClientIfConfigured()
    val sessionManager = UserSessionManager(context, database, supabase)
    val syncManager = SyncManager(context, database, supabase, sessionManager)
    val appUpdater = AppUpdater(context, supabase)
    val repository = GymRepository(database, sessionManager, syncManager)

    init {
        syncManager.onRemoteAppAlertEvent = {
            appUpdater.checkAndNotifyBackground()
            appUpdater.checkAnnouncementsAndNotify()
        }
        supabase?.let { client ->
            appScope.launch {
                client.auth.sessionStatus.collect { status ->
                    when (status) {
                        is SessionStatus.Authenticated -> {
                            sessionManager.refreshAuthFromClient()
                            syncManager.startRealtimeSync(appScope)
                            syncManager.syncIfStale(3_000L)
                            appUpdater.checkAnnouncementsAndNotify()
                        }
                        is SessionStatus.NotAuthenticated -> {
                            sessionManager.handleUnauthenticatedSession()
                        }
                        SessionStatus.Initializing,
                        is SessionStatus.RefreshFailure -> Unit
                    }
                }
            }
        }
        appScope.launch {
            ExerciseAssetSeeder.ensureSeeded(context, database)
            sessionManager.ensureLocalProfile()
            sessionManager.awaitAndRefreshAuth()
            syncManager.syncNow()
            syncManager.startRealtimeSync(appScope)
            appUpdater.checkForUpdate(manual = false)
            appUpdater.checkAnnouncementsAndNotify()
        }
    }

    fun onForeground() {
        appScope.launch {
            sessionManager.awaitAndRefreshAuth()
            syncManager.startRealtimeSync(appScope)
            syncManager.syncIfStale(3_000L)
            appUpdater.checkForUpdate(manual = false)
            appUpdater.checkAnnouncementsAndNotify()
        }
    }

    fun restartRealtimeSync() {
        syncManager.restartRealtimeSync(appScope)
    }
}
