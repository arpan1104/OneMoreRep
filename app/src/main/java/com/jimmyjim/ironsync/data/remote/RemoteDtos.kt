package com.jimmyjim.ironsync.data.remote

import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.CrewFriendEntity
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.local.entity.PersonalRecordEntity
import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val email: String = "",
    @SerialName("avatar_color") val avatarColor: Long = 0xFFA3E635L,
    @SerialName("avatar_photo") val avatarPhoto: String = "",
    @SerialName("preferred_unit") val preferredUnit: String = "KG",
    @SerialName("goal_weight_kg") val goalWeightKg: Double? = null,
    @SerialName("key_lifts_json") val keyLiftsJson: String = "",
    @SerialName("workout_split_json") val workoutSplitJson: String = "",
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun toEntity() = ProfileEntity(
        id = id,
        displayName = displayName,
        email = email,
        avatarColor = avatarColor,
        avatarPhoto = avatarPhoto,
        preferredUnit = preferredUnit,
        goalWeightKg = goalWeightKg,
        keyLiftsJson = keyLiftsJson,
        workoutSplitJson = workoutSplitJson,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

fun ProfileEntity.toDto() = ProfileDto(
    id = id,
    displayName = displayName,
    email = email,
    avatarColor = avatarColor,
    avatarPhoto = avatarPhoto,
    preferredUnit = preferredUnit,
    goalWeightKg = goalWeightKg,
    keyLiftsJson = keyLiftsJson,
    workoutSplitJson = workoutSplitJson,
    updatedAt = updatedAt
)

@Serializable
data class CrewFriendDto(
    @SerialName("user_id") val userId: String,
    @SerialName("friend_id") val friendId: String,
    @SerialName("created_at") val createdAt: Long = 0L
) {
    fun toEntity() = CrewFriendEntity(
        userId = userId,
        friendId = friendId,
        createdAt = createdAt
    )
}

@Serializable
data class CrewUserSearchDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val email: String = "",
    @SerialName("avatar_color") val avatarColor: Long = 0xFFA3E635L,
    @SerialName("avatar_photo") val avatarPhoto: String = "",
    @SerialName("is_friend") val isFriend: Boolean = false
)

@Serializable
data class CustomExerciseDto(
    val id: String,
    val name: String,
    @SerialName("body_part") val bodyPart: String = "",
    val equipment: String = "",
    val target: String = "",
    @SerialName("secondary_muscles") val secondaryMuscles: String = "",
    val category: String = "strength",
    val description: String = "",
    val instructions: String = "",
    @SerialName("created_by") val createdBy: String,
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun toEntity() = ExerciseEntity(
        id = id,
        name = name,
        bodyPart = bodyPart,
        equipment = equipment,
        target = target,
        secondaryMuscles = secondaryMuscles,
        category = category,
        description = description,
        instructions = instructions,
        isCustom = true,
        createdBy = createdBy,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

fun ExerciseEntity.toCustomDto(fallbackUserId: String) = CustomExerciseDto(
    id = id,
    name = name,
    bodyPart = bodyPart,
    equipment = equipment,
    target = target,
    secondaryMuscles = secondaryMuscles,
    category = category,
    description = description,
    instructions = instructions,
    createdBy = createdBy?.takeIf { it.isNotBlank() && it != UserSessionManager.LOCAL_DEFAULT_USER_ID } ?: fallbackUserId,
    updatedAt = updatedAt
)

@Serializable
data class AppNotificationDto(
    val id: String = "",
    val title: String,
    val body: String,
    @SerialName("target_user_id") val targetUserId: String? = null,
    @SerialName("created_at") val createdAt: String = ""
)

@Serializable
data class AppNotificationInsertDto(
    val title: String,
    val body: String,
    @SerialName("target_user_id") val targetUserId: String? = null
)

@Serializable
data class AdminTargetUserDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val email: String = "",
    @SerialName("avatar_color") val avatarColor: Long = 0xFFA3E635L,
    @SerialName("avatar_photo") val avatarPhoto: String = ""
)

@Serializable
data class PrEntryDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("exercise_name") val exerciseName: String,
    @SerialName("weight_kg") val weightKg: Double = 0.0,
    val reps: Int = 1,
    @SerialName("estimated_1rm_kg") val estimated1rmKg: Double = 0.0,
    val note: String = "",
    @SerialName("achieved_at") val achievedAt: Long,
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun toEntity() = PrEntryEntity(
        id = id,
        userId = userId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        weightKg = weightKg,
        reps = reps,
        estimated1rmKg = estimated1rmKg,
        note = note,
        achievedAt = achievedAt,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

fun PrEntryEntity.toDto() = PrEntryDto(
    id = id,
    userId = userId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    weightKg = weightKg,
    reps = reps,
    estimated1rmKg = estimated1rmKg,
    note = note,
    achievedAt = achievedAt,
    updatedAt = updatedAt
)

@Serializable
data class PersonalRecordDto(
    @SerialName("user_id") val userId: String,
    @SerialName("exercise_id") val exerciseId: String,
    @SerialName("exercise_name") val exerciseName: String,
    @SerialName("max_weight_kg") val maxWeightKg: Double = 0.0,
    @SerialName("max_weight_reps") val maxWeightReps: Int = 0,
    @SerialName("max_weight_date") val maxWeightDate: Long = 0L,
    @SerialName("best_1rm_kg") val best1rmKg: Double = 0.0,
    @SerialName("best_1rm_weight_kg") val best1rmWeightKg: Double = 0.0,
    @SerialName("best_1rm_reps") val best1rmReps: Int = 0,
    @SerialName("best_1rm_date") val best1rmDate: Long = 0L,
    @SerialName("max_reps") val maxReps: Int = 0,
    @SerialName("max_reps_weight_kg") val maxRepsWeightKg: Double = 0.0,
    @SerialName("max_reps_date") val maxRepsDate: Long = 0L,
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun toEntity() = PersonalRecordEntity(
        userId = userId,
        exerciseId = exerciseId,
        exerciseName = exerciseName,
        maxWeightKg = maxWeightKg,
        maxWeightReps = maxWeightReps,
        maxWeightDate = maxWeightDate,
        best1rmKg = best1rmKg,
        best1rmWeightKg = best1rmWeightKg,
        best1rmReps = best1rmReps,
        best1rmDate = best1rmDate,
        maxReps = maxReps,
        maxRepsWeightKg = maxRepsWeightKg,
        maxRepsDate = maxRepsDate,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

fun PersonalRecordEntity.toDto() = PersonalRecordDto(
    userId = userId,
    exerciseId = exerciseId,
    exerciseName = exerciseName,
    maxWeightKg = maxWeightKg,
    maxWeightReps = maxWeightReps,
    maxWeightDate = maxWeightDate,
    best1rmKg = best1rmKg,
    best1rmWeightKg = best1rmWeightKg,
    best1rmReps = best1rmReps,
    best1rmDate = best1rmDate,
    maxReps = maxReps,
    maxRepsWeightKg = maxRepsWeightKg,
    maxRepsDate = maxRepsDate,
    updatedAt = updatedAt
)

@Serializable
data class BodyWeightDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("weight_kg") val weightKg: Double,
    val note: String = "",
    @SerialName("measured_at") val measuredAt: Long,
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun toEntity() = BodyWeightEntity(
        id = id,
        userId = userId,
        weightKg = weightKg,
        note = note,
        measuredAt = measuredAt,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

fun BodyWeightEntity.toDto() = BodyWeightDto(
    id = id,
    userId = userId,
    weightKg = weightKg,
    note = note,
    measuredAt = measuredAt,
    updatedAt = updatedAt
)

@Serializable
data class BodyMeasurementDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("site_id") val siteId: String,
    @SerialName("value_cm") val valueCm: Double,
    val note: String = "",
    @SerialName("measured_at") val measuredAt: Long,
    @SerialName("updated_at") val updatedAt: Long = 0L
) {
    fun toEntity() = BodyMeasurementEntity(
        id = id,
        userId = userId,
        siteId = siteId,
        valueCm = valueCm,
        note = note,
        measuredAt = measuredAt,
        updatedAt = updatedAt,
        syncStatus = SyncStatus.SYNCED
    )
}

fun BodyMeasurementEntity.toDto() = BodyMeasurementDto(
    id = id,
    userId = userId,
    siteId = siteId,
    valueCm = valueCm,
    note = note,
    measuredAt = measuredAt,
    updatedAt = updatedAt
)

@Serializable
data class DatabaseTableUsageDto(
    @SerialName("table_name") val tableName: String,
    val label: String = "",
    val category: String = "other",
    @SerialName("live_rows") val liveRows: Long = 0L,
    @SerialName("heap_bytes") val heapBytes: Long = 0L,
    @SerialName("index_bytes") val indexBytes: Long = 0L,
    @SerialName("toast_bytes") val toastBytes: Long = 0L,
    @SerialName("total_bytes") val totalBytes: Long = 0L
)

@Serializable
data class DatabaseUsageReportDto(
    @SerialName("collected_at_ms") val collectedAtMs: Long = 0L,
    @SerialName("db_total_bytes") val dbTotalBytes: Long = 0L,
    @SerialName("db_free_limit_bytes") val dbFreeLimitBytes: Long = 524_288_000L,
    @SerialName("public_total_bytes") val publicTotalBytes: Long = 0L,
    @SerialName("auth_total_bytes") val authTotalBytes: Long = 0L,
    @SerialName("storage_schema_bytes") val storageSchemaBytes: Long = 0L,
    @SerialName("realtime_schema_bytes") val realtimeSchemaBytes: Long = 0L,
    @SerialName("system_catalog_bytes") val systemCatalogBytes: Long = 0L,
    @SerialName("storage_bucket_bytes") val storageBucketBytes: Long = 0L,
    @SerialName("storage_bucket_free_limit_bytes") val storageBucketFreeLimitBytes: Long = 1_073_741_824L,
    @SerialName("storage_bucket_files") val storageBucketFiles: Int = 0,
    @SerialName("avatar_photo_bytes") val avatarPhotoBytes: Long = 0L,
    @SerialName("avatar_photo_count") val avatarPhotoCount: Int = 0,
    @SerialName("registered_users_count") val registeredUsersCount: Int = 0,
    @SerialName("refresh_tokens_count") val refreshTokensCount: Int = 0,
    @SerialName("refresh_tokens_recent_count") val refreshTokensRecentCount: Int = 0,
    @SerialName("project_age_days") val projectAgeDays: Double = 1.0,
    @SerialName("recent_window_days") val recentWindowDays: Double = 1.0,
    @SerialName("pr_entries_total_count") val prEntriesTotalCount: Int = 0,
    @SerialName("body_weights_total_count") val bodyWeightsTotalCount: Int = 0,
    @SerialName("body_measurements_total_count") val bodyMeasurementsTotalCount: Int = 0,
    @SerialName("custom_exercises_total_count") val customExercisesTotalCount: Int = 0,
    @SerialName("notifications_total_count") val notificationsTotalCount: Int = 0,
    @SerialName("pr_entries_recent_count") val prEntriesRecentCount: Int = 0,
    @SerialName("body_weights_recent_count") val bodyWeightsRecentCount: Int = 0,
    @SerialName("body_measurements_recent_count") val bodyMeasurementsRecentCount: Int = 0,
    @SerialName("custom_exercises_recent_count") val customExercisesRecentCount: Int = 0,
    @SerialName("notifications_recent_count") val notificationsRecentCount: Int = 0,
    val tables: List<DatabaseTableUsageDto> = emptyList()
)

@Serializable
data class RegistrationCapacityDto(
    @SerialName("registered_users") val registeredUsers: Int = 0,
    @SerialName("max_users") val maxUsers: Int = 30,
    @SerialName("remaining_slots") val remainingSlots: Int = 30,
    @SerialName("is_full") val isFull: Boolean = false
)
