package com.jimmyjim.ironsync.data.local.dao

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlinx.coroutines.flow.Flow

@Immutable
data class ExerciseSummary(
    val id: String,
    val name: String,
    @ColumnInfo(name = "body_part") val bodyPart: String,
    val equipment: String,
    val target: String,
    val category: String,
    @ColumnInfo(name = "is_custom") val isCustom: Boolean
)

@Dao
interface ExerciseDao {

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun countExercises(): Int

    @Query("SELECT COUNT(*) FROM exercises WHERE name = ''")
    suspend fun countEmptyNames(): Int

    @Query("SELECT COUNT(*) FROM exercises WHERE popularity > 0")
    suspend fun countPopulatedExercises(): Int

    @Query("DELETE FROM exercises WHERE is_custom = 0")
    suspend fun deleteDefaultExercises()

    @Query("SELECT COUNT(*) FROM exercises")
    fun observeExerciseCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(exercise: ExerciseEntity)

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ExerciseEntity?

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ExerciseEntity?>

    @Query("SELECT id, name, body_part, equipment, target, category, is_custom FROM exercises WHERE id IN (:ids)")
    fun observeSummariesByIds(ids: List<String>): Flow<List<ExerciseSummary>>

    @Query(
        """
        SELECT id, name, body_part, equipment, target, category, is_custom FROM exercises
        WHERE name != ''
          AND (body_part IN (:tokens) OR target IN (:tokens))
        ORDER BY is_custom DESC, popularity DESC, name ASC
        LIMIT :limit
        """
    )
    fun observePopularForTokens(tokens: List<String>, limit: Int = 100): Flow<List<ExerciseSummary>>

    @Query(
        """
        SELECT id, name, body_part, equipment, target, category, is_custom FROM exercises
        WHERE name != ''
          AND (:bodyPart = '' OR body_part = :bodyPart OR target = :bodyPart)
          AND (:equipment = '' OR equipment = :equipment)
          AND (:category = '' OR category = :category)
        ORDER BY is_custom DESC, popularity DESC, name ASC
        LIMIT :limit
        """
    )
    fun observeFilteredSummaries(
        bodyPart: String,
        equipment: String,
        category: String,
        limit: Int = 200
    ): Flow<List<ExerciseSummary>>

    @Query(
        """
        SELECT exercises.id, exercises.name, exercises.body_part, exercises.equipment,
               exercises.target, exercises.category, exercises.is_custom
        FROM exercises
        JOIN exercises_fts ON exercises.rowid = exercises_fts.rowid
        WHERE exercises_fts MATCH :ftsQuery
          AND exercises.name != ''
          AND (:bodyPart = '' OR exercises.body_part = :bodyPart OR exercises.target = :bodyPart)
          AND (:equipment = '' OR exercises.equipment = :equipment)
          AND (:category = '' OR exercises.category = :category)
        ORDER BY exercises.is_custom DESC, exercises.popularity DESC, exercises.name ASC
        LIMIT :limit
        """
    )
    fun searchFtsSummaries(
        ftsQuery: String,
        bodyPart: String,
        equipment: String,
        category: String,
        limit: Int = 150
    ): Flow<List<ExerciseSummary>>

    @Query(
        """
        SELECT id, name, body_part, equipment, target, category, is_custom FROM exercises
        WHERE name != ''
        ORDER BY is_custom DESC, popularity DESC, name ASC
        """
    )
    suspend fun getAllSummariesOrdered(): List<ExerciseSummary>

    @Query("SELECT * FROM exercises WHERE is_custom = 1 AND sync_status = :status")
    suspend fun getCustomPendingSync(status: String = SyncStatus.PENDING): List<ExerciseEntity>

    @Query("UPDATE exercises SET sync_status = :status WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>, status: String = SyncStatus.SYNCED)

    @Query("SELECT id FROM exercises WHERE is_custom = 1 AND sync_status = :status")
    suspend fun getSyncedCustomIds(status: String = SyncStatus.SYNCED): List<String>

    @Query("DELETE FROM exercises WHERE is_custom = 1 AND id IN (:ids)")
    suspend fun deleteCustomByIds(ids: List<String>)

    @Query("DELETE FROM exercises WHERE is_custom = 1 AND created_by = :userId")
    suspend fun deleteCustomByCreator(userId: String)

    @Query("DELETE FROM exercises WHERE is_custom = 1")
    suspend fun clearAllCustom()
}
