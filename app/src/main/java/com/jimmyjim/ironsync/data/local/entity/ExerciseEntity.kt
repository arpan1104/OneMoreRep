package com.jimmyjim.ironsync.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "exercises",
    indices = [
        Index(value = ["body_part"]),
        Index(value = ["equipment"]),
        Index(value = ["target"]),
        Index(value = ["category"]),
        Index(value = ["is_custom"]),
        Index(value = ["popularity"])
    ]
)
data class ExerciseEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "body_part")
    val bodyPart: String = "",
    val equipment: String = "",
    val target: String = "",
    @ColumnInfo(name = "secondary_muscles")
    val secondaryMuscles: String = "",
    val category: String = "strength",
    val description: String = "",
    val instructions: String = "",
    @ColumnInfo(name = "is_custom")
    val isCustom: Boolean = false,
    @ColumnInfo(name = "created_by")
    val createdBy: String? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = 0L,
    @ColumnInfo(name = "sync_status")
    val syncStatus: String = SyncStatus.SYNCED,
    val popularity: Int = 0
)

@Fts4(contentEntity = ExerciseEntity::class)
@Entity(tableName = "exercises_fts")
data class ExerciseFtsEntity(
    val name: String,
    @ColumnInfo(name = "body_part")
    val bodyPart: String,
    val target: String,
    @ColumnInfo(name = "secondary_muscles")
    val secondaryMuscles: String,
    val equipment: String,
    val category: String
)
