package com.jimmyjim.ironsync.ui.components

import android.content.Context
import android.graphics.RectF
import android.util.LruCache
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.PathParser
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.math.min

@Immutable
private data class ExerciseArtData(
    val frames: List<Path>,
    val bounds: Rect
)

private object ExerciseArtRegistry {
    @Volatile
    private var idToSlug: Map<String, String>? = null

    private val stillCache = LruCache<String, ExerciseArtData>(120)
    private val animCache = LruCache<String, ExerciseArtData>(24)
    private val missingSlugs = HashSet<String>()

    private fun ensureMapLoaded(context: Context): Map<String, String> {
        idToSlug?.let { return it }
        return synchronized(this) {
            idToSlug ?: runCatching {
                val raw = context.assets.open("exercise_art_map.json").bufferedReader().use { it.readText() }
                Json.decodeFromString<Map<String, String>>(raw)
            }.getOrDefault(emptyMap()).also { idToSlug = it }
        }
    }

    suspend fun loadArt(
        context: Context,
        exerciseId: String,
        animated: Boolean
    ): ExerciseArtData? = withContext(Dispatchers.IO) {
        val slug = ensureMapLoaded(context)[exerciseId] ?: return@withContext null
        synchronized(missingSlugs) {
            if (missingSlugs.contains(slug)) return@withContext null
        }

        val cache = if (animated) animCache else stillCache
        cache.get(slug)?.let { return@withContext it }

        val parsed = runCatching {
            val rawLines = context.assets.open("art/$slug.txt").bufferedReader().use { reader ->
                reader.lineSequence()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .let { seq -> if (animated) seq.toList() else listOfNotNull(seq.firstOrNull()) }
            }
            if (rawLines.isEmpty()) return@runCatching null

            val boundsF = RectF()
            var minX = Float.POSITIVE_INFINITY
            var minY = Float.POSITIVE_INFINITY
            var maxX = Float.NEGATIVE_INFINITY
            var maxY = Float.NEGATIVE_INFINITY

            val frames = rawLines.map { d ->
                val androidPath = PathParser.createPathFromPathData(d)
                androidPath.fillType = android.graphics.Path.FillType.EVEN_ODD
                androidPath.computeBounds(boundsF, true)
                if (!boundsF.isEmpty) {
                    minX = min(minX, boundsF.left)
                    minY = min(minY, boundsF.top)
                    maxX = maxOf(maxX, boundsF.right)
                    maxY = maxOf(maxY, boundsF.bottom)
                }
                androidPath.asComposePath().apply {
                    fillType = PathFillType.EvenOdd
                }
            }
            if (minX.isInfinite() || maxX <= minX || maxY <= minY) return@runCatching null
            ExerciseArtData(frames = frames, bounds = Rect(minX, minY, maxX, maxY))
        }.getOrNull()

        if (parsed == null) {
            synchronized(missingSlugs) { missingSlugs.add(slug) }
        } else {
            cache.put(slug, parsed)
        }
        parsed
    }
}

private val BACK_DOMINANT_MUSCLES = setOf("triceps", "trapezius", "back", "lowerback", "hamstrings", "glutes", "calves")

@Composable
fun ExerciseArtGraphic(
    exerciseId: String,
    target: String,
    bodyPart: String,
    modifier: Modifier = Modifier,
    size: Dp? = 52.dp,
    cornerRadius: Dp = 12.dp,
    animated: Boolean = false,
    tint: Color = GymManeColors.Text
) {
    val context = LocalContext.current
    val artData by produceState<ExerciseArtData?>(initialValue = null, exerciseId, animated) {
        value = ExerciseArtRegistry.loadArt(context, exerciseId, animated)
    }

    val muscleId = MuscleGrowthEngine.mapTokenToMuscleId(target)
        ?: MuscleGrowthEngine.mapTokenToMuscleId(bodyPart)

    val fallbackBody by produceState<ParsedBodyPaths?>(initialValue = null, artData == null, muscleId) {
        if (artData == null) {
            value = BodyPathCache.getOrParse()
        }
    }

    val frameFloat: Float = if (animated && (artData?.frames?.size ?: 0) > 1) {
        val transition = rememberInfiniteTransition(label = "exArt")
        val progress by transition.animateFloat(
            initialValue = 0f,
            targetValue = ((artData?.frames?.size ?: 2) - 1).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "frame"
        )
        progress
    } else {
        0f
    }

    val sizedMod = if (size != null) modifier.size(size) else modifier
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = sizedMod
            .clip(shape)
            .background(GymManeColors.BgRaised2)
            .border(1.dp, GymManeColors.Border, shape),
        contentAlignment = Alignment.Center
    ) {
        val art = artData
        if (art != null) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val b = art.bounds
                if (b.isEmpty || this.size.isEmpty()) return@Canvas
                val pad = this.size.minDimension * 0.06f
                val scale = min((this.size.width - pad * 2f) / b.width, (this.size.height - pad * 2f) / b.height)
                if (scale <= 0f) return@Canvas

                val frameIdx = frameFloat.toInt().coerceIn(0, art.frames.lastIndex)
                val nextIdx = (frameIdx + 1).coerceAtMost(art.frames.lastIndex)
                val frac = (frameFloat - frameIdx).coerceIn(0f, 1f)

                withTransform({
                    translate(left = this.size.width / 2f, top = this.size.height / 2f)
                    scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
                    translate(left = -b.center.x, top = -b.center.y)
                }) {
                    if (animated && nextIdx != frameIdx && frac > 0.05f) {
                        drawPath(path = art.frames[frameIdx], color = tint.copy(alpha = 1f - frac))
                        drawPath(path = art.frames[nextIdx], color = tint.copy(alpha = frac))
                    } else {
                        drawPath(path = art.frames[frameIdx], color = tint)
                    }
                }
            }
        } else if (fallbackBody != null && muscleId != null) {
            val isBack = muscleId in BACK_DOMINANT_MUSCLES
            val cropLeft = if (isBack) BodySvgPaths.VIEW_W / 2f else 0f
            val cropW = BodySvgPaths.VIEW_W / 2f
            val cropH = BodySvgPaths.VIEW_H

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp)
            ) {
                val s = min(this.size.width / cropW, this.size.height / cropH)
                if (s <= 0f) return@Canvas
                val drawnW = cropW * s
                val offsetX = (this.size.width - drawnW) / 2f
                val body = fallbackBody ?: return@Canvas

                withTransform({
                    translate(left = offsetX - cropLeft * s, top = 0f)
                    scale(scaleX = s, scaleY = s, pivot = Offset.Zero)
                }) {
                    for (p in body.baseLite) {
                        drawPath(path = p, color = Color(0xFF2B2927))
                    }
                    for ((mId, paths) in body.muscles) {
                        val c = if (mId == muscleId) GymManeColors.Accent else Color(0xFF423F3C)
                        for (p in paths) {
                            drawPath(path = p, color = c)
                        }
                    }
                }
            }
        } else {
            Icon(
                imageVector = Icons.Default.FitnessCenter,
                contentDescription = null,
                tint = GymManeColors.TextTertiary,
                modifier = Modifier.size(if (size != null) size * 0.42f else 36.dp)
            )
        }
    }
}
