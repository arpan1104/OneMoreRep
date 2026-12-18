package com.jimmyjim.ironsync

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.domain.AuthCapacityPolicy
import com.jimmyjim.ironsync.domain.BodyMeasurementSite
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.remote.AppUpdateState
import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.SplitMuscleGroup
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.notifications.AppNotifications
import com.jimmyjim.ironsync.notifications.ReminderScheduler
import com.jimmyjim.ironsync.ui.components.BicepThemeLogo
import com.jimmyjim.ironsync.ui.components.CopperPrimaryButton
import com.jimmyjim.ironsync.ui.components.GlassSurfaceRole
import com.jimmyjim.ironsync.ui.components.QuickLogSheet
import com.jimmyjim.ironsync.ui.components.SectionLabel
import com.jimmyjim.ironsync.ui.components.gymManeDotsBackdrop
import com.jimmyjim.ironsync.ui.components.launchGoogleSignIn
import com.jimmyjim.ironsync.ui.components.liquidGlassSurface
import com.jimmyjim.ironsync.ui.components.rememberEasyPagerFlingBehavior
import com.jimmyjim.ironsync.ui.components.rememberHapticTick
import com.jimmyjim.ironsync.ui.components.slidePageTransition
import com.jimmyjim.ironsync.ui.components.squashStretchTap
import com.jimmyjim.ironsync.ui.screens.AccountSettingsSheet
import com.jimmyjim.ironsync.ui.screens.CrewScreen
import com.jimmyjim.ironsync.ui.screens.ExercisePrProgressionSheet
import com.jimmyjim.ironsync.ui.screens.ExercisesScreen
import com.jimmyjim.ironsync.ui.screens.HomeScreen
import com.jimmyjim.ironsync.ui.screens.PrsScreen
import com.jimmyjim.ironsync.ui.theme.AppBackdropStyle
import com.jimmyjim.ironsync.ui.theme.AppPerformanceMode
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.IronSyncTheme
import com.jimmyjim.ironsync.ui.theme.LauncherIconManager
import com.jimmyjim.ironsync.ui.theme.LocalLiquidGlassConfig
import com.jimmyjim.ironsync.ui.theme.LocalOverlayHazeState
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jan.supabase.auth.handleDeeplinks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as IronSyncApp).container)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleSupabaseDeeplink(intent)
        enableEdgeToEdge()
        setContent {
            val accentPair by viewModel.activeAccentPair.collectAsState()
            val bgTone by viewModel.backgroundTone.collectAsState()
            val cornerStyle by viewModel.cardCornerStyle.collectAsState()
            val borderContrast by viewModel.borderContrast.collectAsState()
            val perfMode by viewModel.performanceMode.collectAsState()
            val backdropStyle by viewModel.backdropStyle.collectAsState()
            val backdropDensity by viewModel.backdropDensity.collectAsState()
            val chartCurveStyle by viewModel.chartCurveStyle.collectAsState()
            val textScale by viewModel.textScale.collectAsState()
            val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
            val glassConfig by viewModel.liquidGlassConfig.collectAsState()
            IronSyncTheme(
                accentArgb = accentPair.first,
                secondaryArgb = accentPair.second,
                backgroundTone = bgTone,
                cornerStyle = cornerStyle,
                borderContrast = borderContrast,
                performanceMode = perfMode,
                backdropStyle = backdropStyle,
                backdropDensity = backdropDensity,
                chartCurveStyle = chartCurveStyle,
                textScale = textScale,
                hapticsEnabled = hapticsEnabled,
                liquidGlassConfig = glassConfig
            ) {
                IronSyncRoot(viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as IronSyncApp).container.onForeground()
    }

    override fun onStop() {
        super.onStop()
        val session = (application as IronSyncApp).container.sessionManager
        runCatching {
            LauncherIconManager.applyThemeIcon(
                context = this,
                preset = session.themePreset.value,
                customArgb = session.customThemeArgb.value
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleSupabaseDeeplink(intent)
    }

    private fun handleSupabaseDeeplink(intent: Intent?) {
        val supabase = (application as IronSyncApp).container.supabase ?: return
        val data = intent?.data ?: return
        if (data.scheme == "ironsync") {
            val oauthError = AuthCapacityPolicy.extractOAuthCallbackError(data.toString())
            if (!oauthError.isNullOrBlank()) {
                viewModel.onAuthDeeplinkHandled(oauthError)
                return
            }
            supabase.handleDeeplinks(intent)
            viewModel.onAuthDeeplinkHandled()
        }
    }
}

private val CapsuleShape = RoundedCornerShape(34.dp)
private val SlotShape = RoundedCornerShape(23.dp)
private val NavSolidBg = Color(0xF2141414)

@Composable
private fun IronSyncRoot(viewModel: MainViewModel) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })
    val currentTab = pagerState.currentPage // 0=Home, 1=PRs, 2=Exercises, 3=Crew
    var showCreateCustomExercise by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }

    var logSheetMode by remember { mutableStateOf<Int?>(null) }
    var logSheetExercise by remember { mutableStateOf<ExerciseSummary?>(null) }
    var logSheetSplitMuscles by remember { mutableStateOf<List<SplitMuscleGroup>>(emptyList()) }
    var logSheetMeasurementSite by remember { mutableStateOf<BodyMeasurementSite?>(null) }
    var focusedGraphExercise by remember { mutableStateOf<ExerciseSummary?>(null) }
    var prsBodyMapModeTarget by remember { mutableStateOf<Int?>(null) }
    val perfMode = LocalPerformanceMode.current
    val showNavLabels by viewModel.showNavLabels.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val haptics = LocalHapticFeedback.current

    val homeListState = rememberLazyListState()
    val exercisesListState = rememberLazyListState()

    val toastBanner by viewModel.toastBanner.collectAsState()
    val currentProfile by viewModel.currentProfile.collectAsState()
    val unit by viewModel.unit.collectAsState()
    val isSignedIn by viewModel.isSignedIn.collectAsState()
    val showFirstOpenAuthPrompt by viewModel.showFirstOpenAuthPrompt.collectAsState()
    val authMsg by viewModel.authMessage.collectAsState()
    val dailyPopup by viewModel.dailyPopupMuscles.collectAsState()
    val splitExercises by viewModel.splitExercisesForToday.collectAsState()
    val appUpdateState by viewModel.appUpdateState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.scheduleAll(context)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !AppNotifications.hasNotificationPermission(context)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ReminderScheduler.scheduleAll(context)
        }
    }

    LaunchedEffect(currentTab) {
        viewModel.syncIfStale(3_000L)
    }

    LaunchedEffect(toastBanner?.id) {
        val current = toastBanner
        if (current != null) {
            delay(if (current.actionLabel != null) 4500L else 2600L)
            viewModel.dismissToast()
        }
    }

    val overlayHazeState = rememberHazeState()

    CompositionLocalProvider(
        LocalOverlayHazeState provides overlayHazeState
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(overlayHazeState)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GymManeColors.PageBg)
                        .gymManeDotsBackdrop()
                )
                @Composable
                fun RenderTab(tab: Int) {
                    when (tab) {
                        0 -> HomeScreen(
                            viewModel = viewModel,
                            listState = homeListState,
                            onOpenLogPr = { ex ->
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = null
                                logSheetExercise = ex
                                logSheetMode = 0
                            },
                            onOpenKeyLiftGraph = { ex ->
                                focusedGraphExercise = ex
                            },
                            onOpenLogWeight = {
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = null
                                logSheetExercise = null
                                logSheetMode = 1
                            },
                            onOpenLogMeasurement = {
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = BodyMeasurementSite.BICEPS
                                logSheetExercise = null
                                logSheetMode = 2
                            },
                            onOpenMeasurementsMap = {
                                prsBodyMapModeTarget = 1
                                scope.launch { pagerState.animateScrollToPage(1) }
                            },
                            onOpenTierMap = {
                                prsBodyMapModeTarget = 2
                                scope.launch { pagerState.animateScrollToPage(1) }
                            },
                            onOpenAccount = { showAccountSheet = true }
                        )
                        1 -> PrsScreen(
                            viewModel = viewModel,
                            initialBodyMapMode = prsBodyMapModeTarget,
                            onConsumeBodyMapMode = { prsBodyMapModeTarget = null },
                            onOpenLogPr = { ex ->
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = null
                                logSheetExercise = ex
                                logSheetMode = 0
                            },
                            onOpenLogMeasurement = { site ->
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = site
                                logSheetExercise = null
                                logSheetMode = 2
                            }
                        )
                        2 -> ExercisesScreen(
                            viewModel = viewModel,
                            listState = exercisesListState,
                            showCreateDialog = showCreateCustomExercise,
                            onSetShowCreateDialog = { showCreateCustomExercise = it },
                            onLogPrForExercise = { ex ->
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = null
                                logSheetExercise = ex
                                logSheetMode = 0
                            }
                        )
                        3 -> CrewScreen(
                            viewModel = viewModel,
                            onLogPrForExercise = { ex ->
                                logSheetSplitMuscles = emptyList()
                                logSheetMeasurementSite = null
                                logSheetExercise = ex
                                logSheetMode = 0
                            },
                            onOpenAccount = { showAccountSheet = true }
                        )
                    }
                }

                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    verticalAlignment = Alignment.Top,
                    flingBehavior = rememberEasyPagerFlingBehavior(pagerState),
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    RenderTab(tab)
                }
            }

            AnimatedVisibility(
                visible = toastBanner != null,
                enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(200)) + scaleIn(initialScale = 0.92f),
                exit = slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(160)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 96.dp, start = 24.dp, end = 24.dp)
            ) {
                val activeToast = toastBanner
                val toastShape = RoundedCornerShape(100.dp)
                Surface(
                    color = GymManeColors.BgRaised2,
                    shape = toastShape,
                    modifier = Modifier.border(1.dp, GymManeColors.Border, toastShape)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = activeToast?.message.orEmpty(),
                            color = GymManeColors.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val actionLabel = activeToast?.actionLabel
                        val onAction = activeToast?.onAction
                        if (actionLabel != null && onAction != null) {
                            Text(
                                text = actionLabel.uppercase(),
                                color = GymManeColors.Accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .squashStretchTap()
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(GymManeColors.AccentSoft)
                                    .clickable {
                                        onAction()
                                        viewModel.dismissToast()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            GymManeNavBar(
                currentTab = currentTab,
                showLabels = showNavLabels,
                onSelectTab = { tab ->
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch { pagerState.animateScrollToPage(tab) }
                },
                onCenterFabClick = {
                    if (hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    logSheetSplitMuscles = emptyList()
                    logSheetMeasurementSite = null
                    logSheetExercise = null
                    logSheetMode = 0
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )

            if (!perfMode.hasBalancedAnimations) {
                if (showAccountSheet) {
                    AccountSettingsSheet(
                        viewModel = viewModel,
                        displayName = currentProfile?.displayName ?: "You",
                        unit = unit,
                        isSignedIn = isSignedIn,
                        onDismiss = { showAccountSheet = false }
                    )
                }
            } else {
                AnimatedVisibility(
                    visible = showAccountSheet,
                    enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
                    exit = slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(150))
                ) {
                    AccountSettingsSheet(
                        viewModel = viewModel,
                        displayName = currentProfile?.displayName ?: "You",
                        unit = unit,
                        isSignedIn = isSignedIn,
                        onDismiss = { showAccountSheet = false }
                    )
                }
            }
        }
    }

    if (showFirstOpenAuthPrompt && !isSignedIn) {
        FirstOpenGoogleSignInDialog(
            authMessage = authMsg,
            onContinueWithGoogle = { launchGoogleSignIn(context = context, scope = scope, viewModel = viewModel) },
            onSkip = viewModel::dismissFirstOpenAuthPrompt
        )
    } else {
        dailyPopup?.let { (todayDay, todayGroups) ->
            DailySplitCheckInDialog(
                day = todayDay,
                groups = todayGroups,
                onLater = viewModel::dismissDailyPopupLater,
                onNo = viewModel::dismissDailyPopupNoToday,
                onLog = {
                    viewModel.dismissDailyPopupLater()
                    logSheetSplitMuscles = todayGroups
                    logSheetExercise = splitExercises.firstOrNull()
                    logSheetMode = 0
                }
            )
        }
    }

    focusedGraphExercise?.let { exercise ->
        ExercisePrProgressionSheet(
            exercise = exercise,
            viewModel = viewModel,
            unit = unit,
            onLogNew = { ex ->
                focusedGraphExercise = null
                logSheetSplitMuscles = emptyList()
                logSheetExercise = ex
                logSheetMode = 0
            },
            onDismiss = { focusedGraphExercise = null }
        )
    }

    logSheetMode?.let { mode ->
        QuickLogSheet(
            viewModel = viewModel,
            initialMode = mode,
            initialExercise = logSheetExercise,
            initialSplitMuscles = logSheetSplitMuscles,
            initialMeasurementSite = logSheetMeasurementSite,
            onRequestCustomExercise = {
                logSheetMode = null
                scope.launch { pagerState.animateScrollToPage(2) }
                showCreateCustomExercise = true
            },
            onDismiss = {
                logSheetMode = null
                logSheetSplitMuscles = emptyList()
                logSheetMeasurementSite = null
            }
        )
    }

    if (viewModel.shouldShowUpdateDialog(appUpdateState)) {
        InAppUpdateDialog(
            state = appUpdateState,
            onDownload = { release -> viewModel.startUpdateDownload(release) },
            onInstall = viewModel::installReadyUpdate,
            onDismiss = viewModel::dismissUpdateDialog
        )
    }
}

@Composable
private fun InAppUpdateDialog(
    state: AppUpdateState,
    onDownload: (com.jimmyjim.ironsync.data.remote.AppReleaseDto) -> Unit,
    onInstall: () -> Unit,
    onDismiss: () -> Unit
) {
    val release = when (state) {
        is AppUpdateState.Available -> state.release
        is AppUpdateState.Downloading -> state.release
        is AppUpdateState.ReadyToInstall -> state.release
        else -> return
    }
    val canDismiss = state is AppUpdateState.Available && !release.isMandatory

    AlertDialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        containerColor = GymManeColors.BgRaised,
        titleContentColor = GymManeColors.Text,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(GymManeColors.AccentSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(18.dp))
                }
                Column {
                    SectionLabel("Update Available · v${BuildConfig.VERSION_NAME} → v${release.versionName}")
                    Text("One More Rep v${release.versionName}", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = GymManeColors.Text)
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val changelogLines = remember(release.releaseNotes) {
                    release.releaseNotes
                        .split(Regex("\\r?\\n"))
                        .flatMap { line ->
                            if (line.contains("•")) line.split("•") else listOf(line)
                        }
                        .map { it.trim().trimStart('-', '*', '•', ' ') }
                        .filter { it.isNotBlank() }
                }
                if (changelogLines.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GymManeColors.BgRaised2)
                            .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionLabel("What's New (Build ${release.versionCode})")
                        changelogLines.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("•", color = GymManeColors.Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = item,
                                    color = GymManeColors.Text,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
                when (state) {
                    is AppUpdateState.Downloading -> {
                        val pct = (state.progress * 100f).toInt().coerceIn(0, 100)
                        LinearProgressIndicator(
                            progress = { state.progress },
                            color = GymManeColors.Accent,
                            trackColor = GymManeColors.BgRaised2,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(100.dp))
                        )
                        Text("Downloading APK... $pct%", color = GymManeColors.Accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    is AppUpdateState.ReadyToInstall -> {
                        Text(
                            text = "Update downloaded and ready. Tap Install Update to finish.",
                            color = GymManeColors.Sage,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    else -> {
                        Text(
                            text = if (release.isMandatory) "This update is required to stay synced." else "Download the latest signed APK directly in-app.",
                            color = GymManeColors.TextTertiary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                is AppUpdateState.Available -> CopperPrimaryButton(
                    label = "Download & Install",
                    icon = Icons.Default.Download,
                    onClick = { onDownload(release) }
                )
                is AppUpdateState.ReadyToInstall -> CopperPrimaryButton(
                    label = "Install Update",
                    icon = Icons.Default.Download,
                    onClick = onInstall
                )
                else -> Unit
            }
        },
        dismissButton = {
            if (canDismiss) {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = GymManeColors.TextSecondary)
                }
            }
        }
    )
}

@Composable
private fun FirstOpenGoogleSignInDialog(
    authMessage: String?,
    onContinueWithGoogle: () -> Unit,
    onSkip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onSkip,
        containerColor = GymManeColors.BgRaised,
        titleContentColor = GymManeColors.Text,
        textContentColor = GymManeColors.TextSecondary,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BicepThemeLogo(sizeDp = 42)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    SectionLabel("Cloud Backup & Crew", color = GymManeColors.Accent)
                    Text(
                        text = "Welcome to One More Rep",
                        color = GymManeColors.Text,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Sign in with Google to back up your PRs automatically, sync across devices, and compare lifts with your Crew.",
                    color = GymManeColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                CopperPrimaryButton(
                    label = "Continue with Google",
                    icon = Icons.AutoMirrored.Filled.Login,
                    onClick = onContinueWithGoogle
                )
                if (!authMessage.isNullOrBlank()) {
                    Text(
                        text = authMessage,
                        color = if (AuthCapacityPolicy.isErrorDisplayMessage(authMessage)) {
                            GymManeColors.Danger
                        } else {
                            GymManeColors.Info
                        },
                        fontSize = 12.5.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSkip) {
                Text("Skip for now", color = GymManeColors.TextTertiary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun DailySplitCheckInDialog(
    day: SplitDay,
    groups: List<SplitMuscleGroup>,
    onLater: () -> Unit,
    onNo: () -> Unit,
    onLog: () -> Unit
) {
    val musclesHeadline = WorkoutSplitCodec.formatMuscleGroupsHeadline(groups)
    AlertDialog(
        onDismissRequest = onLater,
        containerColor = GymManeColors.BgRaised,
        titleContentColor = GymManeColors.Text,
        textContentColor = GymManeColors.TextSecondary,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel("Today's Split · ${day.fullLabel}", color = GymManeColors.Accent)
                Text(
                    text = musclesHeadline,
                    color = GymManeColors.Text,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "You're scheduled to train $musclesHeadline today. Ready to log a PR for today's muscle group?",
                    color = GymManeColors.TextSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                CopperPrimaryButton(
                    label = "Log PR",
                    icon = Icons.Default.EmojiEvents,
                    onClick = onLog
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onNo) {
                Text("No", color = GymManeColors.TextTertiary, fontWeight = FontWeight.SemiBold)
            }
        },
        confirmButton = {
            TextButton(onClick = onLater) {
                Text("Later", color = GymManeColors.Accent, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun GymManeNavBar(
    currentTab: Int,
    showLabels: Boolean,
    onSelectTab: (Int) -> Unit,
    onCenterFabClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val glass = LocalLiquidGlassConfig.current
    val slotXMap = remember { mutableStateMapOf<Int, Float>() }
    val barWidthPx = remember { mutableStateOf(0f) }
    val animX = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }
    val tabSources = remember { List(4) { MutableInteractionSource() } }
    var pressedTab by remember { mutableIntStateOf(-1) }
    val targetX = slotXMap[currentTab]

    LaunchedEffect(currentTab, targetX, perfMode) {
        val x = targetX ?: return@LaunchedEffect
        if (!initialized || !perfMode.hasBalancedAnimations) {
            animX.snapTo(x)
            initialized = true
        } else {
            animX.animateTo(
                targetValue = x,
                animationSpec = spring(dampingRatio = 0.56f, stiffness = 430f)
            )
        }
    }

    val pressSquash by animateFloatAsState(
        targetValue = if (pressedTab >= 0 && perfMode.hasBalancedAnimations) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 500f),
        label = "navPillPress"
    )
    val selectedSlotColor = if (perfMode.hasLiquidGlass && !glass.isLegacyClassic) {
        Color.White.copy(alpha = 0.16f)
    } else {
        GymManeColors.EmberSoft
    }
    val slotHeight = if (showLabels) 52.dp else 46.dp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (showLabels) 72.dp else 68.dp)
            .liquidGlassSurface(
                shape = CapsuleShape,
                containerColor = NavSolidBg,
                borderColor = GymManeColors.Border.copy(alpha = 0.7f),
                role = GlassSurfaceRole.OVERLAY
            )
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterStart
        ) {
            if (targetX != null) {
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = slotHeight)
                        .graphicsLayer {
                            val span = barWidthPx.value.coerceAtLeast(320f)
                            val speedNorm = if (perfMode.hasBalancedAnimations) {
                                (abs(animX.velocity) / (span * 1.9f)).coerceIn(0f, 1f)
                            } else 0f
                            translationX = if (initialized) animX.value else targetX
                            scaleX = 1f + 0.34f * speedNorm + 0.08f * pressSquash
                            scaleY = 1f - 0.18f * speedNorm - 0.12f * pressSquash
                        }
                        .clip(SlotShape)
                        .background(selectedSlotColor)
                        .let {
                            if (perfMode.hasLiquidGlass && !glass.isLegacyClassic) {
                                it.border(0.8.dp, Color.White.copy(alpha = 0.36f), SlotShape)
                            } else it
                        }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords -> barWidthPx.value = coords.size.width.toFloat() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavCapsuleSlot(
                    icon = Icons.Default.Home,
                    label = "Home",
                    showLabel = showLabels,
                    selected = currentTab == 0,
                    interactionSource = tabSources[0],
                    onPressedChange = { down ->
                        if (down) pressedTab = 0 else if (pressedTab == 0) pressedTab = -1
                    },
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        slotXMap[0] = coords.positionInParent().x
                    }
                )
                NavCapsuleSlot(
                    icon = Icons.Default.EmojiEvents,
                    label = "PRs",
                    showLabel = showLabels,
                    selected = currentTab == 1,
                    interactionSource = tabSources[1],
                    onPressedChange = { down ->
                        if (down) pressedTab = 1 else if (pressedTab == 1) pressedTab = -1
                    },
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        slotXMap[1] = coords.positionInParent().x
                    }
                )

                val accent = GymManeColors.Accent
                val brass = GymManeColors.Brass
                val fabBrush = remember(accent, brass) { Brush.linearGradient(listOf(accent, brass)) }
                val fabInteraction = remember { MutableInteractionSource() }
                val fabPressed by fabInteraction.collectIsPressedAsState()
                val fabScaleX by animateFloatAsState(
                    targetValue = if (fabPressed && perfMode.hasBalancedAnimations) 1.11f else 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
                    label = "fabScaleX"
                )
                val fabScaleY by animateFloatAsState(
                    targetValue = if (fabPressed && perfMode.hasBalancedAnimations) 0.87f else 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium),
                    label = "fabScaleY"
                )
                val fabPulse = if (perfMode.hasFidelityMotion && !fabPressed) {
                    val inf = rememberInfiniteTransition(label = "fabGlow")
                    val p by inf.animateFloat(
                        initialValue = 1.0f,
                        targetValue = 1.06f,
                        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                        label = "fabScaleGlow"
                    )
                    p
                } else 1f
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = fabScaleX * fabPulse
                            scaleY = fabScaleY * fabPulse
                        }
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(fabBrush)
                        .clickable(interactionSource = fabInteraction, indication = null, onClick = onCenterFabClick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Log PR or Weight",
                        tint = GymManeColors.OnAccent,
                        modifier = Modifier.size(24.dp)
                    )
                }

                NavCapsuleSlot(
                    icon = Icons.Default.FitnessCenter,
                    label = "Lifts",
                    showLabel = showLabels,
                    selected = currentTab == 2,
                    interactionSource = tabSources[2],
                    onPressedChange = { down ->
                        if (down) pressedTab = 2 else if (pressedTab == 2) pressedTab = -1
                    },
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        slotXMap[2] = coords.positionInParent().x
                    }
                )
                NavCapsuleSlot(
                    icon = Icons.Default.Groups,
                    label = "Crew",
                    showLabel = showLabels,
                    selected = currentTab == 3,
                    interactionSource = tabSources[3],
                    onPressedChange = { down ->
                        if (down) pressedTab = 3 else if (pressedTab == 3) pressedTab = -1
                    },
                    onClick = { onSelectTab(3) },
                    modifier = Modifier.onGloballyPositioned { coords ->
                        slotXMap[3] = coords.positionInParent().x
                    }
                )
            }
        }
    }
}

@Composable
private fun NavCapsuleSlot(
    icon: ImageVector,
    label: String,
    showLabel: Boolean,
    selected: Boolean,
    interactionSource: MutableInteractionSource,
    onPressedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val perfMode = LocalPerformanceMode.current
    val pressed by interactionSource.collectIsPressedAsState()
    LaunchedEffect(pressed) {
        onPressedChange(pressed)
    }
    val slotScaleX by animateFloatAsState(
        targetValue = when {
            pressed && perfMode.hasBalancedAnimations -> 1.09f
            selected && perfMode.hasBalancedAnimations -> 1.04f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
        label = "navSlotScaleX"
    )
    val slotScaleY by animateFloatAsState(
        targetValue = when {
            pressed && perfMode.hasBalancedAnimations -> 0.89f
            selected && perfMode.hasBalancedAnimations -> 1.04f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMedium),
        label = "navSlotScaleY"
    )
    val iconTint by animateColorAsState(
        targetValue = if (selected) GymManeColors.Text else GymManeColors.Text.copy(alpha = 0.58f),
        animationSpec = tween(180),
        label = "navIconTint"
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = slotScaleX
                scaleY = slotScaleY
            }
            .size(width = 58.dp, height = if (showLabel) 52.dp else 46.dp)
            .clip(SlotShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(if (showLabel) 20.dp else 23.dp)
        )
        if (showLabel) {
            Text(
                text = label,
                color = if (selected) GymManeColors.Text else GymManeColors.Text.copy(alpha = 0.65f),
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}
