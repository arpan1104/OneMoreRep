package com.jimmyjim.ironsync.data.remote

import android.content.Context
import androidx.room.withTransaction
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.jimmyjim.ironsync.IronSyncApp
import com.jimmyjim.ironsync.data.local.IronSyncDatabase
import com.jimmyjim.ironsync.data.local.entity.CrewFriendEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.atomic.AtomicBoolean

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Synced(val atMs: Long) : SyncState
    data class Error(val message: String) : SyncState
    data object LocalOnly : SyncState
}

@OptIn(FlowPreview::class)
class SyncManager(
    private val context: Context,
    private val db: IronSyncDatabase,
    private val supabase: SupabaseClient?,
    private val session: UserSessionManager
) {
    private val syncMutex = Mutex()
    private val pendingFollowUpSync = AtomicBoolean(false)

    @Volatile
    private var lastSyncedAtMs: Long = 0L

    @Volatile
    private var realtimeJob: Job? = null

    @Volatile
    private var activeChannel: RealtimeChannel? = null

    @Volatile
    var onRemoteAppAlertEvent: (suspend () -> Unit)? = null

    private val _state = MutableStateFlow<SyncState>(
        if (supabase == null) SyncState.LocalOnly else SyncState.Idle
    )
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private val _accountErasedEvent = MutableStateFlow(0L)
    val accountErasedEvent: StateFlow<Long> = _accountErasedEvent.asStateFlow()

    suspend fun evictUserFromLocalCache(targetUserId: String) {
        val cleanId = targetUserId.trim()
        if (cleanId.isBlank()) return
        db.withTransaction {
            db.crewFriendDao().deleteAllRefs(cleanId)
            db.personalRecordDao().deletePrEntriesForUser(cleanId)
            db.personalRecordDao().deleteRecordsForUser(cleanId)
            db.bodyWeightDao().deleteForUser(cleanId)
            db.bodyMeasurementDao().deleteForUser(cleanId)
            db.pendingDeleteDao().deleteForUser(cleanId)
            db.exerciseDao().deleteCustomByCreator(cleanId)
            db.profileDao().deleteById(cleanId)
        }
    }

    fun startRealtimeSync(scope: CoroutineScope) {
        val client = supabase ?: return
        if (client.auth.currentUserOrNull() == null) return
        if (realtimeJob?.isActive == true) return

        realtimeJob = scope.launch(Dispatchers.IO) {
            runCatching {
                val ch = client.channel("crew-sync-realtime")
                activeChannel = ch
                val crewChanges = merge(
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "pr_entries" },
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "personal_records" },
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "profiles" },
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "body_weights" },
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "crew_friends" },
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "custom_exercises" }
                )
                val alertChanges = merge(
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "app_notifications" },
                    ch.postgresChangeFlow<PostgresAction>(schema = "public") { table = "app_releases" }
                )
                ch.subscribe()
                launch {
                    crewChanges
                        .debounce(250L)
                        .collect { syncNow() }
                }
                launch {
                    alertChanges
                        .debounce(150L)
                        .collect { onRemoteAppAlertEvent?.invoke() }
                }
            }
        }
    }

    fun restartRealtimeSync(scope: CoroutineScope) {
        stopRealtimeSync(scope)
        startRealtimeSync(scope)
    }

    fun stopRealtimeSync(scope: CoroutineScope) {
        realtimeJob?.cancel()
        realtimeJob = null
        val prev = activeChannel
        activeChannel = null
        if (prev != null && supabase != null) {
            scope.launch(Dispatchers.IO) {
                runCatching { supabase.realtime.removeChannel(prev) }
            }
        }
    }

    fun enqueueBackgroundSync() {
        if (supabase == null) return
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "ironsync_cloud_sync",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    suspend fun syncIfStale(maxAgeMs: Long = 3_000L): Result<Unit> {
        val now = System.currentTimeMillis()
        if (_state.value is SyncState.Syncing) return Result.success(Unit)
        if (now - lastSyncedAtMs < maxAgeMs && _state.value is SyncState.Synced) {
            return Result.success(Unit)
        }
        return syncNow()
    }

    suspend fun syncNow(): Result<Unit> {
        // Coalesce overlapping callers cleanly so mutations queued mid-sync trigger exactly 1 follow-up pass.
        if (syncMutex.isLocked) {
            pendingFollowUpSync.set(true)
            return Result.success(Unit)
        }

        var lastResult: Result<Unit> = Result.success(Unit)
        syncMutex.withLock {
            do {
                pendingFollowUpSync.set(false)
                lastResult = executeSingleSyncPass()
            } while (pendingFollowUpSync.getAndSet(false) && lastResult.isSuccess)
        }
        return lastResult
    }

    private suspend fun executeSingleSyncPass(): Result<Unit> {
        val client = supabase ?: run {
            _state.value = SyncState.LocalOnly
            return Result.success(Unit)
        }
        val uid = client.auth.currentUserOrNull()?.id ?: run {
            _state.value = SyncState.Idle
            return Result.success(Unit)
        }

        _state.value = SyncState.Syncing
        return runCatching {
            if (isRemoteAccountErased(client)) {
                wipeErasedAccountLocally(client)
                _state.value = SyncState.Idle
                return Result.success(Unit)
            }
            pushPending(client, uid)
            pullCrew(client, uid)
            session.applyRemoteProfileAfterPull(uid)
            val now = System.currentTimeMillis()
            lastSyncedAtMs = now
            _state.value = SyncState.Synced(now)
        }.onFailure { err ->
            _state.value = SyncState.Error(err.message ?: "Sync failed")
            enqueueBackgroundSync()
        }
    }

    private suspend fun isRemoteAccountErased(client: SupabaseClient): Boolean {
        val firstCheck = runCatching { client.auth.retrieveUserForCurrentSession(updateSession = false) }
        if (firstCheck.isSuccess) return false

        val firstErr = firstCheck.exceptionOrNull() ?: return false
        if (isNetworkFailure(firstErr)) return false

        val refreshCheck = runCatching { client.auth.refreshCurrentSession() }
        if (refreshCheck.isSuccess) {
            val secondCheck = runCatching { client.auth.retrieveUserForCurrentSession(updateSession = false) }
            if (secondCheck.isSuccess) return false
            val secondErr = secondCheck.exceptionOrNull() ?: return false
            if (isNetworkFailure(secondErr)) return false
            return isAuthInvalidationError(secondErr)
        }

        val refreshErr = refreshCheck.exceptionOrNull() ?: firstErr
        if (isNetworkFailure(refreshErr)) return false
        return isAuthInvalidationError(refreshErr) || isAuthInvalidationError(firstErr)
    }

    private fun isNetworkFailure(err: Throwable): Boolean {
        var cur: Throwable? = err
        var depth = 0
        while (cur != null && depth < 8) {
            if (cur is HttpRequestException || cur is IOException) return true
            val msg = cur.message?.lowercase().orEmpty()
            if (msg.contains("unable to resolve host") ||
                msg.contains("failed to connect") ||
                msg.contains("timeout") ||
                msg.contains("network is unreachable") ||
                msg.contains("connection reset")
            ) {
                return true
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    private fun isAuthInvalidationError(err: Throwable): Boolean {
        val status = (err as? RestException)?.statusCode
        if (status != null && status in listOf(401, 403, 404)) return true
        val msg = generateSequence(err) { it.cause }
            .take(6)
            .mapNotNull { it.message?.lowercase() }
            .joinToString(" | ")
        return msg.contains("user from sub claim") ||
            msg.contains("does not exist") ||
            msg.contains("user_not_found") ||
            msg.contains("session_not_found") ||
            msg.contains("refresh_token_not_found") ||
            msg.contains("invalid_grant") ||
            msg.contains("bad_jwt") ||
            (status == 400 && (msg.contains("refresh token") || msg.contains("invalid jwt")))
    }

    private suspend fun wipeErasedAccountLocally(client: SupabaseClient) {
        realtimeJob?.cancel()
        realtimeJob = null
        val prev = activeChannel
        activeChannel = null
        if (prev != null) {
            runCatching { client.realtime.removeChannel(prev) }
        }
        runCatching { client.auth.signOut(SignOutScope.LOCAL) }
        runCatching { client.auth.clearSession() }
        db.withTransaction {
            db.crewFriendDao().clearAll()
            db.personalRecordDao().clearAllPrEntries()
            db.personalRecordDao().clearAllRecords()
            db.bodyWeightDao().clearAll()
            db.bodyMeasurementDao().clearAll()
            db.pendingDeleteDao().clearAll()
            db.exerciseDao().clearAllCustom()
            db.profileDao().clearAll()
        }
        session.resetAfterAccountDeleted()
        lastSyncedAtMs = 0L
        _accountErasedEvent.value = System.currentTimeMillis()
    }

    private suspend fun pushPending(client: SupabaseClient, uid: String) = coroutineScope {
        val pendingDeleteDao = db.pendingDeleteDao()
        val pendingDeletes = pendingDeleteDao.getForUser(uid)
        if (pendingDeletes.isNotEmpty()) {
            pendingDeletes.map { del ->
                async {
                    when (del.tableName) {
                        "pr_entries" -> client.postgrest["pr_entries"].delete {
                            filter {
                                eq("id", del.targetId)
                                eq("user_id", uid)
                            }
                        }
                        "personal_records" -> client.postgrest["personal_records"].delete {
                            filter {
                                eq("user_id", uid)
                                eq("exercise_id", del.targetId)
                            }
                        }
                        "body_weights" -> client.postgrest["body_weights"].delete {
                            filter {
                                eq("id", del.targetId)
                                eq("user_id", uid)
                            }
                        }
                        "body_measurements" -> client.postgrest["body_measurements"].delete {
                            filter {
                                eq("id", del.targetId)
                                eq("user_id", uid)
                            }
                        }
                    }
                    pendingDeleteDao.deleteById(del.id)
                }
            }.awaitAll()
        }

        // Upsert profile first so any FK references on custom_exercises/records never race on first sync
        val profileDao = db.profileDao()
        val pendingProfiles = profileDao.getPendingSync().filter { it.id == uid }
        if (pendingProfiles.isNotEmpty()) {
            client.postgrest["profiles"].upsert(pendingProfiles.map { it.toDto() })
            pendingProfiles.forEach { profileDao.markSynced(it.id) }
        }

        val customExJob = async {
            val exerciseDao = db.exerciseDao()
            val pendingCustom = exerciseDao.getCustomPendingSync()
            if (pendingCustom.isNotEmpty()) {
                client.postgrest["custom_exercises"].upsert(pendingCustom.map { it.toCustomDto(uid) })
                exerciseDao.markSynced(pendingCustom.map { it.id })
            }
        }

        val prEntriesJob = async {
            val prDao = db.personalRecordDao()
            val pendingEntries = prDao.getPendingPrEntries(uid)
            if (pendingEntries.isNotEmpty()) {
                client.postgrest["pr_entries"].upsert(pendingEntries.map { it.toDto() })
                prDao.markPrEntriesSynced(pendingEntries.map { it.id })
            }
        }

        val recordsJob = async {
            val prDao = db.personalRecordDao()
            val pendingRecords = prDao.getPendingRecords(uid)
            if (pendingRecords.isNotEmpty()) {
                client.postgrest["personal_records"].upsert(pendingRecords.map { it.toDto() })
                prDao.markRecordsSynced(uid, pendingRecords.map { it.exerciseId })
            }
        }

        val weightsJob = async {
            val bwDao = db.bodyWeightDao()
            val pendingWeights = bwDao.getPendingSync(uid)
            if (pendingWeights.isNotEmpty()) {
                client.postgrest["body_weights"].upsert(pendingWeights.map { it.toDto() })
                bwDao.markSynced(pendingWeights.map { it.id })
            }
        }

        val measurementsJob = async {
            val bmDao = db.bodyMeasurementDao()
            val pendingMeasurements = bmDao.getPendingSync(uid)
            if (pendingMeasurements.isNotEmpty()) {
                client.postgrest["body_measurements"].upsert(pendingMeasurements.map { it.toDto() })
                bmDao.markSynced(pendingMeasurements.map { it.id })
            }
        }

        awaitAll(customExJob, prEntriesJob, recordsJob, weightsJob, measurementsJob)
    }

    suspend fun searchCrewUsersByEmail(emailQuery: String): Result<List<CrewUserSearchDto>> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud sync is not configured"))
        if (client.auth.currentUserOrNull() == null) {
            return Result.failure(IllegalStateException("Sign in first to search friends by email"))
        }
        val clean = emailQuery.trim()
        if (clean.length < 2) return Result.success(emptyList())
        return runCatching {
            client.postgrest.rpc(
                function = "search_crew_users_by_email",
                parameters = buildJsonObject { put("search_email", clean) }
            ).decodeList<CrewUserSearchDto>()
        }
    }

    suspend fun addCrewFriendOptimisticLocal(friend: CrewUserSearchDto): Boolean {
        val client = supabase ?: return false
        val uid = client.auth.currentUserOrNull()?.id ?: return false
        if (friend.id == uid) return false
        val now = System.currentTimeMillis()
        db.withTransaction {
            val existing = db.profileDao().getProfile(friend.id)
            if (existing == null) {
                db.profileDao().upsert(
                    ProfileEntity(
                        id = friend.id,
                        displayName = friend.displayName,
                        email = friend.email,
                        avatarColor = friend.avatarColor,
                        avatarPhoto = friend.avatarPhoto,
                        updatedAt = now,
                        syncStatus = SyncStatus.SYNCED
                    )
                )
            }
            db.crewFriendDao().upsert(CrewFriendEntity(userId = uid, friendId = friend.id, createdAt = now))
        }
        return true
    }

    suspend fun addCrewFriendRemote(friendId: String): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud sync is not configured"))
        val uid = client.auth.currentUserOrNull()?.id
            ?: return Result.failure(IllegalStateException("Sign in first to add friends"))
        if (friendId == uid) return Result.failure(IllegalStateException("Cannot add yourself"))

        return runCatching {
            val dto = CrewFriendDto(userId = uid, friendId = friendId, createdAt = System.currentTimeMillis())
            client.postgrest["crew_friends"].upsert(dto)
            db.crewFriendDao().upsert(dto.toEntity())
            syncNow().getOrThrow()
        }.onFailure {
            db.crewFriendDao().deleteFriend(uid, friendId)
        }
    }

    suspend fun removeCrewFriend(friendId: String): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Cloud sync is not configured"))
        val uid = client.auth.currentUserOrNull()?.id
            ?: return Result.failure(IllegalStateException("Not signed in"))

        return runCatching {
            client.postgrest["crew_friends"].delete {
                filter {
                    eq("user_id", uid)
                    eq("friend_id", friendId)
                }
            }
            db.crewFriendDao().deleteFriend(uid, friendId)
        }
    }

    private suspend fun pullCrew(client: SupabaseClient, uid: String) = coroutineScope {
        val crewFriends = client.postgrest["crew_friends"].select {
            filter { eq("user_id", uid) }
        }.decodeList<CrewFriendDto>()

        val friendIds = crewFriends.map { it.friendId }.distinct()
        val visibleUserIds = (listOf(uid) + friendIds).distinct()

        // Parallelize all table pulls to cut sync latency ~5x
        val profilesDeferred = async {
            client.postgrest["profiles"].select {
                filter { isIn("id", visibleUserIds) }
            }.decodeList<ProfileDto>()
        }
        val customExercisesDeferred = async {
            client.postgrest["custom_exercises"].select().decodeList<CustomExerciseDto>()
        }
        val myPrEntriesDeferred = async {
            client.postgrest["pr_entries"].select {
                filter { eq("user_id", uid) }
                order("achieved_at", Order.DESCENDING)
                limit(5000)
            }.decodeList<PrEntryDto>()
        }
        val friendPrEntriesDeferred = async {
            if (friendIds.isNotEmpty()) {
                client.postgrest["pr_entries"].select {
                    filter { isIn("user_id", friendIds) }
                    order("achieved_at", Order.DESCENDING)
                    limit(2000)
                }.decodeList<PrEntryDto>()
            } else emptyList()
        }
        val recordsDeferred = async {
            client.postgrest["personal_records"].select {
                filter { isIn("user_id", visibleUserIds) }
            }.decodeList<PersonalRecordDto>()
        }
        val bodyWeightsDeferred = async {
            client.postgrest["body_weights"].select {
                filter { isIn("user_id", visibleUserIds) }
                order("measured_at", Order.DESCENDING)
                limit(2000)
            }.decodeList<BodyWeightDto>()
        }
        val bodyMeasurementsDeferred = async {
            client.postgrest["body_measurements"].select {
                filter { eq("user_id", uid) }
                order("measured_at", Order.DESCENDING)
                limit(3000)
            }.decodeList<BodyMeasurementDto>()
        }

        val profiles = profilesDeferred.await()
        val customExercises = customExercisesDeferred.await()
        val myPrEntries = myPrEntriesDeferred.await()
        val friendPrEntries = friendPrEntriesDeferred.await()
        val records = recordsDeferred.await()
        val bodyWeights = bodyWeightsDeferred.await()
        val bodyMeasurements = bodyMeasurementsDeferred.await()

        val mergedPrEntries = (myPrEntries + friendPrEntries).distinctBy { it.id }

        val pendingDeletesRemaining = db.pendingDeleteDao().getForUser(uid)
        val blockedPrIds = pendingDeletesRemaining.filter { it.tableName == "pr_entries" }.map { it.targetId }.toHashSet()
        val blockedRecordExIds = pendingDeletesRemaining.filter { it.tableName == "personal_records" }.map { it.targetId }.toHashSet()
        val blockedBwIds = pendingDeletesRemaining.filter { it.tableName == "body_weights" }.map { it.targetId }.toHashSet()
        val blockedBmIds = pendingDeletesRemaining.filter { it.tableName == "body_measurements" }.map { it.targetId }.toHashSet()

        val filteredEntries = mergedPrEntries.filterNot { it.userId == uid && it.id in blockedPrIds }
        val filteredRecords = records.filterNot { it.userId == uid && it.exerciseId in blockedRecordExIds }
        val filteredBodyWeights = bodyWeights.filterNot { it.userId == uid && it.id in blockedBwIds }
        val filteredMeasurements = bodyMeasurements.filterNot { it.id in blockedBmIds }

        db.withTransaction {
            db.crewFriendDao().clearForUser(uid)
            if (crewFriends.isNotEmpty()) {
                db.crewFriendDao().upsertAll(crewFriends.map { it.toEntity() })
            }

            // Preserve newer pending local profile edits before overwriting from server
            val localProfile = db.profileDao().getProfile(uid)
            val safeProfiles = profiles.map { dto ->
                if (dto.id == uid && localProfile != null && localProfile.syncStatus == "PENDING" && localProfile.updatedAt > dto.updatedAt) {
                    localProfile
                } else {
                    dto.toEntity()
                }
            }
            if (safeProfiles.isNotEmpty()) db.profileDao().upsertAll(safeProfiles)
            if (customExercises.isNotEmpty()) db.exerciseDao().insertAll(customExercises.map { it.toEntity() })

            // Reconcile server-side deletions for ALL visible users (yourself + crew friends)
            val serverEntriesByUser = mergedPrEntries.groupBy { it.userId }
            val serverRecordsByUser = records.groupBy { it.userId }
            val serverWeightsByUser = bodyWeights.groupBy { it.userId }

            for (user in visibleUserIds) {
                val serverPrIds = serverEntriesByUser[user].orEmpty().mapTo(HashSet()) { it.id }
                db.personalRecordDao().getSyncedPrEntryIds(user)
                    .filter { it !in serverPrIds }
                    .chunked(500)
                    .forEach { db.personalRecordDao().deletePrEntriesByIds(it) }

                val serverRecordExIds = serverRecordsByUser[user].orEmpty().mapTo(HashSet()) { it.exerciseId }
                db.personalRecordDao().getSyncedRecordExerciseIds(user)
                    .filter { it !in serverRecordExIds }
                    .chunked(500)
                    .forEach { db.personalRecordDao().deleteRecordsByExerciseIds(user, it) }

                val serverBwIds = serverWeightsByUser[user].orEmpty().mapTo(HashSet()) { it.id }
                db.bodyWeightDao().getSyncedIds(user)
                    .filter { it !in serverBwIds }
                    .chunked(500)
                    .forEach { db.bodyWeightDao().deleteByIds(it) }
            }

            val serverMyBmIds = bodyMeasurements.mapTo(HashSet()) { it.id }
            db.bodyMeasurementDao().getSyncedIds(uid)
                .filter { it !in serverMyBmIds }
                .chunked(500)
                .forEach { db.bodyMeasurementDao().deleteByIds(it) }

            if (filteredEntries.isNotEmpty()) db.personalRecordDao().upsertPrEntries(filteredEntries.map { it.toEntity() })
            if (filteredRecords.isNotEmpty()) db.personalRecordDao().upsertRecords(filteredRecords.map { it.toEntity() })
            if (filteredBodyWeights.isNotEmpty()) db.bodyWeightDao().upsertAll(filteredBodyWeights.map { it.toEntity() })
            if (filteredMeasurements.isNotEmpty()) db.bodyMeasurementDao().upsertAll(filteredMeasurements.map { it.toEntity() })

            // Purge stale cached users (e.g. deleted or removed accounts) and removed custom exercises
            val keepUserIds = (visibleUserIds + UserSessionManager.LOCAL_DEFAULT_USER_ID).distinct()
            if (keepUserIds.isNotEmpty()) {
                db.personalRecordDao().deletePrEntriesNotInUsers(keepUserIds)
                db.personalRecordDao().deleteRecordsNotInUsers(keepUserIds)
                db.bodyWeightDao().deleteNotInUsers(keepUserIds)
                db.bodyMeasurementDao().deleteNotInUsers(keepUserIds)
                db.profileDao().deleteNotInIds(keepUserIds)
            }
            val serverCustomIds = customExercises.mapTo(HashSet()) { it.id }
            db.exerciseDao().getSyncedCustomIds()
                .filter { it !in serverCustomIds }
                .chunked(500)
                .forEach { db.exerciseDao().deleteCustomByIds(it) }
        }
    }
}

class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? IronSyncApp ?: return Result.failure()
        val result = app.container.syncManager.syncNow()
        return if (result.isSuccess) Result.success() else Result.retry()
    }
}
