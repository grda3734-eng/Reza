package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.audio.HapticManager
import com.example.audio.HorrorAudioEngine
import com.example.audio.VoiceNarrationManager
import com.example.data.ProgressRepository
import com.example.data.SettingsRepository
import com.example.story.StoryScript

const val ROUTE_HOME = "home"
const val ROUTE_CHAPTERS = "chapters"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_CUTSCENE = "cutscene/{chapter}/{epilogue}"
const val ROUTE_GAME = "game/{chapter}"

@Composable
fun AppNavigation() {
    val audioEngine = remember { HorrorAudioEngine() }
    val navController = rememberNavController()

    val viewModel: AshveilViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                AshveilViewModel(
                    progressRepository = ProgressRepository(app),
                    settingsRepository = SettingsRepository(app),
                    audioEngine = audioEngine,
                    voiceManager = VoiceNarrationManager(app),
                    hapticManager = HapticManager(app)
                )
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            viewModel.voiceManager.shutdown()
            audioEngine.stop()
        }
    }

    NavHost(
        navController = navController,
        startDestination = ROUTE_HOME
    ) {
        composable(ROUTE_HOME) {
            HomeScreen(
                viewModel = viewModel,
                onContinueChapter = { ch ->
                    val story = StoryScript.getChapter(ch)
                    if (story.hasCutscene) {
                        navController.navigate("cutscene/$ch/false")
                    } else {
                        navController.navigate("game/$ch")
                    }
                },
                onOpenChapters = { navController.navigate(ROUTE_CHAPTERS) },
                onOpenSettings = { navController.navigate(ROUTE_SETTINGS) }
            )
        }

        composable(ROUTE_CHAPTERS) {
            ChaptersScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onPlayChapter = { ch, playCutscene ->
                    if (playCutscene) {
                        navController.navigate("cutscene/$ch/false")
                    } else {
                        navController.navigate("game/$ch")
                    }
                }
            )
        }

        composable(ROUTE_SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = ROUTE_CUTSCENE,
            arguments = listOf(
                navArgument("chapter") { type = NavType.IntType },
                navArgument("epilogue") { type = NavType.BoolType }
            )
        ) { entry ->
            val ch = entry.arguments?.getInt("chapter") ?: 1
            val isEpilogue = entry.arguments?.getBoolean("epilogue") ?: false
            StoryCutsceneScreen(
                chapterNumber = ch,
                isEpilogue = isEpilogue,
                viewModel = viewModel,
                onFinished = {
                    if (isEpilogue) {
                        navController.navigate(ROUTE_HOME) {
                            popUpTo(ROUTE_HOME) { inclusive = true }
                        }
                    } else {
                        navController.navigate("game/$ch") {
                            popUpTo("cutscene/$ch/false") { inclusive = true }
                        }
                    }
                }
            )
        }

        composable(
            route = ROUTE_GAME,
            arguments = listOf(
                navArgument("chapter") { type = NavType.IntType }
            )
        ) { entry ->
            val ch = entry.arguments?.getInt("chapter") ?: 1
            GameScreen(
                chapterNumber = ch,
                viewModel = viewModel,
                onExitToHome = {
                    navController.navigate(ROUTE_HOME) {
                        popUpTo(ROUTE_HOME) { inclusive = true }
                    }
                },
                onAdvanceToChapter = { nextCh, playCutscene ->
                    val route = if (playCutscene) "cutscene/$nextCh/false" else "game/$nextCh"
                    navController.navigate(route) {
                        popUpTo(ROUTE_HOME)
                    }
                },
                onChapter20Epilogue = {
                    navController.navigate("cutscene/20/true") {
                        popUpTo(ROUTE_HOME)
                    }
                }
            )
        }
    }
}
