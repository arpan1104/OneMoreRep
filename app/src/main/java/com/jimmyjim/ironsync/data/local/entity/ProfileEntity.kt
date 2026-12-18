package com.jimmyjim.ironsync.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "display_name")
    val displayName: String,
    @ColumnInfo(name = "email")
    val email: String = "",
    @ColumnInfo(name = "avatar_color")
    val avatarColor: Long = 0xFFA3E635L,
    @ColumnInfo(name = "avatar_photo")
    val avatarPhoto: String = "",
    @ColumnInfo(name = "preferred_unit")
    val preferredUnit: String = "KG",
    @ColumnInfo(name = "goal_weight_kg")
    val goalWeightKg: Double? = null,
    @ColumnInfo(name = "key_lifts_json")
    val keyLiftsJson: String = "",
    @ColumnInfo(name = "workout_split_json")
    val workoutSplitJson: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = SyncStatus.SYNCED
)
