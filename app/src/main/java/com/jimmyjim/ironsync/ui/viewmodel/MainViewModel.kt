package com.jimmyjim.ironsync.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jimmyjim.ironsync.AppContainer
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.local.dao.FeedPrEntryRow
import com.jimmyjim.ironsync.data.local.dao.LeaderboardEntryRow
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.dao.PrEntryHistoryWithExercise
import com.jimmyjim.ironsync.data.local.entity.BodyMeasurementEntity
import com.jimmyjim.ironsync.data.local.entity.BodyWeightEntity
import com.jimmyjim.ironsync.data.local.entity.ExerciseEntity
import com.jimmyjim.ironsync.data.local.entity.PersonalRecordEntity
import com.jimmyjim.ironsync.data.local.entity.PrEntryEntity
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.remote.AdminTargetUserDto
import com.jimmyjim.ironsync.data.remote.AppReleaseDto
import com.jimmyjim.ironsync.data.remote.AppUpdateState
import com.jimmyjim.ironsync.data.remote.CrewUserSearchDto
import com.jimmyjim.ironsync.data.remote.SupabaseProvider
import com.jimmyjim.ironsync.data.remote.SyncState
import com.jimmyjim.ironsync.domain.BodyMeasurementReport
import com.jimmyjim.ironsync.domain.BodyMeasurementSite
import com.jimmyjim.ironsync.domain.DatabaseUsageAnalysis
import com.jimmyjim.ironsync.domain.DatabaseUsageEstimator
import com.jimmyjim.ironsync.domain.ExcelWorkbookExporter
import com.jimmyjim.ironsync.domain.FullBodyTierReport
import com.jimmyjim.ironsync.domain.GrowthPeriodPreset
import com.jimmyjim.ironsync.domain.MeasurementCodec
import com.jimmyjim.ironsync.domain.MeasurementUnit
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.domain.MuscleGrowthReport
import com.jimmyjim.ironsync.domain.MuscleLeaderboardCriterion
import com.jimmyjim.ironsync.domain.MuscleLeaderboardEngine
import com.jimmyjim.ironsync.domain.MuscleLeaderboardRank
import com.jimmyjim.ironsync.domain.MuscleTierEngine
import com.jimmyjim.ironsync.domain.OneRmFormula
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.notifications.ReminderScheduler
import com.jimmyjim.ironsync.ui.theme.AccentThemePreset
import com.jimmyjim.ironsync.ui.theme.AppBackdropStyle
import com.jimmyjim.ironsync.ui.theme.AppBackgroundTone
import com.jimmyjim.ironsync.ui.theme.AppPerformanceMode
import com.jimmyjim.ironsync.ui.theme.AppTextScale
import com.jimmyjim.ironsync.ui.theme.BackdropDensity
import com.jimmyjim.ironsync.ui.theme.BorderContrast
import com.jimmyjim.ironsync.ui.theme.CardCornerStyle
import com.jimmyjim.ironsync.ui.theme.ChartCurveStyle
import com.jimmyjim.ironsync.ui.theme.LiquidGlassConfig
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ToastBanner(
    val message: String,
    val actionLabel: String? = null,
    val onAction: (() -> Unit)? = null,
    val id: Long = System.nanoTime()
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.repository
    private val session = container.sessionManager
    private val sync = container.syncManager
    private val updater = container.appUpdater

    val appUpdateState: StateFlow<AppUpdateState> = updater.state

    fun shouldShowUpdateDialog(state: AppUpdateState): Boolean = updater.shouldShowDialog(state)

    fun checkForUpdates(manual: Boolean = true) {
        viewModelScope.launch {
            updater.checkForUpdate(manual = manual)
        }
    }

    fun startUpdateDownload(release: AppReleaseDto) {
        viewModelScope.launch {
            val result = updater.downloadAndInstall(release)
            result.onSuccess { file ->
                val launched = updater.launchInstall(file)
                if (!launched) {
                    postToast("Allow One More Rep to install updates, then tap Install Update")
                }
            }.onFailure { err ->
                postToast(err.message ?: "Update download failed")
            }
        }
    }

    fun installReadyUpdate() {
        val ready = updater.state.value as? AppUpdateState.ReadyToInstall ?: return
        val launched = updater.launchInstall(ready.apkFile)
        if (!launched) {
            postToast("Allow One More Rep to install unknown apps, then tap Install Update")
        }
    }

    fun dismissUpdateDialog() {
        updater.dismissPrompt()
    }

    val unit: StateFlow<WeightUnit> = session.unit
    val measurementUnit: StateFlow<MeasurementUnit> = session.measurementUnit
    val userId: StateFlow<String> = session.userId
    val isSignedIn: StateFlow<Boolean> = session.isSignedIn
    val syncState: StateFlow<SyncState> = sync.state
    val isSupabaseConfigured: Boolean = SupabaseProvider.isConfigured
    val isGoogleNativeConfigured: Boolean = SupabaseProvider.isGoogleNativeConfigured

    val exerciseCount: StateFlow<Int> = repo.observeExerciseCount()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val keyLiftIds: StateFlow<List<String>> = session.keyLifts

    val keyLiftSummaries: StateFlow<Map<String, ExerciseSummary>> =
        keyLiftIds
            .flatMapLatest { ids -> repo.observeExerciseSummaries(ids) }
            .map { list -> list.associateBy { it.id } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val orderedKeyLifts: StateFlow<List<ExerciseSummary>> =
        combine(keyLiftIds, keyLiftSummaries) { ids, map ->
            ids.mapNotNull { map[it] }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val workoutSplit: StateFlow<Map<SplitDay, List<SplitMuscleGroup>>> = session.workoutSplit

    val themePreset: StateFlow<AccentThemePreset> = session.themePreset
    val customThemeArgb: StateFlow<Long> = session.customThemeArgb
    val backgroundTone: StateFlow<AppBackgroundTone> = session.backgroundTone
    val cardCornerStyle: StateFlow<CardCornerStyle> = session.cardCornerStyle
    val performanceMode: StateFlow<AppPerformanceMode> = session.performanceMode
    val backdropStyle: StateFlow<AppBackdropStyle> = session.backdropStyle
    val backdropDensity: StateFlow<BackdropDensity> = session.backdropDensity
    val borderContrast: StateFlow<BorderContrast> = session.borderContrast
    val chartCurveStyle: StateFlow<ChartCurveStyle> = session.chartCurveStyle
    val textScale: StateFlow<AppTextScale> = session.textScale
    val hapticsEnabled: StateFlow<Boolean> = session.hapticsEnabled
    val showNavLabels: StateFlow<Boolean> = session.showNavLabels
    val showHomeGreeting: StateFlow<Boolean> = session.showHomeGreeting
    val showHomeMeasurementsCard: StateFlow<Boolean> = session.showHomeMeasurementsCard
    val recentPrsLimit: StateFlow<Int> = session.recentPrsLimit
    val defaultPrReps: StateFlow<Int> = session.defaultPrReps
    val halfStepWeights: StateFlow<Boolean> = session.halfStepWeights
    val liquidGlassConfig: StateFlow<LiquidGlassConfig> = session.liquidGlassConfig
    val oneRmFormula: StateFlow<OneRmFormula> = session.oneRmFormula
    val dailyPopupEnabled: StateFlow<Boolean> = session.dailyPopupEnabled
    val daily7PmReminderEnabled: StateFlow<Boolean> = session.daily7PmReminderEnabled
    val autoIncludeBodyweight: StateFlow<Boolean> = session.autoIncludeBodyweight
    val showKeyLiftIcons: StateFlow<Boolean> = session.showKeyLiftIcons
    val defaultBwRangeIdx: StateFlow<Int> = session.defaultBwRangeIdx
    val defaultGrowthPreset: StateFlow<GrowthPeriodPreset> = session.defaultGrowthPreset
    val activeAccentPair: StateFlow<Pair<Long, Long?>> = combine(
        themePreset,
        customThemeArgb
    ) { preset, customArgb ->
        if (preset == AccentThemePreset.CUSTOM) {
            customArgb to null
        } else {
            preset.primaryArgb to preset.secondaryArgb
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        if (session.themePreset.value == AccentThemePreset.CUSTOM) {
            session.customThemeArgb.value to null
        } else {
            session.themePreset.value.primaryArgb to session.themePreset.value.secondaryArgb
        }
    )

    fun selectThemePreset(preset: AccentThemePreset) {
        session.setThemePreset(preset)
    }

    fun setCustomThemeColor(argb: Long) {
        session.setCustomThemeColor(argb)
    }

    fun setBackgroundTone(tone: AppBackgroundTone) {
        session.setBackgroundTone(tone)
    }

    fun setCardCornerStyle(style: CardCornerStyle) {
        session.setCardCornerStyle(style)
    }

    fun setPerformanceMode(mode: AppPerformanceMode) {
        session.setPerformanceMode(mode)
    }

    fun setBackdropStyle(style: AppBackdropStyle) {
        session.setBackdropStyle(style)
    }

    fun setBackdropDensity(density: BackdropDensity) {
        session.setBackdropDensity(density)
    }

    fun setBorderContrast(contrast: BorderContrast) {
        session.setBorderContrast(contrast)
    }

    fun setChartCurveStyle(style: ChartCurveStyle) {
        session.setChartCurveStyle(style)
    }

    fun setTextScale(scale: AppTextScale) {
        session.setTextScale(scale)
    }

    fun setHapticsEnabled(enabled: Boolean) {
        session.setHapticsEnabled(enabled)
    }

    fun setShowNavLabels(enabled: Boolean) {
        session.setShowNavLabels(enabled)
    }

    fun setShowHomeGreeting(enabled: Boolean) {
        session.setShowHomeGreeting(enabled)
    }

    fun setShowHomeMeasurementsCard(enabled: Boolean) {
        session.setShowHomeMeasurementsCard(enabled)
    }

    fun setRecentPrsLimit(limit: Int) {
        session.setRecentPrsLimit(limit)
    }

    fun setDefaultPrReps(reps: Int) {
        session.setDefaultPrReps(reps)
    }

    fun setHalfStepWeights(enabled: Boolean) {
        session.setHalfStepWeights(enabled)
    }

    fun setLiquidGlassConfig(config: LiquidGlassConfig) {
        session.setLiquidGlassConfig(config)
    }

    fun setMeasurementUnit(unit: MeasurementUnit) {
        session.setMeasurementUnit(unit)
    }

    fun setOneRmFormula(formula: OneRmFormula) {
        session.setOneRmFormula(formula)
    }

    fun setDailyPopupEnabled(enabled: Boolean) {
        session.setDailyPopupEnabled(enabled)
        evaluateDailyPopup()
    }

    fun setDaily7PmReminderEnabled(enabled: Boolean) {
        session.setDaily7PmReminderEnabled(enabled)
        ReminderScheduler.scheduleNextDaily7PmReminder(container.appContext)
    }

    fun setAutoIncludeBodyweight(enabled: Boolean) {
        session.setAutoIncludeBodyweight(enabled)
    }

    fun setShowKeyLiftIcons(enabled: Boolean) {
        session.setShowKeyLiftIcons(enabled)
    }

    fun setDefaultBwRangeIdx(idx: Int) {
        session.setDefaultBwRangeIdx(idx)
    }

    fun setDefaultGrowthPreset(preset: GrowthPeriodPreset) {
        session.setDefaultGrowthPreset(preset)
        selectGrowthPreset(preset)
    }

    fun setAvatarColor(argb: Long) {
        viewModelScope.launch {
            session.setAvatarColor(argb)
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun updateAvatarPhoto(encodedDataUri: String) {
        viewModelScope.launch {
            session.setAvatarPhoto(encodedDataUri)
            postToast(if (encodedDataUri.isBlank()) "Profile photo removed" else "Profile photo updated")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    private val _dismissedPopupForSession = MutableStateFlow(false)

    private val _dailyPopupMuscles = MutableStateFlow<Pair<SplitDay, List<SplitMuscleGroup>>?>(
        computePopupIfDue()
    )
    val dailyPopupMuscles: StateFlow<Pair<SplitDay, List<SplitMuscleGroup>>?> =
        _dailyPopupMuscles.asStateFlow()

    private fun computePopupIfDue(): Pair<SplitDay, List<SplitMuscleGroup>>? {
        if (!session.dailyPopupEnabled.value) return null
        val split = workoutSplit.value
        val dismissedDate = session.dismissedSplitDateKey.value
        return if (WorkoutSplitCodec.shouldShowDailyPopup(split, dismissedDate, _dismissedPopupForSession.value)) {
            WorkoutSplitCodec.todayMuscleGroups(split)
        } else {
            null
        }
    }

    fun evaluateDailyPopup() {
        _dailyPopupMuscles.value = computePopupIfDue()
    }

    val splitExercisesForToday: StateFlow<List<ExerciseSummary>> = workoutSplit
        .flatMapLatest { split ->
            val (_, groups) = WorkoutSplitCodec.todayMuscleGroups(split)
            val tokens = WorkoutSplitCodec.queryTokensFor(groups)
            repo.observePopularForTokens(tokens)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val currentProfile: StateFlow<ProfileEntity?> = repo.observeCurrentProfile()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allProfiles: StateFlow<List<ProfileEntity>> = repo.observeAllProfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val friendProfiles: StateFlow<List<ProfileEntity>> = repo.observeFriendProfiles()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val userRecords: StateFlow<List<PersonalRecordEntity>> = repo.observeUserRecords()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val userRecordsWithExercise: StateFlow<List<PersonalRecordWithExercise>> = repo.observeUserRecordsWithExercise()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val userPrEntries: StateFlow<List<PrEntryEntity>> = repo.observeUserPrEntries()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val userPrHistoryWithExercise: StateFlow<List<PrEntryHistoryWithExercise>> = repo.observeUserPrHistoryWithExercise()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bodyWeights: StateFlow<List<BodyWeightEntity>> = repo.observeBodyWeights()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val bodyMeasurements: StateFlow<List<BodyMeasurementEntity>> = repo.observeBodyMeasurements()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _friendSearchQuery = MutableStateFlow("")
    val friendSearchQuery: StateFlow<String> = _friendSearchQuery.asStateFlow()

    private val _friendSearchResults = MutableStateFlow<List<CrewUserSearchDto>>(emptyList())
    val friendSearchResults: StateFlow<List<CrewUserSearchDto>> = _friendSearchResults.asStateFlow()

    private val _isSearchingFriends = MutableStateFlow(false)
    val isSearchingFriends: StateFlow<Boolean> = _isSearchingFriends.asStateFlow()

    private val _friendSearchError = MutableStateFlow<String?>(null)
    val friendSearchError: StateFlow<String?> = _friendSearchError.asStateFlow()

    val crewPrEntries: StateFlow<List<FeedPrEntryRow>> = repo.observeCrewPrEntries()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val pendingSyncCount: StateFlow<Int> = repo.observePendingSyncCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Exercise search & filters (debounced FTS4 projection)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _bodyPartFilter = MutableStateFlow("")
    val bodyPartFilter: StateFlow<String> = _bodyPartFilter.asStateFlow()

    private val _equipmentFilter = MutableStateFlow("")
    val equipmentFilter: StateFlow<String> = _equipmentFilter.asStateFlow()

    private val debouncedQuery = _searchQuery
        .debounce { q -> if (q.isBlank()) 0L else 90L }
        .distinctUntilChanged()

    val exercises: StateFlow<List<ExerciseSummary>> = combine(
        debouncedQuery,
        _bodyPartFilter,
        _equipmentFilter
    ) { q, bp, eq -> Triple(q, bp, eq) }
        .flatMapLatest { (q, bp, eq) ->
            repo.searchExercises(query = q, bodyPart = bp, equipment = eq)
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _leaderboardExerciseId = MutableStateFlow("0025")
    val leaderboardExerciseId: StateFlow<String> = _leaderboardExerciseId.asStateFlow()

    val leaderboardExercise: StateFlow<ExerciseEntity?> = _leaderboardExerciseId
        .flatMapLatest { repo.observeExercise(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val leaderboardEntries: StateFlow<List<LeaderboardEntryRow>> = _leaderboardExerciseId
        .flatMapLatest { repo.observeLeaderboard(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _toastBanner = MutableStateFlow<ToastBanner?>(null)
    val toastBanner: StateFlow<ToastBanner?> = _toastBanner.asStateFlow()

    private val _isManualRefreshing = MutableStateFlow(false)
    val isManualRefreshing: StateFlow<Boolean> = _isManualRefreshing.asStateFlow()

    private fun postToast(
        message: String,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null
    ) {
        _toastBanner.value = ToastBanner(message = message, actionLabel = actionLabel, onAction = onAction)
    }

    private val authSessionStatus: StateFlow<SessionStatus> =
        container.supabase?.auth?.sessionStatus
            ?: MutableStateFlow(SessionStatus.NotAuthenticated(isSignOut = false))

    private fun evaluateAdminAccess(
        signedIn: Boolean,
        profile: ProfileEntity?,
        storedEmail: String,
        status: SessionStatus
    ): Boolean {
        if (!isSupabaseConfigured) return false
        val liveUser = (status as? SessionStatus.Authenticated)?.session?.user
            ?: container.supabase?.auth?.currentUserOrNull()
        val hasSession = liveUser != null || signedIn
        if (!hasSession) return false
        return listOfNotNull(
            liveUser?.email,
            storedEmail.takeIf { it.isNotBlank() },
            profile?.email
        ).any { it.trim().equals(ADMIN_EMAIL, ignoreCase = true) }
    }

    val canSendAppNotifications: StateFlow<Boolean> = combine(
        isSignedIn,
        currentProfile,
        session.userEmail,
        authSessionStatus
    ) { signedIn, profile, storedEmail, status ->
        evaluateAdminAccess(signedIn, profile, storedEmail, status)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        evaluateAdminAccess(
            isSignedIn.value,
            currentProfile.value,
            session.userEmail.value,
            authSessionStatus.value
        )
    )

    private val _adminTargetUsers = MutableStateFlow<List<AdminTargetUserDto>>(emptyList())
    val adminTargetUsers: StateFlow<List<AdminTargetUserDto>> = _adminTargetUsers.asStateFlow()

    private val _isLoadingAdminUsers = MutableStateFlow(false)
    val isLoadingAdminUsers: StateFlow<Boolean> = _isLoadingAdminUsers.asStateFlow()

    private val _adminUsersError = MutableStateFlow<String?>(null)
    val adminUsersError: StateFlow<String?> = _adminUsersError.asStateFlow()

    private val _databaseUsage = MutableStateFlow<DatabaseUsageAnalysis?>(null)
    val databaseUsage: StateFlow<DatabaseUsageAnalysis?> = _databaseUsage.asStateFlow()

    private val _isLoadingDatabaseUsage = MutableStateFlow(false)
    val isLoadingDatabaseUsage: StateFlow<Boolean> = _isLoadingDatabaseUsage.asStateFlow()

    private val _databaseUsageError = MutableStateFlow<String?>(null)
    val databaseUsageError: StateFlow<String?> = _databaseUsageError.asStateFlow()

    private val _deletingAdminUserId = MutableStateFlow<String?>(null)
    val deletingAdminUserId: StateFlow<String?> = _deletingAdminUserId.asStateFlow()

    init {
        viewModelScope.launch {
            sync.accountErasedEvent
                .filter { it > 0L }
                .collect {
                    _adminTargetUsers.value = emptyList()
                    _adminUsersError.value = null
                    _databaseUsage.value = null
                    _databaseUsageError.value = null
                    _deletingAdminUserId.value = null
                    _showFirstOpenAuthPrompt.value = isSupabaseConfigured
                    _authMessage.value = "Account deleted and erased from device"
                    postToast("Account deleted and local data cleared")
                }
        }
    }

    fun refreshDatabaseUsage() {
        if (!canSendAppNotifications.value) return
        viewModelScope.launch {
            _isLoadingDatabaseUsage.value = true
            _databaseUsageError.value = null
            updater.fetchAdminDatabaseUsage()
                .onSuccess { report ->
                    _databaseUsage.value = DatabaseUsageEstimator.analyze(report)
                }
                .onFailure { err ->
                    _databaseUsageError.value = err.message ?: "Unable to fetch database usage"
                }
            _isLoadingDatabaseUsage.value = false
        }
    }

    fun refreshAdminTargetUsers() {
        if (!canSendAppNotifications.value) return
        viewModelScope.launch {
            _isLoadingAdminUsers.value = true
            _adminUsersError.value = null
            updater.fetchAdminTargetUsers()
                .onSuccess { users ->
                    _adminTargetUsers.value = users
                }
                .onFailure { err ->
                    _adminUsersError.value = err.message ?: "Unable to load users"
                }
            _isLoadingAdminUsers.value = false
        }
    }

    fun sendAdminAppNotification(
        title: String,
        body: String,
        targetUserId: String? = null,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            if (!canSendAppNotifications.value) {
                onResult(Result.failure(IllegalStateException("Unauthorized")))
                return@launch
            }
            val result = updater.sendAdminAnnouncement(title, body, targetUserId)
            if (result.isSuccess) {
                postToast(
                    if (targetUserId.isNullOrBlank()) "App notification pushed to all users"
                    else "App notification sent to selected user"
                )
            }
            onResult(result)
        }
    }

    fun deleteAdminUserAccount(
        target: AdminTargetUserDto,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            if (!canSendAppNotifications.value) {
                onResult(Result.failure(IllegalStateException("Unauthorized")))
                return@launch
            }
            if (target.id == userId.value || target.email.equals(ADMIN_EMAIL, ignoreCase = true)) {
                onResult(Result.failure(IllegalStateException("Cannot delete active admin account")))
                return@launch
            }
            _deletingAdminUserId.value = target.id
            val result = updater.deleteUserAccount(target.id)
            if (result.isSuccess) {
                sync.evictUserFromLocalCache(target.id)
                _adminTargetUsers.value = _adminTargetUsers.value.filterNot { it.id == target.id }
                _friendSearchResults.value = _friendSearchResults.value.filterNot { it.id == target.id }
                postToast("Erased ${target.displayName} and all account data")
                sync.syncNow()
            }
            _deletingAdminUserId.value = null
            onResult(result)
        }
    }

    private val _authMessage = MutableStateFlow<String?>(null)
    val authMessage: StateFlow<String?> = _authMessage.asStateFlow()

    private val _showFirstOpenAuthPrompt = MutableStateFlow(
        isSupabaseConfigured && session.shouldShowFirstOpenAuthPrompt()
    )
    val showFirstOpenAuthPrompt: StateFlow<Boolean> = _showFirstOpenAuthPrompt.asStateFlow()

    fun dismissFirstOpenAuthPrompt() {
        session.markFirstOpenAuthPromptShown()
        _showFirstOpenAuthPrompt.value = false
        _authMessage.value = null
    }

    private val _growthPreset = MutableStateFlow(session.defaultGrowthPreset.value)
    val growthPreset: StateFlow<GrowthPeriodPreset> = _growthPreset.asStateFlow()

    private val _growthRangeMs = MutableStateFlow(
        MuscleGrowthEngine.presetRange(session.defaultGrowthPreset.value)
    )
    val growthRangeMs: StateFlow<Pair<Long, Long>> = _growthRangeMs.asStateFlow()

    private val _measurementPreset = MutableStateFlow(session.defaultGrowthPreset.value)
    val measurementPreset: StateFlow<GrowthPeriodPreset> = _measurementPreset.asStateFlow()

    private val _measurementRangeMs = MutableStateFlow(
        MuscleGrowthEngine.presetRange(session.defaultGrowthPreset.value)
    )

    val crewRecordsWithExercise: StateFlow<List<PersonalRecordWithExercise>> = repo.observeCrewRecordsWithExercise()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _selectedLeaderboardMuscle = MutableStateFlow(MuscleLeaderboardCriterion.FULL_BODY)
    val selectedLeaderboardMuscle: StateFlow<MuscleLeaderboardCriterion> = _selectedLeaderboardMuscle.asStateFlow()

    fun selectLeaderboardMuscle(criterion: MuscleLeaderboardCriterion) {
        _selectedLeaderboardMuscle.value = criterion
    }

    val muscleLeaderboardRanks: StateFlow<List<MuscleLeaderboardRank>> = combine(
        currentProfile,
        friendProfiles,
        crewRecordsWithExercise,
        userId,
        _selectedLeaderboardMuscle
    ) { me, friends, records, uid, criterion ->
        val participants = buildList {
            if (me != null) add(me)
            addAll(friends)
        }
        MuscleLeaderboardEngine.computeLeaderboard(
            profiles = participants,
            allRecords = records,
            currentUserId = uid,
            criterion = criterion
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val muscleGrowthReport: StateFlow<MuscleGrowthReport> = combine(
        repo.observeUserPrEntriesWithMuscles(),
        _growthRangeMs,
        bodyWeights
    ) { entries, (startMs, endMs), weights ->
        val latestBwKg = weights.maxByOrNull { it.measuredAt }?.weightKg
        MuscleGrowthEngine.computeReport(entries, startMs, endMs, latestBwKg)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            MuscleGrowthEngine.computeReport(emptyList(), _growthRangeMs.value.first, _growthRangeMs.value.second, null)
        )

    val muscleTierReport: StateFlow<FullBodyTierReport> = repo.observeUserPrEntriesWithMuscles()
        .map { entries -> MuscleTierEngine.computeReport(entries) }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            MuscleTierEngine.computeReport(emptyList())
        )

    val measurementReport: StateFlow<BodyMeasurementReport> = combine(
        bodyMeasurements,
        _measurementRangeMs
    ) { entries, (startMs, endMs) ->
        MeasurementCodec.computeReport(entries, startMs, endMs)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            MeasurementCodec.computeReport(emptyList(), _measurementRangeMs.value.first, _measurementRangeMs.value.second)
        )

    fun selectMeasurementPreset(preset: GrowthPeriodPreset) {
        if (preset == GrowthPeriodPreset.CUSTOM) return
        _measurementPreset.value = preset
        _measurementRangeMs.value = MuscleGrowthEngine.presetRange(preset)
    }

    fun setCustomMeasurementRange(startMs: Long, endMs: Long) {
        val lo = minOf(startMs, endMs)
        val hi = maxOf(startMs, endMs)
        _measurementPreset.value = GrowthPeriodPreset.CUSTOM
        _measurementRangeMs.value = lo to hi
    }

    fun logBodyMeasurement(site: BodyMeasurementSite, valueCm: Double, note: String, measuredAt: Long) {
        viewModelScope.launch {
            repo.logBodyMeasurement(site.id, valueCm, note, measuredAt)
            postToast("${site.label} measurement saved")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun deleteBodyMeasurement(id: String) {
        viewModelScope.launch {
            repo.deleteBodyMeasurement(id)
            postToast("Measurement removed")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun setKeyLifts(ids: List<String>) {
        viewModelScope.launch {
            session.setKeyLifts(ids)
            postToast("Key lifts updated")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun setDaySplit(day: SplitDay, groups: List<SplitMuscleGroup>) {
        if (day == SplitDay.SUNDAY) return
        viewModelScope.launch {
            val next = workoutSplit.value.toMutableMap()
            if (groups.isEmpty()) {
                next.remove(day)
            } else {
                next[day] = groups
            }
            session.setWorkoutSplit(next)
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun dismissDailyPopupLater() {
        _dismissedPopupForSession.value = true
        _dailyPopupMuscles.value = null
    }

    fun dismissDailyPopupNoToday() {
        _dismissedPopupForSession.value = true
        session.dismissSplitPopupToday()
        _dailyPopupMuscles.value = null
    }

    fun selectGrowthPreset(preset: GrowthPeriodPreset) {
        if (preset == GrowthPeriodPreset.CUSTOM) return
        _growthPreset.value = preset
        _growthRangeMs.value = MuscleGrowthEngine.presetRange(preset)
    }

    fun setCustomGrowthRange(startMs: Long, endMs: Long) {
        val lo = minOf(startMs, endMs)
        val hi = maxOf(startMs, endMs)
        _growthPreset.value = GrowthPeriodPreset.CUSTOM
        _growthRangeMs.value = lo to hi
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setBodyPartFilter(part: String) {
        _bodyPartFilter.value = if (_bodyPartFilter.value == part) "" else part
    }

    fun setEquipmentFilter(equipment: String) {
        _equipmentFilter.value = if (_equipmentFilter.value == equipment) "" else equipment
    }

    fun selectLeaderboardExercise(exerciseId: String) {
        _leaderboardExerciseId.value = exerciseId
    }

    fun observeExercise(exerciseId: String) = repo.observeExercise(exerciseId)
    fun observeExerciseRecord(exerciseId: String) = repo.observeUserRecordForExercise(exerciseId)
    fun observeExerciseEntries(exerciseId: String) = repo.observeUserEntriesForExercise(exerciseId)
    fun observeExerciseLeaderboard(exerciseId: String) = repo.observeLeaderboard(exerciseId)
    fun observeProfileForUser(userId: String) = repo.observeProfileForUser(userId)
    fun observeRecordsWithExerciseForUser(userId: String) = repo.observeRecordsWithExerciseForUser(userId)
    fun observePrHistoryWithExerciseForUser(userId: String) = repo.observePrHistoryWithExerciseForUser(userId)
    fun observeBodyWeightsForUser(userId: String) = repo.observeBodyWeightsForUser(userId)
    fun observeEntriesForUserExercise(userId: String, exerciseId: String) = repo.observeEntriesForUserExercise(userId, exerciseId)
    fun observePrEntriesWithMusclesForUser(userId: String) = repo.observePrEntriesWithMusclesForUser(userId)

    fun setFriendSearchQuery(query: String) {
        _friendSearchQuery.value = query
        if (query.trim().length < 2) {
            _friendSearchResults.value = emptyList()
            _friendSearchError.value = null
        }
    }

    fun searchFriendsByEmail(queryOverride: String? = null) {
        val q = (queryOverride ?: _friendSearchQuery.value).trim()
        if (q.length < 2) {
            _friendSearchResults.value = emptyList()
            _friendSearchError.value = "Enter at least 2 characters of an email"
            return
        }
        viewModelScope.launch {
            _isSearchingFriends.value = true
            _friendSearchError.value = null
            sync.searchCrewUsersByEmail(q)
                .onSuccess { results ->
                    _friendSearchResults.value = results
                    if (results.isEmpty()) {
                        _friendSearchError.value = "No signed-up user found matching \"$q\""
                    }
                }
                .onFailure { err ->
                    _friendSearchError.value = err.message ?: "Search failed"
                }
            _isSearchingFriends.value = false
        }
    }

    fun addCrewFriend(user: CrewUserSearchDto) {
        val prevResults = _friendSearchResults.value
        val prevQuery = _friendSearchQuery.value
        // Clear search field & results immediately upon adding a friend
        _friendSearchQuery.value = ""
        _friendSearchResults.value = emptyList()
        _friendSearchError.value = null
        postToast("Added ${user.displayName} to Crew")
        viewModelScope.launch {
            val insertedLocally = sync.addCrewFriendOptimisticLocal(user)
            if (!insertedLocally) {
                _friendSearchQuery.value = prevQuery
                _friendSearchResults.value = prevResults
                postToast("Sign in first to add friends")
                return@launch
            }
            sync.addCrewFriendRemote(user.id)
                .onFailure { err ->
                    postToast(err.message ?: "Could not add ${user.displayName}; removed")
                }
        }
    }

    fun removeCrewFriend(friendId: String, displayName: String) {
        viewModelScope.launch {
            sync.removeCrewFriend(friendId)
                .onSuccess {
                    _friendSearchResults.value = _friendSearchResults.value.map {
                        if (it.id == friendId) it.copy(isFriend = false) else it
                    }
                    postToast("Removed $displayName from Crew")
                }
                .onFailure { err ->
                    postToast(err.message ?: "Could not remove friend")
                }
        }
    }

    fun logManualPr(
        exerciseId: String,
        exerciseName: String,
        weightKg: Double,
        reps: Int,
        note: String,
        achievedAt: Long
    ) {
        viewModelScope.launch {
            val result = repo.logManualPr(exerciseId, exerciseName, weightKg, reps, note, achievedAt)
            session.dismissSplitPopupToday()
            _dismissedPopupForSession.value = true
            _dailyPopupMuscles.value = null
            postToast(
                when {
                    result.isNewMaxWeight -> "New Max Weight PR on $exerciseName!"
                    result.isNewBest1rm -> "New Est. 1RM PR on $exerciseName!"
                    else -> "Logged PR entry for $exerciseName"
                }
            )
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun updatePrEntry(
        entryId: String,
        weightKg: Double,
        reps: Int,
        note: String,
        achievedAt: Long
    ) {
        viewModelScope.launch {
            val updated = repo.updatePrEntry(entryId, weightKg, reps, note, achievedAt)
            if (updated != null) {
                postToast("Updated ${updated.exerciseName} PR")
                if (isSupabaseConfigured) sync.syncNow()
            }
        }
    }

    fun deletePrEntry(entryId: String) {
        viewModelScope.launch {
            val deleted = repo.snapshotAndDeletePrEntry(entryId) ?: return@launch
            postToast(
                message = "Removed ${deleted.exerciseName} entry",
                actionLabel = "Undo",
                onAction = { restoreDeletedPrEntry(deleted) }
            )
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    private fun restoreDeletedPrEntry(entry: PrEntryEntity) {
        viewModelScope.launch {
            repo.restorePrEntry(entry)
            postToast("Restored ${entry.exerciseName} PR")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun logBodyWeight(weightKg: Double, note: String, measuredAt: Long) {
        viewModelScope.launch {
            repo.logBodyWeight(weightKg, note, measuredAt)
            postToast("Weight logged")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun deleteBodyWeight(id: String) {
        viewModelScope.launch {
            val deleted = repo.snapshotAndDeleteBodyWeight(id) ?: return@launch
            postToast(
                message = "Weigh-in removed",
                actionLabel = "Undo",
                onAction = { restoreDeletedBodyWeight(deleted) }
            )
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    private fun restoreDeletedBodyWeight(entry: BodyWeightEntity) {
        viewModelScope.launch {
            repo.restoreBodyWeight(entry)
            postToast("Weigh-in restored")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun setGoalWeight(goalKg: Double?) {
        viewModelScope.launch {
            repo.setGoalWeight(goalKg)
            postToast(if (goalKg == null) "Goal cleared" else "Goal weight saved")
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun createCustomExercise(
        name: String,
        bodyPart: String,
        target: String,
        equipment: String,
        category: String,
        instructions: String,
        onCreated: ((ExerciseEntity) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val created = repo.createCustomExercise(name, bodyPart, target, equipment, category, instructions)
            postToast("Created ${created.name} (shared with crew)")
            onCreated?.invoke(created)
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun dismissToast() {
        _toastBanner.value = null
    }

    fun toggleUnit() {
        viewModelScope.launch {
            session.toggleUnit()
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun setUnit(targetUnit: WeightUnit) {
        viewModelScope.launch {
            session.setUnit(targetUnit)
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            session.setDisplayName(name)
            if (isSupabaseConfigured) sync.syncNow()
        }
    }

    fun syncNow(showFeedback: Boolean = false) {
        viewModelScope.launch {
            if (showFeedback) {
                _isManualRefreshing.value = true
            }
            try {
                val res = sync.syncNow()
                if (showFeedback) {
                    res.onSuccess {
                        if (isSupabaseConfigured && isSignedIn.value) {
                            postToast("Synced latest crew data")
                        } else if (!isSupabaseConfigured) {
                            postToast("Cloud sync not configured")
                        }
                    }.onFailure { err ->
                        postToast(err.message ?: "Sync failed")
                    }
                }
            } finally {
                if (showFeedback) {
                    _isManualRefreshing.value = false
                }
            }
        }
    }

    fun syncIfStale(maxAgeMs: Long = 3_000L) {
        if (!isSupabaseConfigured || !isSignedIn.value) return
        viewModelScope.launch { sync.syncIfStale(maxAgeMs) }
    }

    fun signInWithGoogleIdToken(googleIdToken: String, displayNameHint: String? = null, rawNonce: String? = null) {
        viewModelScope.launch {
            _authMessage.value = "Signing in with Google..."
            session.signInWithGoogleIdToken(googleIdToken, displayNameHint, rawNonce)
                .onSuccess {
                    session.markFirstOpenAuthPromptShown()
                    _showFirstOpenAuthPrompt.value = false
                    _authMessage.value = "Signed in with Google & syncing stats..."
                    sync.syncNow()
                    container.restartRealtimeSync()
                    evaluateDailyPopup()
                }
                .onFailure {
                    _authMessage.value = it.message ?: "Google sign-in failed"
                }
        }
    }

    fun signInWithGoogleOAuth() {
        viewModelScope.launch {
            _authMessage.value = "Opening Google Sign-In..."
            session.signInWithGoogleOAuth()
                .onFailure {
                    _authMessage.value = it.message ?: "Google sign-in failed"
                }
        }
    }

    fun onAuthDeeplinkHandled(oauthError: String? = null) {
        viewModelScope.launch {
            if (!oauthError.isNullOrBlank()) {
                _authMessage.value = session.resolveReadableAuthError(oauthError)
                return@launch
            }
            session.refreshAuthFromClient()
            if (session.isSignedIn.value) {
                session.markFirstOpenAuthPromptShown()
                _showFirstOpenAuthPrompt.value = false
                _authMessage.value = "Signed in & syncing stats..."
                sync.syncNow()
                container.restartRealtimeSync()
                evaluateDailyPopup()
            }
        }
    }

    fun setAuthError(message: String) {
        _authMessage.value = message
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _authMessage.value = "Signing in..."
            session.signIn(email, password)
                .onSuccess {
                    session.markFirstOpenAuthPromptShown()
                    _showFirstOpenAuthPrompt.value = false
                    _authMessage.value = "Signed in & syncing crew data..."
                    sync.syncNow()
                    container.restartRealtimeSync()
                }
                .onFailure {
                    _authMessage.value = it.message ?: "Sign in failed"
                }
        }
    }

    fun signUp(email: String, password: String, displayName: String) {
        viewModelScope.launch {
            _authMessage.value = "Creating account..."
            session.signUp(email, password, displayName)
                .onSuccess {
                    session.markFirstOpenAuthPromptShown()
                    _showFirstOpenAuthPrompt.value = false
                    _authMessage.value = "Joined crew! Syncing..."
                    sync.syncNow()
                    container.restartRealtimeSync()
                }
                .onFailure {
                    _authMessage.value = it.message ?: "Sign up failed"
                }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            session.signOut()
            _adminTargetUsers.value = emptyList()
            _databaseUsage.value = null
            _authMessage.value = "Signed out (local mode)"
        }
    }

    fun clearAuthMessage() {
        _authMessage.value = null
    }

    suspend fun exportExcelWorkbookBytes(): ByteArray = withContext(Dispatchers.Default) {
        ExcelWorkbookExporter.export(
            ExcelWorkbookExporter.ExportPayload(
                profile = currentProfile.value,
                weightUnit = unit.value,
                measurementUnit = measurementUnit.value,
                workoutSplit = workoutSplit.value,
                records = userRecordsWithExercise.value,
                entries = userPrHistoryWithExercise.value,
                bodyWeights = bodyWeights.value,
                bodyMeasurements = bodyMeasurements.value
            )
        )
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }

    companion object {
        private const val ADMIN_EMAIL = "arpansuryawanshi1104@gmail.com"
    }
}
