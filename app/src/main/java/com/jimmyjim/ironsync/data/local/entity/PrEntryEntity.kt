package com.jimmyjim.ironsync.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "pr_entries",
    indices = [
        Index(value = ["user_id", "exercise_id", "achieved_at"]),
        Index(value = ["achieved_at"]),
        Index(value = ["sync_status"])
    ]
)
data class PrEntryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "exercise_name")
    val exerciseName: String,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double,
    val reps: Int,
    @ColumnInfo(name = "estimated_1rm_kg")
    val estimated1rmKg: Double,
    val note: String = "",
    @ColumnInfo(name = "achieved_at")
    val achievedAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = SyncStatus.PENDING
)
