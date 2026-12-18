package com.jimmyjim.ironsync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    fun observeProfile(id: String): Flow<ProfileEntity?>

    @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
    suspend fun getProfile(id: String): ProfileEntity?

    @Query("SELECT * FROM profiles ORDER BY display_name ASC")
    fun observeAllProfiles(): Flow<List<ProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(profiles: List<ProfileEntity>)

    @Query("SELECT * FROM profiles WHERE sync_status = :status")
    suspend fun getPendingSync(status: String = SyncStatus.PENDING): List<ProfileEntity>

    @Query("UPDATE profiles SET sync_status = :status WHERE id = :id")
    suspend fun markSynced(id: String, status: String = SyncStatus.SYNCED)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM profiles WHERE id NOT IN (:keepIds)")
    suspend fun deleteNotInIds(keepIds: List<String>)

    @Query("DELETE FROM profiles")
    suspend fun clearAll()
}
