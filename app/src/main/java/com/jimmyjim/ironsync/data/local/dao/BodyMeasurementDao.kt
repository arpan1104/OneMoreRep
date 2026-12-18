package com.jimmyjim.ironsync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyMeasurementDao {
    @Query("SELECT * FROM body_measurements WHERE user_id = :userId ORDER BY measured_at DESC")
    fun observeForUser(userId: String): Flow<List<BodyMeasurementEntity>>

    @Query("SELECT * FROM body_measurements WHERE user_id = :userId AND sync_status = 'PENDING'")
    suspend fun getPendingSync(userId: String): List<BodyMeasurementEntity>

    @Query("SELECT id FROM body_measurements WHERE user_id = :userId AND sync_status = 'SYNCED'")
    suspend fun getSyncedIds(userId: String): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BodyMeasurementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<BodyMeasurementEntity>)

    @Query("UPDATE body_measurements SET sync_status = 'SYNCED' WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>)

    @Query("UPDATE body_measurements SET user_id = :newUserId, sync_status = 'PENDING' WHERE user_id = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("SELECT * FROM body_measurements WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BodyMeasurementEntity?

    @Query("DELETE FROM body_measurements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM body_measurements WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("DELETE FROM body_measurements WHERE user_id = :userId")
    suspend fun deleteForUser(userId: String)

    @Query("DELETE FROM body_measurements WHERE user_id NOT IN (:keepUserIds)")
    suspend fun deleteNotInUsers(keepUserIds: List<String>)

    @Query("DELETE FROM body_measurements")
    suspend fun clearAll()
}
