package com.example.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.GameType
import com.example.ui.screens.CustomQuestionsScreen
import com.example.ui.screens.GuessTheWordScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PlayerSetupScreen
import com.example.ui.screens.PremiumPacksScreen
import com.example.ui.screens.ScoreboardScreen
import com.example.ui.screens.SecretIdentityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShareScoreScreen
import com.example.ui.screens.SplashAndOnboardingScreen
import com.example.ui.screens.TruthOrDareScreen
import com.example.ui.screens.WhoKnowsBestScreen
import com.example.ui.screens.WouldYouRatherScreen

object PassPlayRoutes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val SETUP = "setup"
    const val GUESS = "game_guess"
    const val TOD = "game_tod"
    const val WKWB = "game_wkwb"
    const val SECRET = "game_secret"
    const val WYR = "game_wyr"
    const val CUSTOM = "custom_questions"
    const val SCOREBOARD = "scoreboard"
    const val PACKS = "premium_packs"
    const val SHARE = "share_score"
    const val SETTINGS = "settings"

    fun routeForGame(gameType: GameType): String = when (gameType) {
        GameType.GUESS_WORD -> GUESS
        GameType.TRUTH_OR_DARE -> TOD
        GameType.WHO_KNOWS_BEST -> WKWB
        GameType.SECRET_IDENTITY -> SECRET
        GameType.WOULD_YOU_RATHER -> WYR
        GameType.CUSTOM_QUESTIONS -> CUSTOM
    }
}

@Composable
fun PassPlayNavGraph(
    viewModel: PassPlayViewModel,
    onLanguageChanged: (String) -> Unit,
    navController: NavHostController = rememberNavController()
) {
    fun navigateToHomeClearStack() {
        navController.navigate(PassPlayRoutes.HOME) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = PassPlayRoutes.SPLASH
    ) {
        composable(PassPlayRoutes.SPLASH) {
            SplashAndOnboardingScreen(
                viewModel = viewModel,
                onEnterHome = { navigateToHomeClearStack() }
            )
        }

        composable(PassPlayRoutes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onSelectGame = { navController.navigate(PassPlayRoutes.SETUP) },
                onOpenCustomQuestions = { navController.navigate(PassPlayRoutes.CUSTOM) },
                onOpenScoreboard = { navController.navigate(PassPlayRoutes.SCOREBOARD) },
                onOpenPremiumPacks = { navController.navigate(PassPlayRoutes.PACKS) },
                onOpenSettings = { navController.navigate(PassPlayRoutes.SETTINGS) }
            )
        }

        composable(PassPlayRoutes.SETUP) {
            PlayerSetupScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onOpenPacks = { navController.navigate(PassPlayRoutes.PACKS) },
                onLaunchGame = { gameType ->
                    navController.navigate(PassPlayRoutes.routeForGame(gameType)) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(PassPlayRoutes.GUESS) {
            GuessTheWordScreen(
                viewModel = viewModel,
                onExitHome = { navigateToHomeClearStack() },
                onFinishToScoreboard = {
                    navController.navigate(PassPlayRoutes.SCOREBOARD) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(PassPlayRoutes.TOD) {
            TruthOrDareScreen(
                viewModel = viewModel,
                onExitHome = { navigateToHomeClearStack() },
                onFinishToScoreboard = {
                    navController.navigate(PassPlayRoutes.SCOREBOARD) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(PassPlayRoutes.WKWB) {
            WhoKnowsBestScreen(
                viewModel = viewModel,
                onExitHome = { navigateToHomeClearStack() },
                onFinishToScoreboard = {
                    navController.navigate(PassPlayRoutes.SCOREBOARD) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(PassPlayRoutes.SECRET) {
            SecretIdentityScreen(
                viewModel = viewModel,
                onExitHome = { navigateToHomeClearStack() },
                onFinishToScoreboard = {
                    navController.navigate(PassPlayRoutes.SCOREBOARD) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(PassPlayRoutes.WYR) {
            WouldYouRatherScreen(
                viewModel = viewModel,
                onExitHome = { navigateToHomeClearStack() },
                onFinishToScoreboard = {
                    navController.navigate(PassPlayRoutes.SCOREBOARD) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                }
            )
        }

        composable(PassPlayRoutes.CUSTOM) {
            CustomQuestionsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(PassPlayRoutes.SCOREBOARD) {
            ScoreboardScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onPlayAgain = {
                    navController.navigate(PassPlayRoutes.SETUP) {
                        popUpTo(PassPlayRoutes.HOME) { inclusive = false }
                    }
                },
                onShareScore = { navController.navigate(PassPlayRoutes.SHARE) },
                onGoHome = { navigateToHomeClearStack() }
            )
        }

        composable(PassPlayRoutes.PACKS) {
            PremiumPacksScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(PassPlayRoutes.SHARE) {
            ShareScoreScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(PassPlayRoutes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onLanguageChanged = onLanguageChanged,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
