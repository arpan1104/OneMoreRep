package com.jimmyjim.ironsync.data.local

import android.content.Context
import androidx.room.withTransaction
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class RawExerciseJson(
    val id: String,
    val name: String,
    val bodyPart: String = "",
    val equipment: String = "",
    val target: String = "",
    val secondaryMuscles: List<String> = emptyList(),
    val category: String = "strength",
    val description: String = "",
    val instructions: List<String> = emptyList(),
    val popularity: Int = 0
)

object ExerciseAssetSeeder {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun ensureSeeded(context: Context, db: IronSyncDatabase) = withContext(Dispatchers.IO) {
        val exerciseDao = db.exerciseDao()
        // Re-seed default exercises if empty, legacy <1000 set, containing blank names, or missing popularity scores
        if (exerciseDao.countExercises() < 1000 ||
            exerciseDao.countEmptyNames() > 0 ||
            exerciseDao.countPopulatedExercises() < 1000
        ) {
            val rawText = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString<List<RawExerciseJson>>(rawText)
            val entities = parsed
                .filter { it.name.isNotBlank() }
                .map { item ->
                    ExerciseEntity(
                        id = item.id,
                        name = item.name.trim(),
                        bodyPart = item.bodyPart,
                        equipment = item.equipment,
                        target = item.target,
                        secondaryMuscles = item.secondaryMuscles.joinToString(", "),
                        category = item.category.ifBlank { "strength" },
                        description = item.description,
                        instructions = item.instructions.joinToString("\n"),
                        isCustom = false,
                        createdBy = null,
                        updatedAt = 0L,
                        syncStatus = SyncStatus.SYNCED,
                        popularity = item.popularity
                    )
                }
            db.withTransaction {
                exerciseDao.deleteDefaultExercises()
                entities.chunked(300).forEach { chunk ->
                    exerciseDao.insertAll(chunk)
                }
            }
        }
    }
}
