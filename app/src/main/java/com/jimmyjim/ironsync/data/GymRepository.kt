package com.jimmyjim.ironsync.data

import androidx.room.withTransaction
import com.jimmyjim.ironsync.data.local.IronSyncDatabase
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.local.dao.FeedPrEntryRow
import com.jimmyjim.ironsync.data.local.dao.LeaderboardEntryRow
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryHistoryWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryWithMuscles
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.local.entity.PendingDeleteEntity
import com.jimmyjim.ironsync.data.local.entity.PersonalRecordEntity
import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import com.jimmyjim.ironsync.data.remote.SyncManager
import com.jimmyjim.ironsync.data.remote.UserSessionManager
import com.jimmyjim.ironsync.domain.ExerciseSearchMatcher
import com.jimmyjim.ironsync.domain.PrEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.util.UUID

data class ManualPrResult(
    val entry: PrEntryEntity,
    val isNewBest1rm: Boolean,
    val isNewMaxWeight: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class GymRepository(
    private val db: IronSyncDatabase,
    private val session: UserSessionManager,
    private val syncManager: SyncManager
) {
    private val exerciseDao = db.exerciseDao()
    private val prDao = db.personalRecordDao()
    private val bwDao = db.bodyWeightDao()
    private val measurementDao = db.bodyMeasurementDao()
    private val profileDao = db.profileDao()
    private val crewFriendDao = db.crewFriendDao()
    private val pendingDeleteDao = db.pendingDeleteDao()

    fun observeExerciseCount(): Flow<Int> = exerciseDao.observeExerciseCount()

    fun searchExercises(
        query: String,
        bodyPart: String = "",
        equipment: String = "",
        category: String = ""
    ): Flow<List<ExerciseSummary>> {
        val normalized = ExerciseSearchMatcher.normalizeQuery(query)
        val ftsQuery = PrEngine.buildFtsQuery(normalized)
        if (ftsQuery.isBlank()) {
            return exerciseDao.observeFilteredSummaries(bodyPart = bodyPart, equipment = equipment, category = category)
        }
        return exerciseDao.searchFtsSummaries(
            ftsQuery = ftsQuery,
            bodyPart = bodyPart,
            equipment = equipment,
            category = category
        ).map { ftsHits ->
            if (ftsHits.size >= 12) {
                ftsHits
            } else {
                val all = exerciseDao.getAllSummariesOrdered()
                val fuzzyHits = ExerciseSearchMatcher.fuzzySearch(
                    candidates = all,
                    rawQuery = query,
                    bodyPart = bodyPart,
                    equipment = equipment,
                    category = category
                )
                (ftsHits + fuzzyHits).distinctBy { it.id }.take(150)
            }
        }.flowOn(Dispatchers.Default)
    }

    fun observeExerciseSummaries(ids: List<String>): Flow<List<ExerciseSummary>> =
        if (ids.isEmpty()) flowOf(emptyList()) else exerciseDao.observeSummariesByIds(ids)

    fun observePopularForTokens(tokens: List<String>): Flow<List<ExerciseSummary>> =
        if (tokens.isEmpty()) flowOf(emptyList()) else exerciseDao.observePopularForTokens(tokens)

    fun observeExercise(id: String): Flow<ExerciseEntity?> = exerciseDao.observeById(id)

    suspend fun getExerciseById(id: String): ExerciseEntity? = exerciseDao.getById(id)

    fun observeUserRecords(): Flow<List<PersonalRecordEntity>> =
        session.userId.flatMapLatest { uid -> prDao.observeUserRecords(uid) }

    fun observeUserRecordsWithExercise(): Flow<List<PersonalRecordWithExercise>> =
        session.userId.flatMapLatest { uid -> prDao.observeUserRecordsWithExercise(uid) }

    fun observeCrewRecordsWithExercise(): Flow<List<PersonalRecordWithExercise>> =
        session.userId.flatMapLatest { uid -> prDao.observeCrewRecordsWithExercise(uid) }

    fun observeRecordsWithExerciseForUser(targetUserId: String): Flow<List<PersonalRecordWithExercise>> =
        prDao.observeUserRecordsWithExercise(targetUserId)

    fun observeUserPrEntries(): Flow<List<PrEntryEntity>> =
        session.userId.flatMapLatest { uid -> prDao.observeUserPrEntries(uid) }

    fun observeUserPrHistoryWithExercise(): Flow<List<PrEntryHistoryWithExercise>> =
        session.userId.flatMapLatest { uid -> prDao.observeUserPrHistoryWithExercise(uid) }

    fun observePrHistoryWithExerciseForUser(targetUserId: String): Flow<List<PrEntryHistoryWithExercise>> =
        prDao.observeUserPrHistoryWithExercise(targetUserId, limit = 500)

    fun observeUserPrEntriesWithMuscles(): Flow<List<PrEntryWithMuscles>> =
        session.userId.flatMapLatest { uid -> prDao.observeUserPrEntriesWithMuscles(uid) }

    fun observePrEntriesWithMusclesForUser(targetUserId: String): Flow<List<PrEntryWithMuscles>> =
        prDao.observeUserPrEntriesWithMuscles(targetUserId)

    fun observeUserEntriesForExercise(exerciseId: String): Flow<List<PrEntryEntity>> =
        session.userId.flatMapLatest { uid -> prDao.observeUserEntriesForExercise(uid, exerciseId) }

    fun observeEntriesForUserExercise(targetUserId: String, exerciseId: String): Flow<List<PrEntryEntity>> =
        prDao.observeUserEntriesForExercise(targetUserId, exerciseId)

    fun observeUserRecordForExercise(exerciseId: String): Flow<PersonalRecordEntity?> =
        session.userId.flatMapLatest { uid -> prDao.observeRecord(uid, exerciseId) }

    fun observeLeaderboard(exerciseId: String): Flow<List<LeaderboardEntryRow>> =
        session.userId.flatMapLatest { uid -> prDao.observeLeaderboardForExercise(uid, exerciseId) }

    fun observeCrewPrEntries(): Flow<List<FeedPrEntryRow>> =
        session.userId.flatMapLatest { uid -> prDao.observeCrewPrEntries(uid) }

    fun observeBodyWeights(): Flow<List<BodyWeightEntity>> =
        session.userId.flatMapLatest { uid -> bwDao.observeAll(uid) }

    fun observeBodyWeightsForUser(targetUserId: String): Flow<List<BodyWeightEntity>> =
        bwDao.observeAll(targetUserId)

    fun observeBodyMeasurements(): Flow<List<BodyMeasurementEntity>> =
        session.userId.flatMapLatest { uid -> measurementDao.observeForUser(uid) }

    fun observePendingSyncCount(): Flow<Int> =
        prDao.observePendingPrCount()

    fun observeCurrentProfile(): Flow<ProfileEntity?> =
        session.userId.flatMapLatest { uid -> profileDao.observeProfile(uid) }

    fun observeProfileForUser(targetUserId: String): Flow<ProfileEntity?> =
        profileDao.observeProfile(targetUserId)

    fun observeFriendProfiles(): Flow<List<ProfileEntity>> =
        session.userId.flatMapLatest { uid -> crewFriendDao.observeFriendProfiles(uid) }

    fun observeAllProfiles(): Flow<List<ProfileEntity>> =
        profileDao.observeAllProfiles()

    suspend fun logManualPr(
        exerciseId: String,
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        note: String,
        achievedAt: Long
    ): ManualPrResult {
        val uid = session.userId.value
        val cleanReps = reps.coerceAtLeast(1)
        val cleanWeight = weightKg.coerceAtLeast(0.0)
        val est1rm = PrEngine.estimate1RmKg(cleanWeight, cleanReps)
        val now = System.currentTimeMillis()

        val entry = PrEntryEntity(
            id = UUID.randomUUID().toString(),
            userId = uid,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            weightKg = cleanWeight,
            reps = cleanReps,
            estimated1rmKg = est1rm,
            note = note.trim(),
            achievedAt = achievedAt,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING
        )

        var isNewBest1rm = false
        var isNewMaxWeight = false

        db.withTransaction {
            val prevRecord = prDao.getRecord(uid, exerciseId)
            isNewBest1rm = est1rm > 0.0 && est1rm > (prevRecord?.best1rmKg ?: 0.0)
            isNewMaxWeight = cleanWeight > 0.0 && cleanWeight > (prevRecord?.maxWeightKg ?: 0.0)

            prDao.upsertPrEntry(entry)
            pendingDeleteDao.deleteMatch(uid, "personal_records", exerciseId)
            val allEntries = prDao.getUserEntriesForExercise(uid, exerciseId)
            val recomputed = PrEngine.recomputeRecord(uid, exerciseId, allEntries, now)
            if (recomputed != null) {
                prDao.upsertRecord(recomputed)
            }
        }
        syncManager.enqueueBackgroundSync()
        return ManualPrResult(entry, isNewBest1rm, isNewMaxWeight)
    }

    suspend fun deletePrEntry(entryId: String) {
        snapshotAndDeletePrEntry(entryId)
    }

    suspend fun snapshotAndDeletePrEntry(entryId: String): PrEntryEntity? {
        val existing = prDao.getPrEntryById(entryId) ?: return null
        val now = System.currentTimeMillis()
        db.withTransaction {
            prDao.deletePrEntry(entryId)
            if (existing.userId != UserSessionManager.LOCAL_DEFAULT_USER_ID) {
                pendingDeleteDao.upsert(
                    PendingDeleteEntity(
                        id = "pr_entries:$entryId",
                        tableName = "pr_entries",
                        userId = existing.userId,
                        targetId = entryId,
                        createdAt = now
                    )
                )
            }
            val remaining = prDao.getUserEntriesForExercise(existing.userId, existing.exerciseId)
            val recomputed = PrEngine.recomputeRecord(existing.userId, existing.exerciseId, remaining, now)
            if (recomputed != null) {
                prDao.upsertRecord(recomputed)
            } else {
                prDao.deleteRecord(existing.userId, existing.exerciseId)
                if (existing.userId != UserSessionManager.LOCAL_DEFAULT_USER_ID) {
                    pendingDeleteDao.upsert(
                        PendingDeleteEntity(
                            id = "personal_records:${existing.userId}:${existing.exerciseId}",
                            tableName = "personal_records",
                            userId = existing.userId,
                            targetId = existing.exerciseId,
                            createdAt = now
                        )
                    )
                }
            }
        }
        syncManager.enqueueBackgroundSync()
        return existing
    }

    suspend fun restorePrEntry(entry: PrEntryEntity) {
        val now = System.currentTimeMillis()
        val restored = entry.copy(updatedAt = now, syncStatus = SyncStatus.PENDING)
        db.withTransaction {
            pendingDeleteDao.deleteMatch(entry.userId, "pr_entries", entry.id)
            pendingDeleteDao.deleteMatch(entry.userId, "personal_records", entry.exerciseId)
            prDao.upsertPrEntry(restored)
            val allEntries = prDao.getUserEntriesForExercise(entry.userId, entry.exerciseId)
            val recomputed = PrEngine.recomputeRecord(entry.userId, entry.exerciseId, allEntries, now)
            if (recomputed != null) {
                prDao.upsertRecord(recomputed)
            }
        }
        syncManager.enqueueBackgroundSync()
    }

    suspend fun updatePrEntry(
        entryId: String,
        weightKg: Double,
        reps: Int,
        note: String,
        achievedAt: Long
    ): PrEntryEntity? {
        val existing = prDao.getPrEntryById(entryId) ?: return null
        val cleanReps = reps.coerceAtLeast(1)
        val cleanWeight = weightKg.coerceAtLeast(0.0)
        val est1rm = PrEngine.estimate1RmKg(cleanWeight, cleanReps)
        val now = System.currentTimeMillis()
        val updated = existing.copy(
            weightKg = cleanWeight,
            reps = cleanReps,
            estimated1rmKg = est1rm,
            note = note.trim(),
            achievedAt = achievedAt,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING
        )
        db.withTransaction {
            prDao.upsertPrEntry(updated)
            pendingDeleteDao.deleteMatch(existing.userId, "personal_records", existing.exerciseId)
            val allEntries = prDao.getUserEntriesForExercise(existing.userId, existing.exerciseId)
            val recomputed = PrEngine.recomputeRecord(existing.userId, existing.exerciseId, allEntries, now)
            if (recomputed != null) {
                prDao.upsertRecord(recomputed)
            }
        }
        syncManager.enqueueBackgroundSync()
        return updated
    }

    suspend fun getPrEntryById(entryId: String): PrEntryEntity? = prDao.getPrEntryById(entryId)

    suspend fun logBodyWeight(weightKg: Double, note: String, measuredAt: Long) {
        val uid = session.userId.value
        val now = System.currentTimeMillis()
        bwDao.upsert(
            BodyWeightEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                weightKg = weightKg.coerceAtLeast(1.0),
                note = note.trim(),
                measuredAt = measuredAt,
                updatedAt = now,
                syncStatus = SyncStatus.PENDING
            )
        )
        syncManager.enqueueBackgroundSync()
    }

    suspend fun deleteBodyWeight(id: String) {
        snapshotAndDeleteBodyWeight(id)
    }

    suspend fun snapshotAndDeleteBodyWeight(id: String): BodyWeightEntity? {
        val existing = bwDao.getById(id) ?: return null
        val now = System.currentTimeMillis()
        db.withTransaction {
            bwDao.deleteById(id)
            if (existing.userId != UserSessionManager.LOCAL_DEFAULT_USER_ID) {
                pendingDeleteDao.upsert(
                    PendingDeleteEntity(
                        id = "body_weights:$id",
                        tableName = "body_weights",
                        userId = existing.userId,
                        targetId = id,
                        createdAt = now
                    )
                )
            }
        }
        syncManager.enqueueBackgroundSync()
        return existing
    }

    suspend fun restoreBodyWeight(entry: BodyWeightEntity) {
        val now = System.currentTimeMillis()
        db.withTransaction {
            pendingDeleteDao.deleteMatch(entry.userId, "body_weights", entry.id)
            bwDao.upsert(entry.copy(updatedAt = now, syncStatus = SyncStatus.PENDING))
        }
        syncManager.enqueueBackgroundSync()
    }

    suspend fun logBodyMeasurement(siteId: String, valueCm: Double, note: String, measuredAt: Long) {
        val uid = session.userId.value
        val now = System.currentTimeMillis()
        measurementDao.upsert(
            BodyMeasurementEntity(
                id = UUID.randomUUID().toString(),
                userId = uid,
                siteId = siteId,
                valueCm = valueCm.coerceAtLeast(1.0),
                note = note.trim(),
                measuredAt = measuredAt,
                updatedAt = now,
                syncStatus = SyncStatus.PENDING
            )
        )
        syncManager.enqueueBackgroundSync()
    }

    suspend fun deleteBodyMeasurement(id: String) {
        val existing = measurementDao.getById(id) ?: return
        val now = System.currentTimeMillis()
        db.withTransaction {
            measurementDao.deleteById(id)
            if (existing.userId != UserSessionManager.LOCAL_DEFAULT_USER_ID) {
                pendingDeleteDao.upsert(
                    PendingDeleteEntity(
                        id = "body_measurements:$id",
                        tableName = "body_measurements",
                        userId = existing.userId,
                        targetId = id,
                        createdAt = now
                    )
                )
            }
        }
        syncManager.enqueueBackgroundSync()
    }

    suspend fun setGoalWeight(goalKg: Double?) {
        session.setGoalWeight(goalKg)
        syncManager.enqueueBackgroundSync()
    }

    suspend fun createCustomExercise(
        name: String,
        bodyPart: String,
        target: String,
        equipment: String,
        category: String,
        instructions: String
    ): ExerciseEntity {
        val uid = session.userId.value
        val entity = ExerciseEntity(
            id = "custom_${UUID.randomUUID()}",
            name = name.trim(),
            bodyPart = bodyPart.ifBlank { "other" },
            equipment = equipment.ifBlank { "other" },
            target = target.ifBlank { bodyPart.ifBlank { "other" } },
            category = category.ifBlank { "strength" },
            instructions = instructions.trim(),
            isCustom = true,
            createdBy = uid,
            updatedAt = System.currentTimeMillis(),
            syncStatus = SyncStatus.PENDING
        )
        exerciseDao.upsert(entity)
        syncManager.enqueueBackgroundSync()
        return entity
    }
}
