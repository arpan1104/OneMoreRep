package com.jimmyjim.ironsync.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jimmyjim.ironsync.data.local.dao.ExerciseSummary
import com.jimmyjim.ironsync.data.local.dao.PersonalRecordWithExercise
import com.jimmyjim.ironsync.data.local.entity.ProfileEntity
import com.jimmyjim.ironsync.data.remote.SyncState
import com.jimmyjim.ironsync.domain.ComparisonWinner
import com.jimmyjim.ironsync.domain.GrowthPeriodPreset
import com.jimmyjim.ironsync.domain.MuscleGrowthEngine
import com.jimmyjim.ironsync.domain.MuscleLeaderboardCriterion
import com.jimmyjim.ironsync.domain.MuscleLeaderboardEngine
import com.jimmyjim.ironsync.domain.MuscleTierEngine
import com.jimmyjim.ironsync.domain.PrComparisonItem
import com.jimmyjim.ironsync.domain.PrEngine
import com.jimmyjim.ironsync.domain.SplitDay
import com.jimmyjim.ironsync.domain.WeightUnit
import com.jimmyjim.ironsync.domain.WorkoutSplitCodec
import com.jimmyjim.ironsync.ui.components.AnatomicalBodyMapCanvas
import com.jimmyjim.ironsync.ui.components.AvatarBadge
import com.jimmyjim.ironsync.ui.components.BodyMapCalloutOverlay
import com.jimmyjim.ironsync.ui.components.ExerciseArtGraphic
import com.jimmyjim.ironsync.ui.components.ExerciseDetailsBlock
import com.jimmyjim.ironsync.ui.components.GhostPillButton
import com.jimmyjim.ironsync.ui.components.GymDivider
import com.jimmyjim.ironsync.ui.components.GymManeLineChart
import com.jimmyjim.ironsync.ui.components.GymManeSearchField
import com.jimmyjim.ironsync.ui.components.GymManeSegmented
import com.jimmyjim.ironsync.ui.components.LegendSwatch
import com.jimmyjim.ironsync.ui.components.MuscleGrowthSection
import com.jimmyjim.ironsync.ui.components.OptionGroup
import com.jimmyjim.ironsync.ui.components.SectionLabel
import com.jimmyjim.ironsync.ui.components.SoftCard
import com.jimmyjim.ironsync.ui.components.StrengthTierBadge
import com.jimmyjim.ironsync.ui.components.StrengthTierIcon
import com.jimmyjim.ironsync.ui.components.animateEntrance
import com.jimmyjim.ironsync.ui.components.formatRelativeTime
import com.jimmyjim.ironsync.ui.components.formatShortDate
import com.jimmyjim.ironsync.ui.components.rememberEasyPagerFlingBehavior
import com.jimmyjim.ironsync.ui.components.slidePageTransition
import com.jimmyjim.ironsync.ui.components.squashStretchTap
import com.jimmyjim.ironsync.ui.theme.GymManeColors
import com.jimmyjim.ironsync.ui.theme.LocalPerformanceMode
import com.jimmyjim.ironsync.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CrewScreen(
    viewModel: MainViewModel,
    onLogPrForExercise: (ExerciseSummary?) -> Unit = {},
    onOpenAccount: () -> Unit
) {
    val crewPrs by viewModel.crewPrEntries.collectAsState()
    val isManualRefreshing by viewModel.isManualRefreshing.collectAsState()
    val unit by viewModel.unit.collectAsState()
    val isSignedIn by viewModel.isSignedIn.collectAsState()
    val friendProfiles by viewModel.friendProfiles.collectAsState()
    val currentUserId by viewModel.userId.collectAsState()
    val myRecords by viewModel.userRecordsWithExercise.collectAsState()
    val selectedMuscle by viewModel.selectedLeaderboardMuscle.collectAsState()
    val leaderboardRanks by viewModel.muscleLeaderboardRanks.collectAsState()

    val searchQuery by viewModel.friendSearchQuery.collectAsState()
    val searchResults by viewModel.friendSearchResults.collectAsState()
    val isSearching by viewModel.isSearchingFriends.collectAsState()
    val searchError by viewModel.friendSearchError.collectAsState()

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var inspectedFriend by remember { mutableStateOf<ProfileEntity?>(null) }
    var compareFriend by remember { mutableStateOf<ProfileEntity?>(null) }
    val perfMode = LocalPerformanceMode.current
    val myProfile by viewModel.currentProfile.collectAsState()

    LaunchedEffect(searchQuery, isSignedIn) {
        if (isSignedIn && searchQuery.trim().length >= 3) {
            delay(450L)
            viewModel.searchFriendsByEmail(searchQuery)
        }
    }

    val friendPrs = remember(crewPrs, currentUserId) {
        crewPrs.filter { it.userId != currentUserId }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionLabel("${friendProfiles.size} friends · ${unit.name}")
                Spacer(Modifier.height(4.dp))
                Text("Crew", style = MaterialTheme.typography.headlineLarge)
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(GymManeColors.BgRaised)
                    .border(1.dp, GymManeColors.Border, CircleShape)
                    .clickable { onOpenAccount() },
                contentAlignment = Alignment.Center
            ) {
                if (!myProfile?.avatarPhoto.isNullOrBlank()) {
                    AvatarBadge(
                        name = myProfile?.displayName ?: "You",
                        colorHex = myProfile?.avatarColor ?: 0xFFA3E635L,
                        sizeDp = 38,
                        avatarPhoto = myProfile?.avatarPhoto
                    )
                } else {
                    Icon(Icons.Default.Person, contentDescription = "Account", tint = GymManeColors.Text, modifier = Modifier.size(18.dp))
                }
            }
        }

        GymManeSegmented(
            options = listOf("Friends", "Leaderboard", "Friends PRs"),
            selectedIndex = pagerState.currentPage,
            onSelect = { target -> scope.launch { pagerState.animateScrollToPage(target) } }
        )

        Spacer(Modifier.height(14.dp))

        @Composable
        fun RenderCrewTab(tab: Int) {
            when (tab) {
            0 -> {
                val friendsListState = rememberLazyListState()
                LaunchedEffect(Unit) {
                    friendsListState.scrollToItem(0)
                }
                LazyColumn(
                    state = friendsListState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 116.dp)
                ) {
                    // Find & Add Friends by Email
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Find & Add Friends by Email")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GymManeSearchField(
                                    value = searchQuery,
                                    onValueChange = viewModel::setFriendSearchQuery,
                                    hint = "Enter friend's email...",
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (!isSignedIn) onOpenAccount()
                                        else viewModel.searchFriendsByEmail()
                                    },
                                    enabled = !isSearching,
                                    shape = RoundedCornerShape(100.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GymManeColors.Ember,
                                        contentColor = GymManeColors.OnEmber
                                    ),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    if (isSearching) {
                                        CircularProgressIndicator(
                                            color = GymManeColors.OnEmber,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text("Find", color = GymManeColors.OnEmber, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            if (!isSignedIn && viewModel.isSupabaseConfigured) {
                                Text(
                                    text = "Sign in (top-right Account icon) to search and add friends by email.",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 12.5.sp
                                )
                            }

                            if (searchError != null) {
                                Text(searchError.orEmpty(), color = GymManeColors.Warn, fontSize = 12.5.sp)
                            }

                            if (searchResults.isNotEmpty()) {
                                OptionGroup {
                                    searchResults.forEachIndexed { idx, user ->
                                        if (idx > 0) GymDivider(14)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AvatarBadge(user.displayName, user.avatarColor, avatarPhoto = user.avatarPhoto)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = user.displayName,
                                                    color = GymManeColors.Text,
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = user.email,
                                                    color = GymManeColors.TextSecondary,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (user.isFriend) {
                                                GhostPillButton(
                                                    label = "Added",
                                                    icon = Icons.Default.Check,
                                                    highlight = true,
                                                    compact = true,
                                                    onClick = {
                                                        friendProfiles.firstOrNull { it.id == user.id }?.let {
                                                            inspectedFriend = it
                                                        }
                                                    }
                                                )
                                            } else {
                                                GhostPillButton(
                                                    label = "Add",
                                                    icon = Icons.Default.PersonAdd,
                                                    highlight = true,
                                                    compact = true,
                                                    onClick = { viewModel.addCrewFriend(user) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Friends List with Compare PRs & Complete Data
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionLabel("Friends (${friendProfiles.size})")
                            if (friendProfiles.isEmpty()) {
                                SoftCard {
                                    Text(
                                        text = "No friends added yet. Search by your friend's email above to add them instantly, compare PRs, and inspect their complete data.",
                                        color = GymManeColors.TextSecondary,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp
                                    )
                                }
                            } else {
                                OptionGroup {
                                    friendProfiles.forEachIndexed { idx, friend ->
                                        if (idx > 0) GymDivider(14)
                                        val fRecords by viewModel.observeRecordsWithExerciseForUser(friend.id).collectAsState(initial = emptyList())
                                        val friendTier = remember(fRecords) {
                                            MuscleTierEngine.computeReportFromRecords(fRecords).fullBodyTier
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { inspectedFriend = friend }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AvatarBadge(friend.displayName, friend.avatarColor, sizeDp = 40, avatarPhoto = friend.avatarPhoto)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = friend.displayName,
                                                    color = GymManeColors.Text,
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = friend.email.ifBlank { "Tap for full data" },
                                                    color = GymManeColors.TextSecondary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (friendTier != null) {
                                                Spacer(Modifier.width(6.dp))
                                                StrengthTierIcon(tier = friendTier, sizeDp = 26, animated = true)
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            GhostPillButton(
                                                label = "Compare",
                                                icon = Icons.Default.CompareArrows,
                                                highlight = true,
                                                compact = true,
                                                onClick = { compareFriend = friend }
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = GymManeColors.TextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Muscle Group Strength Leaderboard
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MuscleLeaderboardCriterion.entries.forEach { criterion ->
                            val active = selectedMuscle == criterion
                            val shape = RoundedCornerShape(100.dp)
                            Surface(
                                color = if (active) GymManeColors.AccentSoft else GymManeColors.BgRaised,
                                shape = shape,
                                modifier = Modifier
                                    .squashStretchTap()
                                    .border(
                                        1.dp,
                                        if (active) GymManeColors.Accent.copy(alpha = 0.6f) else GymManeColors.Border,
                                        shape
                                    )
                                    .clickable { viewModel.selectLeaderboardMuscle(criterion) }
                            ) {
                                Text(
                                    text = criterion.label,
                                    color = if (active) GymManeColors.Accent else GymManeColors.TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    SectionLabel("${selectedMuscle.label} Strength Leaderboard")
                    Spacer(Modifier.height(3.dp))
                    val firstRank = leaderboardRanks.firstOrNull()
                    val commonCount = firstRank?.commonExerciseCount ?: 0
                    val commonNames = firstRank?.commonExerciseNames.orEmpty()
                    Text(
                        text = when {
                            leaderboardRanks.size >= 2 && commonCount > 0 ->
                                "Ranked strictly on $commonCount common ${selectedMuscle.label.lowercase()} exercise${if (commonCount == 1) "" else "s"}:"
                            selectedMuscle == MuscleLeaderboardCriterion.FULL_BODY ->
                                "Ranked by total Est. 1RM across common exercises logged by all competitors"
                            else ->
                                "Scored strictly on common ${selectedMuscle.label.lowercase()} exercises logged by competitors"
                        },
                        color = GymManeColors.TextSecondary,
                        fontSize = 12.5.sp
                    )
                    if (commonNames.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            commonNames.forEach { liftName ->
                                Text(
                                    text = liftName,
                                    color = GymManeColors.Accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100.dp))
                                        .background(GymManeColors.AccentSoft)
                                        .border(1.dp, GymManeColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(100.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))

                    if (leaderboardRanks.isEmpty()) {
                        SoftCard {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Leaderboard, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(32.dp))
                                Text("No common ${selectedMuscle.label.lowercase()} PRs yet", color = GymManeColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Competitors must share at least one logged ${selectedMuscle.label.lowercase()} lift to rank fairly.",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 116.dp)
                        ) {
                            item {
                                OptionGroup {
                                    leaderboardRanks.forEachIndexed { idx, rank ->
                                        if (idx > 0) GymDivider(16)
                                        val linkedFriend = if (!rank.isCurrentUser) {
                                            friendProfiles.firstOrNull { it.id == rank.userId }
                                        } else null
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .let { mod ->
                                                    if (linkedFriend != null) mod.clickable { compareFriend = linkedFriend } else mod
                                                }
                                                .padding(horizontal = 16.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                color = if (idx == 0) GymManeColors.Accent else GymManeColors.TextSecondary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                modifier = Modifier.width(30.dp)
                                            )
                                            AvatarBadge(rank.displayName, rank.avatarColor, avatarPhoto = rank.avatarPhoto)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = rank.displayName,
                                                        color = GymManeColors.Text,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (rank.isCurrentUser) {
                                                        Text(
                                                            text = "YOU",
                                                            color = GymManeColors.Accent,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.ExtraBold
                                                        )
                                                    }
                                                }
                                                val topDetail = if (rank.topLift1rmKg > 0.0) {
                                                    "Best: ${rank.topLiftName} (${PrEngine.formatWeight(rank.topLift1rmKg, unit)})"
                                                } else {
                                                    "Best: ${rank.topLiftName} (${rank.topLiftReps} reps)"
                                                }
                                                Text(
                                                    text = "$topDetail · ${rank.liftCount} lift${if (rank.liftCount == 1) "" else "s"}",
                                                    color = GymManeColors.TextSecondary,
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = if (rank.totalScoreKg > 0.0) {
                                                        PrEngine.formatWeight(rank.totalScoreKg, unit)
                                                    } else {
                                                        "${rank.topLiftReps} reps"
                                                    },
                                                    color = GymManeColors.Accent,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.5.sp,
                                                    style = TextStyle(fontFeatureSettings = "tnum")
                                                )
                                                Text(
                                                    text = if (rank.totalScoreKg > 0.0) "Score" else "Reps",
                                                    color = GymManeColors.TextTertiary,
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    SectionLabel(
                        text = "Latest Crew PRs (${friendPrs.size})",
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                if (friendPrs.isEmpty()) {
                    SoftCard(onClick = { if (!isSignedIn) onOpenAccount() else scope.launch { pagerState.animateScrollToPage(0) } }) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = GymManeColors.Accent, modifier = Modifier.size(32.dp))
                            Text("No friends' PRs yet", color = GymManeColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (friendProfiles.isEmpty()) {
                                    "Add friends by email in the Friends tab to see their PRs here."
                                } else {
                                    "Your added friends haven't logged PRs yet, or tap Refresh to pull latest."
                                },
                                color = GymManeColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 116.dp)
                    ) {
                        items(friendPrs, key = { it.id }) { row ->
                            val author = row.authorName ?: "Friend"
                            val color = row.authorColor ?: 0xFFD9A184L
                            val linkedFriend = friendProfiles.firstOrNull { it.id == row.userId }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .animateEntrance()
                                    .background(GymManeColors.BgRaised, RoundedCornerShape(16.dp))
                                    .border(1.dp, GymManeColors.Border, RoundedCornerShape(16.dp))
                                    .let { mod ->
                                        if (linkedFriend != null) mod.clickable { inspectedFriend = linkedFriend } else mod
                                    }
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarBadge(author, color, avatarPhoto = row.authorPhoto)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(author, color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                        Text(formatRelativeTime(row.achievedAt), color = GymManeColors.TextTertiary, fontSize = 12.sp)
                                    }
                                    Text(row.exerciseName, color = GymManeColors.Accent, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    val detail = buildString {
                                        if (row.weightKg > 0.0) {
                                            append("${PrEngine.formatWeight(row.weightKg, unit)} × ${row.reps}")
                                            append(" · 1RM ${PrEngine.formatWeight(row.estimated1rmKg, unit)}")
                                        } else {
                                            append("Bodyweight × ${row.reps} reps")
                                        }
                                        if (row.note.isNotBlank()) append(" · ${row.note}")
                                    }
                                    Text(
                                        text = detail,
                                        color = GymManeColors.TextSecondary,
                                        fontSize = 12.5.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }
        }
        }

        PullToRefreshBox(
            isRefreshing = isManualRefreshing,
            onRefresh = { viewModel.syncNow(showFeedback = true) },
            modifier = Modifier.weight(1f)
        ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                flingBehavior = rememberEasyPagerFlingBehavior(pagerState),
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                RenderCrewTab(tab)
            }
        }
    }

    inspectedFriend?.let { friend ->
        FriendCompleteDataSheet(
            friend = friend,
            viewModel = viewModel,
            unit = unit,
            onCompareClick = {
                inspectedFriend = null
                compareFriend = friend
            },
            onRemoveFriend = {
                viewModel.removeCrewFriend(friend.id, friend.displayName)
                inspectedFriend = null
            },
            onDismiss = { inspectedFriend = null }
        )
    }

    compareFriend?.let { friend ->
        ComparePrsWithFriendSheet(
            friend = friend,
            myRecords = myRecords,
            viewModel = viewModel,
            unit = unit,
            onLogPr = { ex ->
                compareFriend = null
                onLogPrForExercise(ex)
            },
            onDismiss = { compareFriend = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ComparePrsWithFriendSheet(
    friend: ProfileEntity,
    myRecords: List<PersonalRecordWithExercise>,
    viewModel: MainViewModel,
    unit: WeightUnit,
    onLogPr: (ExerciseSummary?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val friendRecords by viewModel.observeRecordsWithExerciseForUser(friend.id).collectAsState(initial = emptyList())
    var filterMuscle by remember { mutableStateOf<MuscleLeaderboardCriterion?>(null) }
    var inspectedExercise by remember { mutableStateOf<ExerciseSummary?>(null) }
    val compareListState = rememberLazyListState()

    val comparePager = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val compareScope = rememberCoroutineScope()

    val summary = remember(myRecords, friendRecords) {
        MuscleLeaderboardEngine.compareRecords(myRecords, friendRecords)
    }
    val commonLifts = remember(summary.items) {
        summary.items.filter { it.myRecord != null && it.friendRecord != null }
    }
    val filteredItems = remember(summary.items, filterMuscle) {
        if (filterMuscle == null) summary.items
        else summary.items.filter { it.criterion == filterMuscle }
    }

    LaunchedEffect(friend.id, filterMuscle, friendRecords.size) {
        compareListState.scrollToItem(0)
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
                .fillMaxHeight(0.9f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarBadge(friend.displayName, friend.avatarColor, sizeDp = 42, avatarPhoto = friend.avatarPhoto)
                Column(modifier = Modifier.weight(1f)) {
                    SectionLabel("Head-to-Head PR Comparison")
                    Text("You vs ${friend.displayName}", style = MaterialTheme.typography.titleLarge)
                }
                GhostPillButton(
                    label = "Log PR",
                    icon = Icons.Default.Add,
                    highlight = true,
                    compact = true,
                    onClick = { onLogPr(null) }
                )
            }

            SoftCard(containerColor = GymManeColors.BgRaised2, padding = 14.dp) {
                val animYourWins by animateIntAsState(
                    targetValue = summary.yourWins,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "yourWins"
                )
                val animTies by animateIntAsState(
                    targetValue = summary.ties,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "ties"
                )
                val animFriendWins by animateIntAsState(
                    targetValue = summary.friendWins,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "friendWins"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$animYourWins", color = GymManeColors.Sage, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        SectionLabel("You Lead")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$animTies", color = GymManeColors.Text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        SectionLabel("Tied")
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$animFriendWins", color = GymManeColors.Accent, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                        SectionLabel("${friend.displayName} Leads")
                    }
                }
            }

            GymManeSegmented(
                options = listOf("Lifts", "Body Map"),
                selectedIndex = comparePager.currentPage,
                onSelect = { target -> compareScope.launch { comparePager.animateScrollToPage(target) } }
            )

            HorizontalPager(
                state = comparePager,
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
                flingBehavior = rememberEasyPagerFlingBehavior(comparePager),
                modifier = Modifier.weight(1f)
            ) { pageIdx ->
                if (pageIdx == 1) {
                    CompareBodyMapView(
                        friend = friend,
                        items = summary.items,
                        unit = unit,
                        onInspectExercise = { inspectedExercise = it },
                        onLogPr = onLogPr,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (commonLifts.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GymManeColors.BgRaised2)
                                    .border(1.dp, GymManeColors.Accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SectionLabel("Common Lifts (${commonLifts.size})", color = GymManeColors.Accent)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    commonLifts.forEach { common ->
                                        val exSummary = ExerciseSummary(
                                            id = common.exerciseId,
                                            name = common.exerciseName,
                                            bodyPart = common.bodyPart,
                                            equipment = "",
                                            target = common.target,
                                            category = "strength",
                                            isCustom = false
                                        )
                                        Text(
                                            text = common.exerciseName,
                                            color = GymManeColors.Text,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(100.dp))
                                                .background(GymManeColors.AccentSoft)
                                                .border(1.dp, GymManeColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(100.dp))
                                                .clickable { inspectedExercise = exSummary }
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val allSelected = filterMuscle == null
                            val allShape = RoundedCornerShape(100.dp)
                            Surface(
                                color = if (allSelected) GymManeColors.AccentSoft else GymManeColors.BgRaised2,
                                shape = allShape,
                                modifier = Modifier
                                    .border(1.dp, if (allSelected) GymManeColors.Accent.copy(alpha = 0.6f) else GymManeColors.Border, allShape)
                                    .clickable { filterMuscle = null }
                            ) {
                                Text(
                                    text = "All",
                                    color = if (allSelected) GymManeColors.Accent else GymManeColors.TextSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                            MuscleLeaderboardCriterion.MUSCLE_GROUPS.forEach { m ->
                                val selected = filterMuscle == m
                                val shape = RoundedCornerShape(100.dp)
                                Surface(
                                    color = if (selected) GymManeColors.AccentSoft else GymManeColors.BgRaised2,
                                    shape = shape,
                                    modifier = Modifier
                                        .border(1.dp, if (selected) GymManeColors.Accent.copy(alpha = 0.6f) else GymManeColors.Border, shape)
                                        .clickable { filterMuscle = m }
                                ) {
                                    Text(
                                        text = m.label,
                                        color = if (selected) GymManeColors.Accent else GymManeColors.TextSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (filteredItems.isEmpty()) {
                            SoftCard(containerColor = GymManeColors.BgRaised2) {
                                Text(
                                    text = "No PRs logged in this category yet between you and ${friend.displayName}.",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 13.5.sp
                                )
                            }
                        } else {
                            LazyColumn(
                                state = compareListState,
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(filteredItems, key = { it.exerciseId }) { item ->
                                    val itemSummary = remember(item.exerciseId, item.exerciseName, item.target, item.bodyPart) {
                                        ExerciseSummary(
                                            id = item.exerciseId,
                                            name = item.exerciseName,
                                            bodyPart = item.bodyPart,
                                            equipment = "",
                                            target = item.target,
                                            category = "strength",
                                            isCustom = false
                                        )
                                    }
                                    val isCommon = item.myRecord != null && item.friendRecord != null
                                    SoftCard(
                                        containerColor = GymManeColors.BgRaised2,
                                        padding = 14.dp,
                                        onClick = { inspectedExercise = itemSummary }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            ExerciseArtGraphic(
                                                exerciseId = item.exerciseId,
                                                target = item.target,
                                                bodyPart = item.bodyPart,
                                                size = 38.dp,
                                                cornerRadius = 9.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = item.exerciseName,
                                                        color = GymManeColors.Text,
                                                        fontSize = 14.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (isCommon) {
                                                        Text(
                                                            text = "COMMON",
                                                            color = GymManeColors.Accent,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(100.dp))
                                                                .background(GymManeColors.AccentSoft)
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                val statusText = when {
                                                    isCommon && abs(item.deltaKg) >= 0.1 -> {
                                                        val diffStr = PrEngine.formatWeight(abs(item.deltaKg), unit)
                                                        if (item.deltaKg > 0) "You lead by +$diffStr (1RM)" else "${friend.displayName} leads by +$diffStr (1RM)"
                                                    }
                                                    isCommon -> "Even"
                                                    item.myRecord != null -> "Only you have logged this"
                                                    else -> "Only ${friend.displayName} has logged this"
                                                }
                                                val statusColor = when (item.winner) {
                                                    ComparisonWinner.YOU -> GymManeColors.Sage
                                                    ComparisonWinner.FRIEND -> GymManeColors.Accent
                                                    ComparisonWinner.TIE -> GymManeColors.TextSecondary
                                                }
                                                Text(statusText, color = statusColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            GhostPillButton(
                                                label = "Log PR",
                                                icon = Icons.Default.Add,
                                                compact = true,
                                                onClick = { onLogPr(itemSummary) }
                                            )
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            CompareMetricBox(
                                                label = "YOU",
                                                rec = item.myRecord,
                                                unit = unit,
                                                isWinner = item.winner == ComparisonWinner.YOU,
                                                modifier = Modifier.weight(1f)
                                            )
                                            CompareMetricBox(
                                                label = friend.displayName.uppercase(),
                                                rec = item.friendRecord,
                                                unit = unit,
                                                isWinner = item.winner == ComparisonWinner.FRIEND,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedExercise?.let { ex ->
        val fullEx by viewModel.observeExercise(ex.id).collectAsState(initial = null)
        ExerciseDetailSheet(
            summary = ex,
            fullExercise = fullEx,
            viewModel = viewModel,
            unit = unit,
            actionLabel = "Log PR",
            actionIcon = Icons.Default.Add,
            onLogPr = {
                inspectedExercise = null
                onLogPr(ex)
            },
            onDismiss = { inspectedExercise = null }
        )
    }
}

@Composable
private fun CompareBodyMapView(
    friend: ProfileEntity,
    items: List<PrComparisonItem>,
    unit: WeightUnit,
    onInspectExercise: (ExerciseSummary) -> Unit,
    onLogPr: (ExerciseSummary?) -> Unit,
    modifier: Modifier = Modifier
) {
    val muscleItemsMap = remember(items) {
        val grouped = linkedMapOf<String, MutableList<PrComparisonItem>>()
        for (item in items) {
            val (primary, _) = MuscleGrowthEngine.resolveMusclesForExercise(
                bodyPart = item.bodyPart,
                target = item.target,
                secondaryMuscles = null
            )
            if (primary != null) {
                grouped.getOrPut(primary) { mutableListOf() }.add(item)
            }
        }
        grouped
    }

    val winnerByMuscle = remember(muscleItemsMap) {
        MuscleGrowthEngine.ALL_MUSCLES.associate { (muscleId, _) ->
            val list = muscleItemsMap[muscleId].orEmpty()
            val myWins = list.count { it.winner == ComparisonWinner.YOU }
            val friendWins = list.count { it.winner == ComparisonWinner.FRIEND }
            val verdict = when {
                list.isEmpty() -> null
                myWins > friendWins -> ComparisonWinner.YOU
                friendWins > myWins -> ComparisonWinner.FRIEND
                else -> {
                    val netDelta = list.sumOf { it.deltaKg }
                    when {
                        netDelta > 0.25 -> ComparisonWinner.YOU
                        netDelta < -0.25 -> ComparisonWinner.FRIEND
                        else -> ComparisonWinner.TIE
                    }
                }
            }
            muscleId to verdict
        }
    }

    var selectedMuscleId by remember(muscleItemsMap) {
        mutableStateOf(
            MuscleGrowthEngine.ALL_MUSCLES.firstOrNull { (id, _) -> muscleItemsMap[id]?.isNotEmpty() == true }?.first
        )
    }

    val calloutOverlays = remember(muscleItemsMap, winnerByMuscle, friend.displayName) {
        MuscleGrowthEngine.ALL_MUSCLES.associate { (muscleId, displayName) ->
            val list = muscleItemsMap[muscleId].orEmpty()
            val verdict = winnerByMuscle[muscleId]
            val bottomText = when (verdict) {
                ComparisonWinner.YOU -> "You"
                ComparisonWinner.FRIEND -> friend.displayName.take(6)
                ComparisonWinner.TIE -> "Tie"
                null -> "—"
            }
            val color = when (verdict) {
                ComparisonWinner.YOU -> GymManeColors.Sage
                ComparisonWinner.FRIEND -> GymManeColors.Accent
                ComparisonWinner.TIE -> GymManeColors.Info
                null -> GymManeColors.TextTertiary
            }
            muscleId to BodyMapCalloutOverlay(
                id = muscleId,
                topLabel = displayName.take(8),
                bottomLabel = bottomText,
                accentColor = color,
                active = list.isNotEmpty()
            )
        }
    }

    val fillOverrides = remember(winnerByMuscle) {
        winnerByMuscle.mapValues { (_, verdict) ->
            when (verdict) {
                ComparisonWinner.YOU -> GymManeColors.Sage.copy(alpha = 0.88f)
                ComparisonWinner.FRIEND -> GymManeColors.Accent.copy(alpha = 0.88f)
                ComparisonWinner.TIE -> GymManeColors.Info.copy(alpha = 0.72f)
                null -> Color(0xFF262423)
            }
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SoftCard(containerColor = GymManeColors.BgRaised2, padding = 14.dp) {
            SectionLabel("Anatomical Head-to-Head")
            Spacer(Modifier.height(8.dp))
            AnatomicalBodyMapCanvas(
                fillPercentByMuscle = emptyMap(),
                calloutByMuscle = calloutOverlays,
                selectedMuscleId = selectedMuscleId,
                onSelectMuscle = { selectedMuscleId = it },
                fillColorOverrides = fillOverrides
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendSwatch(GymManeColors.Sage, "You Lead")
                Spacer(Modifier.width(12.dp))
                LegendSwatch(GymManeColors.Accent, "${friend.displayName} Leads")
                Spacer(Modifier.width(12.dp))
                LegendSwatch(GymManeColors.Info, "Tied")
                Spacer(Modifier.width(12.dp))
                LegendSwatch(Color(0xFF262423), "None")
            }
        }

        val selId = selectedMuscleId
        if (selId != null) {
            val muscleName = MuscleGrowthEngine.ALL_MUSCLES.firstOrNull { it.first == selId }?.second ?: selId
            val muscleLifts = muscleItemsMap[selId].orEmpty()
            SoftCard(containerColor = GymManeColors.BgRaised2, padding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        SectionLabel("Selected Muscle")
                        Text(muscleName, color = GymManeColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    GhostPillButton(
                        label = "Log PR",
                        icon = Icons.Default.Add,
                        compact = true,
                        onClick = { onLogPr(null) }
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (muscleLifts.isEmpty()) {
                    Text(
                        text = "Neither you nor ${friend.displayName} has logged PRs for $muscleName yet.",
                        color = GymManeColors.TextSecondary,
                        fontSize = 13.sp
                    )
                } else {
                    muscleLifts.forEachIndexed { idx, item ->
                        if (idx > 0) GymDivider(0)
                        val summaryObj = ExerciseSummary(
                            id = item.exerciseId,
                            name = item.exerciseName,
                            bodyPart = item.bodyPart,
                            equipment = "",
                            target = item.target,
                            category = "strength",
                            isCustom = false
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onInspectExercise(summaryObj) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.exerciseName, color = GymManeColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                val youStr = item.myRecord?.let { if (it.best1rmKg > 0.0) PrEngine.formatWeight(it.best1rmKg, unit) else "${it.maxReps} reps" } ?: "—"
                                val friendStr = item.friendRecord?.let { if (it.best1rmKg > 0.0) PrEngine.formatWeight(it.best1rmKg, unit) else "${it.maxReps} reps" } ?: "—"
                                Text(
                                    text = "You: $youStr · ${friend.displayName}: $friendStr",
                                    color = GymManeColors.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            Text(
                                text = when (item.winner) {
                                    ComparisonWinner.YOU -> "You"
                                    ComparisonWinner.FRIEND -> friend.displayName
                                    ComparisonWinner.TIE -> "Tie"
                                },
                                color = when (item.winner) {
                                    ComparisonWinner.YOU -> GymManeColors.Sage
                                    ComparisonWinner.FRIEND -> GymManeColors.Accent
                                    ComparisonWinner.TIE -> GymManeColors.Info
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareMetricBox(
    label: String,
    rec: PersonalRecordWithExercise?,
    unit: WeightUnit,
    isWinner: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isWinner) GymManeColors.Accent.copy(alpha = 0.65f) else GymManeColors.Border
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(GymManeColors.BgRaised)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        SectionLabel(label, color = if (isWinner) GymManeColors.Accent else GymManeColors.TextTertiary)
        Spacer(Modifier.height(4.dp))
        if (rec == null) {
            Text("—", color = GymManeColors.TextTertiary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("Not logged", color = GymManeColors.TextTertiary, fontSize = 11.sp)
        } else if (rec.best1rmKg > 0.0) {
            Text(
                text = "1RM ${PrEngine.formatWeight(rec.best1rmKg, unit)}",
                color = GymManeColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
            Text(
                text = "${PrEngine.formatWeight(rec.maxWeightKg, unit)} × ${rec.maxWeightReps}",
                color = GymManeColors.TextSecondary,
                fontSize = 11.5.sp
            )
        } else {
            Text(
                text = "${rec.maxReps} reps",
                color = GymManeColors.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text("Bodyweight", color = GymManeColors.TextSecondary, fontSize = 11.5.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FriendCompleteDataSheet(
    friend: ProfileEntity,
    viewModel: MainViewModel,
    unit: WeightUnit,
    onCompareClick: () -> Unit,
    onRemoveFriend: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val liveProfile by viewModel.observeProfileForUser(friend.id).collectAsState(initial = friend)
    val profile = liveProfile ?: friend
    val records by viewModel.observeRecordsWithExerciseForUser(friend.id).collectAsState(initial = emptyList())
    val prHistory by viewModel.observePrHistoryWithExerciseForUser(friend.id).collectAsState(initial = emptyList())
    val bodyWeights by viewModel.observeBodyWeightsForUser(friend.id).collectAsState(initial = emptyList())
    val entriesWithMuscles by viewModel.observePrEntriesWithMusclesForUser(friend.id).collectAsState(initial = emptyList())

    val friendKeyLiftIds = remember(profile.keyLiftsJson) {
        if (profile.keyLiftsJson.isBlank()) emptyList()
        else WorkoutSplitCodec.decodeKeyLifts(profile.keyLiftsJson)
    }
    val recordsByExId = remember(records) { records.associateBy { it.exerciseId } }
    val friendSplit = remember(profile.workoutSplitJson) {
        if (profile.workoutSplitJson.isBlank()) emptyMap()
        else WorkoutSplitCodec.decodeSplit(profile.workoutSplitJson)
    }

    var tab by remember { mutableIntStateOf(0) } // 0=PRs & Lifts, 1=Body Weight, 2=Body Map & Split, 3=History
    var growthPreset by remember { mutableStateOf(GrowthPeriodPreset.D30) }
    var growthRange by remember { mutableStateOf(MuscleGrowthEngine.presetRange(GrowthPeriodPreset.D30)) }
    val growthReport = remember(entriesWithMuscles, growthRange, bodyWeights) {
        val latestBw = bodyWeights.maxByOrNull { it.measuredAt }?.weightKg
        MuscleGrowthEngine.computeReport(entriesWithMuscles, growthRange.first, growthRange.second, latestBw)
    }
    val friendTierReport = remember(entriesWithMuscles) {
        MuscleTierEngine.computeReport(entriesWithMuscles)
    }

    var selectedExercise by remember { mutableStateOf<PersonalRecordWithExercise?>(null) }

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
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarBadge(profile.displayName, profile.avatarColor, sizeDp = 44, avatarPhoto = profile.avatarPhoto)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(profile.displayName, style = MaterialTheme.typography.titleLarge)
                    if (profile.email.isNotBlank()) {
                        Text(profile.email, color = GymManeColors.TextSecondary, fontSize = 12.5.sp)
                    }
                }
                StrengthTierBadge(
                    tier = friendTierReport.fullBodyTier,
                    compact = true,
                    showLabel = false
                )
                Spacer(Modifier.width(6.dp))
                GhostPillButton(
                    label = "Compare",
                    icon = Icons.Default.CompareArrows,
                    highlight = true,
                    compact = true,
                    onClick = onCompareClick
                )
                IconButton(onClick = onRemoveFriend) {
                    Icon(Icons.Default.PersonRemove, contentDescription = "Remove Friend", tint = GymManeColors.Danger)
                }
            }

            GymManeSegmented(
                options = listOf("PRs", "Weight", "Muscles", "History"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp)
            ) {
                when (tab) {
                    0 -> {
                        if (friendKeyLiftIds.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SectionLabel("Key Lifts")
                                    friendKeyLiftIds.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            pair.forEach { exId ->
                                                val rec = recordsByExId[exId]
                                                SoftCard(
                                                    modifier = Modifier.weight(1f),
                                                    padding = 14.dp,
                                                    containerColor = GymManeColors.BgRaised2,
                                                    onClick = { if (rec != null) selectedExercise = rec }
                                                ) {
                                                    SectionLabel(rec?.exerciseName ?: "Lift $exId", color = GymManeColors.TextSecondary)
                                                    Spacer(Modifier.height(6.dp))
                                                    if (rec != null) {
                                                        Text(
                                                            text = if (rec.maxWeightKg > 0.0) PrEngine.formatWeight(rec.maxWeightKg, unit) else "${rec.maxReps} reps",
                                                            fontSize = 19.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = GymManeColors.Text,
                                                            style = TextStyle(fontFeatureSettings = "tnum")
                                                        )
                                                        Text(
                                                            text = if (rec.maxWeightKg > 0.0) {
                                                                "${rec.maxWeightReps} reps · 1RM ${PrEngine.formatWeight(rec.best1rmKg, unit)}"
                                                            } else {
                                                                "Bodyweight"
                                                            },
                                                            color = GymManeColors.Accent,
                                                            fontSize = 11.5.sp,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    } else {
                                                        Text("—", color = GymManeColors.TextTertiary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }

                        if (records.isEmpty()) {
                            item {
                                SoftCard(containerColor = GymManeColors.BgRaised2) {
                                    Text("${profile.displayName} hasn't logged any PRs yet.", color = GymManeColors.TextSecondary, fontSize = 13.5.sp)
                                }
                            }
                        } else {
                            item { SectionLabel("Personal Records (${records.size})") }
                            item {
                                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                                    records.forEachIndexed { idx, rec ->
                                        if (idx > 0) GymDivider(14)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedExercise = rec }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ExerciseArtGraphic(
                                                exerciseId = rec.exerciseId,
                                                target = rec.target,
                                                bodyPart = rec.bodyPart,
                                                size = 40.dp,
                                                cornerRadius = 10.dp
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(rec.exerciseName, color = GymManeColors.Text, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    text = if (rec.maxWeightKg > 0.0) {
                                                        "Max: ${PrEngine.formatWeight(rec.maxWeightKg, unit)} × ${rec.maxWeightReps}"
                                                    } else {
                                                        "Bodyweight × ${rec.maxReps} reps"
                                                    },
                                                    color = GymManeColors.TextSecondary,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = if (rec.best1rmKg > 0.0) PrEngine.formatWeight(rec.best1rmKg, unit) else "${rec.maxReps} reps",
                                                    color = GymManeColors.Accent,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 14.5.sp
                                                )
                                                Text(
                                                    text = if (rec.best1rmKg > 0.0) "Est. 1RM" else "Max Reps",
                                                    color = GymManeColors.TextTertiary,
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val sortedAsc = bodyWeights.sortedBy { it.measuredAt }
                        val latest = bodyWeights.firstOrNull()
                        item {
                            SoftCard(containerColor = GymManeColors.BgRaised2) {
                                SectionLabel("Body Weight")
                                Spacer(Modifier.height(6.dp))
                                if (latest != null) {
                                    Text(
                                        text = PrEngine.formatWeight(latest.weightKg, unit),
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GymManeColors.Text,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    val meta = buildString {
                                        append("Logged ${formatShortDate(latest.measuredAt)}")
                                        profile.goalWeightKg?.let { append(" · Goal ${PrEngine.formatWeight(it, unit)}") }
                                    }
                                    Text(meta, color = GymManeColors.TextSecondary, fontSize = 12.5.sp)
                                } else {
                                    Text("No weigh-ins shared yet", color = GymManeColors.TextSecondary, fontSize = 14.sp)
                                }
                                Spacer(Modifier.height(10.dp))
                                GymManeLineChart(
                                    values = sortedAsc.map { PrEngine.kgToDisplay(it.weightKg, unit) },
                                    lineColor = GymManeColors.Info,
                                    goalValue = profile.goalWeightKg?.let { PrEngine.kgToDisplay(it, unit) },
                                    goalLabel = profile.goalWeightKg?.let { "Goal ${PrEngine.formatWeight(it, unit)}" },
                                    pointLabels = sortedAsc.map { PrEngine.formatWeight(it.weightKg, unit) to formatShortDate(it.measuredAt) }
                                )
                            }
                        }

                        if (bodyWeights.isNotEmpty()) {
                            item { SectionLabel("Weigh-In Log (${bodyWeights.size})") }
                            item {
                                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                                    bodyWeights.forEachIndexed { idx, bw ->
                                        if (idx > 0) GymDivider(14)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(PrEngine.formatWeight(bw.weightKg, unit), color = GymManeColors.Text, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                                val sub = listOfNotNull(formatShortDate(bw.measuredAt), bw.note.takeIf { it.isNotBlank() }).joinToString(" · ")
                                                Text(sub, color = GymManeColors.TextSecondary, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        item {
                            MuscleGrowthSection(
                                report = growthReport,
                                selectedPreset = growthPreset,
                                unit = unit,
                                onSelectPreset = { p ->
                                    if (p != GrowthPeriodPreset.CUSTOM) {
                                        growthPreset = p
                                        growthRange = MuscleGrowthEngine.presetRange(p)
                                    }
                                },
                                onSetCustomRange = { s, e ->
                                    growthPreset = GrowthPeriodPreset.CUSTOM
                                    growthRange = minOf(s, e) to maxOf(s, e)
                                },
                                onLogPrClick = {},
                                tierReport = friendTierReport
                            )
                        }
                        if (friendSplit.isNotEmpty()) {
                            item { SectionLabel("Workout Split") }
                            item {
                                OptionGroup(containerColor = GymManeColors.BgRaised2) {
                                    val days = SplitDay.entries.filter { it != SplitDay.SUNDAY }
                                    days.forEachIndexed { idx, day ->
                                        if (idx > 0) GymDivider(14)
                                        val groups = friendSplit[day].orEmpty()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(day.fullLabel, color = GymManeColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(
                                                text = if (groups.isEmpty()) "Rest" else WorkoutSplitCodec.formatMuscleGroupsHeadline(groups),
                                                color = if (groups.isEmpty()) GymManeColors.TextTertiary else GymManeColors.Accent,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        if (prHistory.isEmpty()) {
                            item {
                                SoftCard(containerColor = GymManeColors.BgRaised2) {
                                    Text("No PR history entries yet.", color = GymManeColors.TextSecondary, fontSize = 13.5.sp)
                                }
                            }
                        } else {
                            items(prHistory, key = { it.id }) { entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(GymManeColors.BgRaised2, RoundedCornerShape(14.dp))
                                        .border(1.dp, GymManeColors.Border, RoundedCornerShape(14.dp))
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ExerciseArtGraphic(
                                        exerciseId = entry.exerciseId,
                                        target = entry.target,
                                        bodyPart = entry.bodyPart,
                                        size = 38.dp,
                                        cornerRadius = 10.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.exerciseName, color = GymManeColors.Text, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        val sub = listOfNotNull(formatShortDate(entry.achievedAt), entry.note.takeIf { it.isNotBlank() }).joinToString(" · ")
                                        Text(sub, color = GymManeColors.TextSecondary, fontSize = 12.sp)
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = if (entry.weightKg > 0.0) "${PrEngine.formatWeight(entry.weightKg, unit)} × ${entry.reps}" else "BW × ${entry.reps}",
                                            color = GymManeColors.Text,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        if (entry.estimated1rmKg > 0.0) {
                                            Text("1RM ${PrEngine.formatWeight(entry.estimated1rmKg, unit)}", color = GymManeColors.Accent, fontSize = 11.5.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedExercise?.let { rec ->
        FriendExerciseGraphSheet(
            friendId = friend.id,
            record = rec,
            viewModel = viewModel,
            unit = unit,
            onDismiss = { selectedExercise = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FriendExerciseGraphSheet(
    friendId: String,
    record: PersonalRecordWithExercise,
    viewModel: MainViewModel,
    unit: WeightUnit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val entries by viewModel.observeEntriesForUserExercise(friendId, record.exerciseId).collectAsState(initial = emptyList())
    val exerciseMeta by viewModel.observeExercise(record.exerciseId).collectAsState(initial = null)
    val summary = remember(record, exerciseMeta) {
        ExerciseSummary(
            id = record.exerciseId,
            name = record.exerciseName,
            bodyPart = record.bodyPart.ifBlank { exerciseMeta?.bodyPart.orEmpty() },
            equipment = record.equipment.ifBlank { exerciseMeta?.equipment.orEmpty() },
            target = record.target.ifBlank { exerciseMeta?.target.orEmpty() },
            category = exerciseMeta?.category ?: "strength",
            isCustom = exerciseMeta?.isCustom ?: false
        )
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
                .fillMaxHeight(0.76f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExerciseArtGraphic(
                    exerciseId = record.exerciseId,
                    target = record.target,
                    bodyPart = record.bodyPart,
                    size = 44.dp,
                    cornerRadius = 11.dp
                )
                Text(record.exerciseName, style = MaterialTheme.typography.titleLarge)
            }

            val hasWeightEntries = entries.any { it.estimated1rmKg > 0.0 }
            SoftCard(containerColor = GymManeColors.BgRaised2) {
                SectionLabel(if (entries.isEmpty() || hasWeightEntries) "1RM Progression" else "Rep Progression")
                Spacer(Modifier.height(8.dp))
                GymManeLineChart(
                    values = if (hasWeightEntries) {
                        entries.map { PrEngine.kgToDisplay(it.estimated1rmKg, unit) }
                    } else {
                        entries.map { it.reps.toDouble() }
                    },
                    lineColor = GymManeColors.Accent,
                    pointLabels = entries.map { e ->
                        val label = if (e.weightKg > 0.0) {
                            "${PrEngine.formatWeight(e.weightKg, unit)} × ${e.reps}"
                        } else {
                            "${e.reps} reps"
                        }
                        label to formatShortDate(e.achievedAt)
                    }
                )
            }

            OptionGroup(containerColor = GymManeColors.BgRaised2) {
                entries.reversed().forEachIndexed { idx, e ->
                    if (idx > 0) GymDivider(14)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (e.weightKg > 0.0) "${PrEngine.formatWeight(e.weightKg, unit)} × ${e.reps}" else "Bodyweight × ${e.reps} reps",
                                color = GymManeColors.Text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Text(formatShortDate(e.achievedAt), color = GymManeColors.TextSecondary, fontSize = 12.sp)
                        }
                        Text(
                            text = if (e.estimated1rmKg > 0.0) "1RM ${PrEngine.formatWeight(e.estimated1rmKg, unit)}" else "${e.reps} reps",
                            color = GymManeColors.Accent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            SectionLabel("Exercise Details")
            ExerciseDetailsBlock(
                summary = summary,
                fullExercise = exerciseMeta,
                showArt = true
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
