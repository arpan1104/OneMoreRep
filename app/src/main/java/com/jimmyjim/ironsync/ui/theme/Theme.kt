package com.jimmyjim.ironsync.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.SurfaceProfile

enum class AccentThemePreset(
    val id: String,
    val label: String,
    val primaryArgb: Long,
    val secondaryArgb: Long
) {
    BRONZE("bronze", "Bronze", 0xFFD9A184L, 0xFFB98F72L),
    GOLD("gold", "Gold", 0xFFE8C15AL, 0xFFC0983AL),
    PLATINUM("platinum", "Platinum", 0xFFD8DEE6L, 0xFF9EA7B3L),
    CUSTOM("custom", "Custom", 0xFFD9A184L, 0xFFB98F72L);

    companion object {
        fun fromId(id: String?): AccentThemePreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: BRONZE
    }
}

enum class AppBackgroundTone(
    val id: String,
    val label: String,
    val pageBgArgb: Long,
    val bgRaisedArgb: Long,
    val bgRaised2Argb: Long
) {
    OBSIDIAN("obsidian", "Obsidian", 0xFF0A0908L, 0xFF1C1C1CL, 0xFF2B2B2BL),
    AMOLED("amoled", "AMOLED Black", 0xFF000000L, 0xFF121212L, 0xFF202020L),
    SLATE("slate", "Charcoal", 0xFF111317L, 0xFF1E2229L, 0xFF2B313BL);

    companion object {
        fun fromId(id: String?): AppBackgroundTone =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OBSIDIAN
    }
}

enum class CardCornerStyle(val id: String, val label: String, val radiusDp: Int) {
    CRISP("crisp", "Crisp", 14),
    ROUNDED("rounded", "Classic", 22),
    PILL("pill", "Soft", 28);

    companion object {
        fun fromId(id: String?): CardCornerStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: ROUNDED
    }
}

enum class AppPerformanceMode(
    val id: String,
    val label: String,
    val subtitle: String
) {
    PERFORMANCE("performance", "Performance", "Snappy mode · instant transitions, minimal overdraw"),
    BALANCED("balanced", "Balanced", "Smooth transitions & GPU chart stroke reveals"),
    FIDELITY("fidelity", "Fidelity", "Full sliding navigation, springs & body-map pulse"),
    LIQUID_GLASS("liquid_glass", "Liquid Glass", "Everything in Fidelity + customizable frosted glass bottom bar");

    val hasBalancedAnimations: Boolean
        get() = this != PERFORMANCE

    val hasFidelityMotion: Boolean
        get() = this == FIDELITY || this == LIQUID_GLASS

    val hasLiquidGlass: Boolean
        get() = this == LIQUID_GLASS

    companion object {
        fun fromId(id: String?): AppPerformanceMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: FIDELITY
    }
}

enum class GlassBezelShape(
    val id: String,
    val label: String,
    val profile: SurfaceProfile
) {
    SQUIRCLE("squircle", "Squircle", SurfaceProfile.Squircle),
    CONVEX("convex", "Convex", SurfaceProfile.Circle),
    CONCAVE("concave", "Concave", SurfaceProfile.Concave),
    LIP("lip", "Lip Rim", SurfaceProfile.Lip);

    companion object {
        fun fromId(id: String?): GlassBezelShape =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SQUIRCLE
    }
}

enum class GlassPreset(
    val id: String,
    val label: String,
    val badge: String
) {
    APPLE_FROST("apple_frost", "Apple Frost", "Acrylic"),
    IOS26_LIQUID("ios26_liquid", "iOS 26 Liquid", "Liquid"),
    VISION_AIR("vision_air", "VisionOS Air", "Spatial"),
    CLEAR_CRYSTAL("clear_crystal", "Clear Crystal", "Lens"),
    SMOKED_GRAPHITE("smoked_graphite", "Smoked Graphite", "Matte"),
    THEME_ICE("theme_ice", "Theme Ice", "Tinted"),
    CLASSIC_LIQUID("classic_liquid", "Classic Liquid", "Original"),
    CUSTOM("custom", "Custom", "Studio");

    companion object {
        fun fromId(id: String?): GlassPreset =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: APPLE_FROST

        val selectablePresets: List<GlassPreset>
            get() = listOf(
                APPLE_FROST,
                IOS26_LIQUID,
                VISION_AIR,
                CLEAR_CRYSTAL,
                SMOKED_GRAPHITE,
                THEME_ICE,
                CLASSIC_LIQUID
            )

        fun configFor(preset: GlassPreset): LiquidGlassConfig = when (preset) {
            APPLE_FROST, CUSTOM -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.60f,
                accentTint = 0.15f,
                borderSpecularity = 0.35f,
                refractionShine = 0.25f,
                blurRadiusDp = 7f,
                noiseGrain = 0.55f,
                ambientMeshGlow = 0.30f,
                useAppleSquircle = true,
                bezelShape = GlassBezelShape.SQUIRCLE,
                isLegacyClassic = false
            )
            IOS26_LIQUID -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.38f,
                accentTint = 0.18f,
                borderSpecularity = 0.72f,
                refractionShine = 0.65f,
                blurRadiusDp = 14f,
                noiseGrain = 0.16f,
                ambientMeshGlow = 0.52f,
                useAppleSquircle = true,
                bezelShape = GlassBezelShape.CONVEX,
                isLegacyClassic = false
            )
            VISION_AIR -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.52f,
                accentTint = 0.10f,
                borderSpecularity = 0.68f,
                refractionShine = 0.45f,
                blurRadiusDp = 22f,
                noiseGrain = 0.36f,
                ambientMeshGlow = 0.44f,
                useAppleSquircle = true,
                bezelShape = GlassBezelShape.CONCAVE,
                isLegacyClassic = false
            )
            CLEAR_CRYSTAL -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.30f,
                accentTint = 0.08f,
                borderSpecularity = 0.75f,
                refractionShine = 0.68f,
                blurRadiusDp = 10f,
                noiseGrain = 0.12f,
                ambientMeshGlow = 0.48f,
                useAppleSquircle = true,
                bezelShape = GlassBezelShape.CONVEX,
                isLegacyClassic = false
            )
            SMOKED_GRAPHITE -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.78f,
                accentTint = 0.06f,
                borderSpecularity = 0.32f,
                refractionShine = 0.18f,
                blurRadiusDp = 12f,
                noiseGrain = 0.42f,
                ambientMeshGlow = 0.18f,
                useAppleSquircle = true,
                bezelShape = GlassBezelShape.SQUIRCLE,
                isLegacyClassic = false
            )
            THEME_ICE -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.48f,
                accentTint = 0.36f,
                borderSpecularity = 0.64f,
                refractionShine = 0.52f,
                blurRadiusDp = 14f,
                noiseGrain = 0.32f,
                ambientMeshGlow = 0.58f,
                useAppleSquircle = true,
                bezelShape = GlassBezelShape.LIP,
                isLegacyClassic = false
            )
            CLASSIC_LIQUID -> LiquidGlassConfig(
                presetId = preset,
                frostAlpha = 0.58f,
                accentTint = 0.14f,
                borderSpecularity = 0.65f,
                refractionShine = 0.55f,
                blurRadiusDp = 14f,
                noiseGrain = 0f,
                ambientMeshGlow = 0f,
                useAppleSquircle = false,
                bezelShape = GlassBezelShape.SQUIRCLE,
                isLegacyClassic = true
            )
        }
    }
}

@Immutable
data class LiquidGlassConfig(
    val presetId: GlassPreset = GlassPreset.APPLE_FROST,
    val frostAlpha: Float = 0.60f,
    val accentTint: Float = 0.15f,
    val borderSpecularity: Float = 0.35f,
    val refractionShine: Float = 0.25f,
    val blurRadiusDp: Float = 7f,
    val noiseGrain: Float = 0.55f,
    val ambientMeshGlow: Float = 0.30f,
    val useAppleSquircle: Boolean = true,
    val bezelShape: GlassBezelShape = GlassBezelShape.SQUIRCLE,
    val isLegacyClassic: Boolean = false
)

enum class AppBackdropStyle(val id: String, val label: String) {
    DOTS("dots", "Dots"),
    GRID("grid", "Grid"),
    CLEAN("clean", "Clean");

    companion object {
        fun fromId(id: String?): AppBackdropStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: DOTS
    }
}

enum class BackdropDensity(val id: String, val label: String, val spacingDp: Int) {
    TIGHT("tight", "Tight", 14),
    NORMAL("normal", "Normal", 18),
    SPARSE("sparse", "Sparse", 26);

    companion object {
        fun fromId(id: String?): BackdropDensity =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

enum class BorderContrast(val id: String, val label: String, val borderArgb: Long) {
    SUBTLE("subtle", "Subtle", 0xFF282828L),
    STANDARD("standard", "Standard", 0xFF3E3E3EL),
    CRISP("crisp", "Crisp", 0xFF5A5A5AL);

    companion object {
        fun fromId(id: String?): BorderContrast =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: STANDARD
    }
}

enum class AppTextScale(val id: String, val label: String, val scale: Float) {
    COMPACT("compact", "Compact", 0.92f),
    NORMAL("normal", "Normal", 1.0f),
    LARGE("large", "Large", 1.10f);

    companion object {
        fun fromId(id: String?): AppTextScale =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NORMAL
    }
}

enum class ChartCurveStyle(val id: String, val label: String) {
    SMOOTH("smooth", "Smooth"),
    SHARP("sharp", "Sharp");

    companion object {
        fun fromId(id: String?): ChartCurveStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: SMOOTH
    }
}

val LocalPerformanceMode = staticCompositionLocalOf { AppPerformanceMode.FIDELITY }
val LocalBackdropStyle = staticCompositionLocalOf { AppBackdropStyle.DOTS }
val LocalBackdropDensity = staticCompositionLocalOf { BackdropDensity.NORMAL }
val LocalChartCurveStyle = staticCompositionLocalOf { ChartCurveStyle.SMOOTH }
val LocalHapticsEnabled = staticCompositionLocalOf { true }
val LocalLiquidGlassConfig = staticCompositionLocalOf { LiquidGlassConfig() }
val LocalOverlayHazeState = staticCompositionLocalOf<HazeState?> { null }

val AVATAR_COLOR_SWATCHES: List<Pair<String, Long>> = listOf(
    "Lime" to 0xFFA3E635L,
    "Bronze" to 0xFFD9A184L,
    "Gold" to 0xFFE8C15AL,
    "Sky" to 0xFF60A5FAL,
    "Teal" to 0xFF2DD4BFL,
    "Coral" to 0xFFFB7185L,
    "Violet" to 0xFFA78BFAL,
    "Silver" to 0xFFD8DEE6L
)

/**
 * Color and typography tokens derived from InlitX/GymMane (GymColors.dark + AppTheme):
 * warm obsidian ground, raised bordered cards, reactive metallic accent (Bronze/Gold/Platinum/Custom),
 * #8FA377 sage, #7FA8C9 info blue, and uppercase tracked section kickers.
 */
object GymManeColors {
    private var pageBgState by mutableStateOf(Color(AppBackgroundTone.OBSIDIAN.pageBgArgb))
    private var bgRaisedState by mutableStateOf(Color(AppBackgroundTone.OBSIDIAN.bgRaisedArgb))
    private var bgRaised2State by mutableStateOf(Color(AppBackgroundTone.OBSIDIAN.bgRaised2Argb))
    private var cardRadiusState by mutableStateOf(CardCornerStyle.ROUNDED.radiusDp.dp)
    private var borderState by mutableStateOf(Color(BorderContrast.STANDARD.borderArgb))

    val PageBg: Color get() = pageBgState
    val Bg: Color get() = pageBgState
    val BgRaised: Color get() = bgRaisedState
    val BgRaised2: Color get() = bgRaised2State
    val CardRadiusDp: Dp get() = cardRadiusState
    val Border: Color get() = borderState
    val NavGlass = Color(0xE6131313)

    val Text = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF9A9A9A)
    val TextTertiary = Color(0xFF666666)

    val Ember = Color(0xFFFFFFFF)
    val OnEmber = Color(0xFF0A0A0A)
    val EmberSoft = Color(0x21FFFFFF)

    private var accentState by mutableStateOf(Color(AccentThemePreset.BRONZE.primaryArgb))
    private var accentSoftState by mutableStateOf(Color(AccentThemePreset.BRONZE.primaryArgb).copy(alpha = 0.16f))
    private var brassState by mutableStateOf(Color(AccentThemePreset.BRONZE.secondaryArgb))
    private var onAccentState by mutableStateOf(Color(0xFF0A0A0A))

    val Accent: Color get() = accentState
    val AccentSoft: Color get() = accentSoftState
    val Brass: Color get() = brassState
    val OnAccent: Color get() = onAccentState

    val Sage = Color(0xFF8FA377)
    val SageSoft = Color(0x298FA377)

    val Info = Color(0xFF7FA8C9)
    val Warn = Color(0xFFE0B15A)
    val Danger = Color(0xFFE5674C)

    fun applyAccent(
        primaryArgb: Long,
        secondaryArgb: Long? = null,
        backgroundTone: AppBackgroundTone = AppBackgroundTone.OBSIDIAN,
        cornerStyle: CardCornerStyle = CardCornerStyle.ROUNDED,
        borderContrast: BorderContrast = BorderContrast.STANDARD
    ) {
        val primary = Color(primaryArgb)
        val secondary = secondaryArgb?.let { Color(it) } ?: lerp(primary, Color.Black, 0.22f)
        accentState = primary
        accentSoftState = primary.copy(alpha = 0.16f)
        brassState = secondary
        onAccentState = if (primary.luminance() > 0.34f) Color(0xFF0A0A0A) else Color(0xFFFFFFFF)
        pageBgState = Color(backgroundTone.pageBgArgb)
        bgRaisedState = Color(backgroundTone.bgRaisedArgb)
        bgRaised2State = Color(backgroundTone.bgRaised2Argb)
        cardRadiusState = cornerStyle.radiusDp.dp
        borderState = Color(borderContrast.borderArgb)
    }
}

private val GymManeTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 28.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        color = GymManeColors.Text
    ),
    headlineMedium = TextStyle(
        fontSize = 22.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        color = GymManeColors.Text
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.ExtraBold,
        color = GymManeColors.Text
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        color = GymManeColors.Text
    ),
    bodyLarge = TextStyle(
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium,
        color = GymManeColors.Text
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
        color = GymManeColors.TextSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.3.sp,
        color = GymManeColors.TextTertiary
    ),
    labelSmall = TextStyle(
        fontSize = 10.5.sp,
        lineHeight = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        color = GymManeColors.TextTertiary
    )
)

@Composable
fun IronSyncTheme(
    accentArgb: Long = AccentThemePreset.BRONZE.primaryArgb,
    secondaryArgb: Long? = AccentThemePreset.BRONZE.secondaryArgb,
    backgroundTone: AppBackgroundTone = AppBackgroundTone.OBSIDIAN,
    cornerStyle: CardCornerStyle = CardCornerStyle.ROUNDED,
    borderContrast: BorderContrast = BorderContrast.STANDARD,
    performanceMode: AppPerformanceMode = AppPerformanceMode.FIDELITY,
    backdropStyle: AppBackdropStyle = AppBackdropStyle.DOTS,
    backdropDensity: BackdropDensity = BackdropDensity.NORMAL,
    chartCurveStyle: ChartCurveStyle = ChartCurveStyle.SMOOTH,
    textScale: AppTextScale = AppTextScale.NORMAL,
    hapticsEnabled: Boolean = true,
    liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig(),
    content: @Composable () -> Unit
) {
    GymManeColors.applyAccent(accentArgb, secondaryArgb, backgroundTone, cornerStyle, borderContrast)
    val baseDensity = LocalDensity.current
    val scaledDensity = remember(baseDensity, textScale) {
        Density(density = baseDensity.density, fontScale = baseDensity.fontScale * textScale.scale)
    }
    val colorScheme = remember(accentArgb, secondaryArgb, backgroundTone, borderContrast) {
        darkColorScheme(
            primary = GymManeColors.Accent,
            onPrimary = GymManeColors.OnAccent,
            secondary = GymManeColors.Brass,
            onSecondary = GymManeColors.OnAccent,
            tertiary = GymManeColors.Sage,
            background = GymManeColors.PageBg,
            onBackground = GymManeColors.Text,
            surface = GymManeColors.BgRaised,
            onSurface = GymManeColors.Text,
            surfaceVariant = GymManeColors.BgRaised2,
            onSurfaceVariant = GymManeColors.TextSecondary,
            outline = GymManeColors.Border,
            error = GymManeColors.Danger
        )
    }

    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalPerformanceMode provides performanceMode,
        LocalBackdropStyle provides backdropStyle,
        LocalBackdropDensity provides backdropDensity,
        LocalChartCurveStyle provides chartCurveStyle,
        LocalHapticsEnabled provides hapticsEnabled,
        LocalLiquidGlassConfig provides liquidGlassConfig
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GymManeTypography,
            content = content
        )
    }
}
