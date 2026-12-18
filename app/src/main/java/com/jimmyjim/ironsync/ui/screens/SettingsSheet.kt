package com.jimmyjim.ironsync.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.BuildConfig
import com.jimmyjim.ironsync.data.remote.AdminTargetUserDto
import com.jimmyjim.ironsync.data.remote.AppUpdateState
import com.jimmyjim.ironsync.data.remote.SyncState
import com.jimmyjim.ironsync.domain.AuthCapacityPolicy
import com.jimmyjim.ironsync.domain.DatabaseUsageAnalysis
import com.jimmyjim.ironsync.domain.DatabaseUsageEstimator
import com.jimmyjim.ironsync.domain.GrowthPeriodPreset
import com.jimmyjim.ironsync.domain.MeasurementUnit
import com.jimmyjim.ironsync.domain.OneRmFormula
import com.jimmyjim.ironsync.domain.StrengthTierRank
import com.jimmyjim.ironsync.domain.UsageProjectionScenario
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.ui.components.AvatarBadge
import com.jimmyjim.ironsync.ui.components.BicepThemeLogo
import com.jimmyjim.ironsync.ui.components.CopperPrimaryButton
import com.jimmyjim.ironsync.ui.components.GhostPillButton
import com.jimmyjim.ironsync.ui.components.GlassSurfaceRole
import com.jimmyjim.ironsync.ui.components.GymDivider
import com.jimmyjim.ironsync.ui.components.GymManeCompactToggle
import com.jimmyjim.ironsync.ui.components.GymManeSearchField
import com.jimmyjim.ironsync.ui.components.GymManeSegmented
import com.jimmyjim.ironsync.ui.components.GymManeSwitch
import com.jimmyjim.ironsync.ui.components.ProfilePhotoCropDialog
import com.jimmyjim.ironsync.ui.components.SectionLabel
import com.jimmyjim.ironsync.ui.components.SoftCard
import com.jimmyjim.ironsync.ui.components.StrengthTierBadge
import com.jimmyjim.ironsync.ui.components.ThemeSelectorSection
import com.jimmyjim.ironsync.ui.components.formatRelativeTime
import com.jimmyjim.ironsync.ui.components.gymManeDotsBackdrop
import com.jimmyjim.ironsync.ui.components.launchGoogleSignIn
import com.jimmyjim.ironsync.ui.components.liquidGlassSurface
import com.jimmyjim.ironsync.ui.components.loadCropPreviewBitmap
import com.jimmyjim.ironsync.ui.components.rememberHapticTick
import com.jimmyjim.ironsync.ui.components.squashStretchTap
import com.jimmyjim.ironsync.ui.theme.AVATAR_COLOR_SWATCHES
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
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.LiquidGlassConfig
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class SettingsPage(
    val title: String,
    val icon: ImageVector,
    val keywords: String
) {
    GENERAL("General", Icons.Default.Tune, "units kg lb cm in body measurements performance balanced fidelity liquid glass text size scale haptic feedback nav labels"),
    TRAINING("Training", Icons.Default.FitnessCenter, "1rm formula epley brzycki lombardi auto include body weight daily split check in 7 pm reminder notification reps precision step"),
    HOME("Home", Icons.Default.Home, "key lifts icons greeting body weight chart range measurements card recent prs count"),
    APPEARANCE("Appearance & Glass", Icons.Default.Palette, "theme bronze gold platinum custom color wheel surface amoled obsidian slate background dots grid clean density border contrast chart curve corner apple frosted liquid glass advanced blur grain frost tint sheen glow squircle bezel classic liquid bicep app icon"),
    DATA_BACKUP("Data & backup", Icons.Default.Storage, "profile photo crop picture avatar name color google sign in email password sync backup export excel xlsx spreadsheet"),
    BROADCASTS("App Broadcasts", Icons.Default.NotificationsNone, "broadcast push alert notify announcement"),
    USER_ACCOUNTS("User Accounts", Icons.Default.ManageAccounts, "delete user account erase wipe members admin"),
    DB_USAGE("Database Usage", Icons.Default.BarChart, "database storage usage quota free tier runway tables breakdown analytics admin"),
    ABOUT("About One More Rep", Icons.Default.Info, "built by arpan suryawanshi android version minsdk oreo build version exercises database")
}

private val BW_RANGE_LABELS = listOf("1M", "3M", "1Y", "All")
private val DEFAULT_REP_OPTIONS = listOf(1, 3, 5, 8)
private val RECENT_PR_LIMIT_OPTIONS = listOf(4, 8, 12)
private val GROWTH_PRESET_OPTIONS = listOf(
    GrowthPeriodPreset.D7,
    GrowthPeriodPreset.D30,
    GrowthPeriodPreset.D90,
    GrowthPeriodPreset.Y1,
    GrowthPeriodPreset.ALL
)

@Composable
fun AccountSettingsSheet(
    viewModel: MainViewModel,
    displayName: String,
    unit: WeightUnit,
    isSignedIn: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val perfModeCurrent = LocalPerformanceMode.current

    val measurementUnit by viewModel.measurementUnit.collectAsState()
    val profile by viewModel.currentProfile.collectAsState()
    val authMsg by viewModel.authMessage.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val pendingCount by viewModel.pendingSyncCount.collectAsState()
    val exerciseCount by viewModel.exerciseCount.collectAsState()

    val themePreset by viewModel.themePreset.collectAsState()
    val customThemeArgb by viewModel.customThemeArgb.collectAsState()
    val bgTone by viewModel.backgroundTone.collectAsState()
    val cornerStyle by viewModel.cardCornerStyle.collectAsState()
    val borderContrast by viewModel.borderContrast.collectAsState()
    val perfMode by viewModel.performanceMode.collectAsState()
    val backdropStyle by viewModel.backdropStyle.collectAsState()
    val backdropDensity by viewModel.backdropDensity.collectAsState()
    val chartCurveStyle by viewModel.chartCurveStyle.collectAsState()
    val textScale by viewModel.textScale.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val showNavLabels by viewModel.showNavLabels.collectAsState()
    val showHomeGreeting by viewModel.showHomeGreeting.collectAsState()
    val showHomeMeasurementsCard by viewModel.showHomeMeasurementsCard.collectAsState()
    val recentPrsLimit by viewModel.recentPrsLimit.collectAsState()
    val defaultPrReps by viewModel.defaultPrReps.collectAsState()
    val halfStepWeights by viewModel.halfStepWeights.collectAsState()
    val glassConfig by viewModel.liquidGlassConfig.collectAsState()
    val oneRmFormula by viewModel.oneRmFormula.collectAsState()
    val dailyPopupEnabled by viewModel.dailyPopupEnabled.collectAsState()
    val daily7PmReminderEnabled by viewModel.daily7PmReminderEnabled.collectAsState()
    val autoIncludeBw by viewModel.autoIncludeBodyweight.collectAsState()
    val showKeyLiftIcons by viewModel.showKeyLiftIcons.collectAsState()
    val defaultBwRangeIdx by viewModel.defaultBwRangeIdx.collectAsState()
    val defaultGrowthPreset by viewModel.defaultGrowthPreset.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val muscleTierReport by viewModel.muscleTierReport.collectAsState()
    val canSendAdminAlerts by viewModel.canSendAppNotifications.collectAsState()
    val adminTargetUsers by viewModel.adminTargetUsers.collectAsState()
    val isLoadingAdminUsers by viewModel.isLoadingAdminUsers.collectAsState()
    val adminUsersError by viewModel.adminUsersError.collectAsState()
    val databaseUsage by viewModel.databaseUsage.collectAsState()
    val isLoadingDatabaseUsage by viewModel.isLoadingDatabaseUsage.collectAsState()
    val databaseUsageError by viewModel.databaseUsageError.collectAsState()
    val deletingAdminUserId by viewModel.deletingAdminUserId.collectAsState()
    val currentUserId by viewModel.userId.collectAsState()

    var activePage by remember { mutableStateOf<SettingsPage?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showPerformanceDialog by remember { mutableStateOf(false) }
    var showFormulaDropdown by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var nameInput by remember(displayName) { mutableStateOf(displayName) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }
    var isExportingExcel by remember { mutableStateOf(false) }
    var excelExportStatus by remember { mutableStateOf<String?>(null) }

    val excelMimeType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    fun defaultExcelFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "OneMoreRep_$stamp.xlsx"
    }

    val createExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(excelMimeType)
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExportingExcel = true
                excelExportStatus = null
                runCatching {
                    val bytes = viewModel.exportExcelWorkbookBytes()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(bytes)
                            out.flush()
                        } ?: error("Could not open selected destination")
                    }
                }.onSuccess {
                    excelExportStatus = "Saved Excel workbook (.xlsx) successfully"
                    Toast.makeText(context, "Saved Excel workbook (.xlsx)", Toast.LENGTH_SHORT).show()
                }.onFailure { err ->
                    excelExportStatus = err.message ?: "Excel export failed"
                    Toast.makeText(context, excelExportStatus, Toast.LENGTH_SHORT).show()
                }
                isExportingExcel = false
            }
        }
    }

    fun shareExcelWorkbook() {
        if (isExportingExcel) return
        scope.launch {
            isExportingExcel = true
            excelExportStatus = null
            runCatching {
                val bytes = viewModel.exportExcelWorkbookBytes()
                val fileName = defaultExcelFileName()
                val exportFile = withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                    File(dir, fileName).apply { writeBytes(bytes) }
                }
                val contentUri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    exportFile
                )
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = excelMimeType
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, "One More Rep — Training Export")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(shareIntent, "Share Excel Workbook (.xlsx)"))
            }.onSuccess {
                excelExportStatus = "Workbook ready to share"
            }.onFailure { err ->
                excelExportStatus = err.message ?: "Share failed"
                Toast.makeText(context, excelExportStatus, Toast.LENGTH_SHORT).show()
            }
            isExportingExcel = false
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = loadCropPreviewBitmap(context, uri)
                if (bmp != null) {
                    pendingCropBitmap?.recycle()
                    pendingCropBitmap = bmp
                }
            }
        }
    }

    fun handleBack() {
        if (pendingCropBitmap != null) {
            pendingCropBitmap?.recycle()
            pendingCropBitmap = null
        } else if (activePage != null) {
            activePage = null
        } else {
            viewModel.clearAuthMessage()
            onDismiss()
        }
    }

    BackHandler { handleBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GymManeColors.PageBg)
            .gymManeDotsBackdrop()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
        @Composable
        fun PageContent(page: SettingsPage?) {
            if (page == null) {
                SettingsRootView(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    onBack = { handleBack() },
                    onOpenPage = { activePage = it },
                    themeLabel = themePreset.label,
                    perfLabel = perfMode.label,
                    isSignedIn = isSignedIn,
                    showBroadcastsEntry = canSendAdminAlerts
                )
            } else {
                SettingsSubPageShell(
                    title = page.title,
                    onBack = { handleBack() }
                ) {
                    when (page) {
                        SettingsPage.GENERAL -> GeneralSettingsContent(
                            unit = unit,
                            measurementUnit = measurementUnit,
                            perfMode = perfMode,
                            textScale = textScale,
                            hapticsEnabled = hapticsEnabled,
                            showNavLabels = showNavLabels,
                            onSetUnit = viewModel::setUnit,
                            onSetMeasurementUnit = viewModel::setMeasurementUnit,
                            onOpenPerformancePicker = { showPerformanceDialog = true },
                            onSetTextScale = viewModel::setTextScale,
                            onSetHaptics = viewModel::setHapticsEnabled,
                            onSetShowNavLabels = viewModel::setShowNavLabels
                        )
                        SettingsPage.TRAINING -> TrainingSettingsContent(
                            oneRmFormula = oneRmFormula,
                            autoIncludeBw = autoIncludeBw,
                            dailyPopupEnabled = dailyPopupEnabled,
                            daily7PmReminderEnabled = daily7PmReminderEnabled,
                            defaultPrReps = defaultPrReps,
                            halfStepWeights = halfStepWeights,
                            defaultGrowthPreset = defaultGrowthPreset,
                            showFormulaDropdown = showFormulaDropdown,
                            onToggleFormulaDropdown = { showFormulaDropdown = it },
                            onSetFormula = viewModel::setOneRmFormula,
                            onSetAutoIncludeBw = viewModel::setAutoIncludeBodyweight,
                            onSetDailyPopup = viewModel::setDailyPopupEnabled,
                            onSetDaily7PmReminder = viewModel::setDaily7PmReminderEnabled,
                            onSetDefaultPrReps = viewModel::setDefaultPrReps,
                            onSetHalfStepWeights = viewModel::setHalfStepWeights,
                            onSetGrowthPreset = viewModel::setDefaultGrowthPreset
                        )
                        SettingsPage.HOME -> HomeDisplaySettingsContent(
                            showHomeGreeting = showHomeGreeting,
                            showKeyLiftIcons = showKeyLiftIcons,
                            showHomeMeasurementsCard = showHomeMeasurementsCard,
                            recentPrsLimit = recentPrsLimit,
                            defaultBwRangeIdx = defaultBwRangeIdx,
                            onSetGreeting = viewModel::setShowHomeGreeting,
                            onSetKeyLiftIcons = viewModel::setShowKeyLiftIcons,
                            onSetMeasurementsCard = viewModel::setShowHomeMeasurementsCard,
                            onSetRecentPrsLimit = viewModel::setRecentPrsLimit,
                            onSetBwRange = viewModel::setDefaultBwRangeIdx
                        )
                        SettingsPage.APPEARANCE -> AppearanceSettingsContent(
                            themePreset = themePreset,
                            customThemeArgb = customThemeArgb,
                            bgTone = bgTone,
                            cornerStyle = cornerStyle,
                            borderContrast = borderContrast,
                            backdropStyle = backdropStyle,
                            backdropDensity = backdropDensity,
                            chartCurveStyle = chartCurveStyle,
                            perfMode = perfMode,
                            glassConfig = glassConfig,
                            onSelectPreset = viewModel::selectThemePreset,
                            onCustomColorChange = viewModel::setCustomThemeColor,
                            onSetBackgroundTone = viewModel::setBackgroundTone,
                            onSetCornerStyle = viewModel::setCardCornerStyle,
                            onSetBorderContrast = viewModel::setBorderContrast,
                            onSetBackdrop = viewModel::setBackdropStyle,
                            onSetBackdropDensity = viewModel::setBackdropDensity,
                            onSetChartCurveStyle = viewModel::setChartCurveStyle,
                            onEnableLiquidGlass = { viewModel.setPerformanceMode(AppPerformanceMode.LIQUID_GLASS) },
                            onUpdateGlassConfig = viewModel::setLiquidGlassConfig
                        )
                        SettingsPage.DATA_BACKUP -> DataBackupSettingsContent(
                            displayName = displayName,
                            nameInput = nameInput,
                            onNameInputChange = { nameInput = it },
                            email = email,
                            onEmailChange = { email = it },
                            password = password,
                            onPasswordChange = { password = it },
                            isSignUp = isSignUp,
                            onToggleSignUp = { isSignUp = !isSignUp },
                            isSignedIn = isSignedIn,
                            isSupabaseConfigured = viewModel.isSupabaseConfigured,
                            profile = profile,
                            fullBodyTier = muscleTierReport.fullBodyTier,
                            syncState = syncState,
                            pendingCount = pendingCount,
                            authMsg = authMsg,
                            onPickPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemovePhoto = { viewModel.updateAvatarPhoto("") },
                            onUpdateDisplayName = { viewModel.updateDisplayName(nameInput) },
                            onAvatarColor = viewModel::setAvatarColor,
                            onSyncNow = viewModel::syncNow,
                            onSignOut = viewModel::signOut,
                            onLaunchGoogle = { launchGoogleSignIn(context, scope, viewModel) },
                            onEmailAuth = {
                                if (isSignUp) viewModel.signUp(email, password, nameInput)
                                else viewModel.signIn(email, password)
                            },
                            isExportingExcel = isExportingExcel,
                            excelExportStatus = excelExportStatus,
                            onSaveExcel = { createExcelLauncher.launch(defaultExcelFileName()) },
                            onShareExcel = ::shareExcelWorkbook
                        )
                        SettingsPage.BROADCASTS -> {
                            if (canSendAdminAlerts) {
                                AdminBroadcastSettingsContent(
                                    users = adminTargetUsers,
                                    isLoadingUsers = isLoadingAdminUsers,
                                    usersError = adminUsersError,
                                    onRefreshUsers = viewModel::refreshAdminTargetUsers,
                                    onSend = viewModel::sendAdminAppNotification
                                )
                            }
                        }
                        SettingsPage.USER_ACCOUNTS -> {
                            if (canSendAdminAlerts) {
                                AdminUserManagementSettingsContent(
                                    users = adminTargetUsers,
                                    currentUserId = currentUserId,
                                    isLoadingUsers = isLoadingAdminUsers,
                                    usersError = adminUsersError,
                                    deletingUserId = deletingAdminUserId,
                                    onRefreshUsers = viewModel::refreshAdminTargetUsers,
                                    onDeleteUser = viewModel::deleteAdminUserAccount
                                )
                            }
                        }
                        SettingsPage.DB_USAGE -> {
                            if (canSendAdminAlerts) {
                                AdminDatabaseUsageContent(
                                    usage = databaseUsage,
                                    isLoading = isLoadingDatabaseUsage,
                                    error = databaseUsageError,
                                    onRefresh = viewModel::refreshDatabaseUsage
                                )
                            }
                        }
                        SettingsPage.ABOUT -> AboutSettingsContent(
                            exerciseCount = exerciseCount,
                            updateState = appUpdateState,
                            onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                            onDownloadUpdate = viewModel::startUpdateDownload,
                            onInstallUpdate = viewModel::installReadyUpdate
                        )
                    }
                }
            }
        }

        if (!perfModeCurrent.hasBalancedAnimations) {
            PageContent(activePage)
        } else {
            AnimatedContent(
                targetState = activePage,
                transitionSpec = {
                    val forward = targetState != null
                    val enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                        if (forward) w else -w / 3
                    } + fadeIn(tween(180))
                    val exit = slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { w ->
                        if (forward) -w / 3 else w
                    } + fadeOut(tween(150))
                    enter togetherWith exit
                },
                    label = "settingsSubPageSlide"
                ) { page ->
                    PageContent(page)
                }
            }
        }
    }

    pendingCropBitmap?.let { bmp ->
        ProfilePhotoCropDialog(
            sourceBitmap = bmp,
            onCancel = {
                bmp.recycle()
                pendingCropBitmap = null
            },
            onConfirm = { encoded ->
                bmp.recycle()
                pendingCropBitmap = null
                viewModel.updateAvatarPhoto(encoded)
            }
        )
    }

    if (showPerformanceDialog) {
        PerformanceTierPickerDialog(
            currentMode = perfMode,
            onSelect = { mode ->
                viewModel.setPerformanceMode(mode)
                showPerformanceDialog = false
            },
            onDismiss = { showPerformanceDialog = false }
        )
    }
}

@Composable
private fun SettingsBackButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .squashStretchTap()
            .clip(CircleShape)
            .background(GymManeColors.BgRaised)
            .border(1.dp, GymManeColors.Border, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
            contentDescription = "Back",
            tint = GymManeColors.Text,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun SettingsRootView(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    themeLabel: String,
    perfLabel: String,
    isSignedIn: Boolean,
    showBroadcastsEntry: Boolean
) {
    val q = searchQuery.trim().lowercase()
    val filteredPages = remember(q, showBroadcastsEntry) {
        if (q.isBlank()) null
        else SettingsPage.entries
            .filter {
                (it != SettingsPage.BROADCASTS && it != SettingsPage.USER_ACCOUNTS && it != SettingsPage.DB_USAGE) || showBroadcastsEntry
            }
            .filter { it.title.lowercase().contains(q) || it.keywords.contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        SettingsBackButton(onClick = onBack)

        Text(
            text = "Settings",
            color = GymManeColors.Text,
            fontSize = 32.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.6).sp
        )

        GymManeSearchField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            hint = "Search settings or ask"
        )

        if (filteredPages != null) {
            if (filteredPages.isEmpty()) {
                SoftCard {
                    Text("No matching settings for \"$searchQuery\"", color = GymManeColors.TextSecondary, fontSize = 14.sp)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Matching sections")
                    filteredPages.forEach { page ->
                        SettingsRootRowCard(
                            icon = page.icon,
                            title = page.title,
                            trailingText = null,
                            onClick = { onOpenPage(page) }
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Your App")
                SettingsRootRowCard(
                    icon = SettingsPage.GENERAL.icon,
                    title = SettingsPage.GENERAL.title,
                    trailingText = perfLabel,
                    onClick = { onOpenPage(SettingsPage.GENERAL) }
                )
                SettingsRootRowCard(
                    icon = SettingsPage.TRAINING.icon,
                    title = SettingsPage.TRAINING.title,
                    trailingText = null,
                    onClick = { onOpenPage(SettingsPage.TRAINING) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Home and Extras")
                SettingsRootRowCard(
                    icon = SettingsPage.HOME.icon,
                    title = SettingsPage.HOME.title,
                    trailingText = null,
                    onClick = { onOpenPage(SettingsPage.HOME) }
                )
                SettingsRootRowCard(
                    icon = SettingsPage.APPEARANCE.icon,
                    title = SettingsPage.APPEARANCE.title,
                    trailingText = themeLabel,
                    onClick = { onOpenPage(SettingsPage.APPEARANCE) }
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Data and Help")
                SettingsRootRowCard(
                    icon = SettingsPage.DATA_BACKUP.icon,
                    title = SettingsPage.DATA_BACKUP.title,
                    trailingText = if (isSignedIn) "Synced" else "Local",
                    onClick = { onOpenPage(SettingsPage.DATA_BACKUP) }
                )
                if (showBroadcastsEntry) {
                    SettingsRootRowCard(
                        icon = SettingsPage.BROADCASTS.icon,
                        title = SettingsPage.BROADCASTS.title,
                        trailingText = "App Alert",
                        onClick = { onOpenPage(SettingsPage.BROADCASTS) }
                    )
                    SettingsRootRowCard(
                        icon = SettingsPage.USER_ACCOUNTS.icon,
                        title = SettingsPage.USER_ACCOUNTS.title,
                        trailingText = "Admin",
                        onClick = { onOpenPage(SettingsPage.USER_ACCOUNTS) }
                    )
                    SettingsRootRowCard(
                        icon = SettingsPage.DB_USAGE.icon,
                        title = SettingsPage.DB_USAGE.title,
                        trailingText = "Admin",
                        onClick = { onOpenPage(SettingsPage.DB_USAGE) }
                    )
                }
                SettingsRootRowCard(
                    icon = SettingsPage.ABOUT.icon,
                    title = SettingsPage.ABOUT.title,
                    trailingText = "v${BuildConfig.VERSION_NAME}",
                    onClick = { onOpenPage(SettingsPage.ABOUT) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SettingsRootRowCard(
    icon: ImageVector,
    title: String,
    trailingText: String?,
    onClick: () -> Unit
) {
    val tick = rememberHapticTick()
    val cardShape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .squashStretchTap(stretchX = 1.015f, squashY = 0.985f)
            .clip(cardShape)
            .background(GymManeColors.BgRaised)
            .border(1.dp, GymManeColors.Border, cardShape)
            .clickable {
                tick(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(GymManeColors.BgRaised2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = GymManeColors.Text, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            color = GymManeColors.Text,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        if (!trailingText.isNullOrBlank()) {
            Text(
                text = trailingText,
                color = GymManeColors.TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier.padding(end = 6.dp)
            )
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = GymManeColors.TextTertiary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsSubPageShell(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsBackButton(onClick = onBack)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("Settings")
                Text(
                    text = title,
                    color = GymManeColors.Text,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(sheetShape)
                .background(GymManeColors.BgRaised)
                .border(1.dp, GymManeColors.Border, sheetShape)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(GymManeColors.Border)
            )
            Spacer(Modifier.height(4.dp))
            content()
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun SettingsItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit
) {
    val tick = rememberHapticTick()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let {
                if (onClick != null) {
                    it.clickable {
                        tick(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else it
            }
            .padding(vertical = 11.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(GymManeColors.BgRaised2),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = GymManeColors.Text, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GymManeColors.Text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = GymManeColors.TextSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        trailing()
    }
}

@Composable
private fun InlineValueChevron(value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value, color = GymManeColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = GymManeColors.TextTertiary, modifier = Modifier.size(17.dp))
    }
}

@Composable
private fun InlinePillSwitchToggle(
    options: List<String>,
    selectedIdx: Int,
    onSelect: (Int) -> Unit
) {
    GymManeCompactToggle(
        options = options,
        selectedIdx = selectedIdx,
        onSelect = onSelect
    )
}

@Composable
private fun CompactSettingsSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    GymManeSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange
    )
}

@Composable
private fun GeneralSettingsContent(
    unit: WeightUnit,
    measurementUnit: MeasurementUnit,
    perfMode: AppPerformanceMode,
    textScale: AppTextScale,
    hapticsEnabled: Boolean,
    showNavLabels: Boolean,
    onSetUnit: (WeightUnit) -> Unit,
    onSetMeasurementUnit: (MeasurementUnit) -> Unit,
    onOpenPerformancePicker: () -> Unit,
    onSetTextScale: (AppTextScale) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetShowNavLabels: (Boolean) -> Unit
) {
    SettingsItemRow(
        icon = Icons.Default.Scale,
        title = "Units"
    ) {
        InlinePillSwitchToggle(
            options = listOf("kg", "lb"),
            selectedIdx = if (unit == WeightUnit.KG) 0 else 1,
            onSelect = { idx -> onSetUnit(if (idx == 0) WeightUnit.KG else WeightUnit.LB) }
        )
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.Straighten,
        title = "Body measurements"
    ) {
        InlinePillSwitchToggle(
            options = listOf("cm", "in"),
            selectedIdx = if (measurementUnit == MeasurementUnit.CM) 0 else 1,
            onSelect = { idx -> onSetMeasurementUnit(if (idx == 0) MeasurementUnit.CM else MeasurementUnit.IN) }
        )
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.Bolt,
        title = "Performance tier",
        subtitle = perfMode.subtitle,
        onClick = onOpenPerformancePicker
    ) { InlineValueChevron(perfMode.label) }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.Vibration,
        title = "Haptic feedback",
        subtitle = "Subtle tactile ticks on navigation, chart dots & logging",
        onClick = { onSetHaptics(!hapticsEnabled) }
    ) {
        CompactSettingsSwitch(checked = hapticsEnabled, onCheckedChange = onSetHaptics)
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.ViewAgenda,
        title = "Bottom bar labels",
        subtitle = "Show Home, PRs, Lifts & Crew labels under icons",
        onClick = { onSetShowNavLabels(!showNavLabels) }
    ) {
        CompactSettingsSwitch(checked = showNavLabels, onCheckedChange = onSetShowNavLabels)
    }

    GymDivider(4)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.FormatSize, contentDescription = null, tint = GymManeColors.TextSecondary, modifier = Modifier.size(15.dp))
            SectionLabel("Text Scale")
        }
        GymManeSegmented(
            options = AppTextScale.entries.map { it.label },
            selectedIndex = AppTextScale.entries.indexOf(textScale).coerceAtLeast(0),
            onSelect = { idx -> onSetTextScale(AppTextScale.entries[idx]) }
        )
    }
}

@Composable
private fun TrainingSettingsContent(
    oneRmFormula: OneRmFormula,
    autoIncludeBw: Boolean,
    dailyPopupEnabled: Boolean,
    daily7PmReminderEnabled: Boolean,
    defaultPrReps: Int,
    halfStepWeights: Boolean,
    defaultGrowthPreset: GrowthPeriodPreset,
    showFormulaDropdown: Boolean,
    onToggleFormulaDropdown: (Boolean) -> Unit,
    onSetFormula: (OneRmFormula) -> Unit,
    onSetAutoIncludeBw: (Boolean) -> Unit,
    onSetDailyPopup: (Boolean) -> Unit,
    onSetDaily7PmReminder: (Boolean) -> Unit,
    onSetDefaultPrReps: (Int) -> Unit,
    onSetHalfStepWeights: (Boolean) -> Unit,
    onSetGrowthPreset: (GrowthPeriodPreset) -> Unit
) {
    Box {
        SettingsItemRow(
            icon = Icons.Default.FitnessCenter,
            title = "1RM Estimation Formula",
            subtitle = oneRmFormula.subtitle,
            onClick = { onToggleFormulaDropdown(true) }
        ) { InlineValueChevron(oneRmFormula.label) }
        DropdownMenu(
            expanded = showFormulaDropdown,
            onDismissRequest = { onToggleFormulaDropdown(false) },
            containerColor = GymManeColors.BgRaised2
        ) {
            OneRmFormula.entries.forEach { formula ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = formula.label,
                                color = if (oneRmFormula == formula) GymManeColors.Accent else GymManeColors.Text,
                                fontWeight = if (oneRmFormula == formula) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(formula.subtitle, color = GymManeColors.TextSecondary, fontSize = 11.sp)
                        }
                    },
                    onClick = {
                        onSetFormula(formula)
                        onToggleFormulaDropdown(false)
                    }
                )
            }
        }
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.Scale,
        title = "Auto-include body weight",
        subtitle = "Pre-enable body weight for pull-ups, dips & calisthenics",
        onClick = { onSetAutoIncludeBw(!autoIncludeBw) }
    ) {
        CompactSettingsSwitch(checked = autoIncludeBw, onCheckedChange = onSetAutoIncludeBw)
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.NotificationsNone,
        title = "Daily split check-in",
        subtitle = "Prompt Mon–Sat to log PRs for today's scheduled muscle group",
        onClick = { onSetDailyPopup(!dailyPopupEnabled) }
    ) {
        CompactSettingsSwitch(checked = dailyPopupEnabled, onCheckedChange = onSetDailyPopup)
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.NotificationsNone,
        title = "7 PM daily PR reminder",
        subtitle = "Push notification at 7:00 PM every day except Sunday",
        onClick = { onSetDaily7PmReminder(!daily7PmReminderEnabled) }
    ) {
        CompactSettingsSwitch(checked = daily7PmReminderEnabled, onCheckedChange = onSetDaily7PmReminder)
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.Tune,
        title = "Weight display rounding",
        subtitle = "Round weights to nearest 0.5 vs 0.1"
    ) {
        InlinePillSwitchToggle(
            options = listOf("0.1", "0.5"),
            selectedIdx = if (halfStepWeights) 1 else 0,
            onSelect = { idx -> onSetHalfStepWeights(idx == 1) }
        )
    }

    GymDivider(4)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        SectionLabel("Default Reps When Logging PR")
        GymManeSegmented(
            options = DEFAULT_REP_OPTIONS.map { "$it reps" },
            selectedIndex = DEFAULT_REP_OPTIONS.indexOf(defaultPrReps).coerceAtLeast(0),
            onSelect = { idx -> onSetDefaultPrReps(DEFAULT_REP_OPTIONS[idx]) }
        )
    }

    Spacer(Modifier.height(4.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Default Body Map Period")
        GymManeSegmented(
            options = GROWTH_PRESET_OPTIONS.map { it.label },
            selectedIndex = GROWTH_PRESET_OPTIONS.indexOf(defaultGrowthPreset).coerceAtLeast(0),
            onSelect = { idx -> onSetGrowthPreset(GROWTH_PRESET_OPTIONS[idx]) }
        )
    }
}

@Composable
private fun HomeDisplaySettingsContent(
    showHomeGreeting: Boolean,
    showKeyLiftIcons: Boolean,
    showHomeMeasurementsCard: Boolean,
    recentPrsLimit: Int,
    defaultBwRangeIdx: Int,
    onSetGreeting: (Boolean) -> Unit,
    onSetKeyLiftIcons: (Boolean) -> Unit,
    onSetMeasurementsCard: (Boolean) -> Unit,
    onSetRecentPrsLimit: (Int) -> Unit,
    onSetBwRange: (Int) -> Unit
) {
    SettingsItemRow(
        icon = Icons.Default.Home,
        title = "Personal Greeting Header",
        subtitle = "Show \"Hi, Name\" instead of \"Today\" at the top of Home",
        onClick = { onSetGreeting(!showHomeGreeting) }
    ) {
        CompactSettingsSwitch(checked = showHomeGreeting, onCheckedChange = onSetGreeting)
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.FitnessCenter,
        title = "Key Lift Icons",
        subtitle = "Show exercise illustrations inside Home Key Lift cards",
        onClick = { onSetKeyLiftIcons(!showKeyLiftIcons) }
    ) {
        CompactSettingsSwitch(checked = showKeyLiftIcons, onCheckedChange = onSetKeyLiftIcons)
    }

    GymDivider(4)

    SettingsItemRow(
        icon = Icons.Default.Straighten,
        title = "Body Measurements Card",
        subtitle = "Display quick measurements & Body Map shortcut on Home",
        onClick = { onSetMeasurementsCard(!showHomeMeasurementsCard) }
    ) {
        CompactSettingsSwitch(checked = showHomeMeasurementsCard, onCheckedChange = onSetMeasurementsCard)
    }

    GymDivider(4)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
        SectionLabel("Recent PRs Shown on Home")
        GymManeSegmented(
            options = RECENT_PR_LIMIT_OPTIONS.map { "$it items" },
            selectedIndex = RECENT_PR_LIMIT_OPTIONS.indexOf(recentPrsLimit).coerceAtLeast(0),
            onSelect = { idx -> onSetRecentPrsLimit(RECENT_PR_LIMIT_OPTIONS[idx]) }
        )
    }

    Spacer(Modifier.height(4.dp))

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel("Default Body Weight Range")
        GymManeSegmented(
            options = BW_RANGE_LABELS,
            selectedIndex = defaultBwRangeIdx,
            onSelect = onSetBwRange
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSettingsContent(
    themePreset: AccentThemePreset,
    customThemeArgb: Long,
    bgTone: AppBackgroundTone,
    cornerStyle: CardCornerStyle,
    borderContrast: BorderContrast,
    backdropStyle: AppBackdropStyle,
    backdropDensity: BackdropDensity,
    chartCurveStyle: ChartCurveStyle,
    perfMode: AppPerformanceMode,
    glassConfig: LiquidGlassConfig,
    onSelectPreset: (AccentThemePreset) -> Unit,
    onCustomColorChange: (Long) -> Unit,
    onSetBackgroundTone: (AppBackgroundTone) -> Unit,
    onSetCornerStyle: (CardCornerStyle) -> Unit,
    onSetBorderContrast: (BorderContrast) -> Unit,
    onSetBackdrop: (AppBackdropStyle) -> Unit,
    onSetBackdropDensity: (BackdropDensity) -> Unit,
    onSetChartCurveStyle: (ChartCurveStyle) -> Unit,
    onEnableLiquidGlass: () -> Unit,
    onUpdateGlassConfig: (LiquidGlassConfig) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BicepThemeLogo(sizeDp = 40)
            Column {
                Text("Theme & Dynamic App Icon", color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Launcher bicep badge updates automatically with your color", color = GymManeColors.TextSecondary, fontSize = 11.5.sp)
            }
        }

        ThemeSelectorSection(
            selectedPreset = themePreset,
            customColorArgb = customThemeArgb,
            onSelectPreset = onSelectPreset,
            onCustomColorChange = onCustomColorChange
        )

        GymDivider(0)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Surface Background")
            GymManeSegmented(
                options = AppBackgroundTone.entries.map { it.label },
                selectedIndex = AppBackgroundTone.entries.indexOf(bgTone).coerceAtLeast(0),
                onSelect = { idx -> onSetBackgroundTone(AppBackgroundTone.entries[idx]) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Backdrop Pattern")
            GymManeSegmented(
                options = AppBackdropStyle.entries.map { it.label },
                selectedIndex = AppBackdropStyle.entries.indexOf(backdropStyle).coerceAtLeast(0),
                onSelect = { idx -> onSetBackdrop(AppBackdropStyle.entries[idx]) }
            )
        }

        if (backdropStyle != AppBackdropStyle.CLEAN) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel("Backdrop Spacing")
                GymManeSegmented(
                    options = BackdropDensity.entries.map { it.label },
                    selectedIndex = BackdropDensity.entries.indexOf(backdropDensity).coerceAtLeast(0),
                    onSelect = { idx -> onSetBackdropDensity(BackdropDensity.entries[idx]) }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Card Corner Style")
            GymManeSegmented(
                options = CardCornerStyle.entries.map { it.label },
                selectedIndex = CardCornerStyle.entries.indexOf(cornerStyle).coerceAtLeast(0),
                onSelect = { idx -> onSetCornerStyle(CardCornerStyle.entries[idx]) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Card Border Contrast")
            GymManeSegmented(
                options = BorderContrast.entries.map { it.label },
                selectedIndex = BorderContrast.entries.indexOf(borderContrast).coerceAtLeast(0),
                onSelect = { idx -> onSetBorderContrast(BorderContrast.entries[idx]) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionLabel("Graph Line Curve")
            GymManeSegmented(
                options = ChartCurveStyle.entries.map { it.label },
                selectedIndex = ChartCurveStyle.entries.indexOf(chartCurveStyle).coerceAtLeast(0),
                onSelect = { idx -> onSetChartCurveStyle(ChartCurveStyle.entries[idx]) }
            )
        }

        GymDivider(0)

        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 14.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("Bottom Bar Frosted Glass", color = GymManeColors.Accent)
                        Text(
                            text = if (perfMode.hasLiquidGlass) {
                                "${glassConfig.presetId.label} · ${if (glassConfig.isLegacyClassic) "Classic translucent bar" else "Apple frosted glass bar"}"
                            } else {
                                "Activate Liquid Glass tier for frosted bottom nav bar"
                            },
                            color = GymManeColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    if (!perfMode.hasLiquidGlass) {
                        GhostPillButton(
                            label = "Activate",
                            icon = Icons.Default.AutoAwesome,
                            highlight = true,
                            compact = true,
                            onClick = onEnableLiquidGlass
                        )
                    }
                }

                // Live Bottom Bar Glass Preview Canvas
                val previewHaze = rememberHazeState()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(GymManeColors.PageBg)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .hazeSource(previewHaze)
                            .background(GymManeColors.PageBg)
                            .gymManeDotsBackdrop(enabled = true)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(GymManeColors.Accent.copy(alpha = 0.85f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7CAEFF).copy(alpha = 0.72f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(GymManeColors.Brass.copy(alpha = 0.82f))
                            )
                        }
                    }

                    CompositionLocalProvider(LocalPerformanceMode provides AppPerformanceMode.LIQUID_GLASS) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .liquidGlassSurface(
                                        shape = RoundedCornerShape(27.dp),
                                        containerColor = Color(0xF2141414),
                                        borderColor = GymManeColors.Border.copy(alpha = 0.7f),
                                        role = GlassSurfaceRole.OVERLAY,
                                        previewHazeState = previewHaze
                                    )
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 38.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(17.dp))
                                        .background(
                                            if (glassConfig.isLegacyClassic) GymManeColors.EmberSoft
                                            else Color.White.copy(alpha = 0.16f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Home, contentDescription = null, tint = GymManeColors.Text, modifier = Modifier.size(16.dp))
                                }
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GymManeColors.Text.copy(alpha = 0.58f), modifier = Modifier.size(16.dp))
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(GymManeColors.Accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = GymManeColors.OnAccent, modifier = Modifier.size(17.dp))
                                }
                                Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = GymManeColors.Text.copy(alpha = 0.58f), modifier = Modifier.size(16.dp))
                                Icon(Icons.Default.Groups, contentDescription = null, tint = GymManeColors.Text.copy(alpha = 0.58f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                SectionLabel("Bottom Bar Presets")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassPreset.selectablePresets.forEach { preset ->
                        val selected = glassConfig.presetId == preset
                        Row(
                            modifier = Modifier
                                .squashStretchTap()
                                .clip(RoundedCornerShape(100.dp))
                                .background(if (selected) GymManeColors.AccentSoft else GymManeColors.BgRaised)
                                .border(
                                    width = if (selected) 1.3.dp else 1.dp,
                                    color = if (selected) GymManeColors.Accent else GymManeColors.Border,
                                    shape = RoundedCornerShape(100.dp)
                                )
                                .clickable {
                                    if (!perfMode.hasLiquidGlass) onEnableLiquidGlass()
                                    onUpdateGlassConfig(GlassPreset.configFor(preset))
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = preset.label,
                                color = if (selected) GymManeColors.Accent else GymManeColors.Text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = preset.badge,
                                color = if (selected) GymManeColors.Accent.copy(alpha = 0.85f) else GymManeColors.TextTertiary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                fun updateCustomGlass(transform: LiquidGlassConfig.() -> LiquidGlassConfig) {
                    if (!perfMode.hasLiquidGlass) onEnableLiquidGlass()
                    onUpdateGlassConfig(
                        glassConfig.transform().copy(
                            presetId = GlassPreset.CUSTOM,
                            isLegacyClassic = false
                        )
                    )
                }

                var showAdvancedGlass by remember { mutableStateOf(false) }
                val advancedArrowRotation by animateFloatAsState(
                    targetValue = if (showAdvancedGlass) 180f else 0f,
                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                    label = "advGlassArrow"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .squashStretchTap(stretchX = 1.015f, squashY = 0.975f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GymManeColors.BgRaised)
                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
                        .clickable { showAdvancedGlass = !showAdvancedGlass }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Advanced Settings",
                            color = GymManeColors.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Frost, blur, grain, tint, specular rim, sheen & glow",
                            color = GymManeColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = if (showAdvancedGlass) "Hide advanced glass settings" else "Show advanced glass settings",
                        tint = GymManeColors.Accent,
                        modifier = Modifier
                            .size(20.dp)
                            .rotate(advancedArrowRotation)
                    )
                }

                AnimatedVisibility(
                    visible = showAdvancedGlass,
                    enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                    exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!glassConfig.isLegacyClassic) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Apple Squircle Corners", color = GymManeColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("SwiftUI continuous corner curvature", color = GymManeColors.TextSecondary, fontSize = 11.sp)
                                }
                                GymManeSwitch(
                                    checked = glassConfig.useAppleSquircle,
                                    onCheckedChange = { checked -> updateCustomGlass { copy(useAppleSquircle = checked) } },
                                    checkedTrackColor = GymManeColors.Accent,
                                    checkedThumbColor = GymManeColors.OnAccent
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SectionLabel("Lens Bezel Profile")
                                GymManeSegmented(
                                    options = GlassBezelShape.entries.map { it.label },
                                    selectedIndex = GlassBezelShape.entries.indexOf(glassConfig.bezelShape).coerceAtLeast(0),
                                    onSelect = { idx -> updateCustomGlass { copy(bezelShape = GlassBezelShape.entries[idx]) } }
                                )
                            }
                        }

                        GlassSliderRow(
                            label = "Frost Opacity",
                            value = glassConfig.frostAlpha,
                            range = 0.20f..0.92f,
                            percentText = "${(glassConfig.frostAlpha * 100).roundToInt()}%",
                            onChange = { updateCustomGlass { copy(frostAlpha = it) } }
                        )
                        GlassSliderRow(
                            label = "Backdrop Blur Radius",
                            value = glassConfig.blurRadiusDp,
                            range = 0f..36f,
                            percentText = "${glassConfig.blurRadiusDp.roundToInt()} dp",
                            onChange = { updateCustomGlass { copy(blurRadiusDp = it) } }
                        )
                        GlassSliderRow(
                            label = "Frosted Micro-Grain",
                            value = glassConfig.noiseGrain,
                            range = 0f..0.55f,
                            percentText = "${(glassConfig.noiseGrain / 0.55f * 100).roundToInt()}%",
                            onChange = { updateCustomGlass { copy(noiseGrain = it) } }
                        )
                        GlassSliderRow(
                            label = "Theme Color Tint",
                            value = glassConfig.accentTint,
                            range = 0f..0.60f,
                            percentText = "${(glassConfig.accentTint / 0.60f * 100).roundToInt()}%",
                            onChange = { updateCustomGlass { copy(accentTint = it) } }
                        )
                        GlassSliderRow(
                            label = "Specular Rim Catchlight",
                            value = glassConfig.borderSpecularity,
                            range = 0.10f..1.0f,
                            percentText = "${(glassConfig.borderSpecularity * 100).roundToInt()}%",
                            onChange = { updateCustomGlass { copy(borderSpecularity = it) } }
                        )
                        GlassSliderRow(
                            label = "Diagonal Refraction Sheen",
                            value = glassConfig.refractionShine,
                            range = 0f..1.0f,
                            percentText = "${(glassConfig.refractionShine * 100).roundToInt()}%",
                            onChange = { updateCustomGlass { copy(refractionShine = it) } }
                        )
                        GlassSliderRow(
                            label = "Ambient Mesh Glow",
                            value = glassConfig.ambientMeshGlow,
                            range = 0f..1.0f,
                            percentText = "${(glassConfig.ambientMeshGlow * 100).roundToInt()}%",
                            onChange = { updateCustomGlass { copy(ambientMeshGlow = it) } }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            GhostPillButton(
                                label = "Reset to Default",
                                compact = true,
                                onClick = {
                                    if (!perfMode.hasLiquidGlass) onEnableLiquidGlass()
                                    onUpdateGlassConfig(GlassPreset.configFor(GlassPreset.APPLE_FROST))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    percentText: String,
    onChange: (Float) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = GymManeColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
            Text(percentText, color = GymManeColors.Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = GymManeColors.Accent,
                activeTrackColor = GymManeColors.Accent,
                inactiveTrackColor = GymManeColors.BgRaised
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DataBackupSettingsContent(
    displayName: String,
    nameInput: String,
    onNameInputChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    isSignUp: Boolean,
    onToggleSignUp: () -> Unit,
    isSignedIn: Boolean,
    isSupabaseConfigured: Boolean,
    profile: com.jimmyjim.ironsync.data.local.entity.ProfileEntity?,
    fullBodyTier: StrengthTierRank?,
    syncState: SyncState,
    pendingCount: Int,
    authMsg: String?,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit,
    onUpdateDisplayName: () -> Unit,
    onAvatarColor: (Long) -> Unit,
    onSyncNow: () -> Unit,
    onSignOut: () -> Unit,
    onLaunchGoogle: () -> Unit,
    onEmailAuth: () -> Unit,
    isExportingExcel: Boolean,
    excelExportStatus: String?,
    onSaveExcel: () -> Unit,
    onShareExcel: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val currentAvatarColor = profile?.avatarColor ?: 0xFFA3E635L
                val hasPhoto = !profile?.avatarPhoto.isNullOrBlank()
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AvatarBadge(
                        name = nameInput.ifBlank { displayName },
                        colorHex = currentAvatarColor,
                        sizeDp = 52,
                        avatarPhoto = profile?.avatarPhoto
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(nameInput.ifBlank { displayName }, color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        val emailLabel = profile?.email?.takeIf { it.isNotBlank() } ?: "Local lifter profile"
                        Text(emailLabel, color = GymManeColors.TextSecondary, fontSize = 12.sp)
                    }
                    StrengthTierBadge(
                        tier = fullBodyTier,
                        compact = true,
                        showLabel = false
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostPillButton(
                        label = if (hasPhoto) "Change & Crop Photo" else "Set Profile Photo",
                        icon = Icons.Default.PhotoCamera,
                        highlight = true,
                        compact = true,
                        onClick = onPickPhoto
                    )
                    if (hasPhoto) {
                        GhostPillButton(
                            label = "Remove",
                            icon = Icons.Default.DeleteOutline,
                            compact = true,
                            onClick = onRemovePhoto
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = onNameInputChange,
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onUpdateDisplayName,
                        shape = RoundedCornerShape(100.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GymManeColors.Ember, contentColor = GymManeColors.OnEmber)
                    ) {
                        Text("Save", color = GymManeColors.OnEmber, fontWeight = FontWeight.Bold)
                    }
                }

                SectionLabel("Avatar Fallback Color")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AVATAR_COLOR_SWATCHES.forEach { (_, swatchArgb) ->
                        val isSelected = currentAvatarColor == swatchArgb
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(swatchArgb))
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { onAvatarColor(swatchArgb) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF0A0908), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        if (!isSupabaseConfigured) {
            SoftCard(containerColor = GymManeColors.BgRaised2) {
                SectionLabel("Cloud & Google Auth Setup", color = GymManeColors.Warn)
                Spacer(Modifier.height(6.dp))
                Text(
                    "1. Run supabase/schema.sql in Supabase SQL Editor and enable Google in Authentication -> Providers.\n" +
                        "2. Add SUPABASE_URL, SUPABASE_ANON_KEY (and optional GOOGLE_WEB_CLIENT_ID) to local.properties and rebuild.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        } else if (isSignedIn) {
            SoftCard(containerColor = GymManeColors.BgRaised2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (syncState is SyncState.Error) Icons.Default.CloudOff else Icons.Default.CloudDone,
                                contentDescription = null,
                                tint = if (syncState is SyncState.Error) GymManeColors.Danger else GymManeColors.Sage,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text("Cloud Sync Active", color = GymManeColors.Sage, fontWeight = FontWeight.Bold)
                                Text(
                                    text = profile?.email?.takeIf { it.isNotBlank() }
                                        ?: "Stats backup automatically across devices",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        OutlinedButton(onClick = onSignOut) {
                            Text("Sign Out", color = GymManeColors.Danger)
                        }
                    }
                    CopperPrimaryButton(
                        label = if (syncState is SyncState.Syncing) "Syncing..." else "Sync Now",
                        icon = Icons.Default.Sync,
                        enabled = syncState !is SyncState.Syncing,
                        onClick = onSyncNow
                    )
                    when (syncState) {
                        is SyncState.Error -> Text(
                            text = "Sync failed: ${syncState.message}",
                            color = GymManeColors.Danger,
                            fontSize = 12.sp
                        )
                        is SyncState.Synced -> Text(
                            text = if (pendingCount > 0) {
                                "$pendingCount changes waiting to upload"
                            } else {
                                "Backed up · ${formatRelativeTime(syncState.atMs)}"
                            },
                            color = GymManeColors.Sage,
                            fontSize = 12.sp
                        )
                        else -> if (pendingCount > 0) {
                            Text(
                                text = "$pendingCount local changes pending upload",
                                color = GymManeColors.Warn,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        } else {
            SoftCard(containerColor = GymManeColors.BgRaised2) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Sign In & Cross-Device Backup")
                    CopperPrimaryButton(
                        label = "Continue with Google",
                        icon = Icons.AutoMirrored.Filled.Login,
                        onClick = onLaunchGoogle
                    )
                    SectionLabel(if (isSignUp) "Or Create Email Account" else "Or Sign In With Email")
                    OutlinedTextField(value = email, onValueChange = onEmailChange, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = password,
                        onValueChange = onPasswordChange,
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    CopperPrimaryButton(
                        label = if (isSignUp) "Create Account" else "Sign In & Sync",
                        enabled = email.isNotBlank() && password.length >= 6,
                        onClick = onEmailAuth
                    )
                    TextButton(onClick = onToggleSignUp) {
                        Text(
                            if (isSignUp) "Already have an account? Sign In" else "New to the crew? Create account",
                            color = GymManeColors.Accent
                        )
                    }
                }
            }
        }

        if (authMsg != null) {
            Text(
                text = authMsg,
                color = if (AuthCapacityPolicy.isErrorDisplayMessage(authMsg)) {
                    GymManeColors.Danger
                } else {
                    GymManeColors.Info
                },
                fontSize = 13.sp
            )
        }

        SoftCard(containerColor = GymManeColors.BgRaised2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Export Data (Excel .xlsx)")
                Text(
                    text = "Export your complete training data (Summary & Split, Personal Records, All PR Entries, Body Weight, and Body Measurements) as a multi-sheet .xlsx workbook.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        CopperPrimaryButton(
                            label = if (isExportingExcel) "Exporting..." else "Save .xlsx",
                            icon = Icons.Default.Download,
                            enabled = !isExportingExcel,
                            onClick = onSaveExcel
                        )
                    }
                    GhostPillButton(
                        label = "Share",
                        icon = Icons.Default.Share,
                        highlight = true,
                        onClick = onShareExcel
                    )
                }
                if (excelExportStatus != null) {
                    Text(
                        text = excelExportStatus,
                        color = if (excelExportStatus.contains("failed", ignoreCase = true) || excelExportStatus.contains("Could not")) GymManeColors.Danger else GymManeColors.Sage,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSettingsContent(
    exerciseCount: Int,
    updateState: AppUpdateState,
    onCheckForUpdates: () -> Unit,
    onDownloadUpdate: (com.jimmyjim.ironsync.data.remote.AppReleaseDto) -> Unit,
    onInstallUpdate: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SoftCard(containerColor = GymManeColors.BgRaised2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BicepThemeLogo(sizeDp = 42)
                    Column {
                        Text("One More Rep", color = GymManeColors.Text, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Text("Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})", color = GymManeColors.TextSecondary, fontSize = 12.5.sp)
                    }
                }
                GymDivider(0)
                AboutRow("Built by", "Arpan Suryawanshi")
                AboutRow("Minimum Android Version", "Android 8.0 Oreo (API 26)+")
                AboutRow("Target Android SDK", "Android 16 (API 36)")
                AboutRow("This Device", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                AboutRow("Exercise Database", "$exerciseCount exercises offline-ready")
            }
        }

        SoftCard(containerColor = GymManeColors.BgRaised2) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("In-App Updates (Supabase)")
                when (updateState) {
                    is AppUpdateState.Available -> {
                        Text(
                            text = "v${updateState.release.versionName} (Build ${updateState.release.versionCode}) is ready to download.",
                            color = GymManeColors.Accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        val notes = updateState.release.releaseNotes
                            .split(Regex("\\r?\\n"))
                            .flatMap { if (it.contains("•")) it.split("•") else listOf(it) }
                            .map { it.trim().trimStart('-', '*', '•', ' ') }
                            .filter { it.isNotBlank() }
                        if (notes.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                notes.forEach { item ->
                                    Text("• $item", color = GymManeColors.TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                                }
                            }
                        }
                        CopperPrimaryButton(
                            label = "Download v${updateState.release.versionName}",
                            icon = Icons.Default.Download,
                            onClick = { onDownloadUpdate(updateState.release) }
                        )
                    }
                    is AppUpdateState.Downloading -> {
                        val pct = (updateState.progress * 100f).toInt().coerceIn(0, 100)
                        Text("Downloading v${updateState.release.versionName}... $pct%", color = GymManeColors.Accent, fontSize = 13.sp)
                    }
                    is AppUpdateState.ReadyToInstall -> {
                        CopperPrimaryButton(
                            label = "Install v${updateState.release.versionName}",
                            icon = Icons.Default.Download,
                            onClick = onInstallUpdate
                        )
                    }
                    is AppUpdateState.UpToDate -> {
                        Text("You're on the latest release (v${BuildConfig.VERSION_NAME}).", color = GymManeColors.Sage, fontSize = 13.sp)
                        GhostPillButton(label = "Check Again", highlight = true, onClick = onCheckForUpdates)
                    }
                    is AppUpdateState.Checking -> {
                        Text("Checking Supabase for updates...", color = GymManeColors.TextSecondary, fontSize = 13.sp)
                    }
                    is AppUpdateState.Error -> {
                        Text(updateState.message, color = GymManeColors.Danger, fontSize = 12.5.sp)
                        GhostPillButton(label = "Retry Check", highlight = true, onClick = onCheckForUpdates)
                    }
                    AppUpdateState.Idle -> {
                        CopperPrimaryButton(
                            label = "Check for Updates",
                            icon = Icons.Default.Sync,
                            onClick = onCheckForUpdates
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminBroadcastSettingsContent(
    users: List<AdminTargetUserDto>,
    isLoadingUsers: Boolean,
    usersError: String?,
    onRefreshUsers: () -> Unit,
    onSend: (title: String, body: String, targetUserId: String?, onResult: (Result<Unit>) -> Unit) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<AdminTargetUserDto?>(null) }
    var userSearch by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        onRefreshUsers()
    }

    val filteredUsers = remember(users, userSearch) {
        val q = userSearch.trim().lowercase()
        if (q.isBlank()) users
        else users.filter {
            it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("Notification Content")
                Text(
                    text = "Delivered under \"One More Rep\" with zero sender trace.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Notification Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text("Message") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
                val targetName = selectedUser?.displayName
                val btnLabel = when {
                    isSending -> "Sending..."
                    targetName != null -> "Send to $targetName"
                    else -> "Send to All Users"
                }
                val canSend = title.isNotBlank() && body.isNotBlank() && !isSending
                CopperPrimaryButton(
                    label = btnLabel,
                    icon = Icons.Default.NotificationsNone,
                    enabled = canSend,
                    onClick = {
                        isSending = true
                        statusText = null
                        val targetId = selectedUser?.id
                        onSend(title.trim(), body.trim(), targetId) { res ->
                            isSending = false
                            statusText = res.fold(
                                onSuccess = {
                                    title = ""
                                    body = ""
                                    true to (targetName?.let { "Delivered to $it." } ?: "Broadcast delivered to all users.")
                                },
                                onFailure = { err ->
                                    false to (err.message ?: "Failed to send notification.")
                                }
                            )
                        }
                    }
                )
                statusText?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        color = if (ok) GymManeColors.Sage else GymManeColors.Danger,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionLabel("Audience")
                    GhostPillButton(
                        label = if (isLoadingUsers) "Loading..." else "Refresh Users",
                        icon = Icons.Default.Sync,
                        compact = true,
                        onClick = onRefreshUsers
                    )
                }

                usersError?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(
                        text = err,
                        color = GymManeColors.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                GymManeSegmented(
                    options = listOf("All Users", "Individual User"),
                    selectedIndex = if (selectedUser == null) 0 else 1,
                    onSelect = { idx ->
                        if (idx == 0) selectedUser = null
                        else if (selectedUser == null) selectedUser = users.firstOrNull()
                    }
                )

                GymManeSearchField(
                    value = userSearch,
                    onValueChange = { userSearch = it },
                    hint = "Filter users by name or email"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GymManeColors.Bg)
                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedUser = null }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("All Registered Users", color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text("Broadcast to everyone (${users.size} users)", color = GymManeColors.TextSecondary, fontSize = 11.5.sp)
                        }
                        if (selectedUser == null) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(18.dp))
                        }
                    }

                    filteredUsers.forEach { u ->
                        GymDivider(12)
                        val isSel = selectedUser?.id == u.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isSel) GymManeColors.AccentSoft.copy(alpha = 0.35f) else Color.Transparent)
                                .clickable { selectedUser = u }
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AvatarBadge(u.displayName, u.avatarColor, sizeDp = 32, avatarPhoto = u.avatarPhoto)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(u.displayName, color = GymManeColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (u.email.isNotBlank()) {
                                    Text(u.email, color = GymManeColors.TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (isSel) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminUserManagementSettingsContent(
    users: List<AdminTargetUserDto>,
    currentUserId: String,
    isLoadingUsers: Boolean,
    usersError: String?,
    deletingUserId: String?,
    onRefreshUsers: () -> Unit,
    onDeleteUser: (AdminTargetUserDto, (Result<Unit>) -> Unit) -> Unit
) {
    var userSearch by remember { mutableStateOf("") }
    var pendingDeleteUser by remember { mutableStateOf<AdminTargetUserDto?>(null) }
    var statusText by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        onRefreshUsers()
    }

    val filteredUsers = remember(users, userSearch) {
        val q = userSearch.trim().lowercase()
        if (q.isBlank()) users
        else users.filter {
            it.displayName.lowercase().contains(q) || it.email.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("Account Erasure")
                        Text(
                            text = "${users.size} / ${AuthCapacityPolicy.MAX_REGISTERED_USERS} registered accounts",
                            color = GymManeColors.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    GhostPillButton(
                        label = if (isLoadingUsers) "Loading..." else "Refresh",
                        icon = Icons.Default.Sync,
                        compact = true,
                        onClick = onRefreshUsers
                    )
                }

                Text(
                    text = "Deleting an account permanently erases its auth login, profile, PR entries, body weight logs, body measurements, friends, and custom exercises from Supabase and the app.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp
                )

                statusText?.let { (ok, msg) ->
                    Text(
                        text = msg,
                        color = if (ok) GymManeColors.Sage else GymManeColors.Danger,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                usersError?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(
                        text = err,
                        color = GymManeColors.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                GymManeSearchField(
                    value = userSearch,
                    onValueChange = { userSearch = it },
                    hint = "Search accounts by name or email"
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GymManeColors.Bg)
                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(12.dp))
                ) {
                    if (filteredUsers.isEmpty()) {
                        Text(
                            text = if (isLoadingUsers) "Loading registered accounts..." else "No matching accounts found.",
                            color = GymManeColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    } else {
                        filteredUsers.forEachIndexed { idx, user ->
                            if (idx > 0) GymDivider(12)
                            val isAdminSelf = user.id == currentUserId ||
                                user.email.equals("arpansuryawanshi1104@gmail.com", ignoreCase = true)
                            val isDeletingThis = deletingUserId == user.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AvatarBadge(
                                    name = user.displayName,
                                    colorHex = user.avatarColor,
                                    sizeDp = 36,
                                    avatarPhoto = user.avatarPhoto
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName,
                                        color = GymManeColors.Text,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = user.email.ifBlank { user.id },
                                        color = GymManeColors.TextSecondary,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isAdminSelf) {
                                    Text(
                                        text = "ADMIN",
                                        color = GymManeColors.Accent,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(100.dp))
                                            .background(GymManeColors.AccentSoft)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                } else {
                                    GhostPillButton(
                                        label = if (isDeletingThis) "Erasing..." else "Delete",
                                        icon = Icons.Default.DeleteOutline,
                                        compact = true,
                                        tintColor = GymManeColors.Danger,
                                        onClick = {
                                            if (deletingUserId == null) {
                                                pendingDeleteUser = user
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            containerColor = GymManeColors.BgRaised,
            titleContentColor = GymManeColors.Text,
            textContentColor = GymManeColors.TextSecondary,
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SectionLabel("Permanent Account Deletion", color = GymManeColors.Danger)
                    Text(
                        text = "Delete ${target.displayName}?",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            },
            text = {
                val idLine = target.email.ifBlank { target.id }
                Text(
                    text = "This permanently deletes $idLine and erases their profile, PR history, body weights, measurements, friends, custom exercises, and login session from Supabase and the app. This cannot be undone.",
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteUser = null
                        statusText = null
                        onDeleteUser(target) { res ->
                            statusText = res.fold(
                                onSuccess = { true to "Permanently deleted ${target.displayName} and all data." },
                                onFailure = { err -> false to (err.message ?: "Failed to delete ${target.displayName}.") }
                            )
                        }
                    }
                ) {
                    Text("Delete Forever", color = GymManeColors.Danger, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUser = null }) {
                    Text("Cancel", color = GymManeColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = GymManeColors.TextSecondary, fontSize = 13.sp)
        Text(value, color = GymManeColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PerformanceTierPickerDialog(
    currentMode: AppPerformanceMode,
    onSelect: (AppPerformanceMode) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GymManeColors.BgRaised,
        titleContentColor = GymManeColors.Text,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SectionLabel("Render & Motion Tier", color = GymManeColors.Accent)
                Text("Performance Mode", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppPerformanceMode.entries.forEach { mode ->
                    val selected = mode == currentMode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) GymManeColors.AccentSoft else GymManeColors.BgRaised2)
                            .border(
                                1.dp,
                                if (selected) GymManeColors.Accent else GymManeColors.Border,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(mode) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = mode.label,
                                color = if (selected) GymManeColors.Accent else GymManeColors.Text,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = mode.subtitle,
                                color = GymManeColors.TextSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                        if (selected) {
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.Default.Check, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = GymManeColors.Accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun AdminDatabaseUsageContent(
    usage: DatabaseUsageAnalysis?,
    isLoading: Boolean,
    error: String?,
    onRefresh: () -> Unit
) {
    androidx.compose.runtime.LaunchedEffect(Unit) {
        onRefresh()
    }

    var selectedScenario by remember { mutableStateOf(UsageProjectionScenario.CURRENT_PACE) }
    var showRawTables by remember { mutableStateOf(false) }
    val tableArrowRot by animateFloatAsState(
        targetValue = if (showRawTables) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "dbTablesArrow"
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        SectionLabel("Supabase Free Tier Usage", color = GymManeColors.Accent)
                        Text(
                            text = if (usage != null) {
                                "${DatabaseUsageEstimator.formatBytes(usage.dbTotalBytes)} / ${DatabaseUsageEstimator.formatBytes(usage.dbFreeLimitBytes)} Postgres"
                            } else if (isLoading) {
                                "Sampling database telemetry..."
                            } else {
                                "Tap Refresh to query live usage"
                            },
                            color = GymManeColors.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    GhostPillButton(
                        label = if (isLoading) "Loading..." else "Refresh",
                        icon = Icons.Default.Sync,
                        compact = true,
                        onClick = onRefresh
                    )
                }

                error?.takeIf { it.isNotBlank() }?.let { err ->
                    Text(
                        text = err,
                        color = GymManeColors.Danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                if (usage != null) {
                    val dbFraction by animateFloatAsState(
                        targetValue = (usage.dbUsagePercent / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(420, easing = FastOutSlowInEasing),
                        label = "dbQuotaFill"
                    )
                    val dbTone = when {
                        usage.dbUsagePercent >= 88f -> GymManeColors.Danger
                        usage.dbUsagePercent >= 70f -> GymManeColors.Brass
                        else -> GymManeColors.Accent
                    }

                    QuotaGaugeBlock(
                        title = "Postgres Database (500 MB Free Limit)",
                        usedLabel = "${DatabaseUsageEstimator.formatBytes(usage.dbTotalBytes)} (${String.format(Locale.US, "%.2f", usage.dbUsagePercent)}%)",
                        remainingLabel = "${DatabaseUsageEstimator.formatBytes(usage.dbRemainingBytes)} free",
                        fillFraction = dbFraction,
                        fillColor = dbTone
                    )

                    val storageFraction by animateFloatAsState(
                        targetValue = (usage.storageUsagePercent / 100f).coerceIn(0f, 1f),
                        animationSpec = tween(420, easing = FastOutSlowInEasing),
                        label = "storageQuotaFill"
                    )
                    val storageTone = when {
                        usage.storageUsagePercent >= 88f -> GymManeColors.Danger
                        usage.storageUsagePercent >= 70f -> GymManeColors.Brass
                        else -> GymManeColors.Sage
                    }

                    QuotaGaugeBlock(
                        title = "OTA APK Storage Bucket (1 GB Free Limit)",
                        usedLabel = "${DatabaseUsageEstimator.formatBytes(usage.storageBucketBytes)} (${String.format(Locale.US, "%.2f", usage.storageUsagePercent)}% · ${usage.storageFilesCount} file)",
                        remainingLabel = "${DatabaseUsageEstimator.formatBytes(usage.storageRemainingBytes)} free · overwrites in place",
                        fillFraction = storageFraction,
                        fillColor = storageTone
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageMetricPill(
                            label = "Users / Cap",
                            value = "${usage.registeredUsersCount} / ${DatabaseUsageEstimator.APP_MAX_USERS_LIMIT}",
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Avatars (${usage.avatarPhotoCount})",
                            value = DatabaseUsageEstimator.formatBytes(usage.avatarPhotoBytes),
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Project Age",
                            value = "${String.format(Locale.US, "%.1f", usage.projectAgeDays)} d",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (usage != null) {
            val activeProjection = usage.projections[selectedScenario]
                ?: usage.projections.values.first()

            SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SectionLabel("Estimated Runway To 500 MB Limit")
                        Text(
                            text = selectedScenario.subtitle,
                            color = GymManeColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }

                    GymManeSegmented(
                        options = UsageProjectionScenario.entries.map { it.label },
                        selectedIndex = UsageProjectionScenario.entries.indexOf(selectedScenario).coerceAtLeast(0),
                        onSelect = { idx -> selectedScenario = UsageProjectionScenario.entries[idx] }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(GymManeColors.Bg)
                            .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val daysStr = if (activeProjection.estimatedDaysToDbLimit.isFinite() && activeProjection.estimatedDaysToDbLimit <= 365_250.0) {
                            "${DatabaseUsageEstimator.formatCompactCount(activeProjection.estimatedDaysToDbLimit.toLong())} days remaining"
                        } else {
                            "Zero measurable growth at current activity"
                        }
                        Text(
                            text = DatabaseUsageEstimator.formatRunwayDuration(activeProjection.estimatedDaysToDbLimit),
                            color = GymManeColors.Accent,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "$daysStr · Fixed ${DatabaseUsageEstimator.formatBytes(usage.systemCatalogBytes)} engine baseline excluded from burn rate",
                            color = GymManeColors.TextSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageMetricPill(
                            label = "Daily Burn",
                            value = DatabaseUsageEstimator.formatRatePerDay(activeProjection.totalDailyBytes),
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Monthly",
                            value = DatabaseUsageEstimator.formatBytes(activeProjection.monthlyBytes.toLong()),
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Yearly",
                            value = DatabaseUsageEstimator.formatBytes(activeProjection.yearlyBytes.toLong()),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = "Observed (${String.format(Locale.US, "%.1f", usage.recentWindowDays)}d): " +
                            "${String.format(Locale.US, "%.1f", usage.observedPrsPerDay)} PRs/d · " +
                            "${String.format(Locale.US, "%.1f", usage.observedWeighInsPerDay)} weights/d · " +
                            "${String.format(Locale.US, "%.1f", usage.observedTokensPerDay)} token refreshes/d",
                        color = GymManeColors.TextTertiary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                    Text(
                        text = "Split: ${DatabaseUsageEstimator.formatRatePerDay(activeProjection.workoutDailyBytes)} workout data + ${DatabaseUsageEstimator.formatRatePerDay(activeProjection.authChurnDailyBytes)} auth token turnover",
                        color = GymManeColors.TextTertiary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }

            SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Database Composition (${DatabaseUsageEstimator.formatBytes(usage.dbTotalBytes)})")
                    StackedUsageBar(
                        slices = usage.schemaSlices.map { it.shareFraction to Color(it.colorHex) }
                    )
                    usage.schemaSlices.forEachIndexed { idx, slice ->
                        if (idx > 0) GymDivider(0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(slice.colorHex))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(slice.label, color = GymManeColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                Text(slice.detail, color = GymManeColors.TextSecondary, fontSize = 11.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    DatabaseUsageEstimator.formatBytes(slice.bytes),
                                    color = GymManeColors.Text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "${String.format(Locale.US, "%.1f", slice.shareFraction * 100f)}%",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionLabel("App Data By Type (${DatabaseUsageEstimator.formatBytes(usage.publicTotalBytes)})")
                    }

                    StackedUsageBar(
                        slices = usage.categoryBreakdowns.map { it.shareOfPublicFraction to Color(it.category.accentHex) }
                    )

                    usage.categoryBreakdowns.forEach { cat ->
                        val catColor = Color(cat.category.accentHex)
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(catColor)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.category.label, color = GymManeColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    val sub = buildString {
                                        append("${cat.rows} rows")
                                        cat.extraNote?.let { append(" · $it") }
                                    }
                                    Text(sub, color = GymManeColors.TextSecondary, fontSize = 11.sp)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        DatabaseUsageEstimator.formatBytes(cat.bytes),
                                        color = GymManeColors.Text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${String.format(Locale.US, "%.1f", cat.shareOfPublicFraction * 100f)}% of app data",
                                        color = GymManeColors.TextSecondary,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(GymManeColors.Bg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(cat.shareOfPublicFraction.coerceIn(0.02f, 1f))
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(catColor)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(GymManeColors.BgRaised)
                            .border(1.dp, GymManeColors.Border, RoundedCornerShape(12.dp))
                            .clickable { showRawTables = !showRawTables }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Table-Level Breakdown (Heap · Index · TOAST)",
                            color = GymManeColors.Text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = null,
                            tint = GymManeColors.Accent,
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(tableArrowRot)
                        )
                    }

                    AnimatedVisibility(
                        visible = showRawTables,
                        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(GymManeColors.Bg)
                                .border(1.dp, GymManeColors.Border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            usage.tableDetails.forEachIndexed { idx, t ->
                                if (idx > 0) GymDivider(0)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${t.label} (${t.tableName})",
                                            color = GymManeColors.Text,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = "${t.liveRows} rows · Heap ${DatabaseUsageEstimator.formatBytes(t.heapBytes)} · Idx ${DatabaseUsageEstimator.formatBytes(t.indexBytes)} · Other ${DatabaseUsageEstimator.formatBytes(t.extraBytes)}",
                                            color = GymManeColors.TextSecondary,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Text(
                                        text = DatabaseUsageEstimator.formatBytes(t.totalBytes),
                                        color = GymManeColors.Accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SoftCard(containerColor = GymManeColors.BgRaised2, padding = 16.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("Remaining Free Limit Headroom (${DatabaseUsageEstimator.formatBytes(usage.dbRemainingBytes)})")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageMetricPill(
                            label = "More PR Logs",
                            value = "~${DatabaseUsageEstimator.formatCompactCount(usage.headroom.additionalPrEntries)}",
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Weight Logs",
                            value = "~${DatabaseUsageEstimator.formatCompactCount(usage.headroom.additionalBodyWeights)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        UsageMetricPill(
                            label = "Measurements",
                            value = "~${DatabaseUsageEstimator.formatCompactCount(usage.headroom.additionalMeasurements)}",
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Profile Photos",
                            value = "~${DatabaseUsageEstimator.formatCompactCount(usage.headroom.additionalAvatarPhotos)}",
                            modifier = Modifier.weight(1f)
                        )
                        UsageMetricPill(
                            label = "Custom Lifts",
                            value = "~${DatabaseUsageEstimator.formatCompactCount(usage.headroom.additionalCustomExercises)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(
                        text = "Supabase Free Tier limits: 500 MB Postgres database, 1 GB File Storage bucket, and 50,000 Monthly Active Users.",
                        color = GymManeColors.TextTertiary,
                        fontSize = 11.sp,
                        lineHeight = 15.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun QuotaGaugeBlock(
    title: String,
    usedLabel: String,
    remainingLabel: String,
    fillFraction: Float,
    fillColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = GymManeColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(100.dp))
                .background(GymManeColors.Bg)
                .border(0.6.dp, GymManeColors.Border, RoundedCornerShape(100.dp))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fillFraction.coerceIn(0.015f, 1f))
                    .clip(RoundedCornerShape(100.dp))
                    .background(fillColor)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(usedLabel, color = fillColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            Text(remainingLabel, color = GymManeColors.TextSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun StackedUsageBar(slices: List<Pair<Float, Color>>) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(GymManeColors.Bg)
            .border(0.6.dp, GymManeColors.Border, RoundedCornerShape(100.dp)),
        horizontalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        slices.filter { it.first > 0.005f }.forEach { (fraction, color) ->
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .weight(fraction)
                    .background(color)
            )
        }
    }
}

@Composable
private fun UsageMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GymManeColors.Bg)
            .border(1.dp, GymManeColors.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, color = GymManeColors.TextTertiary, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = GymManeColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
