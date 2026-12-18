package com.jimmyjim.ironsync.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "personal_records",
    primaryKeys = ["user_id", "exercise_id"],
    indices = [
        Index(value = ["exercise_id", "best_1rm_kg"]),
        Index(value = ["sync_status"])
    ]
)
data class PersonalRecordEntity(
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: String,
    @ColumnInfo(name = "exercise_name")
    val exerciseName: String,
    @ColumnInfo(name = "max_weight_kg")
    val maxWeightKg: Double = 0.0,
    @ColumnInfo(name = "max_weight_reps")
    val maxWeightReps: Int = 0,
    @ColumnInfo(name = "max_weight_date")
    val maxWeightDate: Long = 0L,
    @ColumnInfo(name = "best_1rm_kg")
    val best1rmKg: Double = 0.0,
    @ColumnInfo(name = "best_1rm_weight_kg")
    val best1rmWeightKg: Double = 0.0,
    @ColumnInfo(name = "best_1rm_reps")
    val best1rmReps: Int = 0,
    @ColumnInfo(name = "best_1rm_date")
    val best1rmDate: Long = 0L,
    @ColumnInfo(name = "max_reps")
    val maxReps: Int = 0,
    @ColumnInfo(name = "max_reps_weight_kg")
    val maxRepsWeightKg: Double = 0.0,
    @ColumnInfo(name = "max_reps_date")
    val maxRepsDate: Long = 0L,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = SyncStatus.PENDING
)
