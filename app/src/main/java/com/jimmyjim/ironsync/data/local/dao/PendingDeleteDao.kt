package com.jimmyjim.ironsync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.PendingDeleteEntity

@Dao
interface PendingDeleteDao {
    @Query("SELECT * FROM pending_deletes WHERE user_id = :userId ORDER BY created_at ASC")
    suspend fun getForUser(userId: String): List<PendingDeleteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PendingDeleteEntity)

    @Query("DELETE FROM pending_deletes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM pending_deletes WHERE user_id = :userId AND table_name = :tableName AND target_id = :targetId")
    suspend fun deleteMatch(userId: String, tableName: String, targetId: String)

    @Query("DELETE FROM pending_deletes WHERE user_id = :userId")
    suspend fun deleteForUser(userId: String)

    @Query("DELETE FROM pending_deletes")
    suspend fun clearAll()
}
