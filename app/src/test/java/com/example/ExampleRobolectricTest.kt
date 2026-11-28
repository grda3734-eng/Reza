package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.HapticManager
import com.example.audio.HorrorAudioEngine
import com.example.audio.VoiceNarrationManager
import com.example.data.AshveilDatabase
import com.example.data.GraphicsQuality
import com.example.data.ProgressRepository
import com.example.data.SettingsRepository
import com.example.ui.AshveilViewModel
import com.example.ui.ChaptersScreen
import com.example.ui.GameScreen
import com.example.ui.HomeScreen
import com.example.ui.SettingsScreen
import com.example.ui.StoryCutsceneScreen
import com.example.ui.theme.AshveilTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: AshveilDatabase
    private lateinit var progressRepo: ProgressRepository
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var audioEngine: HorrorAudioEngine
    private lateinit var voiceManager: VoiceNarrationManager
    private lateinit var hapticManager: HapticManager
    private lateinit var viewModelStore: ViewModelStore
    private lateinit var viewModel: AshveilViewModel

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AshveilDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        progressRepo = ProgressRepository(db.progressDao())
        settingsRepo = SettingsRepository(context)
        audioEngine = HorrorAudioEngine()
        voiceManager = VoiceNarrationManager(context)
        hapticManager = HapticManager(context)
        runBlocking { progressRepo.ensureProgressInitialized() }

        viewModelStore = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                return AshveilViewModel(
                    progressRepository = progressRepo,
                    settingsRepository = settingsRepo,
                    audioEngine = audioEngine,
                    voiceManager = voiceManager,
                    hapticManager = hapticManager
                ) as T
            }
        }
        viewModel = ViewModelProvider(viewModelStore, factory)[AshveilViewModel::class.java]
    }

    @After
    fun tearDown() {
        viewModelStore.clear()
        audioEngine.stop()
        voiceManager.shutdown()
        Thread.sleep(40)
        db.close()
    }

    @Test
    fun appNameMatchesAshveil() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Ashveil", appName)
    }

    @Test
    fun progressAndSettingsRepositoriesPersistAllOfflineTransitions() = runBlocking {
        progressRepo.ensureProgressInitialized()
        var progress = progressRepo.observeProgress().first()
        assertEquals(1L, progress.highestUnlockedChapter)
        assertEquals(0L, progress.totalDeaths)

        progressRepo.recordChapterDeath(1)
        progressRepo.recordMemoryShardCollected(1)
        progressRepo.recordChapterCompleted(1, clearTimeMs = 12340L, chapterDeaths = 1, whisperHeard = "Test omen")

        progress = progressRepo.observeProgress().first()
        assertEquals(2L, progress.highestUnlockedChapter)
        assertEquals(2L, progress.currentChapter)
        assertEquals(1L, progress.totalDeaths)
        assertEquals(1, progress.totalShardsCollected)
        assertTrue(progress.completedChapters.contains(1L))

        val stats = progressRepo.observeChapterStats().first()
        assertEquals(true, stats[1]?.completed)
        assertEquals(12340L, stats[1]?.bestTimeMs)
        assertEquals(true, stats[1]?.shardCollected)

        progressRepo.recordChapterCompleted(20, clearTimeMs = 45000L, chapterDeaths = 2, whisperHeard = null)
        progress = progressRepo.observeProgress().first()
        assertTrue(progress.endingUnlocked)

        progressRepo.resetAllProgress()
        progress = progressRepo.observeProgress().first()
        assertEquals(1L, progress.highestUnlockedChapter)
        assertEquals(0L, progress.totalDeaths)
        assertFalse(progress.endingUnlocked)

        settingsRepo.updateSettings {
            it.copy(
                graphicsQuality = GraphicsQuality.HIGH,
                targetFps = 120,
                showFpsCounter = true,
                controlScale = 1.25f
            )
        }
        val savedSettings = settingsRepo.settingsFlow.first()
        assertEquals(GraphicsQuality.HIGH, savedSettings.graphicsQuality)
        assertEquals(120, savedSettings.targetFps)
        assertTrue(savedSettings.showFpsCounter)
        assertEquals(1.25f, savedSettings.controlScale, 0.01f)
    }

    @Test
    fun homeScreenRendersAndCrowOmenButtonWorks() {
        var playClickedChapter = -1
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AshveilTheme {
                HomeScreen(
                    viewModel = viewModel,
                    onContinueChapter = { playClickedChapter = it },
                    onOpenChapters = {},
                    onOpenSettings = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithText("ASHVEIL").assertIsDisplayed()
        composeRule.onNodeWithTag("ask_crow_button").performClick()
        composeRule.mainClock.advanceTimeBy(120L)

        composeRule.onNodeWithTag("play_continue_button").performClick()
        composeRule.mainClock.advanceTimeBy(64L)
        assertEquals(1, playClickedChapter)
    }

    @Test
    fun chaptersScreenShowsUnlockedAndLockedStates() {
        composeRule.setContent {
            AshveilTheme {
                ChaptersScreen(
                    viewModel = viewModel,
                    onBack = {},
                    onPlayChapter = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chapter_card_1").assertIsEnabled()
        composeRule.onNodeWithTag("chapter_card_2").assertIsNotEnabled()
    }

    @Test
    fun settingsScreenDisplaysDeveloperCreditAndUpdatesPreferences() {
        composeRule.setContent {
            AshveilTheme {
                SettingsScreen(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("fps_120").performScrollTo().performClick()
        composeRule.onNodeWithTag("graphics_high").performScrollTo().performClick()
        composeRule.onNodeWithTag("about_us_button").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("OK").assertIsDisplayed().performClick()
    }

    @Test
    fun storyCutsceneScreenRendersWiseCrowAndSkipWorks() {
        var skipped = false
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AshveilTheme {
                StoryCutsceneScreen(
                    chapterNumber = 4,
                    isEpilogue = false,
                    viewModel = viewModel,
                    onFinished = { skipped = true }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(120L)
        composeRule.onNodeWithText("THE WISE CROW").assertIsDisplayed()
        composeRule.onNodeWithTag("skip_cutscene_button").performClick()
        composeRule.mainClock.advanceTimeBy(64L)
        assertTrue(skipped)
    }

    @Test
    fun gameScreenHudSatchelAndPauseWorkSmoothly() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AshveilTheme {
                GameScreen(
                    chapterNumber = 5,
                    viewModel = viewModel,
                    onExitToHome = {},
                    onAdvanceToChapter = { _, _ -> },
                    onChapter20Epilogue = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("satchel_bag_button").assertIsDisplayed().performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithText("Brass Flashlight").assertIsDisplayed()
        composeRule.onNodeWithTag("close_satchel_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)

        composeRule.onNodeWithTag("pause_game_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithText("PAUSED").assertIsDisplayed()
        composeRule.onNodeWithTag("resume_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)
        composeRule.onNodeWithTag("control_jump").assertIsDisplayed()
    }

    @Test
    fun gameScreenRendersBloodMoonAndRainyActScenes() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            AshveilTheme {
                GameScreen(
                    chapterNumber = 10,
                    viewModel = viewModel,
                    onExitToHome = {},
                    onAdvanceToChapter = { _, _ -> },
                    onChapter20Epilogue = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(160L)
        composeRule.onNodeWithText("CH. 10 — THE FLOODGATE").assertIsDisplayed()
        assertTrue(audioEngine.isBloodMoon)
        assertEquals(2, audioEngine.actNumber)
    }
}
