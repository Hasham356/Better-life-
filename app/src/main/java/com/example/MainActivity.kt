package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.ai.PersonalAiKeyStore
import com.example.data.ai.PurposeAiService
import com.example.data.firebase.PurposeRepository
import com.example.data.firebase.configureAppCheck
import com.example.data.firebase.signOutUser
import com.example.data.model.UiState
import com.example.ui.components.ApiKeyGuideSheet
import com.example.ui.components.BadgeUnlockedDialog
import com.example.ui.components.OrbitalAmbientBackground
import com.example.ui.screens.ArenaScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OpeningSplashScreen
import com.example.ui.screens.RoadmapScreen
import com.example.ui.screens.WeightCaloriesScreen
import com.example.ui.theme.BurgundyMain
import com.example.ui.theme.InkBlack
import com.example.ui.theme.MutedInk
import com.example.ui.theme.MyPurposeTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftStone
import com.example.ui.viewmodel.PurposeViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class PurposeTab(
    val route: String,
    val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val testTag: String,
) {
    SANCTUARY("dashboard", R.string.nav_dashboard, R.drawable.vec_sun, "nav_sanctuary"),
    ROADMAP("roadmap", R.string.nav_roadmap, R.drawable.vec_route, "nav_roadmap"),
    WELLNESS("wellness", R.string.nav_wellness, R.drawable.vec_bicep, "nav_wellness"),
    ARENA("arena", R.string.nav_arena, R.drawable.vec_trophy, "nav_arena"),
    COMMUNITY("community", R.string.nav_community, R.drawable.vec_users, "nav_community"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            MyPurposeTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    var showOpeningSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Crossfade(
        targetState = showOpeningSplash,
        animationSpec = tween(durationMillis = 420),
        label = "opening_splash_crossfade",
    ) { isSplash ->
        if (isSplash) {
            OpeningSplashScreen(onFinished = { showOpeningSplash = false })
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            } else {
                val uid = user.uid
                val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Friend"
                key(uid) {
                    AuthenticatedPurposeShell(
                        currentUserId = uid,
                        initialDisplayName = displayName,
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedPurposeShell(
    currentUserId: String,
    initialDisplayName: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: PurposeViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val personalKeyStore = PersonalAiKeyStore(app)
                PurposeViewModel(
                    repository = PurposeRepository(db),
                    aiService = PurposeAiService(personalKeyStore),
                    personalKeyStore = personalKeyStore,
                    currentUserId = currentUserId,
                    initialDisplayName = initialDisplayName,
                )
            }
        },
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val planPreviewState by viewModel.planPreviewState.collectAsStateWithLifecycle()
    val generationStatus by viewModel.generationStatus.collectAsStateWithLifecycle()
    val dailyQuestGenState by viewModel.dailyQuestGenState.collectAsStateWithLifecycle()
    val unlockedBadge by viewModel.unlockedBadgePopup.collectAsStateWithLifecycle()
    val isBusyAction by viewModel.isBusyAction.collectAsStateWithLifecycle()
    val isAnalyzingFood by viewModel.isAnalyzingFood.collectAsStateWithLifecycle()
    val foodStatus by viewModel.foodStatus.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    val hasPersonalKey by viewModel.hasPersonalKey.collectAsStateWithLifecycle()
    val maskedKeyPreview by viewModel.maskedKeyPreview.collectAsStateWithLifecycle()
    val isVerifyingPersonalKey by viewModel.isVerifyingPersonalKey.collectAsStateWithLifecycle()
    val personalKeyError by viewModel.personalKeyError.collectAsStateWithLifecycle()
    var showApiKeyGuide by remember { mutableStateOf(false) }

    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val incomingCheersState by viewModel.incomingCheersState.collectAsStateWithLifecycle()
    val postsState by viewModel.accountabilityPostsState.collectAsStateWithLifecycle()
    val leaderboardPulseState by viewModel.leaderboardPulseState.collectAsStateWithLifecycle()

    LaunchedEffect(actionError) {
        val msg = actionError
        if (msg != null) {
            if (PurposeAiService.isAppCheckOrKeyError(msg)) {
                val res = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = "Setup Key",
                    duration = SnackbarDuration.Long,
                )
                if (res == SnackbarResult.ActionPerformed) {
                    viewModel.clearPersonalKeyError()
                    showApiKeyGuide = true
                }
            } else {
                snackbarHostState.showSnackbar(msg)
            }
            viewModel.clearActionError()
        }
    }

    when (val state = dashboardState) {
        is UiState.Loading -> {
            var showSlowHint by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(9_000L)
                showSlowHint = true
            }
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                OrbitalAmbientBackground()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    CircularProgressIndicator(color = InkBlack, strokeWidth = 2.5.dp)
                    if (showSlowHint) {
                        Text(
                            text = "Taking a bit long to load your data. Check your internet connection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedInk,
                        )
                        androidx.compose.material3.TextButton(
                            onClick = { signOutUser(credentialManager, scope) }
                        ) {
                            Text("Back to Sign In", color = InkBlack)
                        }
                    }
                }
            }
        }
        is UiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                OrbitalAmbientBackground()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                    androidx.compose.material3.TextButton(
                        onClick = { signOutUser(credentialManager, scope) }
                    ) {
                        Text("Back to Sign In", color = InkBlack)
                    }
                }
            }
        }
        is UiState.Success -> {
            val data = state.data
            val profile = data.profile
            if (profile == null || !profile.onboardingDone) {
                OnboardingScreen(
                    initialName = initialDisplayName,
                    planPreviewState = planPreviewState,
                    generationStatus = generationStatus,
                    isSavingPlan = isBusyAction,
                    actionError = actionError,
                    hasPersonalKey = hasPersonalKey,
                    onOpenApiKeySetup = {
                        viewModel.clearPersonalKeyError()
                        showApiKeyGuide = true
                    },
                    onGeneratePlan = viewModel::generateOnboardingPlan,
                    onCommitPlan = viewModel::commitPlanAndEnterApp,
                )
            } else {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: PurposeTab.SANCTUARY.route

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp

                    Box(modifier = Modifier.fillMaxSize()) {
                        OrbitalAmbientBackground()

                        Scaffold(
                            containerColor = Color.Transparent,
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useRail) {
                                    NavigationRail(
                                        containerColor = SoftStone,
                                    ) {
                                        PurposeTab.entries.forEach { tab ->
                                            val selected = currentRoute == tab.route
                                            val label = stringResource(id = tab.labelRes)
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = {
                                                    navController.navigate(tab.route) {
                                                        popUpTo(navController.graph.findStartDestination().id) {
                                                            saveState = true
                                                        }
                                                        launchSingleTop = true
                                                        restoreState = true
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        painter = painterResource(id = tab.iconRes),
                                                        contentDescription = label,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                },
                                                label = { Text(label) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = PureWhite,
                                                    selectedTextColor = BurgundyMain,
                                                    indicatorColor = BurgundyMain,
                                                    unselectedIconColor = MutedInk,
                                                    unselectedTextColor = MutedInk,
                                                ),
                                                modifier = Modifier.testTag(tab.testTag),
                                            )
                                        }
                                    }
                                }

                                NavHost(
                                    navController = navController,
                                    startDestination = PurposeTab.SANCTUARY.route,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    composable(PurposeTab.SANCTUARY.route) {
                                        DashboardScreen(
                                            data = data,
                                            todayDateKey = viewModel.todayDateKey,
                                            dailyQuestGenState = dailyQuestGenState,
                                            generationStatus = generationStatus,
                                            isBusyAction = isBusyAction,
                                            hasPersonalKey = hasPersonalKey,
                                            onOpenApiKeySetup = {
                                                viewModel.clearPersonalKeyError()
                                                showApiKeyGuide = true
                                            },
                                            onEnsureTodayQuest = { viewModel.ensureTodayQuestGenerated(data) },
                                            onRegenerateQuest = {
                                                viewModel.generateTodayQuest(profile, data.phases, data.quests)
                                            },
                                            onCompleteHabit = { habit -> viewModel.completeHabit(habit, profile) },
                                            onCompleteQuest = { quest, note ->
                                                viewModel.completeDailyChallenge(quest, note, profile)
                                            },
                                            onSignOut = {
                                                signOutUser(credentialManager, scope)
                                            },
                                        )
                                    }
                                    composable(PurposeTab.ROADMAP.route) {
                                        RoadmapScreen(
                                            data = data,
                                            todayDateKey = viewModel.todayDateKey,
                                        )
                                    }
                                    composable(PurposeTab.WELLNESS.route) {
                                        WeightCaloriesScreen(
                                            profile = profile,
                                            foodLogs = data.foodLogs,
                                            todayDateKey = viewModel.todayDateKey,
                                            isBusyAction = isBusyAction,
                                            isAnalyzingFood = isAnalyzingFood,
                                            foodStatus = foodStatus,
                                            hasPersonalKey = hasPersonalKey,
                                            onOpenApiKeySetup = {
                                                viewModel.clearPersonalKeyError()
                                                showApiKeyGuide = true
                                            },
                                            onLogFood = viewModel::logFoodItem,
                                            onDeleteFoodLog = viewModel::deleteFoodLog,
                                            onQuickLogWeight = { newKg ->
                                                viewModel.quickLogWeight(profile, newKg)
                                            },
                                            onUpdateBodyProfile = viewModel::updateBodyProfile,
                                        )
                                    }
                                    composable(PurposeTab.ARENA.route) {
                                        ArenaScreen(
                                            data = data,
                                            todayDateKey = viewModel.todayDateKey,
                                        )
                                    }
                                    composable(PurposeTab.COMMUNITY.route) {
                                        CommunityScreen(
                                            profile = profile,
                                            leaderboardState = leaderboardState,
                                            cheersState = incomingCheersState,
                                            postsState = postsState,
                                            pulseState = leaderboardPulseState,
                                            isBusyAction = isBusyAction,
                                            onRefreshPulse = { entries ->
                                                viewModel.refreshLeaderboardPulse(profile, entries)
                                            },
                                            onSendCheer = { entry -> viewModel.sendCheer(entry, profile) },
                                            onPostCheckIn = { msg -> viewModel.postAccountabilityCheckIn(profile, msg) },
                                        )
                                    }
                                }
                            }
                        }

                        // Screen-2 inspired floating black pill bottom navigation bar
                        if (!useRail) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                FloatingBlackNavBar(
                                    currentRoute = currentRoute,
                                    onSelectTab = { tab ->
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (unlockedBadge != null) {
        BadgeUnlockedDialog(
            badge = unlockedBadge!!,
            onDismiss = viewModel::dismissUnlockedBadge,
        )
    }

    if (showApiKeyGuide) {
        ApiKeyGuideSheet(
            hasSavedKey = hasPersonalKey,
            maskedKeyPreview = maskedKeyPreview,
            isVerifying = isVerifyingPersonalKey,
            errorMessage = personalKeyError,
            onSaveKey = { rawKey ->
                viewModel.saveAndVerifyPersonalKey(rawKey) {
                    showApiKeyGuide = false
                    val currentSuccess = (dashboardState as? UiState.Success)?.data
                    val currentProfile = currentSuccess?.profile
                    if (currentSuccess != null && currentProfile != null && currentProfile.onboardingDone) {
                        val todayMissing = currentSuccess.quests.none { it.dateKey == viewModel.todayDateKey }
                        if (todayMissing) {
                            viewModel.generateTodayQuest(
                                currentProfile,
                                currentSuccess.phases,
                                currentSuccess.quests,
                            )
                        }
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar("Personal AI key connected!")
                    }
                }
            },
            onRemoveKey = {
                viewModel.removePersonalKey()
                scope.launch {
                    snackbarHostState.showSnackbar("Saved personal key removed.")
                }
            },
            onDismiss = {
                viewModel.clearPersonalKeyError()
                showApiKeyGuide = false
            },
        )
    }
}

@Composable
private fun FloatingBlackNavBar(
    currentRoute: String,
    onSelectTab: (PurposeTab) -> Unit,
) {
    Surface(
        color = InkBlack,
        shape = RoundedCornerShape(32.dp),
        shadowElevation = 10.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PurposeTab.entries.forEach { tab ->
                val selected = currentRoute == tab.route
                val label = stringResource(id = tab.labelRes)
                Column(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag(tab.testTag),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        painter = painterResource(id = tab.iconRes),
                        contentDescription = label,
                        tint = if (selected) PureWhite else PureWhite.copy(alpha = 0.48f),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(if (selected) 16.dp else 4.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(if (selected) PureWhite else Color.Transparent)
                    )
                }
            }
        }
    }
}
