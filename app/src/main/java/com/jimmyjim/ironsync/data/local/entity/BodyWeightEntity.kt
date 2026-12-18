package com.jimmyjim.ironsync.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "body_weights",
    indices = [
        Index(value = ["user_id", "measured_at"]),
        Index(value = ["sync_status"])
    ]
)
data class BodyWeightEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "weight_kg")
    val weightKg: Double,
    val note: String = "",
    @ColumnInfo(name = "measured_at")
    val measuredAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = SyncStatus.PENDING
)
