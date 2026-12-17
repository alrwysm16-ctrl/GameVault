package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ai.configureAppCheck
import com.example.data.local.GameSourceType
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.MainTab
import com.example.ui.components.VaultBackground
import com.example.ui.components.VaultBottomNavBar
import com.example.ui.components.VaultNavigationRail
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.AddEditGameScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.GameDetailScreen
import com.example.ui.screens.InAppGamePlayerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ListsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.ShareStudioScreen
import com.example.ui.screens.SplashVaultScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.GameVaultTheme
import com.example.ui.theme.LocalGameVaultPalette
import com.example.ui.viewmodel.GameVaultViewModel

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // تهيئة Firebase App Check أولاً قبل أي استخدام لخدمات Firebase AI أو Firestore
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val viewModel: GameVaultViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val confettiCount by viewModel.confettiTrigger.collectAsStateWithLifecycle()

            var showSplash by rememberSaveable { mutableStateOf(true) }
            var pinUnlocked by rememberSaveable { mutableStateOf(false) }
            var activeConfettiKey by remember { mutableIntStateOf(0) }
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(confettiCount) {
                if (confettiCount > 0) {
                    activeConfettiKey = confettiCount
                }
            }

            LaunchedEffect(Unit) {
                viewModel.toastMessage.collect { msg ->
                    snackbarHostState.showSnackbar(msg)
                }
            }

            GameVaultTheme(
                language = uiState.prefs.language,
                accent = uiState.prefs.accent
            ) {
                val palette = LocalGameVaultPalette.current

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        showSplash -> {
                            SplashVaultScreen(onFinished = { showSplash = false })
                        }

                        uiState.isLoading -> {
                            VaultBackground {}
                        }

                        uiState.prefs.pinCode.isNotEmpty() && !pinUnlocked -> {
                            PinLockScreen(
                                expectedPin = uiState.prefs.pinCode,
                                biometricEnabled = uiState.prefs.biometricEnabled,
                                onUnlocked = { pinUnlocked = true }
                            )
                        }

                        !uiState.prefs.onboardingDone -> {
                            OnboardingScreen(
                                onComplete = { name, title, avatarId, avatarUri, loadDemo ->
                                    viewModel.completeOnboarding(name, title, avatarId, avatarUri)
                                    if (loadDemo) {
                                        viewModel.loadSampleData()
                                    }
                                }
                            )
                        }

                        else -> {
                            GameVaultAppShell(
                                viewModel = viewModel,
                                onResetPinGate = { pinUnlocked = true }
                            )
                        }
                    }

                    ConfettiOverlay(
                        triggerKey = activeConfettiKey,
                        onFinished = { activeConfettiKey = 0 }
                    )

                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 92.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            shape = RoundedCornerShape(16.dp),
                            containerColor = palette.surfaceElevated,
                            contentColor = palette.textPrimary,
                            actionColor = palette.accentPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameVaultAppShell(
    viewModel: GameVaultViewModel,
    onResetPinGate: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: MainTab.LIBRARY.route

    val topLevelRoutes = setOf(
        MainTab.LIBRARY.route,
        MainTab.STATS.route,
        MainTab.ACHIEVEMENTS.route,
        MainTab.ASSISTANT.route
    )
    val showTopLevelNav = currentRoute in topLevelRoutes

    fun navigateTopTab(tab: MainTab) {
        if (tab == MainTab.ADD) {
            navController.navigate("add_game") {
                launchSingleTop = true
            }
        } else {
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun playGameSmart(gameId: String) {
        val g = uiState.games.firstOrNull { it.id == gameId }
        val srcType = GameSourceType.fromKey(g?.sourceType)
        val src = g?.sourceValue?.trim().orEmpty()
        val playableInWebView = srcType == GameSourceType.LINK ||
            src.startsWith("builtin://") ||
            src.endsWith(".html", ignoreCase = true) ||
            src.endsWith(".htm", ignoreCase = true)
        if (playableInWebView) {
            navController.navigate("player/$gameId")
        } else {
            navController.navigate("game_detail/$gameId")
        }
    }

    VaultBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen && showTopLevelNav) {
                    VaultNavigationRail(
                        currentRoute = currentRoute,
                        onSelectTab = ::navigateTopTab
                    )
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = MainTab.LIBRARY.route,
                        enterTransition = { fadeIn(tween(220)) },
                        exitTransition = { fadeOut(tween(180)) },
                        popEnterTransition = { fadeIn(tween(220)) },
                        popExitTransition = { fadeOut(tween(180)) }
                    ) {
                        composable(MainTab.LIBRARY.route) {
                            LibraryScreen(
                                uiState = uiState,
                                onOpenGame = { id -> navController.navigate("game_detail/$id") },
                                onAddGame = { navController.navigate("add_game") },
                                onOpenLists = { navController.navigate("lists") },
                                onOpenDailyChallenge = { navController.navigate("daily_challenge") },
                                onOpenShareStudio = { navController.navigate("share_studio") },
                                onOpenProfileSettings = { navController.navigate("profile_settings") },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onDeleteGames = { viewModel.deleteGames(it) },
                                onMoveGamesToList = { lid, ids -> viewModel.moveGamesToList(lid, ids) },
                                onAddTagToGames = { ids, tag -> viewModel.addTagToGames(ids, tag) },
                                onSetViewMode = { isList, cols -> viewModel.setLibraryViewMode(isList, cols) },
                                onLoadSampleData = { viewModel.loadSampleData() },
                                onOpenActivePlayer = {
                                    uiState.activeTimer.gameId?.let { gid -> navController.navigate("player/$gid") }
                                },
                                onStopActiveSession = { viewModel.stopAndSavePlaySession() }
                            )
                        }

                        composable(MainTab.STATS.route) {
                            StatsScreen(
                                uiState = uiState,
                                onRefreshAiSummary = { viewModel.refreshWeeklySummary() },
                                onUpdateWeeklyGoal = { viewModel.setWeeklyGoal(it) },
                                onOpenGame = { id -> navController.navigate("game_detail/$id") }
                            )
                        }

                        composable(MainTab.ACHIEVEMENTS.route) {
                            AchievementsScreen(
                                uiState = uiState,
                                onOpenDailyChallenge = { navController.navigate("daily_challenge") }
                            )
                        }

                        composable(MainTab.ASSISTANT.route) {
                            AiAssistantScreen(
                                uiState = uiState,
                                onSendMessage = { viewModel.sendAssistantMessage(it) },
                                onClearChat = { viewModel.clearChat() },
                                onPlayGame = { gid -> playGameSmart(gid) }
                            )
                        }

                        composable(
                            route = "add_game?gameId={gameId}",
                            arguments = listOf(
                                navArgument("gameId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val gid = entry.arguments?.getString("gameId")
                            val existing = gid?.let { id -> uiState.games.firstOrNull { it.id == id } }
                            AddEditGameScreen(
                                existingGame = existing,
                                existingGames = uiState.games,
                                aiState = uiState.aiAutoFillState,
                                autoFillFlow = viewModel.autoFillResult,
                                onAutoFillClick = { q -> viewModel.autoFillWithAi(q) },
                                onSave = { game ->
                                    viewModel.upsertGame(game) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "game_detail/{gameId}",
                            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                        ) { entry ->
                            val gid = entry.arguments?.getString("gameId").orEmpty()
                            val game = uiState.games.firstOrNull { it.id == gid }
                            GameDetailScreen(
                                game = game,
                                sessions = uiState.sessions,
                                lists = uiState.lists,
                                listCrossRefs = uiState.listCrossRefs,
                                badges = uiState.badges,
                                activeTimer = uiState.activeTimer,
                                onBack = { navController.popBackStack() },
                                onPlayInApp = { g -> navController.navigate("player/${g.id}") },
                                onStartExternalTimer = { g -> viewModel.startPlaySession(g) },
                                onStopActiveSession = { viewModel.stopAndSavePlaySession() },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onSaveNotes = { g, notes -> viewModel.updateGameNotes(g, notes) },
                                onEdit = { g -> navController.navigate("add_game?gameId=${g.id}") },
                                onDelete = { g ->
                                    viewModel.deleteGames(listOf(g.id))
                                    navController.popBackStack()
                                },
                                onShareGame = { g -> navController.navigate("share_studio?gameId=${g.id}") },
                                onToggleList = { lid, gId, inList -> viewModel.toggleGameInList(lid, gId, inList) },
                                onNotifyError = { msg -> viewModel.emitToast(msg) }
                            )
                        }

                        composable(
                            route = "player/{gameId}",
                            arguments = listOf(navArgument("gameId") { type = NavType.StringType })
                        ) { entry ->
                            val gid = entry.arguments?.getString("gameId").orEmpty()
                            val game = uiState.games.firstOrNull { it.id == gid }
                            InAppGamePlayerScreen(
                                game = game,
                                timerState = uiState.activeTimer,
                                onStartTimer = { viewModel.startPlaySession(it) },
                                onPauseTimer = { viewModel.pausePlaySession() },
                                onResumeTimer = { viewModel.resumePlaySession() },
                                onStopAndExit = {
                                    viewModel.stopAndSavePlaySession()
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("lists") {
                            ListsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onOpenGame = { gid -> navController.navigate("game_detail/$gid") },
                                onCreateList = { name, colorHex, iconKey ->
                                    viewModel.createCustomList(name, colorHex, iconKey)
                                },
                                onDeleteCustomList = { lid -> viewModel.deleteCustomList(lid) },
                                onReorderLists = { viewModel.reorderLists(it) }
                            )
                        }

                        composable("daily_challenge") {
                            DailyChallengeScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onPlayGame = { gid -> playGameSmart(gid) },
                                onSwapChallenge = { viewModel.swapDailyChallenge() },
                                onToggleReminder = { enabled, hr, min ->
                                    viewModel.setReminderSettings(enabled, hr, min)
                                }
                            )
                        }

                        composable(
                            route = "share_studio?gameId={gameId}",
                            arguments = listOf(
                                navArgument("gameId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val gid = entry.arguments?.getString("gameId")
                            ShareStudioScreen(
                                uiState = uiState,
                                initialGameId = gid,
                                onBack = { navController.popBackStack() },
                                onNotify = { viewModel.emitToast(it) }
                            )
                        }

                        composable("profile_settings") {
                            ProfileSettingsScreen(
                                uiState = uiState,
                                onBack = { navController.popBackStack() },
                                onUpdateProfile = { name, title, avId, avUri, badges ->
                                    viewModel.updateProfile(name, title, avId, avUri, badges)
                                },
                                onChangeLanguage = { viewModel.setLanguage(it) },
                                onChangeAccent = { viewModel.setAccent(it) },
                                onBuildExportJson = { viewModel.buildExportJson() },
                                onImportBackupJson = { viewModel.importBackupJson(it) },
                                onSyncUpCloud = { viewModel.syncUpToCloud() },
                                onRestoreCloud = { viewModel.restoreFromCloud() },
                                onChangeFeedback = { haptics, sounds ->
                                    viewModel.setFeedbackSettings(haptics, sounds)
                                },
                                onSetSecurityLock = { pin, bio ->
                                    onResetPinGate()
                                    viewModel.setSecurityLock(pin, bio)
                                },
                                onLoadSampleData = { viewModel.loadSampleData() },
                                onClearSampleData = { viewModel.clearSampleData() },
                                onWipeAllData = { viewModel.wipeAllData() },
                                onNotify = { viewModel.emitToast(it) }
                            )
                        }
                    }

                    // شريط التنقل السفلي العائم للهواتف والأجهزة العمودية
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isWideScreen && showTopLevelNav,
                        enter = slideInVertically { it } + fadeIn(tween(220)),
                        exit = slideOutVertically { it } + fadeOut(tween(180)),
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        VaultBottomNavBar(
                            currentRoute = currentRoute,
                            onSelectTab = ::navigateTopTab
                        )
                    }
                }
            }
        }
    }
}
