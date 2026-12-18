package com.jimmyjim.ironsync.data.config

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Immutable
@Serializable
data class DivisionSpec(
    val number: Int,
    val roman: String
)

@Immutable
@Serializable
data class GroupTierConfig(
    val id: String,
    val label: String,
    val floorKg: Double,
    val capKg: Double,
    val svgMuscleIds: List<String> = emptyList(),
    val isPlaceholder: Boolean = false
)

@Immutable
@Serializable
data class ExerciseTierConfig(
    val group: String,
    val k: Double
)

@Immutable
@Serializable
data class MuscleTierCatalog(
    val tiers: List<String>,
    val divisions: List<DivisionSpec>,
    val groups: List<GroupTierConfig>,
    val exercises: Map<String, ExerciseTierConfig>
)

object MuscleTierConfigLoader {
    private val json = Json { ignoreUnknownKeys = true }

    val defaultCatalog: MuscleTierCatalog by lazy {
        val stream = MuscleTierConfigLoader::class.java.classLoader
            ?.getResourceAsStream("muscle_tier_config.json")
            ?: MuscleTierConfigLoader::class.java.getResourceAsStream("/muscle_tier_config.json")
            ?: error("Missing muscle_tier_config.json resource")
        val raw = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        json.decodeFromString<MuscleTierCatalog>(raw)
    }
}
