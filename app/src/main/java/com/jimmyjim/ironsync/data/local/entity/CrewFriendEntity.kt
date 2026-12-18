package com.jimmyjim.ironsync.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity

@Entity(
    tableName = "crew_friends",
    primaryKeys = ["user_id", "friend_id"]
)
data class CrewFriendEntity(
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "friend_id")
    val friendId: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
