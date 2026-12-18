package com.jimmyjim.ironsync.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jimmyjim.ironsync.data.local.entity.CrewFriendEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CrewFriendDao {
    @Query("SELECT friend_id FROM crew_friends WHERE user_id = :userId")
    fun observeFriendIds(userId: String): Flow<List<String>>

    @Query(
        """
        SELECT p.* FROM profiles p
        INNER JOIN crew_friends cf ON p.id = cf.friend_id
        WHERE cf.user_id = :userId
        ORDER BY p.display_name ASC
        """
    )
    fun observeFriendProfiles(userId: String): Flow<List<ProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(friend: CrewFriendEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(friends: List<CrewFriendEntity>)

    @Query("DELETE FROM crew_friends WHERE user_id = :userId AND friend_id = :friendId")
    suspend fun deleteFriend(userId: String, friendId: String)

    @Query("DELETE FROM crew_friends WHERE user_id = :userId")
    suspend fun clearForUser(userId: String)

    @Query("DELETE FROM crew_friends WHERE user_id = :targetId OR friend_id = :targetId")
    suspend fun deleteAllRefs(targetId: String)

    @Query("DELETE FROM crew_friends")
    suspend fun clearAll()
}
