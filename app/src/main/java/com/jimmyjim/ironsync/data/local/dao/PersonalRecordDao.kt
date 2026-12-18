package com.jimmyjim.ironsync.data.local.dao

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.PersonalRecordEntity
import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlinx.coroutines.flow.Flow

data class LeaderboardEntryRow(
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "display_name") val displayName: String?,
    @ColumnInfo(name = "avatar_color") val avatarColor: Long?,
    @ColumnInfo(name = "avatar_photo") val avatarPhoto: String?,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "max_weight_kg") val maxWeightKg: Double,
    @ColumnInfo(name = "max_weight_reps") val maxWeightReps: Int,
    @ColumnInfo(name = "best_1rm_kg") val best1rmKg: Double,
    @ColumnInfo(name = "best_1rm_weight_kg") val best1rmWeightKg: Double,
    @ColumnInfo(name = "best_1rm_reps") val best1rmReps: Int,
    @ColumnInfo(name = "max_reps") val maxReps: Int
)

data class FeedPrEntryRow(
    val id: String,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    val reps: Int,
    @ColumnInfo(name = "estimated_1rm_kg") val estimated1rmKg: Double,
    val note: String,
    @ColumnInfo(name = "achieved_at") val achievedAt: Long,
    @ColumnInfo(name = "author_name") val authorName: String?,
    @ColumnInfo(name = "author_color") val authorColor: Long?,
    @ColumnInfo(name = "author_photo") val authorPhoto: String?
)

@Immutable
data class PersonalRecordWithExercise(
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "max_weight_kg") val maxWeightKg: Double,
    @ColumnInfo(name = "max_weight_reps") val maxWeightReps: Int,
    @ColumnInfo(name = "max_weight_date") val maxWeightDate: Long,
    @ColumnInfo(name = "best_1rm_kg") val best1rmKg: Double,
    @ColumnInfo(name = "best_1rm_weight_kg") val best1rmWeightKg: Double,
    @ColumnInfo(name = "best_1rm_reps") val best1rmReps: Int,
    @ColumnInfo(name = "best_1rm_date") val best1rmDate: Long,
    @ColumnInfo(name = "max_reps") val maxReps: Int,
    @ColumnInfo(name = "max_reps_weight_kg") val maxRepsWeightKg: Double,
    @ColumnInfo(name = "max_reps_date") val maxRepsDate: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "body_part") val bodyPart: String,
    val target: String,
    val equipment: String
)

@Immutable
data class PrEntryHistoryWithExercise(
    val id: String,
    @ColumnInfo(name = "user_id") val userId: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    val reps: Int,
    @ColumnInfo(name = "estimated_1rm_kg") val estimated1rmKg: Double,
    val note: String,
    @ColumnInfo(name = "achieved_at") val achievedAt: Long,
    @ColumnInfo(name = "body_part") val bodyPart: String,
    val target: String
)

@Immutable
data class PrEntryWithMuscles(
    val id: String,
    @ColumnInfo(name = "exercise_id") val exerciseId: String,
    @ColumnInfo(name = "exercise_name") val exerciseName: String,
    @ColumnInfo(name = "weight_kg") val weightKg: Double,
    val reps: Int,
    @ColumnInfo(name = "estimated_1rm_kg") val estimated1rmKg: Double,
    @ColumnInfo(name = "achieved_at") val achievedAt: Long,
    @ColumnInfo(name = "body_part") val bodyPart: String?,
    val target: String?,
    @ColumnInfo(name = "secondary_muscles") val secondaryMuscles: String?
)

@Dao
interface PersonalRecordDao {

    @Query("SELECT * FROM personal_records WHERE user_id = :userId AND exercise_id = :exerciseId LIMIT 1")
    suspend fun getRecord(userId: String, exerciseId: String): PersonalRecordEntity?

    @Query("SELECT * FROM personal_records WHERE user_id = :userId AND exercise_id = :exerciseId LIMIT 1")
    fun observeRecord(userId: String, exerciseId: String): Flow<PersonalRecordEntity?>

    @Query("SELECT * FROM personal_records WHERE user_id = :userId ORDER BY updated_at DESC")
    fun observeUserRecords(userId: String): Flow<List<PersonalRecordEntity>>

    @Query(
        """
        SELECT pr.user_id, pr.exercise_id, pr.exercise_name,
               pr.max_weight_kg, pr.max_weight_reps, pr.max_weight_date,
               pr.best_1rm_kg, pr.best_1rm_weight_kg, pr.best_1rm_reps, pr.best_1rm_date,
               pr.max_reps, pr.max_reps_weight_kg, pr.max_reps_date, pr.updated_at,
               COALESCE(e.body_part, '') AS body_part,
               COALESCE(e.target, '') AS target,
               COALESCE(e.equipment, '') AS equipment
        FROM personal_records pr
        LEFT JOIN exercises e ON pr.exercise_id = e.id
        WHERE pr.user_id = :userId
        ORDER BY pr.best_1rm_kg DESC, pr.updated_at DESC
        """
    )
    fun observeUserRecordsWithExercise(userId: String): Flow<List<PersonalRecordWithExercise>>

    @Query(
        """
        SELECT pr.user_id, pr.exercise_id, pr.exercise_name,
               pr.max_weight_kg, pr.max_weight_reps, pr.max_weight_date,
               pr.best_1rm_kg, pr.best_1rm_weight_kg, pr.best_1rm_reps, pr.best_1rm_date,
               pr.max_reps, pr.max_reps_weight_kg, pr.max_reps_date, pr.updated_at,
               COALESCE(e.body_part, '') AS body_part,
               COALESCE(e.target, '') AS target,
               COALESCE(e.equipment, '') AS equipment
        FROM personal_records pr
        LEFT JOIN exercises e ON pr.exercise_id = e.id
        WHERE pr.user_id = :userId
           OR pr.user_id IN (SELECT friend_id FROM crew_friends WHERE user_id = :userId)
        ORDER BY pr.best_1rm_kg DESC, pr.updated_at DESC
        """
    )
    fun observeCrewRecordsWithExercise(userId: String): Flow<List<PersonalRecordWithExercise>>

    @Query("SELECT * FROM pr_entries WHERE user_id = :userId ORDER BY achieved_at DESC LIMIT :limit")
    fun observeUserPrEntries(userId: String, limit: Int = 100): Flow<List<PrEntryEntity>>

    @Query(
        """
        SELECT p.id, p.user_id, p.exercise_id, p.exercise_name, p.weight_kg, p.reps,
               p.estimated_1rm_kg, p.note, p.achieved_at,
               COALESCE(e.body_part, '') AS body_part,
               COALESCE(e.target, '') AS target
        FROM pr_entries p
        LEFT JOIN exercises e ON p.exercise_id = e.id
        WHERE p.user_id = :userId
        ORDER BY p.achieved_at DESC
        LIMIT :limit
        """
    )
    fun observeUserPrHistoryWithExercise(userId: String, limit: Int = 200): Flow<List<PrEntryHistoryWithExercise>>

    @Query(
        """
        SELECT p.id, p.exercise_id, p.exercise_name, p.weight_kg, p.reps, p.estimated_1rm_kg, p.achieved_at,
               e.body_part, e.target, e.secondary_muscles
        FROM pr_entries p
        LEFT JOIN exercises e ON p.exercise_id = e.id
        WHERE p.user_id = :userId
        ORDER BY p.achieved_at ASC
        """
    )
    fun observeUserPrEntriesWithMuscles(userId: String): Flow<List<PrEntryWithMuscles>>

    @Query("SELECT * FROM pr_entries WHERE user_id = :userId AND exercise_id = :exerciseId ORDER BY achieved_at ASC")
    fun observeUserEntriesForExercise(userId: String, exerciseId: String): Flow<List<PrEntryEntity>>

    @Query("SELECT * FROM pr_entries WHERE user_id = :userId AND exercise_id = :exerciseId ORDER BY achieved_at ASC")
    suspend fun getUserEntriesForExercise(userId: String, exerciseId: String): List<PrEntryEntity>

    @Query("SELECT * FROM pr_entries WHERE id = :id LIMIT 1")
    suspend fun getPrEntryById(id: String): PrEntryEntity?

    @Query(
        """
        SELECT pr.user_id, p.display_name, p.avatar_color, p.avatar_photo, pr.exercise_id, pr.exercise_name,
               pr.max_weight_kg, pr.max_weight_reps, pr.best_1rm_kg, pr.best_1rm_weight_kg,
               pr.best_1rm_reps, pr.max_reps
        FROM personal_records pr
        LEFT JOIN profiles p ON pr.user_id = p.id
        WHERE pr.exercise_id = :exerciseId
          AND (
              pr.user_id = :userId
              OR pr.user_id IN (SELECT friend_id FROM crew_friends WHERE user_id = :userId)
          )
        ORDER BY pr.best_1rm_kg DESC, pr.max_weight_kg DESC
        """
    )
    fun observeLeaderboardForExercise(userId: String, exerciseId: String): Flow<List<LeaderboardEntryRow>>

    @Query(
        """
        SELECT e.id, e.user_id, e.exercise_id, e.exercise_name,
               e.weight_kg, e.reps, e.estimated_1rm_kg, e.note, e.achieved_at,
               p.display_name AS author_name, p.avatar_color AS author_color, p.avatar_photo AS author_photo
        FROM pr_entries e
        LEFT JOIN profiles p ON e.user_id = p.id
        WHERE e.user_id IN (SELECT friend_id FROM crew_friends WHERE user_id = :userId)
        ORDER BY e.achieved_at DESC
        LIMIT :limit
        """
    )
    fun observeCrewPrEntries(userId: String, limit: Int = 120): Flow<List<FeedPrEntryRow>>

    @Query("SELECT COUNT(*) FROM pr_entries WHERE sync_status = 'PENDING'")
    fun observePendingPrCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: PersonalRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecords(records: List<PersonalRecordEntity>)

    @Query("DELETE FROM personal_records WHERE user_id = :userId AND exercise_id = :exerciseId")
    suspend fun deleteRecord(userId: String, exerciseId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrEntry(entry: PrEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPrEntries(entries: List<PrEntryEntity>)

    @Query("DELETE FROM pr_entries WHERE id = :id")
    suspend fun deletePrEntry(id: String)

    @Query("SELECT id FROM pr_entries WHERE user_id = :userId AND sync_status = :status")
    suspend fun getSyncedPrEntryIds(userId: String, status: String = SyncStatus.SYNCED): List<String>

    @Query("DELETE FROM pr_entries WHERE id IN (:ids)")
    suspend fun deletePrEntriesByIds(ids: List<String>)

    @Query("SELECT exercise_id FROM personal_records WHERE user_id = :userId AND sync_status = :status")
    suspend fun getSyncedRecordExerciseIds(userId: String, status: String = SyncStatus.SYNCED): List<String>

    @Query("DELETE FROM personal_records WHERE user_id = :userId AND exercise_id IN (:exerciseIds)")
    suspend fun deleteRecordsByExerciseIds(userId: String, exerciseIds: List<String>)

    @Query("SELECT * FROM personal_records WHERE user_id = :userId AND sync_status = :status")
    suspend fun getPendingRecords(userId: String, status: String = SyncStatus.PENDING): List<PersonalRecordEntity>

    @Query("SELECT * FROM pr_entries WHERE user_id = :userId AND sync_status = :status")
    suspend fun getPendingPrEntries(userId: String, status: String = SyncStatus.PENDING): List<PrEntryEntity>

    @Query("UPDATE personal_records SET sync_status = :status WHERE user_id = :userId AND exercise_id IN (:exerciseIds)")
    suspend fun markRecordsSynced(userId: String, exerciseIds: List<String>, status: String = SyncStatus.SYNCED)

    @Query("UPDATE pr_entries SET sync_status = :status WHERE id IN (:ids)")
    suspend fun markPrEntriesSynced(ids: List<String>, status: String = SyncStatus.SYNCED)

    @Query("UPDATE personal_records SET user_id = :newUserId, sync_status = 'PENDING' WHERE user_id = :oldUserId")
    suspend fun reassignRecordsUser(oldUserId: String, newUserId: String)

    @Query("UPDATE pr_entries SET user_id = :newUserId, sync_status = 'PENDING' WHERE user_id = :oldUserId")
    suspend fun reassignEntriesUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM pr_entries WHERE user_id = :userId")
    suspend fun deletePrEntriesForUser(userId: String)

    @Query("DELETE FROM personal_records WHERE user_id = :userId")
    suspend fun deleteRecordsForUser(userId: String)

    @Query("DELETE FROM pr_entries WHERE user_id NOT IN (:keepUserIds)")
    suspend fun deletePrEntriesNotInUsers(keepUserIds: List<String>)

    @Query("DELETE FROM personal_records WHERE user_id NOT IN (:keepUserIds)")
    suspend fun deleteRecordsNotInUsers(keepUserIds: List<String>)

    @Query("DELETE FROM pr_entries")
    suspend fun clearAllPrEntries()

    @Query("DELETE FROM personal_records")
    suspend fun clearAllRecords()
}
