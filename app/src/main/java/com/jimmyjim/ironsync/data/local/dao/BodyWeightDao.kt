package com.jimmyjim.ironsync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface BodyWeightDao {
    @Query("SELECT * FROM body_weights WHERE user_id = :userId ORDER BY measured_at DESC")
    fun observeAll(userId: String): Flow<List<BodyWeightEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: BodyWeightEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<BodyWeightEntity>)

    @Query("SELECT * FROM body_weights WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BodyWeightEntity?

    @Query("DELETE FROM body_weights WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT id FROM body_weights WHERE user_id = :userId AND sync_status = :status")
    suspend fun getSyncedIds(userId: String, status: String = SyncStatus.SYNCED): List<String>

    @Query("DELETE FROM body_weights WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Query("SELECT * FROM body_weights WHERE user_id = :userId AND sync_status = :status")
    suspend fun getPendingSync(userId: String, status: String = SyncStatus.PENDING): List<BodyWeightEntity>

    @Query("UPDATE body_weights SET sync_status = :status WHERE id IN (:ids)")
    suspend fun markSynced(ids: List<String>, status: String = SyncStatus.SYNCED)

    @Query("UPDATE body_weights SET user_id = :newUserId, sync_status = 'PENDING' WHERE user_id = :oldUserId")
    suspend fun reassignUser(oldUserId: String, newUserId: String)

    @Query("DELETE FROM body_weights WHERE user_id = :userId")
    suspend fun deleteForUser(userId: String)

    @Query("DELETE FROM body_weights WHERE user_id NOT IN (:keepUserIds)")
    suspend fun deleteNotInUsers(keepUserIds: List<String>)

    @Query("DELETE FROM body_weights")
    suspend fun clearAll()
}
