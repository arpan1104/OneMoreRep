package com.jimmyjim.ironsync.data.remote

import android.content.Context
import androidx.room.withTransaction
import com.jimmyjim.ironsync.data.local.IronSyncDatabase
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.local.entity.SyncStatus
import com.jimmyjim.ironsync.domain.AuthCapacityPolicy
import com.jimmyjim.ironsync.domain.GrowthPeriodPreset
import com.jimmyjim.ironsync.domain.MeasurementUnit
import com.jimmyjim.ironsync.domain.OneRmFormula
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.ui.theme.AccentThemePreset
import com.jimmyjim.ironsync.ui.theme.AppBackdropStyle
import com.jimmyjim.ironsync.ui.theme.AppBackgroundTone
import com.jimmyjim.ironsync.ui.theme.AppPerformanceMode
import com.jimmyjim.ironsync.ui.theme.AppTextScale
import com.jimmyjim.ironsync.ui.theme.BackdropDensity
import com.jimmyjim.ironsync.ui.theme.BorderContrast
import com.jimmyjim.ironsync.ui.theme.CardCornerStyle
import com.jimmyjim.ironsync.ui.theme.ChartCurveStyle
import com.jimmyjim.ironsync.ui.theme.GlassBezelShape
import com.jimmyjim.ironsync.ui.theme.GlassPreset
import com.jimmyjim.ironsync.ui.theme.LiquidGlassConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class UserSessionManager(
    context: Context,
    private val db: IronSyncDatabase,
    private val supabase: SupabaseClient?
) {
    private val prefs = context.getSharedPreferences("ironsync_session", Context.MODE_PRIVATE)

    private val _userId = MutableStateFlow(loadInitialUserId())
    val userId: StateFlow<String> = _userId.asStateFlow()

    private val _userEmail = MutableStateFlow(loadInitialUserEmail())
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _unit = MutableStateFlow(loadUnit())
    val unit: StateFlow<WeightUnit> = _unit.asStateFlow()

    private val _measurementUnit = MutableStateFlow(loadMeasurementUnit())
    val measurementUnit: StateFlow<MeasurementUnit> = _measurementUnit.asStateFlow()

    private val _isSignedIn = MutableStateFlow(loadInitialSignedIn())
    val isSignedIn: StateFlow<Boolean> = _isSignedIn.asStateFlow()

    private val _keyLifts = MutableStateFlow(loadKeyLifts())
    val keyLifts: StateFlow<List<String>> = _keyLifts.asStateFlow()

    private val _workoutSplit = MutableStateFlow(loadWorkoutSplit())
    val workoutSplit: StateFlow<Map<SplitDay, List<SplitMuscleGroup>>> = _workoutSplit.asStateFlow()

    private val _dismissedSplitDateKey = MutableStateFlow(prefs.getString(KEY_DISMISSED_SPLIT_DATE, null))
    val dismissedSplitDateKey: StateFlow<String?> = _dismissedSplitDateKey.asStateFlow()

    private val _themePreset = MutableStateFlow(AccentThemePreset.fromId(prefs.getString(KEY_THEME_PRESET, null)))
    val themePreset: StateFlow<AccentThemePreset> = _themePreset.asStateFlow()

    private val _customThemeArgb = MutableStateFlow(loadCustomThemeArgb())
    val customThemeArgb: StateFlow<Long> = _customThemeArgb.asStateFlow()

    private val _backgroundTone = MutableStateFlow(AppBackgroundTone.fromId(prefs.getString(KEY_BG_TONE, null)))
    val backgroundTone: StateFlow<AppBackgroundTone> = _backgroundTone.asStateFlow()

    private val _cardCornerStyle = MutableStateFlow(CardCornerStyle.fromId(prefs.getString(KEY_CARD_CORNER, null)))
    val cardCornerStyle: StateFlow<CardCornerStyle> = _cardCornerStyle.asStateFlow()

    private val _performanceMode = MutableStateFlow(AppPerformanceMode.fromId(prefs.getString(KEY_PERFORMANCE_MODE, null)))
    val performanceMode: StateFlow<AppPerformanceMode> = _performanceMode.asStateFlow()

    private val _backdropStyle = MutableStateFlow(AppBackdropStyle.fromId(prefs.getString(KEY_BACKDROP_STYLE, null)))
    val backdropStyle: StateFlow<AppBackdropStyle> = _backdropStyle.asStateFlow()

    private val _backdropDensity = MutableStateFlow(BackdropDensity.fromId(prefs.getString(KEY_BACKDROP_DENSITY, null)))
    val backdropDensity: StateFlow<BackdropDensity> = _backdropDensity.asStateFlow()

    private val _borderContrast = MutableStateFlow(BorderContrast.fromId(prefs.getString(KEY_BORDER_CONTRAST, null)))
    val borderContrast: StateFlow<BorderContrast> = _borderContrast.asStateFlow()

    private val _chartCurveStyle = MutableStateFlow(ChartCurveStyle.fromId(prefs.getString(KEY_CHART_CURVE, null)))
    val chartCurveStyle: StateFlow<ChartCurveStyle> = _chartCurveStyle.asStateFlow()

    private val _textScale = MutableStateFlow(AppTextScale.fromId(prefs.getString(KEY_TEXT_SCALE, null)))
    val textScale: StateFlow<AppTextScale> = _textScale.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(prefs.getBoolean(KEY_HAPTICS_ENABLED, true))
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _showNavLabels = MutableStateFlow(prefs.getBoolean(KEY_SHOW_NAV_LABELS, false))
    val showNavLabels: StateFlow<Boolean> = _showNavLabels.asStateFlow()

    private val _showHomeGreeting = MutableStateFlow(prefs.getBoolean(KEY_SHOW_HOME_GREETING, true))
    val showHomeGreeting: StateFlow<Boolean> = _showHomeGreeting.asStateFlow()

    private val _showHomeMeasurementsCard = MutableStateFlow(prefs.getBoolean(KEY_SHOW_HOME_MEASUREMENTS, true))
    val showHomeMeasurementsCard: StateFlow<Boolean> = _showHomeMeasurementsCard.asStateFlow()

    private val _recentPrsLimit = MutableStateFlow(prefs.getInt(KEY_RECENT_PRS_LIMIT, 8).coerceIn(4, 16))
    val recentPrsLimit: StateFlow<Int> = _recentPrsLimit.asStateFlow()

    private val _defaultPrReps = MutableStateFlow(prefs.getInt(KEY_DEFAULT_PR_REPS, 1).coerceIn(1, 20))
    val defaultPrReps: StateFlow<Int> = _defaultPrReps.asStateFlow()

    private val _halfStepWeights = MutableStateFlow(prefs.getBoolean(KEY_HALF_STEP_WEIGHTS, false))
    val halfStepWeights: StateFlow<Boolean> = _halfStepWeights.asStateFlow()

    private val _liquidGlassConfig = MutableStateFlow(loadLiquidGlassConfig())
    val liquidGlassConfig: StateFlow<LiquidGlassConfig> = _liquidGlassConfig.asStateFlow()

    private val _oneRmFormula = MutableStateFlow(OneRmFormula.fromId(prefs.getString(KEY_ONE_RM_FORMULA, null)))
    val oneRmFormula: StateFlow<OneRmFormula> = _oneRmFormula.asStateFlow()

    private val _dailyPopupEnabled = MutableStateFlow(prefs.getBoolean(KEY_DAILY_POPUP_ENABLED, true))
    val dailyPopupEnabled: StateFlow<Boolean> = _dailyPopupEnabled.asStateFlow()

    private val _daily7PmReminderEnabled = MutableStateFlow(prefs.getBoolean(KEY_DAILY_7PM_REMINDER, true))
    val daily7PmReminderEnabled: StateFlow<Boolean> = _daily7PmReminderEnabled.asStateFlow()

    private val _autoIncludeBodyweight = MutableStateFlow(prefs.getBoolean(KEY_AUTO_INCLUDE_BW, true))
    val autoIncludeBodyweight: StateFlow<Boolean> = _autoIncludeBodyweight.asStateFlow()

    private val _showKeyLiftIcons = MutableStateFlow(prefs.getBoolean(KEY_SHOW_KEY_LIFT_ICONS, true))
    val showKeyLiftIcons: StateFlow<Boolean> = _showKeyLiftIcons.asStateFlow()

    private val _defaultBwRangeIdx = MutableStateFlow(prefs.getInt(KEY_DEFAULT_BW_RANGE, 0).coerceIn(0, 3))
    val defaultBwRangeIdx: StateFlow<Int> = _defaultBwRangeIdx.asStateFlow()

    private val _defaultGrowthPreset = MutableStateFlow(
        runCatching {
            GrowthPeriodPreset.valueOf(prefs.getString(KEY_DEFAULT_GROWTH_PRESET, GrowthPeriodPreset.D30.name) ?: GrowthPeriodPreset.D30.name)
        }.getOrDefault(GrowthPeriodPreset.D30)
    )
    val defaultGrowthPreset: StateFlow<GrowthPeriodPreset> = _defaultGrowthPreset.asStateFlow()

    init {
        PrEngine.activeFormula = _oneRmFormula.value
        PrEngine.useHalfStepPrecision = _halfStepWeights.value
        if (_isSignedIn.value) {
            markFirstOpenAuthPromptShown()
        }
    }

    fun shouldShowFirstOpenAuthPrompt(): Boolean =
        !prefs.getBoolean(KEY_FIRST_OPEN_AUTH_SHOWN, false) && !_isSignedIn.value

    fun markFirstOpenAuthPromptShown() {
        if (!prefs.getBoolean(KEY_FIRST_OPEN_AUTH_SHOWN, false)) {
            prefs.edit().putBoolean(KEY_FIRST_OPEN_AUTH_SHOWN, true).apply()
        }
    }

    private fun loadCustomThemeArgb(): Long {
        val raw = prefs.getLong(KEY_CUSTOM_THEME_ARGB, AccentThemePreset.BRONZE.primaryArgb)
        return (raw and 0x00FFFFFFL) or 0xFF000000L
    }

    private fun loadInitialUserId(): String {
        val remoteId = supabase?.auth?.currentUserOrNull()?.id
        if (remoteId != null) return remoteId
        return prefs.getString(KEY_USER_ID, LOCAL_DEFAULT_USER_ID) ?: LOCAL_DEFAULT_USER_ID
    }

    private fun loadInitialUserEmail(): String {
        val authEmail = supabase?.auth?.currentUserOrNull()?.email?.trim()?.lowercase()
        if (!authEmail.isNullOrBlank()) return authEmail
        return prefs.getString(KEY_USER_EMAIL, "")?.trim()?.lowercase().orEmpty()
    }

    private fun loadInitialSignedIn(): Boolean =
        supabase?.auth?.currentUserOrNull() != null ||
            (supabase != null && prefs.getString(KEY_USER_ID, LOCAL_DEFAULT_USER_ID) != LOCAL_DEFAULT_USER_ID)

    private fun loadUnit(): WeightUnit {
        val raw = prefs.getString(KEY_UNIT, WeightUnit.KG.name)
        return runCatching { WeightUnit.valueOf(raw ?: "KG") }.getOrDefault(WeightUnit.KG)
    }

    private fun loadMeasurementUnit(): MeasurementUnit {
        val raw = prefs.getString(KEY_MEASUREMENT_UNIT, MeasurementUnit.CM.name)
        return runCatching { MeasurementUnit.valueOf(raw ?: "CM") }.getOrDefault(MeasurementUnit.CM)
    }

    private fun loadKeyLifts(): List<String> =
        WorkoutSplitCodec.decodeKeyLifts(prefs.getString(KEY_LIFTS_JSON, null))

    private fun loadWorkoutSplit(): Map<SplitDay, List<SplitMuscleGroup>> =
        WorkoutSplitCodec.decodeSplit(prefs.getString(KEY_WORKOUT_SPLIT_JSON, null))

    suspend fun ensureLocalProfile() {
        val id = _userId.value
        val existing = db.profileDao().getProfile(id)
        if (existing == null) {
            db.profileDao().upsert(
                ProfileEntity(
                    id = id,
                    displayName = prefs.getString(KEY_DISPLAY_NAME, "You") ?: "You",
                    avatarColor = 0xFFA3E635L,
                    preferredUnit = _unit.value.name,
                    keyLiftsJson = WorkoutSplitCodec.encodeKeyLifts(_keyLifts.value),
                    workoutSplitJson = WorkoutSplitCodec.encodeSplit(_workoutSplit.value),
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
                )
            )
        } else {
            // Sync persisted Room profile config into active flows if populated
            val remoteLifts = WorkoutSplitCodec.decodeKeyLifts(existing.keyLiftsJson)
            if (existing.keyLiftsJson.isNotBlank() && remoteLifts != _keyLifts.value) {
                _keyLifts.value = remoteLifts
                prefs.edit().putString(KEY_LIFTS_JSON, existing.keyLiftsJson).apply()
            }
            val remoteSplit = WorkoutSplitCodec.decodeSplit(existing.workoutSplitJson)
            if (existing.workoutSplitJson.isNotBlank() && remoteSplit != _workoutSplit.value) {
                _workoutSplit.value = remoteSplit
                prefs.edit().putString(KEY_WORKOUT_SPLIT_JSON, existing.workoutSplitJson).apply()
            }
        }
    }

    suspend fun setDisplayName(name: String) {
        val clean = name.trim().ifBlank { "Lifter" }
        prefs.edit().putString(KEY_DISPLAY_NAME, clean).apply()
        val id = _userId.value
        val existing = db.profileDao().getProfile(id)
        db.profileDao().upsert(
            (existing ?: ProfileEntity(id = id, displayName = clean)).copy(
                displayName = clean,
                preferredUnit = _unit.value.name,
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    suspend fun setGoalWeight(goalKg: Double?) {
        val id = _userId.value
        val existing = db.profileDao().getProfile(id) ?: ProfileEntity(id = id, displayName = "You")
        db.profileDao().upsert(
            existing.copy(
                goalWeightKg = goalKg?.takeIf { it > 0.0 },
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    fun setMeasurementUnit(next: MeasurementUnit) {
        if (_measurementUnit.value == next) return
        _measurementUnit.value = next
        prefs.edit().putString(KEY_MEASUREMENT_UNIT, next.name).apply()
    }

    fun setPerformanceMode(mode: AppPerformanceMode) {
        _performanceMode.value = mode
        prefs.edit().putString(KEY_PERFORMANCE_MODE, mode.id).apply()
    }

    private fun loadLiquidGlassConfig(): LiquidGlassConfig {
        val rawPreset = prefs.getString(KEY_GLASS_PRESET, null)
        val preset = GlassPreset.fromId(rawPreset)
        if (preset != GlassPreset.CUSTOM) {
            return GlassPreset.configFor(preset)
        }
        val defaultAppleFrost = GlassPreset.configFor(GlassPreset.APPLE_FROST)
        return LiquidGlassConfig(
            presetId = GlassPreset.CUSTOM,
            frostAlpha = prefs.getFloat(KEY_GLASS_FROST, defaultAppleFrost.frostAlpha).coerceIn(0.20f, 0.92f),
            accentTint = prefs.getFloat(KEY_GLASS_TINT, defaultAppleFrost.accentTint).coerceIn(0f, 0.60f),
            borderSpecularity = prefs.getFloat(KEY_GLASS_SPECULAR, defaultAppleFrost.borderSpecularity).coerceIn(0.10f, 1.0f),
            refractionShine = prefs.getFloat(KEY_GLASS_SHINE, defaultAppleFrost.refractionShine).coerceIn(0f, 1.0f),
            blurRadiusDp = prefs.getFloat(KEY_GLASS_BLUR, defaultAppleFrost.blurRadiusDp).coerceIn(0f, 36f),
            noiseGrain = prefs.getFloat(KEY_GLASS_GRAIN, defaultAppleFrost.noiseGrain).coerceIn(0f, 0.55f),
            ambientMeshGlow = prefs.getFloat(KEY_GLASS_AMBIENT_GLOW, defaultAppleFrost.ambientMeshGlow).coerceIn(0f, 1f),
            useAppleSquircle = prefs.getBoolean(KEY_GLASS_SQUIRCLE, defaultAppleFrost.useAppleSquircle),
            bezelShape = GlassBezelShape.fromId(prefs.getString(KEY_GLASS_BEZEL, defaultAppleFrost.bezelShape.id)),
            isLegacyClassic = prefs.getBoolean(KEY_GLASS_LEGACY, false)
        )
    }

    fun setLiquidGlassConfig(config: LiquidGlassConfig) {
        val clean = LiquidGlassConfig(
            presetId = config.presetId,
            frostAlpha = config.frostAlpha.coerceIn(0.20f, 0.92f),
            accentTint = config.accentTint.coerceIn(0f, 0.60f),
            borderSpecularity = config.borderSpecularity.coerceIn(0.10f, 1.0f),
            refractionShine = config.refractionShine.coerceIn(0f, 1.0f),
            blurRadiusDp = config.blurRadiusDp.coerceIn(0f, 36f),
            noiseGrain = config.noiseGrain.coerceIn(0f, 0.55f),
            ambientMeshGlow = config.ambientMeshGlow.coerceIn(0f, 1f),
            useAppleSquircle = config.useAppleSquircle,
            bezelShape = config.bezelShape,
            isLegacyClassic = config.isLegacyClassic
        )
        _liquidGlassConfig.value = clean
        prefs.edit()
            .putString(KEY_GLASS_PRESET, clean.presetId.id)
            .putFloat(KEY_GLASS_FROST, clean.frostAlpha)
            .putFloat(KEY_GLASS_TINT, clean.accentTint)
            .putFloat(KEY_GLASS_SPECULAR, clean.borderSpecularity)
            .putFloat(KEY_GLASS_SHINE, clean.refractionShine)
            .putFloat(KEY_GLASS_BLUR, clean.blurRadiusDp)
            .putFloat(KEY_GLASS_GRAIN, clean.noiseGrain)
            .putFloat(KEY_GLASS_AMBIENT_GLOW, clean.ambientMeshGlow)
            .putBoolean(KEY_GLASS_SQUIRCLE, clean.useAppleSquircle)
            .putString(KEY_GLASS_BEZEL, clean.bezelShape.id)
            .putBoolean(KEY_GLASS_LEGACY, clean.isLegacyClassic)
            .apply()
    }

    fun setBackdropStyle(style: AppBackdropStyle) {
        _backdropStyle.value = style
        prefs.edit().putString(KEY_BACKDROP_STYLE, style.id).apply()
    }

    fun setBackdropDensity(density: BackdropDensity) {
        _backdropDensity.value = density
        prefs.edit().putString(KEY_BACKDROP_DENSITY, density.id).apply()
    }

    fun setBorderContrast(contrast: BorderContrast) {
        _borderContrast.value = contrast
        prefs.edit().putString(KEY_BORDER_CONTRAST, contrast.id).apply()
    }

    fun setChartCurveStyle(style: ChartCurveStyle) {
        _chartCurveStyle.value = style
        prefs.edit().putString(KEY_CHART_CURVE, style.id).apply()
    }

    fun setTextScale(scale: AppTextScale) {
        _textScale.value = scale
        prefs.edit().putString(KEY_TEXT_SCALE, scale.id).apply()
    }

    fun setHapticsEnabled(enabled: Boolean) {
        _hapticsEnabled.value = enabled
        prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, enabled).apply()
    }

    fun setShowNavLabels(enabled: Boolean) {
        _showNavLabels.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_NAV_LABELS, enabled).apply()
    }

    fun setShowHomeGreeting(enabled: Boolean) {
        _showHomeGreeting.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_HOME_GREETING, enabled).apply()
    }

    fun setShowHomeMeasurementsCard(enabled: Boolean) {
        _showHomeMeasurementsCard.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_HOME_MEASUREMENTS, enabled).apply()
    }

    fun setRecentPrsLimit(limit: Int) {
        val clean = limit.coerceIn(4, 16)
        _recentPrsLimit.value = clean
        prefs.edit().putInt(KEY_RECENT_PRS_LIMIT, clean).apply()
    }

    fun setDefaultPrReps(reps: Int) {
        val clean = reps.coerceIn(1, 20)
        _defaultPrReps.value = clean
        prefs.edit().putInt(KEY_DEFAULT_PR_REPS, clean).apply()
    }

    fun setHalfStepWeights(enabled: Boolean) {
        _halfStepWeights.value = enabled
        PrEngine.useHalfStepPrecision = enabled
        prefs.edit().putBoolean(KEY_HALF_STEP_WEIGHTS, enabled).apply()
    }

    suspend fun toggleUnit() {
        val next = if (_unit.value == WeightUnit.KG) WeightUnit.LB else WeightUnit.KG
        setUnit(next)
    }

    suspend fun setUnit(next: WeightUnit) {
        val id = _userId.value
        val existing = db.profileDao().getProfile(id)
        if (_unit.value == next && existing?.preferredUnit == next.name && existing.syncStatus == SyncStatus.SYNCED) return
        _unit.value = next
        prefs.edit().putString(KEY_UNIT, next.name).apply()
        val base = existing ?: ProfileEntity(
            id = id,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "You") ?: "You"
        )
        db.profileDao().upsert(
            base.copy(
                preferredUnit = next.name,
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    suspend fun setKeyLifts(ids: List<String>) {
        val clean = ids.filter { it.isNotBlank() }.distinct().ifEmpty { WorkoutSplitCodec.DEFAULT_KEY_LIFT_IDS }
        val encoded = WorkoutSplitCodec.encodeKeyLifts(clean)
        _keyLifts.value = clean
        prefs.edit().putString(KEY_LIFTS_JSON, encoded).apply()
        val id = _userId.value
        val existing = db.profileDao().getProfile(id) ?: ProfileEntity(id = id, displayName = "You")
        db.profileDao().upsert(
            existing.copy(
                keyLiftsJson = encoded,
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    suspend fun setWorkoutSplit(split: Map<SplitDay, List<SplitMuscleGroup>>) {
        val encoded = WorkoutSplitCodec.encodeSplit(split)
        val normalized = WorkoutSplitCodec.decodeSplit(encoded)
        _workoutSplit.value = normalized
        prefs.edit().putString(KEY_WORKOUT_SPLIT_JSON, encoded).apply()
        val id = _userId.value
        val existing = db.profileDao().getProfile(id) ?: ProfileEntity(id = id, displayName = "You")
        db.profileDao().upsert(
            existing.copy(
                workoutSplitJson = encoded,
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    fun dismissSplitPopupToday(nowMs: Long = System.currentTimeMillis()) {
        val key = WorkoutSplitCodec.dateKeyFor(nowMs)
        _dismissedSplitDateKey.value = key
        prefs.edit().putString(KEY_DISMISSED_SPLIT_DATE, key).apply()
    }

    fun setThemePreset(preset: AccentThemePreset) {
        _themePreset.value = preset
        prefs.edit().putString(KEY_THEME_PRESET, preset.id).apply()
    }

    fun setCustomThemeColor(argb: Long) {
        val opaque = (argb and 0x00FFFFFFL) or 0xFF000000L
        _customThemeArgb.value = opaque
        _themePreset.value = AccentThemePreset.CUSTOM
        prefs.edit()
            .putString(KEY_THEME_PRESET, AccentThemePreset.CUSTOM.id)
            .putLong(KEY_CUSTOM_THEME_ARGB, opaque)
            .apply()
    }

    fun setBackgroundTone(tone: AppBackgroundTone) {
        _backgroundTone.value = tone
        prefs.edit().putString(KEY_BG_TONE, tone.id).apply()
    }

    fun setCardCornerStyle(style: CardCornerStyle) {
        _cardCornerStyle.value = style
        prefs.edit().putString(KEY_CARD_CORNER, style.id).apply()
    }

    fun setOneRmFormula(formula: OneRmFormula) {
        _oneRmFormula.value = formula
        PrEngine.activeFormula = formula
        prefs.edit().putString(KEY_ONE_RM_FORMULA, formula.id).apply()
    }

    fun setDailyPopupEnabled(enabled: Boolean) {
        _dailyPopupEnabled.value = enabled
        prefs.edit().putBoolean(KEY_DAILY_POPUP_ENABLED, enabled).apply()
    }

    fun setDaily7PmReminderEnabled(enabled: Boolean) {
        _daily7PmReminderEnabled.value = enabled
        prefs.edit().putBoolean(KEY_DAILY_7PM_REMINDER, enabled).apply()
    }

    fun setAutoIncludeBodyweight(enabled: Boolean) {
        _autoIncludeBodyweight.value = enabled
        prefs.edit().putBoolean(KEY_AUTO_INCLUDE_BW, enabled).apply()
    }

    fun setShowKeyLiftIcons(enabled: Boolean) {
        _showKeyLiftIcons.value = enabled
        prefs.edit().putBoolean(KEY_SHOW_KEY_LIFT_ICONS, enabled).apply()
    }

    fun setDefaultBwRangeIdx(idx: Int) {
        val clamped = idx.coerceIn(0, 3)
        _defaultBwRangeIdx.value = clamped
        prefs.edit().putInt(KEY_DEFAULT_BW_RANGE, clamped).apply()
    }

    fun setDefaultGrowthPreset(preset: GrowthPeriodPreset) {
        val safe = if (preset == GrowthPeriodPreset.CUSTOM) GrowthPeriodPreset.D30 else preset
        _defaultGrowthPreset.value = safe
        prefs.edit().putString(KEY_DEFAULT_GROWTH_PRESET, safe.name).apply()
    }

    suspend fun setAvatarColor(argb: Long) {
        val id = _userId.value
        val existing = db.profileDao().getProfile(id) ?: ProfileEntity(
            id = id,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "You") ?: "You"
        )
        db.profileDao().upsert(
            existing.copy(
                avatarColor = argb,
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    suspend fun setAvatarPhoto(encodedDataUri: String) {
        val id = _userId.value
        val existing = db.profileDao().getProfile(id) ?: ProfileEntity(
            id = id,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "You") ?: "You"
        )
        db.profileDao().upsert(
            existing.copy(
                avatarPhoto = encodedDataUri,
                updatedAt = System.currentTimeMillis(),
                syncStatus = if (id == LOCAL_DEFAULT_USER_ID) SyncStatus.SYNCED else SyncStatus.PENDING
            )
        )
    }

    suspend fun fetchRegistrationCapacity(): RegistrationCapacityDto? {
        val client = supabase ?: return null
        return runCatching {
            client.postgrest.rpc("get_registration_capacity").decodeAs<RegistrationCapacityDto>()
        }.getOrNull()
    }

    suspend fun resolveReadableAuthError(rawMessage: String?): String {
        if (AuthCapacityPolicy.isCapacityReachedError(rawMessage)) {
            return AuthCapacityPolicy.USER_LIMIT_REACHED_MESSAGE
        }
        val isFull = if (AuthCapacityPolicy.mayTriggerServerUserCap(rawMessage)) {
            fetchRegistrationCapacity()?.isFull == true
        } else {
            false
        }
        return AuthCapacityPolicy.resolveUserFacingAuthError(rawMessage, isCapacityFull = isFull)
    }

    private suspend fun <T> mapAuthCapFailure(result: Result<T>): Result<T> {
        val err = result.exceptionOrNull() ?: return result
        return Result.failure(IllegalStateException(resolveReadableAuthError(err.message), err))
    }

    suspend fun signUp(email: String, password: String, displayName: String): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Supabase is not configured in local.properties"))
        return mapAuthCapFailure(
            runCatching {
                if (fetchRegistrationCapacity()?.isFull == true) {
                    error(AuthCapacityPolicy.USER_LIMIT_REACHED_MESSAGE)
                }
                val cleanName = displayName.trim().ifBlank { email.substringBefore("@") }
                client.auth.signUpWith(Email) {
                    this.email = email.trim()
                    this.password = password
                    data = buildJsonObject { put("display_name", cleanName) }
                }
                val user = client.auth.currentUserOrNull()
                    ?: error("Account created! Check your email to confirm, then sign in.")
                activateRemoteUser(user.id, cleanName, user.email ?: email.trim())
            }
        )
    }

    suspend fun signIn(email: String, password: String): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Supabase is not configured in local.properties"))
        return runCatching {
            client.auth.signInWith(Email) {
                this.email = email.trim()
                this.password = password
            }
            val user = client.auth.currentUserOrNull() ?: error("Sign-in succeeded but user session missing")
            val fallbackName = prefs.getString(KEY_DISPLAY_NAME, email.substringBefore("@")) ?: "Lifter"
            activateRemoteUser(user.id, fallbackName, user.email ?: email.trim())
        }
    }

    suspend fun signInWithGoogleIdToken(
        googleIdToken: String,
        displayNameHint: String? = null,
        rawNonce: String? = null
    ): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Supabase is not configured in local.properties"))
        return mapAuthCapFailure(
            runCatching {
                client.auth.signInWith(IDToken) {
                    idToken = googleIdToken
                    provider = Google
                    if (!rawNonce.isNullOrBlank()) nonce = rawNonce
                }
                val user = client.auth.currentUserOrNull() ?: error("Google sign-in completed without user session")
                val metaName = user.userMetadata?.get("full_name")?.jsonPrimitive?.content
                    ?: user.userMetadata?.get("name")?.jsonPrimitive?.content
                val name = displayNameHint?.takeIf { it.isNotBlank() }
                    ?: metaName?.takeIf { it.isNotBlank() }
                    ?: user.email?.substringBefore("@")
                    ?: "Lifter"
                activateRemoteUser(user.id, name, user.email ?: "")
            }
        )
    }

    suspend fun signInWithGoogleOAuth(): Result<Unit> {
        val client = supabase ?: return Result.failure(IllegalStateException("Supabase is not configured in local.properties"))
        return runCatching {
            client.auth.signInWith(Google)
        }
    }

    suspend fun signOut() {
        runCatching { supabase?.auth?.signOut() }
        _isSignedIn.value = false
        _userId.value = LOCAL_DEFAULT_USER_ID
        _userEmail.value = ""
        prefs.edit()
            .putString(KEY_USER_ID, LOCAL_DEFAULT_USER_ID)
            .remove(KEY_USER_EMAIL)
            .apply()
        ensureLocalProfile()
    }

    suspend fun resetAfterAccountDeleted() {
        prefs.edit()
            .remove(KEY_USER_ID)
            .remove(KEY_USER_EMAIL)
            .remove(KEY_DISPLAY_NAME)
            .remove(KEY_LIFTS_JSON)
            .remove(KEY_WORKOUT_SPLIT_JSON)
            .remove(KEY_DISMISSED_SPLIT_DATE)
            .putString(KEY_USER_ID, LOCAL_DEFAULT_USER_ID)
            .putBoolean(KEY_FIRST_OPEN_AUTH_SHOWN, false)
            .apply()
        _isSignedIn.value = false
        _userId.value = LOCAL_DEFAULT_USER_ID
        _userEmail.value = ""
        _keyLifts.value = WorkoutSplitCodec.decodeKeyLifts(null)
        _workoutSplit.value = WorkoutSplitCodec.decodeSplit(null)
        _dismissedSplitDateKey.value = null
        ensureLocalProfile()
    }

    suspend fun awaitAndRefreshAuth() {
        val client = supabase ?: return
        runCatching { client.auth.awaitInitialization() }
        refreshAuthFromClient()
    }

    fun handleUnauthenticatedSession() {
        if (supabase?.auth?.currentUserOrNull() == null) {
            _isSignedIn.value = false
        }
    }

    suspend fun refreshAuthFromClient() {
        val user = supabase?.auth?.currentUserOrNull() ?: return
        val remoteId = user.id
        val cleanEmail = user.email?.trim()?.lowercase().orEmpty()
        if (_userId.value != remoteId) {
            val metaName = user.userMetadata?.get("full_name")?.jsonPrimitive?.content
                ?: user.userMetadata?.get("name")?.jsonPrimitive?.content
            val fallbackName = metaName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: prefs.getString(KEY_DISPLAY_NAME, "Lifter")
                ?: "Lifter"
            activateRemoteUser(remoteId, fallbackName, cleanEmail)
        } else {
            _isSignedIn.value = true
            if (cleanEmail.isNotBlank()) {
                _userEmail.value = cleanEmail
                prefs.edit().putString(KEY_USER_EMAIL, cleanEmail).apply()
                val existing = db.profileDao().getProfile(remoteId)
                if (existing != null && !existing.email.equals(cleanEmail, ignoreCase = true)) {
                    db.profileDao().upsert(
                        existing.copy(
                            email = cleanEmail,
                            updatedAt = System.currentTimeMillis(),
                            syncStatus = SyncStatus.PENDING
                        )
                    )
                }
            }
        }
    }

    suspend fun applyRemoteProfileAfterPull(uid: String) {
        val remote = db.profileDao().getProfile(uid) ?: return
        prefs.edit().putString(KEY_DISPLAY_NAME, remote.displayName).apply()
        runCatching { WeightUnit.valueOf(remote.preferredUnit) }.getOrNull()?.let { parsedUnit ->
            _unit.value = parsedUnit
            prefs.edit().putString(KEY_UNIT, parsedUnit.name).apply()
        }
        if (remote.keyLiftsJson.isNotBlank()) {
            val lifts = WorkoutSplitCodec.decodeKeyLifts(remote.keyLiftsJson)
            _keyLifts.value = lifts
            prefs.edit().putString(KEY_LIFTS_JSON, remote.keyLiftsJson).apply()
        }
        if (remote.workoutSplitJson.isNotBlank()) {
            val split = WorkoutSplitCodec.decodeSplit(remote.workoutSplitJson)
            _workoutSplit.value = split
            prefs.edit().putString(KEY_WORKOUT_SPLIT_JSON, remote.workoutSplitJson).apply()
        }
    }

    private suspend fun activateRemoteUser(remoteId: String, displayName: String, email: String = "") {
        val previousId = _userId.value
        val cleanEmail = email.trim().lowercase()
        db.withTransaction {
            val oldLocalProfile = if (previousId == LOCAL_DEFAULT_USER_ID && previousId != remoteId) {
                db.personalRecordDao().reassignRecordsUser(previousId, remoteId)
                db.personalRecordDao().reassignEntriesUser(previousId, remoteId)
                db.bodyWeightDao().reassignUser(previousId, remoteId)
                db.bodyMeasurementDao().reassignUser(previousId, remoteId)
                db.profileDao().getProfile(previousId)
            } else null

            val existing = db.profileDao().getProfile(remoteId)
            val liftsJson = existing?.keyLiftsJson?.takeIf { it.isNotBlank() }
                ?: oldLocalProfile?.keyLiftsJson?.takeIf { it.isNotBlank() }
                ?: WorkoutSplitCodec.encodeKeyLifts(_keyLifts.value)
            val splitJson = existing?.workoutSplitJson?.takeIf { it.isNotBlank() }
                ?: oldLocalProfile?.workoutSplitJson?.takeIf { it.isNotBlank() }
                ?: WorkoutSplitCodec.encodeSplit(_workoutSplit.value)

            db.profileDao().upsert(
                (existing ?: ProfileEntity(id = remoteId, displayName = displayName)).copy(
                    displayName = existing?.displayName?.takeIf { it.isNotBlank() && it != "You" } ?: displayName,
                    email = cleanEmail.ifBlank { existing?.email.orEmpty() },
                    preferredUnit = existing?.preferredUnit ?: _unit.value.name,
                    goalWeightKg = existing?.goalWeightKg ?: oldLocalProfile?.goalWeightKg,
                    keyLiftsJson = liftsJson,
                    workoutSplitJson = splitJson,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = SyncStatus.PENDING
                )
            )
        }
        val resolvedEmail = cleanEmail.ifBlank {
            db.profileDao().getProfile(remoteId)?.email?.trim()?.lowercase().orEmpty()
        }
        prefs.edit()
            .putString(KEY_USER_ID, remoteId)
            .putString(KEY_USER_EMAIL, resolvedEmail)
            .putString(KEY_DISPLAY_NAME, displayName)
            .putBoolean(KEY_FIRST_OPEN_AUTH_SHOWN, true)
            .apply()
        _userId.value = remoteId
        _userEmail.value = resolvedEmail
        _isSignedIn.value = true
    }

    companion object {
        const val LOCAL_DEFAULT_USER_ID = "local_user"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_UNIT = "weight_unit"
        private const val KEY_MEASUREMENT_UNIT = "measurement_unit"
        private const val KEY_LIFTS_JSON = "key_lifts_json"
        private const val KEY_WORKOUT_SPLIT_JSON = "workout_split_json"
        private const val KEY_DISMISSED_SPLIT_DATE = "dismissed_split_date"
        private const val KEY_THEME_PRESET = "theme_preset"
        private const val KEY_CUSTOM_THEME_ARGB = "custom_theme_argb"
        private const val KEY_BG_TONE = "bg_tone"
        private const val KEY_CARD_CORNER = "card_corner_style"
        private const val KEY_PERFORMANCE_MODE = "performance_mode"
        private const val KEY_BACKDROP_STYLE = "backdrop_style"
        private const val KEY_BACKDROP_DENSITY = "backdrop_density"
        private const val KEY_BORDER_CONTRAST = "border_contrast"
        private const val KEY_CHART_CURVE = "chart_curve"
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        private const val KEY_SHOW_NAV_LABELS = "show_nav_labels"
        private const val KEY_SHOW_HOME_GREETING = "show_home_greeting"
        private const val KEY_SHOW_HOME_MEASUREMENTS = "show_home_measurements"
        private const val KEY_RECENT_PRS_LIMIT = "recent_prs_limit"
        private const val KEY_DEFAULT_PR_REPS = "default_pr_reps"
        private const val KEY_HALF_STEP_WEIGHTS = "half_step_weights"
        private const val KEY_GLASS_FROST = "glass_frost"
        private const val KEY_GLASS_TINT = "glass_tint"
        private const val KEY_GLASS_SPECULAR = "glass_specular"
        private const val KEY_GLASS_SHINE = "glass_shine"
        private const val KEY_GLASS_BLUR = "glass_blur"
        private const val KEY_GLASS_PRESET = "glass_preset"
        private const val KEY_GLASS_GRAIN = "glass_grain"
        private const val KEY_GLASS_AMBIENT_GLOW = "glass_ambient_glow"
        private const val KEY_GLASS_SQUIRCLE = "glass_squircle"
        private const val KEY_GLASS_BEZEL = "glass_bezel"
        private const val KEY_GLASS_LEGACY = "glass_legacy"
        private const val KEY_ONE_RM_FORMULA = "one_rm_formula"
        private const val KEY_DAILY_POPUP_ENABLED = "daily_popup_enabled"
        private const val KEY_DAILY_7PM_REMINDER = "daily_7pm_reminder_enabled"
        private const val KEY_AUTO_INCLUDE_BW = "auto_include_bw"
        private const val KEY_SHOW_KEY_LIFT_ICONS = "show_key_lift_icons"
        private const val KEY_DEFAULT_BW_RANGE = "default_bw_range"
        private const val KEY_DEFAULT_GROWTH_PRESET = "default_growth_preset"
        private const val KEY_FIRST_OPEN_AUTH_SHOWN = "first_open_auth_shown"
    }
}
