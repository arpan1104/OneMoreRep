package com.jimmyjim.ironsync.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.TargetedFlingBehavior
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.R
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.remote.SyncState
import com.jimmyjim.ironsync.domain.StrengthTierRank
import com.jimmyjim.ironsync.domain.TierDivision
import com.jimmyjim.ironsync.ui.theme.AppBackdropStyle
import com.jimmyjim.ironsync.ui.theme.AppPerformanceMode
import com.jimmyjim.ironsync.ui.theme.ChartCurveStyle
import com.jimmyjim.ironsync.ui.theme.GlassBezelShape
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.LocalBackdropDensity
import com.jimmyjim.ironsync.ui.theme.LocalBackdropStyle
import com.jimmyjim.ironsync.ui.theme.LocalChartCurveStyle
import com.jimmyjim.ironsync.ui.theme.LocalHapticsEnabled
import com.jimmyjim.ironsync.ui.theme.LocalLiquidGlassConfig
import com.jimmyjim.ironsync.ui.theme.LocalOverlayHazeState
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.ContinuousRoundedCornerShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

val BODY_PART_FILTERS = listOf(
    "chest", "back", "shoulders", "upper arms", "lower arms",
    "upper legs", "lower legs", "waist", "cardio", "full body"
)

val EQUIPMENT_FILTERS = listOf(
    "barbell", "dumbbell", "cable", "leverage machine",
    "body weight", "kettlebell", "ez barbell", "band"
)

/**
 * GymMane SectionLabel: uppercase tracked kicker (10.5sp, w700, 1.4 letterSpacing).
 */
@Composable
fun SectionLabel(
    text: String,
    color: Color = GymManeColors.TextTertiary,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(Locale.US),
        color = color,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.4.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

fun Modifier.animateEntrance(
    index: Int = 0,
    slideYDp: Float = 14f
): Modifier = composed {
    val perfMode = LocalPerformanceMode.current
    if (!perfMode.hasBalancedAnimations) return@composed this
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (index > 0) delay((index.coerceAtMost(7)) * 26L)
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (perfMode.hasFidelityMotion) {
            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        } else {
            tween(180, easing = FastOutSlowInEasing)
        },
        label = "entranceProgress"
    )
    this.graphicsLayer {
        alpha = progress.coerceIn(0f, 1f)
        translationY = (1f - progress) * slideYDp * density
        val sc = 0.965f + (0.035f * progress)
        scaleX = sc
        scaleY = sc
    }
}

@Composable
fun rememberEasyPagerFlingBehavior(pagerState: PagerState): TargetedFlingBehavior {
    return PagerDefaults.flingBehavior(
        state = pagerState,
        pagerSnapDistance = PagerSnapDistance.atMost(1),
        snapPositionalThreshold = 0.16f,
        snapAnimationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMedium)
    )
}

/**
 * Directional horizontal slide transition shared across tabs and nested pages.
 */
fun slidePageTransition(forward: Boolean): ContentTransform {
    val enter = slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { w ->
        if (forward) w / 3 else -w / 3
    } + fadeIn(tween(180))
    val exit = slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { w ->
        if (forward) -w / 4 else w / 4
    } + fadeOut(tween(140))
    return enter togetherWith exit
}

/**
 * Subtle cached dot-matrix or architectural grid backdrop visible across the app.
 */
fun Modifier.gymManeDotsBackdrop(
    enabled: Boolean? = null,
    dotColor: Color = Color.White.copy(alpha = 0.085f)
): Modifier = composed {
    val style = LocalBackdropStyle.current
    val density = LocalBackdropDensity.current
    val active = enabled ?: (style != AppBackdropStyle.CLEAN)
    if (!active) return@composed this
    val effectiveStyle = if (enabled == true && style == AppBackdropStyle.CLEAN) AppBackdropStyle.DOTS else style
    this.drawWithCache(
        onBuildDrawCache = {
            val spacing = density.spacingDp.dp.toPx()
            val radius = 1.15.dp.toPx()
            val gridColor = dotColor.copy(alpha = 0.055f)
            onDrawBehind {
                if (effectiveStyle == AppBackdropStyle.GRID) {
                    var x = spacing * 0.5f
                    while (x < size.width) {
                        drawLine(color = gridColor, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = 1f)
                        x += spacing
                    }
                    var y = spacing * 0.5f
                    while (y < size.height) {
                        drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1f)
                        y += spacing
                    }
                } else {
                    var y = spacing * 0.5f
                    while (y < size.height) {
                        var x = spacing * 0.5f
                        while (x < size.width) {
                            drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
                            x += spacing
                        }
                        y += spacing
                    }
                }
            }
        }
    )
}

enum class GlassSurfaceRole {
    CARD,
    OVERLAY,
    CONTROL
}

private object FrostedGrainCache {
    val brush: ShaderBrush by lazy {
        val size = 96
        val bmp = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
        val pixels = IntArray(size * size)
        var state = 0x9E3779B9.toInt()
        for (i in pixels.indices) {
            state = state * 1664525 + 1013904223
            val v = (state ushr 24) and 0xFF
            val bright = v > 132
            val alpha = if (bright) ((v - 132) * 2).coerceIn(0, 210) else ((124 - v) * 2).coerceIn(0, 170)
            val rgb = if (bright) 255 else 0
            pixels[i] = (alpha shl 24) or (rgb shl 16) or (rgb shl 8) or rgb
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        val shader = ImageShader(bmp.asImageBitmap(), TileMode.Repeated, TileMode.Repeated)
        ShaderBrush(shader)
    }
}

fun resolveAppleCornerShape(
    baseShape: Shape,
    useAppleSquircle: Boolean
): Shape {
    if (!useAppleSquircle) return baseShape
    return when (baseShape) {
        is ContinuousRoundedCornerShape -> baseShape
        is CornerBasedShape -> ContinuousRoundedCornerShape(
            topStart = baseShape.topStart,
            topEnd = baseShape.topEnd,
            bottomEnd = baseShape.bottomEnd,
            bottomStart = baseShape.bottomStart,
            smoothing = 1f
        )
        else -> baseShape
    }
}

/**
 * Apple-style Frosted & Liquid Glass surface for the floating bottom bar (and Studio preview),
 * active in [AppPerformanceMode.LIQUID_GLASS]. Preserves the original `Classic Liquid` preset 1:1.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    containerColor: Color = GymManeColors.BgRaised,
    borderColor: Color = GymManeColors.Border,
    borderWidth: Dp = 1.dp,
    role: GlassSurfaceRole = GlassSurfaceRole.OVERLAY,
    previewHazeState: HazeState? = null
): Modifier = composed {
    val perfMode = LocalPerformanceMode.current
    if (!perfMode.hasLiquidGlass) {
        return@composed this
            .clip(shape)
            .background(containerColor)
            .border(borderWidth, borderColor, shape)
    }

    val glass = LocalLiquidGlassConfig.current
    if (glass.isLegacyClassic) {
        val tintedBase = lerp(containerColor, GymManeColors.Accent, glass.accentTint * 0.45f)
            .copy(alpha = glass.frostAlpha)
        val refractionBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = glass.refractionShine * 0.16f),
                GymManeColors.Accent.copy(alpha = glass.accentTint * 0.16f),
                tintedBase
            )
        )
        val rimBrush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = glass.borderSpecularity * 0.55f),
                GymManeColors.Accent.copy(alpha = glass.accentTint * 0.65f + 0.12f),
                Color.White.copy(alpha = glass.borderSpecularity * 0.12f)
            )
        )
        return@composed this
            .clip(shape)
            .background(tintedBase)
            .background(refractionBrush)
            .border(borderWidth, rimBrush, shape)
    }

    val effectiveShape = resolveAppleCornerShape(shape, glass.useAppleSquircle)
    val sourceHaze: HazeState? = previewHazeState ?: LocalOverlayHazeState.current

    val accent = GymManeColors.Accent
    val tintBase = lerp(containerColor, accent, glass.accentTint * 0.52f)
    val roleAlphaScale = if (role == GlassSurfaceRole.OVERLAY) 0.78f else 0.88f
    val veilColor = tintBase.copy(alpha = (glass.frostAlpha * roleAlphaScale).coerceIn(0.18f, 0.92f))

    val useHazeBlur = sourceHaze != null && glass.blurRadiusDp > 0.5f

    val glassState = rememberUpdatedState(glass)
    val veilState = rememberUpdatedState(veilColor)

    val hazeBlurStyle = if (useHazeBlur) {
        remember(sourceHaze) {
            HazeBlurStyle {
                val g = glassState.value
                val vc = veilState.value
                blurEnabled(g.blurRadiusDp > 0.5f)
                blurRadius(g.blurRadiusDp.coerceIn(0f, 36f).dp)
                noiseFactor(g.noiseGrain.coerceIn(0f, 0.55f))
                backgroundColor(Color.Transparent)
                colorEffects(
                    listOf(
                        HazeColorEffect.tint(vc),
                        HazeColorEffect.tint(
                            Color.White.copy(alpha = (g.frostAlpha * 0.07f + g.refractionShine * 0.05f).coerceIn(0f, 0.16f))
                        )
                    )
                )
                fallbackColorEffect(
                    HazeColorEffect.tint(vc.copy(alpha = (vc.alpha + 0.16f).coerceAtMost(0.94f)))
                )
            }
        }
    } else null

    val baseHazeMod = if (sourceHaze != null && hazeBlurStyle != null) {
        this
            .clip(effectiveShape)
            .hazeBlur(
                input = HazeInput.Sources(sourceHaze),
                style = hazeBlurStyle,
                performanceMode = HazePerformanceMode.Balanced
            )
    } else {
        val fallbackFrost = Brush.verticalGradient(
            colors = listOf(
                lerp(tintBase, Color.White, 0.08f * glass.refractionShine).copy(alpha = veilColor.alpha),
                veilColor
            )
        )
        this
            .clip(effectiveShape)
            .background(fallbackFrost)
    }

    val topSpecBoost = when (glass.bezelShape) {
        GlassBezelShape.CONVEX -> 1.18f
        GlassBezelShape.CONCAVE -> 0.82f
        GlassBezelShape.LIP -> 1.25f
        GlassBezelShape.SQUIRCLE -> 1.0f
    }
    val specularBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = ((0.12f + glass.borderSpecularity * 0.56f) * topSpecBoost).coerceIn(0f, 0.88f)),
            accent.copy(alpha = (glass.accentTint * 0.72f + 0.08f).coerceIn(0f, 0.85f)),
            Color.White.copy(alpha = (0.04f + glass.borderSpecularity * 0.20f).coerceIn(0f, 0.45f))
        )
    )

    val sheenAlphaTop = (glass.refractionShine * 0.15f).coerceIn(0f, 0.24f)
    val ambientAlpha = (glass.ambientMeshGlow * 0.24f).coerceIn(0f, 0.28f)
    val grainAlpha = if (useHazeBlur) {
        (glass.noiseGrain * 0.09f).coerceIn(0f, 0.06f)
    } else {
        (glass.noiseGrain * 0.16f).coerceIn(0f, 0.10f)
    }
    val brass = GymManeColors.Brass
    val coolMist = Color(0xFF7CAEFF)

    baseHazeMod
        .drawWithCache {
            val ambientLeftBrush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = ambientAlpha), Color.Transparent),
                center = Offset(size.width * 0.20f, size.height * 0.18f),
                radius = (size.width * 0.46f).coerceAtLeast(1f)
            )
            val ambientRightBrush = Brush.radialGradient(
                colors = listOf(brass.copy(alpha = ambientAlpha * 0.72f), coolMist.copy(alpha = ambientAlpha * 0.26f), Color.Transparent),
                center = Offset(size.width * 0.82f, size.height * 0.82f),
                radius = (size.width * 0.48f).coerceAtLeast(1f)
            )
            val sheenBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = sheenAlphaTop),
                    accent.copy(alpha = (glass.accentTint * 0.08f).coerceIn(0f, 0.08f)),
                    Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(size.width * 0.85f, size.height * 0.78f)
            )
            onDrawBehind {
                if (ambientAlpha > 0.004f) {
                    drawRect(brush = ambientLeftBrush)
                    drawRect(brush = ambientRightBrush)
                }
                if (sheenAlphaTop > 0.005f) {
                    drawRect(brush = sheenBrush)
                }
                if (grainAlpha > 0.004f) {
                    drawRect(brush = FrostedGrainCache.brush, alpha = grainAlpha)
                }
            }
        }
        .border(borderWidth, specularBrush, effectiveShape)
}

/**
 * GymMane SoftCard: 22dp radius, #1C1C1C bgRaised, 1dp #3E3E3E border, 18-20dp padding.
 */
@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    radius: Dp = GymManeColors.CardRadiusDp,
    padding: Dp = 18.dp,
    borderColor: Color = GymManeColors.Border,
    containerColor: Color = GymManeColors.BgRaised,
    animateOnAppear: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val perfMode = LocalPerformanceMode.current
    val shape = RoundedCornerShape(radius)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val tick = rememberHapticTick()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && perfMode.hasBalancedAnimations) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "softCardScale"
    )
    val mod = modifier
        .fillMaxWidth()
        .let { if (animateOnAppear) it.animateEntrance(slideYDp = 10f) else it }
        .let {
            if (onClick != null && perfMode.hasBalancedAnimations) {
                it.graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
            } else it
        }
        .clip(shape)
        .background(containerColor)
        .border(1.dp, borderColor, shape)
        .let {
            if (onClick != null) {
                it.clickable(interactionSource = interactionSource, indication = null) {
                    tick(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            } else it
        }
        .padding(padding)
    Column(modifier = mod, content = content)
}

/**
 * GymMane OptionGroup: 18dp radius, #1C1C1C or #2B2B2B fill with 1dp indented dividers.
 */
@Composable
fun OptionGroup(
    modifier: Modifier = Modifier,
    containerColor: Color = GymManeColors.BgRaised,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape((GymManeColors.CardRadiusDp.value - 4f).coerceAtLeast(10f).dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
            .border(1.dp, GymManeColors.Border, shape),
        content = content
    )
}

@Composable
fun GymDivider(indentDp: Int = 16) {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = indentDp.dp),
        thickness = 1.dp,
        color = GymManeColors.Border.copy(alpha = 0.7f)
    )
}

/**
 * Reusable elastic squash-and-stretch press feedback modifier for toggles and pills.
 */
fun Modifier.squashStretchTap(
    interactionSource: MutableInteractionSource? = null,
    stretchX: Float = 1.07f,
    squashY: Float = 0.90f
): Modifier = composed {
    val perfMode = LocalPerformanceMode.current
    if (!perfMode.hasBalancedAnimations) return@composed this
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scaleX by animateFloatAsState(
        targetValue = if (pressed) stretchX else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "squashTapX"
    )
    val scaleY by animateFloatAsState(
        targetValue = if (pressed) squashY else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "squashTapY"
    )
    this.graphicsLayer {
        this.scaleX = scaleX
        this.scaleY = scaleY
    }
}

/**
 * GymMane GhostButton: 46dp pill button (#2B2B2B or warm copper highlight).
 */
@Composable
fun GhostPillButton(
    label: String,
    icon: ImageVector? = null,
    highlight: Boolean = false,
    compact: Boolean = false,
    tintColor: Color? = null,
    onClick: () -> Unit
) {
    val perfMode = LocalPerformanceMode.current
    val tick = rememberHapticTick()
    val shape = RoundedCornerShape(100.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pillBase = when {
        tintColor != null -> tintColor.copy(alpha = 0.14f)
        highlight -> GymManeColors.AccentSoft
        else -> GymManeColors.BgRaised2
    }
    val pillBorder = when {
        tintColor != null -> tintColor.copy(alpha = 0.55f)
        highlight -> GymManeColors.Accent.copy(alpha = 0.55f)
        else -> GymManeColors.Border
    }
    Row(
        modifier = Modifier
            .squashStretchTap(interactionSource = interactionSource, stretchX = 1.05f, squashY = 0.92f)
            .height(if (compact) 36.dp else 44.dp)
            .clip(shape)
            .background(pillBase)
            .border(if (tintColor != null || highlight) 1.2.dp else 1.dp, pillBorder, shape)
            .clickable(interactionSource = interactionSource, indication = null) {
                tick(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = if (compact) 14.dp else 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tintColor ?: if (highlight) GymManeColors.Accent else GymManeColors.Ember,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
        }
        Text(
            text = label,
            color = tintColor ?: if (highlight) GymManeColors.Accent else GymManeColors.Text,
            fontSize = if (compact) 12.5.sp else 13.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * GymMane Primary copper->brass gradient CTA pill button.
 */
@Composable
fun CopperPrimaryButton(
    label: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val perfMode = LocalPerformanceMode.current
    val tick = rememberHapticTick()
    val shape = RoundedCornerShape(100.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && perfMode.hasBalancedAnimations) 0.975f else 1f,
        animationSpec = if (perfMode.hasFidelityMotion) {
            spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium)
        } else {
            tween(110)
        },
        label = "ctaScale"
    )
    val brush = if (enabled) {
        Brush.linearGradient(listOf(GymManeColors.Accent, GymManeColors.Brass))
    } else {
        SolidColor(GymManeColors.BgRaised2)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .let {
                if (perfMode != AppPerformanceMode.PERFORMANCE) {
                    it.graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                } else it
            }
            .height(50.dp)
            .clip(shape)
            .background(brush)
            .let {
                if (enabled) {
                    it.clickable(interactionSource = interactionSource, indication = null) {
                        tick(HapticFeedbackType.LongPress)
                        onClick()
                    }
                } else it
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) GymManeColors.OnAccent else GymManeColors.TextTertiary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = label,
            color = if (enabled) GymManeColors.OnAccent else GymManeColors.TextTertiary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Apple-style elastic switch with squash-and-stretch thumb physics on press and toggle.
 */
@Composable
fun GymManeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedTrackColor: Color = GymManeColors.Ember,
    checkedThumbColor: Color = GymManeColors.OnEmber,
    uncheckedThumbColor: Color = GymManeColors.TextSecondary
) {
    val perfMode = LocalPerformanceMode.current
    val tick = rememberHapticTick()
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val trackWidthDp = 52.dp
    val trackHeightDp = 31.dp
    val innerPadDp = 3.dp
    val thumbSizeDp = 25.dp
    val travelPx = with(density) { (trackWidthDp - innerPadDp * 2 - thumbSizeDp).toPx() }

    val progress = remember { Animatable(if (checked) 1f else 0f) }
    LaunchedEffect(checked, perfMode) {
        val target = if (checked) 1f else 0f
        if (!perfMode.hasBalancedAnimations) {
            progress.snapTo(target)
        } else {
            progress.animateTo(
                targetValue = target,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 460f)
            )
        }
    }

    val pressStretch by animateFloatAsState(
        targetValue = if (pressed && perfMode.hasBalancedAnimations) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = 520f),
        label = "switchPressStretch"
    )

    val fraction = progress.value.coerceIn(0f, 1f)
    val trackColor = lerp(GymManeColors.BgRaised2, checkedTrackColor, fraction)
    val thumbColor = lerp(uncheckedThumbColor, checkedThumbColor, fraction)

    Box(
        modifier = modifier
            .size(width = trackWidthDp, height = trackHeightDp)
            .graphicsLayer {
                scaleX = 1f + 0.04f * pressStretch
                scaleY = 1f - 0.05f * pressStretch
            }
            .clip(RoundedCornerShape(100.dp))
            .background(trackColor)
            .border(
                width = 1.dp,
                color = lerp(GymManeColors.Border, checkedTrackColor.copy(alpha = 0.65f), fraction),
                shape = RoundedCornerShape(100.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                tick(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(innerPadDp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .size(thumbSizeDp)
                .graphicsLayer {
                    val velocityStretch = if (perfMode.hasBalancedAnimations) {
                        (abs(progress.velocity) / 7.5f).coerceIn(0f, 1f)
                    } else 0f
                    val stretch = maxOf(velocityStretch, pressStretch * 0.85f)
                    transformOrigin = TransformOrigin(progress.value.coerceIn(0f, 1f), 0.5f)
                    translationX = progress.value * travelPx
                    scaleX = 1f + 0.34f * stretch
                    scaleY = 1f - 0.15f * stretch
                }
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Compact variable-width toggle pills (e.g., kg/lb, cm/in) with sliding squash-and-stretch thumb.
 */
@Composable
fun GymManeCompactToggle(
    options: List<String>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val tick = rememberHapticTick()
    val boundsMap = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var pressedIdx by remember { mutableIntStateOf(-1) }
    val interactionSources = remember(options.size) { List(options.size) { MutableInteractionSource() } }

    val animX = remember { Animatable(0f) }
    val animW = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    val targetBounds = boundsMap[selectedIdx.coerceIn(0, (options.size - 1).coerceAtLeast(0))]
    LaunchedEffect(selectedIdx, targetBounds, perfMode) {
        val (tx, tw) = targetBounds ?: return@LaunchedEffect
        if (!initialized || !perfMode.hasBalancedAnimations) {
            animX.snapTo(tx)
            animW.snapTo(tw)
            initialized = true
        } else {
            animX.animateTo(tx, spring(dampingRatio = 0.58f, stiffness = 480f))
        }
    }
    LaunchedEffect(selectedIdx, targetBounds, perfMode) {
        val (_, tw) = targetBounds ?: return@LaunchedEffect
        if (initialized && perfMode.hasBalancedAnimations) {
            animW.animateTo(tw, spring(dampingRatio = 0.62f, stiffness = 480f))
        }
    }

    val anyPressed = pressedIdx >= 0
    val pressSquash by animateFloatAsState(
        targetValue = if (anyPressed && perfMode.hasBalancedAnimations) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.56f, stiffness = 520f),
        label = "compactToggleSquash"
    )

    val density = LocalDensity.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(100.dp))
            .background(GymManeColors.BgRaised2)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(100.dp))
            .padding(3.dp)
    ) {
        if (initialized && animW.value > 0f) {
            val pillW = with(density) { animW.value.toDp() }
            Box(
                modifier = Modifier
                    .width(pillW)
                    .matchParentSize()
                    .graphicsLayer {
                        val speedNorm = if (perfMode.hasBalancedAnimations) {
                            (abs(animX.velocity) / 900f).coerceIn(0f, 1f)
                        } else 0f
                        translationX = animX.value
                        scaleX = 1f + 0.24f * speedNorm + 0.05f * pressSquash
                        scaleY = 1f - 0.14f * speedNorm - 0.10f * pressSquash
                    }
                    .clip(RoundedCornerShape(100.dp))
                    .background(GymManeColors.Ember)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            options.forEachIndexed { idx, label ->
                val selected = idx == selectedIdx
                val source = interactionSources[idx]
                val itemPressed by source.collectIsPressedAsState()
                LaunchedEffect(itemPressed) {
                    if (itemPressed) pressedIdx = idx
                    else if (pressedIdx == idx) pressedIdx = -1
                }
                val textColor by animateColorAsState(
                    targetValue = if (selected) GymManeColors.OnEmber else GymManeColors.TextSecondary,
                    animationSpec = tween(150),
                    label = "compactTxt$idx"
                )
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            boundsMap[idx] = coords.positionInParent().x to coords.size.width.toFloat()
                        }
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(interactionSource = source, indication = null) {
                            if (idx != selectedIdx) tick(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        }
                        .padding(horizontal = 13.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * GymMane segmented control: #2B2B2B pill track with white #FFFFFF sliding squash-and-stretch thumb.
 */
@Composable
fun GymManeSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val tick = rememberHapticTick()
    val shape = RoundedCornerShape(100.dp)
    val density = LocalDensity.current
    val interactionSources = remember(options.size) { List(options.size) { MutableInteractionSource() } }
    var pressedIdx by remember { mutableIntStateOf(-1) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GymManeColors.BgRaised2)
            .border(1.dp, GymManeColors.Border, shape)
            .padding(3.dp)
    ) {
        val count = options.size.coerceAtLeast(1)
        val gapDp = 3.dp
        val slotWidthDp = ((maxWidth - gapDp * (count - 1)) / count).coerceAtLeast(1.dp)
        val stepPx = with(density) { (slotWidthDp + gapDp).toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(240f)
        val clampedIdx = selectedIndex.coerceIn(0, count - 1)

        val animX = remember { Animatable(clampedIdx * stepPx) }
        var initialized by remember { mutableStateOf(false) }

        LaunchedEffect(clampedIdx, stepPx, perfMode) {
            val targetX = clampedIdx * stepPx
            if (!initialized || !perfMode.hasBalancedAnimations) {
                animX.snapTo(targetX)
                initialized = true
            } else {
                animX.animateTo(
                    targetValue = targetX,
                    animationSpec = spring(dampingRatio = 0.60f, stiffness = 460f)
                )
            }
        }

        val pressSquash by animateFloatAsState(
            targetValue = if (pressedIdx >= 0 && perfMode.hasBalancedAnimations) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 520f),
            label = "segPressSquash"
        )

        // Sliding squash-and-stretch thumb
        Box(
            modifier = Modifier
                .width(slotWidthDp)
                .height(34.dp)
                .graphicsLayer {
                    val speedNorm = if (perfMode.hasBalancedAnimations) {
                        (abs(animX.velocity) / (maxWidthPx * 2.2f)).coerceIn(0f, 1f)
                    } else 0f
                    translationX = animX.value
                    scaleX = 1f + 0.28f * speedNorm + 0.05f * pressSquash
                    scaleY = 1f - 0.16f * speedNorm - 0.11f * pressSquash
                }
                .clip(RoundedCornerShape(100.dp))
                .background(GymManeColors.Ember)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(gapDp)
        ) {
            options.forEachIndexed { idx, label ->
                val selected = idx == clampedIdx
                val source = interactionSources[idx]
                val itemPressed by source.collectIsPressedAsState()
                LaunchedEffect(itemPressed) {
                    if (itemPressed) pressedIdx = idx
                    else if (pressedIdx == idx) pressedIdx = -1
                }
                val textColor = if (perfMode == AppPerformanceMode.PERFORMANCE) {
                    if (selected) GymManeColors.OnEmber else GymManeColors.TextSecondary
                } else {
                    val animatedText by animateColorAsState(
                        targetValue = if (selected) GymManeColors.OnEmber else GymManeColors.TextSecondary,
                        animationSpec = tween(150),
                        label = "segTxt$idx"
                    )
                    animatedText
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(100.dp))
                        .clickable(interactionSource = source, indication = null) {
                            if (idx != selectedIndex) tick(HapticFeedbackType.TextHandleMove)
                            onSelect(idx)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = textColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * GymMane SearchField: 48dp height, 100dp pill radius, #1C1C1C fill.
 */
@Composable
fun GymManeSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    hint: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(GymManeColors.BgRaised)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(100.dp))
            .padding(start = 16.dp, end = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = GymManeColors.TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(hint, color = GymManeColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = GymManeColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                cursorBrush = SolidColor(GymManeColors.Accent),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(GymManeColors.BgRaised2)
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Clear", tint = GymManeColors.TextSecondary, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    colorHex: Long,
    sizeDp: Int = 36,
    avatarPhoto: String? = null
) {
    val photoBitmap = remember(avatarPhoto) { AvatarPhotoCache.decode(avatarPhoto) }
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(Color(colorHex).copy(alpha = 0.18f))
            .border(1.dp, Color(colorHex).copy(alpha = 0.55f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoBitmap != null) {
            Image(
                bitmap = photoBitmap,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                color = Color(colorHex),
                fontWeight = FontWeight.Bold,
                fontSize = (sizeDp * 0.42f).sp
            )
        }
    }
}

@Composable
fun BicepThemeLogo(
    sizeDp: Int = 34,
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val glowAlpha = if (perfMode.hasFidelityMotion) {
        val infinite = rememberInfiniteTransition(label = "bicepLogoPulse")
        val a by infinite.animateFloat(
            initialValue = 0.14f,
            targetValue = 0.48f,
            animationSpec = infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bicepGlow"
        )
        a
    } else 0.16f
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(GymManeColors.Accent)
            .border(1.2.dp, Color.White.copy(alpha = glowAlpha), RoundedCornerShape((sizeDp * 0.28f).dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_bicep_mark),
            contentDescription = "One more rep",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size((sizeDp * 0.78f).dp)
        )
    }
}

@Composable
fun TierDivisionIcon(
    division: TierDivision?,
    subTierBars: Int = 0, // 0 = division emblem only, 1 = Div 1 (I), 2 = Div 2 (II), 3 = Div 3 (III)
    sizeDp: Int = 28,
    animated: Boolean = true,
    contentDescriptionText: String = division?.label ?: "Unranked",
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val shouldAnimate = animated && division != null && perfMode.hasBalancedAnimations
    val shimmerPhase = if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "tierCrestAnim")
        val p by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "tierShimmer"
        )
        p
    } else 0.35f

    val pulseScale = if (shouldAnimate && perfMode.hasFidelityMotion && division != null && division.ordinal >= TierDivision.GOLD.ordinal) {
        val infinite = rememberInfiniteTransition(label = "tierAura")
        val s by infinite.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.055f,
            animationSpec = infiniteRepeatable(tween(1450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "tierPulse"
        )
        s
    } else 1f

    val baseColor = division?.let { Color(it.colorArgb) } ?: GymManeColors.TextTertiary
    val lightColor = if (division != null) lerp(baseColor, Color.White, 0.56f) else GymManeColors.TextTertiary
    val midBright = if (division != null) lerp(baseColor, Color.White, 0.22f) else GymManeColors.TextTertiary
    val deepColor = if (division != null) lerp(baseColor, Color.Black, 0.52f) else GymManeColors.BgRaised

    Canvas(
        modifier = modifier
            .size(sizeDp.dp)
            .graphicsLayer {
                scaleX = pulseScale
                scaleY = pulseScale
            }
            .semantics { contentDescription = contentDescriptionText }
    ) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        if (division == null) {
            val shield = Path().apply {
                moveTo(cx, h * 0.08f)
                lineTo(w * 0.84f, h * 0.24f)
                lineTo(w * 0.78f, h * 0.68f)
                lineTo(cx, h * 0.92f)
                lineTo(w * 0.22f, h * 0.68f)
                lineTo(w * 0.16f, h * 0.24f)
                close()
            }
            drawPath(shield, color = GymManeColors.BgRaised2, style = Fill)
            drawPath(shield, color = GymManeColors.Border, style = Stroke(width = (sizeDp * 0.05f).coerceAtLeast(1f).dp.toPx()))
            return@Canvas
        }

        // Layered royal radiance
        val auraAlpha = when {
            division.ordinal >= TierDivision.MYTHIC.ordinal -> 0.42f
            division.ordinal >= TierDivision.PLATINUM.ordinal -> 0.32f
            division.ordinal >= TierDivision.GOLD.ordinal -> 0.24f
            else -> 0.14f
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(baseColor.copy(alpha = auraAlpha), Color.Transparent),
                center = Offset(cx, cy),
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = Offset(cx, cy)
        )

        // Valorant-style angular side wing blades behind main diamond/hex frame
        when (division) {
            TierDivision.WOOD -> {
                // Iron/Wood chunky angular side struts
                val lStrut = Path().apply {
                    moveTo(w * 0.10f, h * 0.34f); lineTo(w * 0.28f, h * 0.22f)
                    lineTo(w * 0.28f, h * 0.60f); lineTo(w * 0.12f, h * 0.52f); close()
                }
                val rStrut = Path().apply {
                    moveTo(w * 0.90f, h * 0.34f); lineTo(w * 0.72f, h * 0.22f)
                    lineTo(w * 0.72f, h * 0.60f); lineTo(w * 0.88f, h * 0.52f); close()
                }
                drawPath(lStrut, color = deepColor, style = Fill)
                drawPath(rStrut, color = deepColor, style = Fill)
                drawPath(lStrut, color = baseColor, style = Stroke(width = (w * 0.03f).coerceAtLeast(0.8f)))
                drawPath(rStrut, color = baseColor, style = Stroke(width = (w * 0.03f).coerceAtLeast(0.8f)))
            }
            TierDivision.BRONZE, TierDivision.SILVER -> {
                // Slept Twin Wing Blades
                val tipY = if (division == TierDivision.SILVER) h * 0.16f else h * 0.22f
                val outerX = if (division == TierDivision.SILVER) 0.04f else 0.08f
                val lWing = Path().apply {
                    moveTo(w * outerX, tipY); lineTo(w * 0.34f, h * 0.28f)
                    lineTo(w * 0.30f, h * 0.54f); lineTo(w * (outerX + 0.07f), h * 0.42f); close()
                }
                val rWing = Path().apply {
                    moveTo(w * (1f - outerX), tipY); lineTo(w * 0.66f, h * 0.28f)
                    lineTo(w * 0.70f, h * 0.54f); lineTo(w * (1f - outerX - 0.07f), h * 0.42f); close()
                }
                drawPath(lWing, brush = Brush.linearGradient(listOf(lightColor, baseColor)), style = Fill)
                drawPath(rWing, brush = Brush.linearGradient(listOf(baseColor, lightColor)), style = Fill)
            }
            TierDivision.GOLD, TierDivision.PLATINUM -> {
                // Iconic Valorant Dual-Tiered Wing Flanges
                val lTop = Path().apply {
                    moveTo(w * 0.03f, h * 0.14f); lineTo(w * 0.36f, h * 0.26f)
                    lineTo(w * 0.28f, h * 0.44f); lineTo(w * 0.09f, h * 0.30f); close()
                }
                val rTop = Path().apply {
                    moveTo(w * 0.97f, h * 0.14f); lineTo(w * 0.64f, h * 0.26f)
                    lineTo(w * 0.72f, h * 0.44f); lineTo(w * 0.91f, h * 0.30f); close()
                }
                val lBot = Path().apply {
                    moveTo(w * 0.08f, h * 0.42f); lineTo(w * 0.30f, h * 0.46f)
                    lineTo(w * 0.26f, h * 0.64f); lineTo(w * 0.12f, h * 0.56f); close()
                }
                val rBot = Path().apply {
                    moveTo(w * 0.92f, h * 0.42f); lineTo(w * 0.70f, h * 0.46f)
                    lineTo(w * 0.74f, h * 0.64f); lineTo(w * 0.88f, h * 0.56f); close()
                }
                drawPath(lTop, brush = Brush.linearGradient(listOf(lightColor, baseColor)), style = Fill)
                drawPath(rTop, brush = Brush.linearGradient(listOf(baseColor, lightColor)), style = Fill)
                drawPath(lBot, color = baseColor, style = Fill)
                drawPath(rBot, color = baseColor, style = Fill)
            }
            TierDivision.DIAMOND, TierDivision.MYTHIC -> {
                // Dramatic Swept Tri-Blade Wing Crest + Tall Upper Horns
                val lTop = Path().apply {
                    moveTo(w * 0.02f, h * 0.10f); lineTo(w * 0.34f, h * 0.24f)
                    lineTo(w * 0.26f, h * 0.42f); lineTo(w * 0.08f, h * 0.26f); close()
                }
                val rTop = Path().apply {
                    moveTo(w * 0.98f, h * 0.10f); lineTo(w * 0.66f, h * 0.24f)
                    lineTo(w * 0.74f, h * 0.42f); lineTo(w * 0.92f, h * 0.26f); close()
                }
                val lMid = Path().apply {
                    moveTo(w * 0.05f, h * 0.36f); lineTo(w * 0.28f, h * 0.44f)
                    lineTo(w * 0.24f, h * 0.62f); lineTo(w * 0.10f, h * 0.50f); close()
                }
                val rMid = Path().apply {
                    moveTo(w * 0.95f, h * 0.36f); lineTo(w * 0.72f, h * 0.44f)
                    lineTo(w * 0.76f, h * 0.62f); lineTo(w * 0.90f, h * 0.50f); close()
                }
                drawPath(lTop, brush = Brush.linearGradient(listOf(Color.White, lightColor, baseColor)), style = Fill)
                drawPath(rTop, brush = Brush.linearGradient(listOf(baseColor, lightColor, Color.White)), style = Fill)
                drawPath(lMid, color = midBright, style = Fill)
                drawPath(rMid, color = midBright, style = Fill)
            }
        }

        // Valorant Angular Hexagonal / Crowned Core Frame
        val outerCrest = when (division) {
            TierDivision.WOOD -> Path().apply {
                moveTo(cx, h * 0.12f)
                lineTo(w * 0.74f, h * 0.28f)
                lineTo(w * 0.72f, h * 0.64f)
                lineTo(cx, h * 0.88f)
                lineTo(w * 0.28f, h * 0.64f)
                lineTo(w * 0.26f, h * 0.28f)
                close()
            }
            TierDivision.BRONZE, TierDivision.SILVER -> Path().apply {
                moveTo(cx, h * 0.09f)
                lineTo(w * 0.78f, h * 0.30f)
                lineTo(w * 0.72f, h * 0.66f)
                lineTo(cx, h * 0.90f)
                lineTo(w * 0.28f, h * 0.66f)
                lineTo(w * 0.22f, h * 0.30f)
                close()
            }
            TierDivision.GOLD -> Path().apply {
                // Crowned Hex Frame
                moveTo(w * 0.24f, h * 0.28f)
                lineTo(w * 0.34f, h * 0.14f)
                lineTo(cx, h * 0.05f)
                lineTo(w * 0.66f, h * 0.14f)
                lineTo(w * 0.76f, h * 0.28f)
                lineTo(w * 0.72f, h * 0.68f)
                lineTo(cx, h * 0.92f)
                lineTo(w * 0.28f, h * 0.68f)
                close()
            }
            TierDivision.PLATINUM -> Path().apply {
                // Sharp Teal Octagram Diamond Frame
                moveTo(cx, h * 0.06f)
                lineTo(w * 0.80f, h * 0.34f)
                lineTo(w * 0.72f, h * 0.68f)
                lineTo(cx, h * 0.93f)
                lineTo(w * 0.28f, h * 0.68f)
                lineTo(w * 0.20f, h * 0.34f)
                close()
            }
            TierDivision.DIAMOND -> Path().apply {
                // Brilliant Crown Shard Frame
                moveTo(w * 0.30f, h * 0.12f)
                lineTo(cx, h * 0.04f)
                lineTo(w * 0.70f, h * 0.12f)
                lineTo(w * 0.82f, h * 0.38f)
                lineTo(cx, h * 0.93f)
                lineTo(w * 0.18f, h * 0.38f)
                close()
            }
            TierDivision.MYTHIC -> Path().apply {
                // Royal Ascendant Crowned Frame
                moveTo(w * 0.22f, h * 0.28f)
                lineTo(w * 0.28f, h * 0.06f)
                lineTo(w * 0.42f, h * 0.16f)
                lineTo(cx, h * 0.03f)
                lineTo(w * 0.58f, h * 0.16f)
                lineTo(w * 0.72f, h * 0.06f)
                lineTo(w * 0.78f, h * 0.28f)
                lineTo(w * 0.74f, h * 0.68f)
                lineTo(cx, h * 0.94f)
                lineTo(w * 0.26f, h * 0.68f)
                close()
            }
        }

        // Bevel Metallic Frame + Crisp Trim
        val bezelBrush = Brush.linearGradient(
            colors = listOf(lightColor, baseColor, deepColor),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        drawPath(outerCrest, brush = bezelBrush, style = Fill)
        drawPath(
            outerCrest,
            color = lightColor.copy(alpha = 0.95f),
            style = Stroke(width = (sizeDp * 0.055f).coerceAtLeast(1.1f).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Miter)
        )

        // Recessed Dark Gunmetal Inner Core (classic Valorant dark interior contrast)
        withTransform({
            scale(scaleX = 0.72f, scaleY = 0.72f, pivot = Offset(cx, cy))
        }) {
            drawPath(
                outerCrest,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1D1F26), Color(0xFF0C0D11))
                ),
                style = Fill
            )
            drawPath(
                outerCrest,
                color = baseColor.copy(alpha = 0.6f),
                style = Stroke(width = (sizeDp * 0.035f).coerceAtLeast(0.8f).dp.toPx())
            )
        }

        val gemCy = cy - h * 0.04f
        // Signature Valorant-style Faceted Diamond Centerpiece
        val outerGem = Path().apply {
            val rx = w * 0.20f
            val ry = h * 0.22f
            moveTo(cx, gemCy - ry)
            lineTo(cx + rx, gemCy)
            lineTo(cx, gemCy + ry)
            lineTo(cx - rx, gemCy)
            close()
        }
        drawPath(outerGem, brush = Brush.linearGradient(listOf(Color.White, lightColor, baseColor)), style = Fill)
        // Left-right split shading like Valorant faceted gems
        val rightHalf = Path().apply {
            moveTo(cx, gemCy - h * 0.22f)
            lineTo(cx + w * 0.20f, gemCy)
            lineTo(cx, gemCy + h * 0.22f)
            close()
        }
        drawPath(rightHalf, color = baseColor.copy(alpha = 0.65f), style = Fill)

        // Extra crown flare / starbeam on Platinum+ emblems
        if (division.ordinal >= TierDivision.PLATINUM.ordinal) {
            val flareR = w * 0.12f
            drawLine(Color.White.copy(alpha = 0.9f), Offset(cx - flareR, gemCy), Offset(cx + flareR, gemCy), strokeWidth = (w * 0.035f).coerceAtLeast(1f))
            drawLine(Color.White.copy(alpha = 0.9f), Offset(cx, gemCy - flareR * 1.15f), Offset(cx, gemCy + flareR * 1.15f), strokeWidth = (w * 0.035f).coerceAtLeast(1f))
        }

        // Clipped diagonal metallic sheen sweep
        if (shouldAnimate) {
            clipPath(outerCrest) {
                val bandX = (-0.5f + shimmerPhase * 2.0f) * w
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.38f), Color.Transparent),
                        start = Offset(bandX - w * 0.18f, 0f),
                        end = Offset(bandX + w * 0.18f, h)
                    ),
                    start = Offset(bandX, -h * 0.1f),
                    end = Offset(bandX - w * 0.35f, h * 1.1f),
                    strokeWidth = w * 0.22f
                )
            }
        }

        // Valorant-style Ascending Bottom Division Pips (1 = Div 1, 2 = Div 2, 3 = Div 3)
        val count = subTierBars.coerceIn(0, 3)
        if (count > 0) {
            val pipY = h * 0.76f
            val pipR = (w * 0.068f).coerceAtLeast(2.0f)
            val gap = pipR * 2.45f
            val startX = cx - ((count - 1) * gap / 2f)
            for (i in 0 until count) {
                val px = startX + i * gap
                val diamondPip = Path().apply {
                    moveTo(px, pipY - pipR)
                    lineTo(px + pipR, pipY)
                    lineTo(px, pipY + pipR)
                    lineTo(px - pipR, pipY)
                    close()
                }
                drawPath(diamondPip, color = Color(0xFF0A0B0E), style = Stroke(width = (pipR * 0.85f).coerceAtLeast(1.8f)))
                drawPath(diamondPip, color = Color.White, style = Fill)
            }
        }
    }
}

@Composable
fun StrengthTierIcon(
    tier: StrengthTierRank?,
    sizeDp: Int = 28,
    animated: Boolean = true,
    modifier: Modifier = Modifier
) {
    TierDivisionIcon(
        division = tier?.division,
        subTierBars = tier?.divisionNumber ?: 0,
        sizeDp = sizeDp,
        animated = animated,
        contentDescriptionText = tier?.label ?: "Unranked",
        modifier = modifier
    )
}

@Composable
fun StrengthTierBadge(
    tier: StrengthTierRank?,
    compact: Boolean = false,
    showLabel: Boolean = false,
    labelPrefix: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && onClick != null && perfMode.hasBalancedAnimations) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "tierBadgeScale"
    )
    val shape = RoundedCornerShape(100.dp)
    val baseModifier = modifier
        .let {
            if (onClick != null && perfMode.hasBalancedAnimations) {
                it.graphicsLayer { scaleX = scale; scaleY = scale }
            } else it
        }
        .clip(shape)
        .background(GymManeColors.BgRaised2)
        .border(1.dp, GymManeColors.Border, shape)
    val clickModifier = if (onClick != null) {
        baseModifier.clickable(interactionSource = interactionSource, indication = null) { onClick() }
    } else baseModifier

    Row(
        modifier = clickModifier.padding(
            horizontal = if (!showLabel && labelPrefix.isNullOrBlank()) (if (compact) 7.dp else 9.dp) else (if (compact) 9.dp else 11.dp),
            vertical = if (compact) 3.dp else 5.dp
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 6.dp)
    ) {
        StrengthTierIcon(
            tier = tier,
            sizeDp = if (compact) 20 else 28,
            animated = true
        )
        if (!labelPrefix.isNullOrBlank()) {
            Text(
                text = labelPrefix,
                color = GymManeColors.TextSecondary,
                fontSize = if (compact) 10.5.sp else 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showLabel) {
            Text(
                text = tier?.label ?: "Unranked",
                color = if (tier != null) Color.White else GymManeColors.TextSecondary,
                fontSize = if (compact) 11.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GymManeLineChart(
    values: List<Double>,
    lineColor: Color = GymManeColors.Accent,
    goalValue: Double? = null,
    goalLabel: String? = null,
    pointLabels: List<Pair<String, String>> = emptyList(),
    modifier: Modifier = Modifier
) {
    if (values.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(96.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("Log entries to render chart", color = GymManeColors.TextTertiary, fontSize = 13.sp)
        }
        return
    }

    var selectedIdx by remember(values.size, pointLabels.size) { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val hasLabels = pointLabels.size == values.size && pointLabels.isNotEmpty()
    val chartHeight = if (hasLabels) 142.dp else 104.dp
    val perfMode = LocalPerformanceMode.current
    val curveStyle = LocalChartCurveStyle.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    var revealTarget by remember(values) {
        mutableStateOf(if (!perfMode.hasBalancedAnimations) 1f else 0f)
    }
    if (perfMode.hasBalancedAnimations && revealTarget < 1f) {
        androidx.compose.runtime.LaunchedEffect(values) {
            revealTarget = 1f
        }
    }
    val revealFraction by animateFloatAsState(
        targetValue = if (!perfMode.hasBalancedAnimations) 1f else revealTarget,
        animationSpec = when {
            !perfMode.hasBalancedAnimations -> tween(0)
            !perfMode.hasFidelityMotion -> tween(360, easing = FastOutSlowInEasing)
            else -> spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow)
        },
        label = "chartReveal"
    )
    val latestDotPulse = if (perfMode.hasFidelityMotion) {
        val inf = rememberInfiniteTransition(label = "chartDotPulse")
        val p by inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.9f,
            animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "chartPulseR"
        )
        p
    } else 1f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .pointerInput(values, pointLabels) {
                detectTapGestures { tap ->
                    if (values.isEmpty()) return@detectTapGestures
                    val topPad = if (hasLabels) 46.dp.toPx() else 12.dp.toPx()
                    val bottomPad = 12.dp.toPx()
                    val horizPad = 14.dp.toPx()
                    val plotW = (size.width - horizPad * 2f).coerceAtLeast(1f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    val allVals = if (goalValue != null) values + goalValue else values
                    val minVal = allVals.minOrNull() ?: 0.0
                    val maxVal = allVals.maxOrNull() ?: 1.0
                    val span = (maxVal - minVal).takeIf { it > 0.01 } ?: 1.0
                    val padMin = minVal - span * 0.14
                    val padSpan = span * 1.28

                    fun yFor(v: Double): Float {
                        val norm = ((v - padMin) / padSpan).toFloat().coerceIn(0f, 1f)
                        return topPad + plotH - (norm * plotH)
                    }

                    val pts = if (values.size == 1) {
                        listOf(Offset(horizPad + plotW / 2f, yFor(values.first())))
                    } else {
                        val stepX = plotW / (values.size - 1).coerceAtLeast(1)
                        values.mapIndexed { i, v -> Offset(horizPad + i * stepX, yFor(v)) }
                    }

                    val maxHitDist = 42.dp.toPx()
                    var bestIdx: Int? = null
                    var bestDist = Float.MAX_VALUE
                    pts.forEachIndexed { idx, pt ->
                        val d = hypot(tap.x - pt.x, tap.y - pt.y)
                        if (d < bestDist && d <= maxHitDist) {
                            bestDist = d
                            bestIdx = idx
                        }
                    }
                    if (bestIdx != null) {
                        selectedIdx = if (selectedIdx == bestIdx) null else bestIdx
                        if (hapticsEnabled) {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    }
                }
            }
    ) {
        val topPad = if (hasLabels) 46.dp.toPx() else 12.dp.toPx()
        val bottomPad = 12.dp.toPx()
        val horizPad = 14.dp.toPx()
        val plotW = (size.width - horizPad * 2f).coerceAtLeast(1f)
        val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        val allVals = if (goalValue != null) values + goalValue else values
        val minVal = allVals.minOrNull() ?: 0.0
        val maxVal = allVals.maxOrNull() ?: 1.0
        val span = (maxVal - minVal).takeIf { it > 0.01 } ?: 1.0
        val padMin = minVal - span * 0.14
        val padSpan = span * 1.28

        fun yFor(v: Double): Float {
            val norm = ((v - padMin) / padSpan).toFloat().coerceIn(0f, 1f)
            return topPad + plotH - (norm * plotH)
        }

        if (goalValue != null) {
            val gy = yFor(goalValue)
            val goalColor = GymManeColors.Sage
            drawLine(
                color = goalColor.copy(alpha = 0.85f),
                start = Offset(horizPad, gy),
                end = Offset(size.width - horizPad, gy),
                strokeWidth = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            )
            drawCircle(
                color = goalColor,
                radius = 3.5.dp.toPx(),
                center = Offset(horizPad, gy)
            )
            val badgeText = goalLabel?.takeIf { it.isNotBlank() } ?: "Goal"
            val goalLayout = textMeasurer.measure(
                text = badgeText,
                style = TextStyle(
                    color = Color(0xFF0A140F),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
            val gPadX = 6.dp.toPx()
            val gPadY = 2.5.dp.toPx()
            val gBoxW = goalLayout.size.width + gPadX * 2f
            val gBoxH = goalLayout.size.height + gPadY * 2f
            val gBoxX = (size.width - horizPad - gBoxW).coerceAtLeast(horizPad)
            val gBoxY = if (gy - gBoxH - 4.dp.toPx() >= 2.dp.toPx()) {
                gy - gBoxH - 4.dp.toPx()
            } else {
                (gy + 4.dp.toPx()).coerceAtMost((size.height - gBoxH - 2.dp.toPx()).coerceAtLeast(0f))
            }
            drawRoundRect(
                color = goalColor.copy(alpha = 0.92f),
                topLeft = Offset(gBoxX, gBoxY),
                size = Size(gBoxW, gBoxH),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            drawText(
                textLayoutResult = goalLayout,
                topLeft = Offset(gBoxX + gPadX, gBoxY + gPadY)
            )
        }

        val pts = if (values.size == 1) {
            listOf(Offset(horizPad + plotW / 2f, yFor(values.first())))
        } else {
            val stepX = plotW / (values.size - 1).coerceAtLeast(1)
            values.mapIndexed { i, v -> Offset(horizPad + i * stepX, yFor(v)) }
        }

        if (pts.size > 1) {
            val strokePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 1 until pts.size) {
                    val prev = pts[i - 1]
                    val curr = pts[i]
                    if (curveStyle == ChartCurveStyle.SHARP) {
                        lineTo(curr.x, curr.y)
                    } else {
                        val cx = (prev.x + curr.x) / 2f
                        cubicTo(cx, prev.y, cx, curr.y, curr.x, curr.y)
                    }
                }
            }

            val fillPath = Path().apply {
                addPath(strokePath)
                lineTo(pts.last().x, topPad + plotH)
                lineTo(pts.first().x, topPad + plotH)
                close()
            }

            clipRect(right = (size.width * revealFraction).coerceIn(0f, size.width)) {
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + plotH
                    )
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }

        pts.forEachIndexed { idx, pt ->
            val isSelected = selectedIdx == idx
            val isLatest = idx == pts.lastIndex
            val dotRadius = when {
                isSelected -> 6.dp.toPx()
                isLatest -> 5.dp.toPx()
                else -> 4.2.dp.toPx()
            }
            if (isLatest && perfMode.hasFidelityMotion) {
                drawCircle(
                    color = lineColor.copy(alpha = (2.1f - latestDotPulse).coerceIn(0.08f, 0.45f)),
                    radius = dotRadius * latestDotPulse * 1.45f,
                    center = pt
                )
            }
            // High-contrast backing halo + inner ring so every dot pops clearly
            drawCircle(
                color = Color(0xFF0E0E0E),
                radius = dotRadius + 2.2.dp.toPx(),
                center = pt
            )
            drawCircle(
                color = lineColor,
                radius = dotRadius,
                center = pt
            )
            drawCircle(
                color = Color.White.copy(alpha = if (isSelected) 1f else 0.72f),
                radius = dotRadius,
                center = pt,
                style = Stroke(width = if (isSelected) 2.dp.toPx() else 1.2.dp.toPx())
            )
        }

        val sel = selectedIdx
        if (hasLabels && sel != null && sel in pts.indices) {
            val pt = pts[sel]
            val (primaryText, dateText) = pointLabels[sel]
            val primaryLayout = textMeasurer.measure(
                text = primaryText,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                )
            )
            val dateLayout = if (dateText.isNotBlank()) {
                textMeasurer.measure(
                    text = dateText,
                    style = TextStyle(
                        color = lineColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            } else null

            val padX = 8.dp.toPx()
            val padY = 4.dp.toPx()
            val gapY = if (dateLayout != null) 1.dp.toPx() else 0f
            val boxW = maxOf(primaryLayout.size.width, dateLayout?.size?.width ?: 0) + padX * 2f
            val boxH = primaryLayout.size.height + (dateLayout?.size?.height ?: 0) + gapY + padY * 2f
            val boxX = (pt.x - boxW / 2f).coerceIn(2.dp.toPx(), (size.width - boxW - 2.dp.toPx()).coerceAtLeast(2.dp.toPx()))
            val boxY = (pt.y - boxH - 10.dp.toPx()).coerceAtLeast(0f)

            drawLine(
                color = lineColor.copy(alpha = 0.75f),
                start = Offset(pt.x, (boxY + boxH).coerceAtMost(pt.y)),
                end = Offset(pt.x, pt.y - 6.dp.toPx()),
                strokeWidth = 1.5.dp.toPx()
            )
            drawRoundRect(
                color = Color(0xFF1F1F1F),
                topLeft = Offset(boxX, boxY),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
            )
            drawRoundRect(
                color = lineColor.copy(alpha = 0.85f),
                topLeft = Offset(boxX, boxY),
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
                style = Stroke(width = 1.dp.toPx())
            )
            drawText(
                textLayoutResult = primaryLayout,
                topLeft = Offset(
                    x = boxX + (boxW - primaryLayout.size.width) / 2f,
                    y = boxY + padY
                )
            )
            if (dateLayout != null) {
                drawText(
                    textLayoutResult = dateLayout,
                    topLeft = Offset(
                        x = boxX + (boxW - dateLayout.size.width) / 2f,
                        y = boxY + padY + primaryLayout.size.height + gapY
                    )
                )
            }
        }
    }
}

@Composable
fun ExerciseSearchFilters(
    query: String,
    onQueryChange: (String) -> Unit,
    bodyPartFilter: String,
    onBodyPartToggle: (String) -> Unit,
    equipmentFilter: String,
    onEquipmentToggle: (String) -> Unit,
    placeholder: String = "Search 5,632 exercises..."
) {
    val tick = rememberHapticTick()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GymManeSearchField(
            value = query,
            onValueChange = onQueryChange,
            hint = placeholder
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BODY_PART_FILTERS.forEach { part ->
                val selected = bodyPartFilter == part
                val shape = RoundedCornerShape(100.dp)
                Surface(
                    color = if (selected) GymManeColors.AccentSoft else GymManeColors.BgRaised,
                    shape = shape,
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (selected) GymManeColors.Accent.copy(alpha = 0.6f) else GymManeColors.Border,
                            shape
                        )
                        .clickable {
                            tick(HapticFeedbackType.TextHandleMove)
                            onBodyPartToggle(part)
                        }
                ) {
                    Text(
                        text = part.replaceFirstChar { it.uppercase() },
                        color = if (selected) GymManeColors.Accent else GymManeColors.TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            EQUIPMENT_FILTERS.forEach { eq ->
                val selected = equipmentFilter == eq
                val shape = RoundedCornerShape(100.dp)
                Surface(
                    color = if (selected) GymManeColors.SageSoft else GymManeColors.BgRaised,
                    shape = shape,
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (selected) GymManeColors.Sage.copy(alpha = 0.6f) else GymManeColors.Border,
                            shape
                        )
                        .clickable {
                            tick(HapticFeedbackType.TextHandleMove)
                            onEquipmentToggle(eq)
                        }
                ) {
                    Text(
                        text = eq.replaceFirstChar { it.uppercase() },
                        color = if (selected) GymManeColors.Sage else GymManeColors.TextTertiary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerBottomSheet(
    title: String,
    exercises: List<ExerciseSummary>,
    query: String,
    onQueryChange: (String) -> Unit,
    bodyPartFilter: String,
    onBodyPartToggle: (String) -> Unit,
    equipmentFilter: String,
    onEquipmentToggle: (String) -> Unit,
    onSelect: (ExerciseSummary) -> Unit,
    onCreateCustomClick: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
    }
    LaunchedEffect(query, bodyPartFilter, equipmentFilter, exercises.firstOrNull()?.id) {
        listState.scrollToItem(0)
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = GymManeColors.BgRaised,
        contentColor = GymManeColors.Text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold, color = GymManeColors.Text)
                if (onCreateCustomClick != null) {
                    GhostPillButton(
                        label = "Custom",
                        icon = Icons.Default.Add,
                        highlight = true,
                        compact = true,
                        onClick = onCreateCustomClick
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            ExerciseSearchFilters(
                query = query,
                onQueryChange = onQueryChange,
                bodyPartFilter = bodyPartFilter,
                onBodyPartToggle = onBodyPartToggle,
                equipmentFilter = equipmentFilter,
                onEquipmentToggle = onEquipmentToggle
            )
            Spacer(Modifier.height(12.dp))
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(exercises, key = { _, ex -> ex.id }) { _, ex ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GymManeColors.BgRaised2, RoundedCornerShape(14.dp))
                            .clickable { onSelect(ex) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExerciseArtGraphic(
                            exerciseId = ex.id,
                            target = ex.target,
                            bodyPart = ex.bodyPart,
                            size = 44.dp,
                            cornerRadius = 10.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.name,
                                color = GymManeColors.Text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val meta = listOfNotNull(
                                ex.target.takeIf { it.isNotBlank() },
                                ex.equipment.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = GymManeColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

fun formatShortDate(epochMs: Long): String =
    SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(epochMs))

fun formatRelativeTime(epochMs: Long): String {
    val diffMs = (System.currentTimeMillis() - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1 -> "just now"
        mins < 60 -> "${mins}m ago"
        hours < 24 -> "${hours}h ago"
        days < 7 -> "${days}d ago"
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(epochMs))
    }
}

@Composable
fun rememberHapticTick(): (HapticFeedbackType) -> Unit {
    val hapticsEnabled = LocalHapticsEnabled.current
    val haptics = LocalHapticFeedback.current
    return remember(hapticsEnabled, haptics) {
        { type ->
            if (hapticsEnabled) haptics.performHapticFeedback(type)
        }
    }
}

@Composable
fun SyncRefreshIconButton(
    syncState: SyncState,
    isManualRefreshing: Boolean = false,
    pendingCount: Int,
    isSignedIn: Boolean,
    isSupabaseConfigured: Boolean,
    onRefresh: () -> Unit,
    onOpenAccount: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tick = rememberHapticTick()
    val rotation by if (isManualRefreshing) {
        rememberInfiniteTransition(label = "syncSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing)),
            label = "syncDeg"
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    val (tint, desc) = when {
        !isSupabaseConfigured -> GymManeColors.TextSecondary to "Local mode"
        isManualRefreshing -> GymManeColors.Info to "Refreshing..."
        syncState is SyncState.Error -> GymManeColors.Danger to "Sync failed · tap to retry"
        pendingCount > 0 -> GymManeColors.Warn to "$pendingCount pending · tap to sync"
        isSignedIn -> GymManeColors.Sage to "Synced · tap to refresh"
        else -> GymManeColors.TextSecondary to "Sign in to sync"
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(GymManeColors.BgRaised)
            .border(1.dp, GymManeColors.Border, CircleShape)
            .clickable {
                tick(HapticFeedbackType.TextHandleMove)
                if (isSupabaseConfigured && !isSignedIn) onOpenAccount() else onRefresh()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = desc,
            tint = tint,
            modifier = Modifier
                .size(19.dp)
                .graphicsLayer { rotationZ = rotation }
        )
    }
}

@Composable
fun CompactRefreshButton(
    isSyncing: Boolean,
    onRefresh: () -> Unit
) {
    val tick = rememberHapticTick()
    val rotation by if (isSyncing) {
        rememberInfiniteTransition(label = "pillSpin").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(850, easing = LinearEasing)),
            label = "pillDeg"
        )
    } else {
        remember { mutableStateOf(0f) }
    }
    val shape = RoundedCornerShape(100.dp)
    Row(
        modifier = Modifier
            .height(32.dp)
            .clip(shape)
            .background(GymManeColors.BgRaised2)
            .border(1.dp, GymManeColors.Border, shape)
            .clickable(enabled = !isSyncing) {
                tick(HapticFeedbackType.TextHandleMove)
                onRefresh()
            }
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Refresh",
            tint = if (isSyncing) GymManeColors.Info else GymManeColors.Accent,
            modifier = Modifier
                .size(14.dp)
                .graphicsLayer { rotationZ = rotation }
        )
        Text(
            text = if (isSyncing) "Syncing" else "Refresh",
            color = if (isSyncing) GymManeColors.Info else GymManeColors.TextSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ExerciseDetailsBlock(
    summary: ExerciseSummary,
    fullExercise: ExerciseEntity?,
    showArt: Boolean = true,
    modifier: Modifier = Modifier
) {
    val target = summary.target.ifBlank { fullExercise?.target.orEmpty() }
    val bodyPart = summary.bodyPart.ifBlank { fullExercise?.bodyPart.orEmpty() }
    val equipment = summary.equipment.ifBlank { fullExercise?.equipment.orEmpty() }
    val category = summary.category.ifBlank { fullExercise?.category.orEmpty() }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showArt) {
            ExerciseArtGraphic(
                exerciseId = summary.id,
                target = target,
                bodyPart = bodyPart,
                size = null,
                cornerRadius = 16.dp,
                animated = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )
        }

        val description = fullExercise?.description.orEmpty()
        if (description.isNotBlank()) {
            Text(
                text = description,
                color = GymManeColors.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )
        }

        val tags = listOfNotNull(
            bodyPart.takeIf { it.isNotBlank() },
            equipment.takeIf { it.isNotBlank() },
            category.takeIf { it.isNotBlank() }
        )
        if (tags.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tags.forEach { tag ->
                    Surface(
                        color = GymManeColors.BgRaised2,
                        shape = RoundedCornerShape(100.dp),
                        modifier = Modifier.border(1.dp, GymManeColors.Border, RoundedCornerShape(100.dp))
                    ) {
                        Text(
                            text = tag.replaceFirstChar { it.uppercase() },
                            color = GymManeColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        SoftCard(containerColor = GymManeColors.BgRaised2) {
            SectionLabel("Target Muscles")
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Primary: ${target.ifBlank { "—" }}",
                color = GymManeColors.Accent,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
            val secondary = fullExercise?.secondaryMuscles.orEmpty()
            if (secondary.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Secondary: $secondary",
                    color = GymManeColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }

        val instructions = fullExercise?.instructions.orEmpty()
        if (instructions.isNotBlank()) {
            SoftCard(containerColor = GymManeColors.BgRaised2) {
                SectionLabel("Instructions")
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    instructions.split("\n").filter { it.isNotBlank() }.forEachIndexed { i, step ->
                        Text(
                            text = "${i + 1}. $step",
                            color = GymManeColors.Text,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}
