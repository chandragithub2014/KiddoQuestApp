package com.kidslearningadventure.app.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kidslearningadventure.app.MainAppViewModel
import com.kidslearningadventure.domain.model.LevelEvaluationResult
import com.kidslearningadventure.feature.adventure.AdventureMapScreen
import com.kidslearningadventure.feature.adventure.CommonLevelResultRoute
import com.kidslearningadventure.feature.arcade.BalloonShootingScreen
import com.kidslearningadventure.feature.arcade.TargetShootingScreen
import com.kidslearningadventure.feature.coloring.ColoringAdventureScreen
import com.kidslearningadventure.feature.education.CountingScreen
import com.kidslearningadventure.feature.education.MissingNumberScreen
import com.kidslearningadventure.feature.education.NumberComparisonScreen
import com.kidslearningadventure.feature.education.NumberSequenceScreen
import com.kidslearningadventure.feature.education.SightWordsScreen
import com.kidslearningadventure.feature.education.SpellingScreen
import com.kidslearningadventure.feature.home.HomeScreen
import com.kidslearningadventure.feature.home.SplashScreen
import com.kidslearningadventure.feature.parental.ParentDashboardScreen
import com.kidslearningadventure.feature.parental.PlaytimeBreakScreen
import com.kidslearningadventure.feature.puzzle.ColorBlockMatchingScreen
import com.kidslearningadventure.feature.racing.BikeRacingScreen
import com.kidslearningadventure.feature.racing.CarRacingScreen
import com.kidslearningadventure.feature.rewards.RewardsScreen
import kotlinx.coroutines.delay

object AppRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val LEVEL_MAP = "level_map"
    const val REWARDS = "rewards"
    const val PARENT_SETTINGS = "parent_settings"
    const val LEVEL_PLAY_PATTERN = "level/{levelNumber}"
    const val COLORING_REPLAY_PATTERN = "coloring/{sceneId}"
    const val LEVEL_RESULT_PATTERN =
        "level_result/{levelNumber}/{passed}/{score}/{maxScore}/{stars}/{unlockedNext}/{finishPosition}/{isGrandComplete}"

    fun levelPlay(levelNumber: Int): String = "level/$levelNumber"

    fun coloringReplay(sceneId: String): String = "coloring/$sceneId"

    fun levelResult(result: LevelEvaluationResult): String {
        val nextArg = result.unlockedNextLevelNumber ?: -1
        val posArg = result.finishPosition ?: -1
        return "level_result/${result.levelNumber}/${result.passed}/${result.score}/" +
            "${result.maxScore}/${result.starsAwarded}/$nextArg/$posArg/${result.isGrandAdventureComplete}"
    }
}

@Composable
fun AdventureNavHost(
    navController: NavHostController = rememberNavController(),
    mainAppViewModel: MainAppViewModel = hiltViewModel(),
) {
    val settings by mainAppViewModel.settings.collectAsStateWithLifecycle()
    val overview by mainAppViewModel.overview.collectAsStateWithLifecycle()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val lifecycleOwner = LocalLifecycleOwner.current

    val isPlayScreen = currentRoute == AppRoutes.LEVEL_PLAY_PATTERN ||
        currentRoute == AppRoutes.COLORING_REPLAY_PATTERN
    val isExemptFromLimit = currentRoute == null ||
        currentRoute == AppRoutes.SPLASH ||
        currentRoute == AppRoutes.PARENT_SETTINGS

    // Track elapsed seconds inside an active level locally to avoid double-counting
    // with LevelManager.submitAttempt(), while still enforcing the daily limit live.
    var liveInLevelSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isPlayScreen) {
        if (!isPlayScreen) {
            liveInLevelSeconds = 0L
        }
    }

    val effectiveTodaySeconds = settings.todayPlaytimeSeconds + if (isPlayScreen) liveInLevelSeconds else 0L
    val isLimitReachedNow = settings.isDailyLimitEnabled &&
        effectiveTodaySeconds >= settings.dailyPlaytimeLimitSeconds

    // Record active foreground time on child-facing screens while app is resumed.
    LaunchedEffect(lifecycleOwner, currentRoute, isLimitReachedNow) {
        if (isExemptFromLimit || isLimitReachedNow) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(15_000L)
                if (isPlayScreen) {
                    liveInLevelSeconds += 15L
                } else {
                    mainAppViewModel.recordForegroundPlaytime(15L)
                }
            }
        }
    }

    val navigateToLevelIfAllowed: (Int) -> Unit = { levelNumber ->
        val currentOverview = overview
        val allowed = if (currentOverview == null) {
            levelNumber == 1
        } else {
            val allCompleted = currentOverview.totalLevelsCount > 0 &&
                currentOverview.completedLevelsCount >= currentOverview.totalLevelsCount
            if (allCompleted) {
                levelNumber in 1..currentOverview.totalLevelsCount
            } else {
                levelNumber in 1..currentOverview.currentPlayableLevel
            }
        }
        if (allowed) {
            navController.navigate(AppRoutes.levelPlay(levelNumber))
        }
    }

    val navigateToResult: (LevelEvaluationResult) -> Unit = { evaluation ->
        navController.navigate(AppRoutes.levelResult(evaluation)) {
            popUpTo(AppRoutes.LEVEL_PLAY_PATTERN) { inclusive = true }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = AppRoutes.SPLASH,
        ) {
            composable(AppRoutes.SPLASH) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(AppRoutes.HOME) {
                            popUpTo(AppRoutes.SPLASH) { inclusive = true }
                        }
                    },
                )
            }

            composable(AppRoutes.HOME) {
                HomeScreen(
                    onStartAdventure = navigateToLevelIfAllowed,
                    onContinueAdventure = navigateToLevelIfAllowed,
                    onOpenLevelMap = {
                        navController.navigate(AppRoutes.LEVEL_MAP)
                    },
                    onOpenRewards = {
                        navController.navigate(AppRoutes.REWARDS)
                    },
                    onOpenParentSettings = {
                        navController.navigate(AppRoutes.PARENT_SETTINGS)
                    },
                )
            }

            composable(AppRoutes.LEVEL_MAP) {
                AdventureMapScreen(
                    onBack = { navController.popBackStack() },
                    onOpenLevel = navigateToLevelIfAllowed,
                )
            }

            composable(
                route = AppRoutes.LEVEL_PLAY_PATTERN,
                arguments = listOf(navArgument("levelNumber") { type = NavType.IntType }),
            ) { entry ->
                val levelNumber = entry.arguments?.getInt("levelNumber") ?: 1
                val onBack: () -> Unit = { navController.popBackStack() }

                when (levelNumber) {
                    1 -> TargetShootingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    2 -> MissingNumberScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    3 -> ColorBlockMatchingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    4 -> NumberComparisonScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    5 -> CarRacingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    6 -> CountingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    7 -> BalloonShootingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    8 -> SpellingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    9 -> BikeRacingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    10 -> SightWordsScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    11 -> ColoringAdventureScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    12 -> NumberSequenceScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                    else -> TargetShootingScreen(
                        onBack = onBack,
                        onCompleted = navigateToResult,
                    )
                }
            }

            composable(
                route = AppRoutes.COLORING_REPLAY_PATTERN,
                arguments = listOf(navArgument("sceneId") { type = NavType.StringType }),
            ) { entry ->
                val sceneId = entry.arguments?.getString("sceneId")
                ColoringAdventureScreen(
                    initialSceneId = sceneId,
                    onBack = { navController.popBackStack() },
                    onCompleted = { evaluation ->
                        navController.navigate(AppRoutes.levelResult(evaluation)) {
                            popUpTo(AppRoutes.COLORING_REPLAY_PATTERN) { inclusive = true }
                        }
                    },
                )
            }

            composable(
                route = AppRoutes.LEVEL_RESULT_PATTERN,
                arguments = listOf(
                    navArgument("levelNumber") { type = NavType.IntType },
                    navArgument("passed") { type = NavType.BoolType },
                    navArgument("score") { type = NavType.IntType },
                    navArgument("maxScore") { type = NavType.IntType },
                    navArgument("stars") { type = NavType.IntType },
                    navArgument("unlockedNext") { type = NavType.IntType },
                    navArgument("finishPosition") { type = NavType.IntType },
                    navArgument("isGrandComplete") { type = NavType.BoolType },
                ),
            ) { entry ->
                val args = entry.arguments
                val levelNumber = args?.getInt("levelNumber") ?: 1
                val passed = args?.getBoolean("passed") ?: false
                val score = args?.getInt("score") ?: 0
                val maxScore = args?.getInt("maxScore") ?: 0
                val stars = args?.getInt("stars") ?: 0
                val unlockedNextRaw = args?.getInt("unlockedNext") ?: -1
                val finishPositionRaw = args?.getInt("finishPosition") ?: -1
                val isGrandComplete = args?.getBoolean("isGrandComplete") ?: false

                CommonLevelResultRoute(
                    levelNumber = levelNumber,
                    passed = passed,
                    score = score,
                    maxScore = maxScore,
                    starsAwarded = stars,
                    unlockedNextLevelNumber = unlockedNextRaw.takeIf { it > 0 },
                    finishPosition = finishPositionRaw.takeIf { it > 0 },
                    isGrandAdventureComplete = isGrandComplete,
                    onNextLevel = { nextLevel ->
                        navController.navigate(AppRoutes.levelPlay(nextLevel)) {
                            popUpTo(AppRoutes.LEVEL_MAP) { inclusive = false }
                        }
                    },
                    onRetry = {
                        navController.navigate(AppRoutes.levelPlay(levelNumber)) {
                            popUpTo(AppRoutes.LEVEL_MAP) { inclusive = false }
                        }
                    },
                    onBackToMap = {
                        navController.navigate(AppRoutes.LEVEL_MAP) {
                            popUpTo(AppRoutes.HOME) { inclusive = false }
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(AppRoutes.REWARDS) {
                RewardsScreen(
                    onBack = { navController.popBackStack() },
                    onPlayLevel = navigateToLevelIfAllowed,
                    onReplayArtwork = { sceneId ->
                        navController.navigate(AppRoutes.coloringReplay(sceneId))
                    },
                )
            }

            composable(AppRoutes.PARENT_SETTINGS) {
                ParentDashboardScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }

        if (isLimitReachedNow && !isExemptFromLimit) {
            PlaytimeBreakScreen(
                dailyLimitMinutes = settings.dailyPlaytimeLimitMinutes,
                onOpenParentSettings = {
                    navController.navigate(AppRoutes.PARENT_SETTINGS) {
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}
