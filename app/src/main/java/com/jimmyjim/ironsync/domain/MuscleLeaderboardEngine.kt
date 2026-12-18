package com.jimmyjim.ironsync.domain

import androidx.compose.runtime.Immutable
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import kotlin.math.abs

enum class MuscleLeaderboardCriterion(val id: String, val label: String) {
    FULL_BODY("full_body", "Full Body"),
    CHEST("chest", "Chest"),
    SHOULDER("shoulder", "Shoulder"),
    BACK("back", "Back"),
    BICEP("bicep", "Bicep"),
    TRICEP("tricep", "Tricep"),
    LEG("leg", "Leg"),
    ABS("abs", "Abs");

    companion object {
        val MUSCLE_GROUPS: List<MuscleLeaderboardCriterion> = entries.filter { it != FULL_BODY }
    }
}

@Immutable
data class MuscleLeaderboardRank(
    val userId: String,
    val displayName: String,
    val avatarColor: Long,
    val avatarPhoto: String = "",
    val isCurrentUser: Boolean,
    val totalScoreKg: Double,
    val topLiftName: String,
    val topLift1rmKg: Double,
    val topLiftWeightKg: Double,
    val topLiftReps: Int,
    val liftCount: Int,
    val commonExerciseCount: Int = 0,
    val commonExerciseNames: List<String> = emptyList()
)

enum class ComparisonWinner { YOU, FRIEND, TIE }

@Immutable
data class PrComparisonItem(
    val exerciseId: String,
    val exerciseName: String,
    val bodyPart: String,
    val target: String,
    val criterion: MuscleLeaderboardCriterion?,
    val myRecord: PersonalRecordWithExercise?,
    val friendRecord: PersonalRecordWithExercise?,
    val winner: ComparisonWinner,
    val deltaKg: Double
)

@Immutable
data class PrComparisonSummary(
    val items: List<PrComparisonItem>,
    val yourWins: Int,
    val friendWins: Int,
    val ties: Int
)

object MuscleLeaderboardEngine {

    fun mapToCriterion(target: String?, bodyPart: String?, exerciseName: String? = null): MuscleLeaderboardCriterion? {
        val mapped = MuscleGrowthEngine.mapTokenToMuscleId(target)
            ?: MuscleGrowthEngine.mapTokenToMuscleId(bodyPart)
        return when (mapped) {
            "chest" -> MuscleLeaderboardCriterion.CHEST
            "shoulders" -> MuscleLeaderboardCriterion.SHOULDER
            "back", "trapezius", "lowerback" -> MuscleLeaderboardCriterion.BACK
            "biceps", "forearm" -> {
                val lowerName = exerciseName.orEmpty().lowercase()
                if (lowerName.contains("tricep") || lowerName.contains("pushdown") || lowerName.contains("skullcrusher") || lowerName.contains("kickback")) {
                    MuscleLeaderboardCriterion.TRICEP
                } else {
                    MuscleLeaderboardCriterion.BICEP
                }
            }
            "triceps" -> MuscleLeaderboardCriterion.TRICEP
            "quads", "hamstrings", "glutes", "calves" -> MuscleLeaderboardCriterion.LEG
            "abdomen", "obliques" -> MuscleLeaderboardCriterion.ABS
            else -> null
        }
    }

    fun computeLeaderboard(
        profiles: List<ProfileEntity>,
        allRecords: List<PersonalRecordWithExercise>,
        currentUserId: String,
        criterion: MuscleLeaderboardCriterion
    ): List<MuscleLeaderboardRank> {
        val recordsByUser = allRecords.groupBy { it.userId }
        val uniqueProfiles = profiles.distinctBy { it.id }

        val activePerUser = uniqueProfiles.mapNotNull { profile ->
            val userRecs = recordsByUser[profile.id].orEmpty()
                .filter { rec ->
                    criterion == MuscleLeaderboardCriterion.FULL_BODY ||
                        mapToCriterion(rec.target, rec.bodyPart, rec.exerciseName) == criterion
                }
                .filter { it.best1rmKg > 0.0 || it.maxWeightKg > 0.0 || it.maxReps > 0 }
            if (userRecs.isEmpty()) null else profile to userRecs
        }

        if (activePerUser.isEmpty()) return emptyList()

        val commonIds: Set<String>? = if (activePerUser.size >= 2) {
            val intersection = activePerUser
                .map { (_, recs) -> recs.map { it.exerciseId }.toHashSet() }
                .reduce { acc, set -> acc.apply { retainAll(set) } }
            if (intersection.isEmpty()) return emptyList()
            intersection
        } else {
            null
        }

        val commonCount = commonIds?.size ?: 0
        val commonNames = if (commonIds != null) {
            activePerUser.first().second
                .filter { it.exerciseId in commonIds }
                .map { it.exerciseName }
                .distinct()
                .sorted()
        } else {
            emptyList()
        }

        return activePerUser.mapNotNull { (profile, userRecs) ->
            val scoredRecs = if (commonIds != null) {
                userRecs.filter { it.exerciseId in commonIds }
            } else {
                userRecs
            }
            if (scoredRecs.isEmpty()) return@mapNotNull null

            val sortedByStrength = scoredRecs.sortedWith(
                compareByDescending<PersonalRecordWithExercise> { it.best1rmKg }
                    .thenByDescending { it.maxWeightKg }
                    .thenByDescending { it.maxReps }
            )
            val topLift = sortedByStrength.first()
            val scoreKg = sortedByStrength.sumOf { rec ->
                when {
                    rec.best1rmKg > 0.0 -> rec.best1rmKg
                    rec.maxWeightKg > 0.0 -> rec.maxWeightKg
                    else -> 0.0
                }
            }

            MuscleLeaderboardRank(
                userId = profile.id,
                displayName = profile.displayName,
                avatarColor = profile.avatarColor,
                avatarPhoto = profile.avatarPhoto,
                isCurrentUser = profile.id == currentUserId,
                totalScoreKg = scoreKg,
                topLiftName = topLift.exerciseName,
                topLift1rmKg = topLift.best1rmKg,
                topLiftWeightKg = topLift.maxWeightKg,
                topLiftReps = if (topLift.maxWeightKg > 0.0) topLift.maxWeightReps else topLift.maxReps,
                liftCount = scoredRecs.size,
                commonExerciseCount = commonCount,
                commonExerciseNames = commonNames
            )
        }.sortedWith(
            compareByDescending<MuscleLeaderboardRank> { it.totalScoreKg }
                .thenByDescending { it.topLift1rmKg }
                .thenByDescending { it.topLiftReps }
                .thenByDescending { it.liftCount }
                .thenBy { it.displayName.lowercase() }
        )
    }

    fun compareRecords(
        myRecords: List<PersonalRecordWithExercise>,
        friendRecords: List<PersonalRecordWithExercise>
    ): PrComparisonSummary {
        val myByEx = myRecords.associateBy { it.exerciseId }
        val friendByEx = friendRecords.associateBy { it.exerciseId }
        val allExerciseIds = (myByEx.keys + friendByEx.keys).distinct()

        var yourWins = 0
        var friendWins = 0
        var ties = 0

        val items = allExerciseIds.map { exId ->
            val mine = myByEx[exId]
            val friend = friendByEx[exId]
            val ref = mine ?: friend!!

            val myMetric = mine?.best1rmKg?.takeIf { it > 0.0 } ?: mine?.maxReps?.toDouble() ?: 0.0
            val friendMetric = friend?.best1rmKg?.takeIf { it > 0.0 } ?: friend?.maxReps?.toDouble() ?: 0.0

            val bothHaveWeight = (mine?.best1rmKg ?: 0.0) > 0.0 && (friend?.best1rmKg ?: 0.0) > 0.0
            val deltaKg = if (bothHaveWeight) mine!!.best1rmKg - friend!!.best1rmKg else 0.0

            val winner = when {
                mine != null && friend == null -> ComparisonWinner.YOU
                friend != null && mine == null -> ComparisonWinner.FRIEND
                abs(myMetric - friendMetric) < 0.05 -> ComparisonWinner.TIE
                myMetric > friendMetric -> ComparisonWinner.YOU
                else -> ComparisonWinner.FRIEND
            }

            if (mine != null && friend != null) {
                when (winner) {
                    ComparisonWinner.YOU -> yourWins++
                    ComparisonWinner.FRIEND -> friendWins++
                    ComparisonWinner.TIE -> ties++
                }
            }

            PrComparisonItem(
                exerciseId = exId,
                exerciseName = ref.exerciseName,
                bodyPart = ref.bodyPart,
                target = ref.target,
                criterion = mapToCriterion(ref.target, ref.bodyPart, ref.exerciseName),
                myRecord = mine,
                friendRecord = friend,
                winner = winner,
                deltaKg = deltaKg
            )
        }.sortedWith(
            compareByDescending<PrComparisonItem> { it.myRecord != null && it.friendRecord != null }
                .thenByDescending { maxOf(it.myRecord?.best1rmKg ?: 0.0, it.friendRecord?.best1rmKg ?: 0.0) }
                .thenBy { it.exerciseName.lowercase() }
        )

        return PrComparisonSummary(
            items = items,
            yourWins = yourWins,
            friendWins = friendWins,
            ties = ties
        )
    }
}
