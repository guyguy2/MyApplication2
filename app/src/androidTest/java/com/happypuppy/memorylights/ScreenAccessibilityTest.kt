package com.happypuppy.memorylights

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.happypuppy.memorylights.domain.enums.GameMode
import com.happypuppy.memorylights.domain.enums.SimonButton
import com.happypuppy.memorylights.domain.enums.SoundPack
import com.happypuppy.memorylights.domain.enums.ThemeMode
import com.happypuppy.memorylights.domain.model.Achievement
import com.happypuppy.memorylights.domain.model.GameState
import com.happypuppy.memorylights.domain.model.GameStatistics
import com.happypuppy.memorylights.domain.model.SimonGameUiState
import com.happypuppy.memorylights.ui.MainActivity
import com.happypuppy.memorylights.ui.components.ParticleEffect
import com.happypuppy.memorylights.ui.screens.AboutScreen
import com.happypuppy.memorylights.ui.screens.GameModesScreen
import com.happypuppy.memorylights.ui.screens.GameplayScreen
import com.happypuppy.memorylights.ui.screens.PRIVACY_POLICY_URL
import com.happypuppy.memorylights.ui.screens.ResetStatisticsDialog
import com.happypuppy.memorylights.ui.screens.SettingsScreen
import com.happypuppy.memorylights.ui.screens.SimonGameScreen
import com.happypuppy.memorylights.ui.screens.SoundAndHapticsScreen
import com.happypuppy.memorylights.ui.screens.StatisticsScreen
import com.happypuppy.memorylights.ui.theme.MyApplicationTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Permanent Compose Accessibility Test Framework (ATF) suite covering every
 * Memory Lights screen, dialog window, theme mode, and Wave A/B/C UX guards.
 */
@RunWith(AndroidJUnit4::class)
class ScreenAccessibilityTest {

    @get:Rule
    val rule = createComposeRule()

    @Before
    fun setUp() {
        rule.enableAccessibilityChecks()
    }

    private fun checkAllWindows() {
        rule.waitForIdle()
        // Dialogs render in separate windows — check every root node.
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }

    @Test
    fun fourTileGame_waitingAndActive_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                SimonGameScreen(
                    uiState = SimonGameUiState(
                        gameState = GameState.WaitingToStart,
                        soundsLoaded = true,
                        highScore4Button = 12,
                        currentSoundPack = SoundPack.STANDARD
                    ),
                    onButtonClick = { _, _ -> },
                    onSettingsClick = {},
                    onStartNewGame = {},
                    onToggleSound = {},
                    onToggleVibration = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun fourTileGame_gameOver_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.DARK) {
                SimonGameScreen(
                    uiState = SimonGameUiState(
                        gameState = GameState.GameOver,
                        soundsLoaded = true,
                        level = 6,
                        highScore4Button = 12,
                        sequence = listOf(SimonButton.GREEN, SimonButton.RED),
                        showGameOverText = true
                    ),
                    onButtonClick = { _, _ -> },
                    onSettingsClick = {},
                    onStartNewGame = {},
                    onToggleSound = {},
                    onToggleVibration = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun sixTileGame_speedBlitzActive_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                SimonGameScreen(
                    uiState = SimonGameUiState(
                        memoryLightsPlusEnabled = true,
                        gameMode = GameMode.SPEED_BLITZ,
                        gameState = GameState.PlayerRepeating,
                        soundsLoaded = true,
                        level = 7,
                        bestBlitzTime6ButtonMs = 24_800L,
                        blitzStartTimeMs = 1_000L,
                        blitzPauseStartedAtMs = 14_300L,
                        sequence = List(7) { SimonButton.GREEN },
                        playerSequence = List(3) { SimonButton.GREEN },
                        colorBlindModeEnabled = true
                    ),
                    onButtonClick = { _, _ -> },
                    onSettingsClick = {},
                    onStartNewGame = {},
                    onToggleSound = {},
                    onToggleVibration = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun pausedOverlay_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                SimonGameScreen(
                    uiState = SimonGameUiState(
                        gameState = GameState.Paused,
                        soundsLoaded = true,
                        level = 4,
                        sequence = List(4) { SimonButton.BLUE }
                    ),
                    onButtonClick = { _, _ -> },
                    onSettingsClick = {},
                    onStartNewGame = {},
                    onToggleSound = {},
                    onToggleVibration = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun settingsScreen_andDialogs_passAccessibilityChecks() {
        var aboutClicks = 0
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                SettingsScreen(
                    currentSoundPack = SoundPack.RETRO,
                    themeMode = ThemeMode.AMOLED,
                    onThemeModeChange = {},
                    onGameModesClick = {},
                    onGameplayClick = {},
                    onSoundAndHapticsClick = {},
                    onStatisticsClicked = {},
                    onResetHighScore = {},
                    onBackPressed = {},
                    unlockedAchievements = setOf(Achievement.FirstWin.name, Achievement.Level10.name),
                    onAboutClick = { aboutClicks++ }
                )
            }
        }
        checkAllWindows()

        // Open Reset dialog via inner Reset button and verify dialog window
        rule.onNodeWithText("Reset").performScrollTo().performClick()
        rule.onNodeWithText("Reset High Score").assertIsDisplayed()
        checkAllWindows()
        rule.onNodeWithText("Cancel").performClick()

        // Privacy Policy is housed inside the dedicated About screen, not as a top-level Settings card
        rule.onNodeWithText("Privacy Policy").assertDoesNotExist()

        // Tap About Memory Lights row and verify navigation callback
        rule.onNodeWithText("About Memory Lights").performScrollTo().performClick()
        assertEquals(1, aboutClicks)
        assertTrue(PRIVACY_POLICY_URL.startsWith("https://"))
    }

    @Test
    fun aboutScreen_darkTheme_passesAccessibilityChecks() {
        var privacyPolicyClicks = 0
        var rateClicks = 0
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.DARK) {
                AboutScreen(
                    onNavigateBack = {},
                    versionInfo = "1.1.0 (13)",
                    onOpenPrivacyPolicy = {
                        privacyPolicyClicks++
                        true
                    },
                    onRateApp = {
                        rateClicks++
                        true
                    }
                )
            }
        }
        checkAllWindows()
        rule.onNodeWithText("Memory Lights").assertIsDisplayed()
        rule.onNodeWithText("Version 1.1.0 (13)").assertIsDisplayed()
        rule.onNodeWithText("Offline \u00B7 Ad-free \u00B7 No data collected").assertIsDisplayed()
        rule.onNodeWithText("Privacy Policy").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, privacyPolicyClicks)
        rule.onNodeWithText("Rate on Google Play").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, rateClicks)
        rule.onNodeWithText("Open-source licenses").performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithText("Open-Source Licenses").assertIsDisplayed()
        checkAllWindows()
        rule.onNodeWithText("Close").performClick()
        rule.onNodeWithText("Happy Puppy Apps").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun gameModesScreen_andConfirmDialog_passAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.DARK) {
                GameModesScreen(
                    difficultyEnabled = true,
                    reverseModeEnabled = false,
                    practiceModeEnabled = false,
                    audioOnlyModeEnabled = false,
                    memoryLightsPlusEnabled = false,
                    dailyChallengeEnabled = true,
                    dailyCompletedToday = true,
                    dailyBestLevel = 9,
                    gameMode = GameMode.CLASSIC,
                    hasActiveGame = true,
                    onDifficultyToggled = {},
                    onReverseModeToggled = {},
                    onPracticeModeToggled = {},
                    onAudioOnlyModeToggled = {},
                    onMemoryLightsPlusToggled = {},
                    onDailyChallengeToggled = {},
                    onGameModeSelected = {},
                    onBackPressed = {}
                )
            }
        }
        checkAllWindows()

        // Trigger mid-game switch confirmation dialog and check its window
        rule.onNodeWithText("Speed Blitz").performClick()
        rule.onNodeWithText("End current game?").assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun gameplayScreen_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                GameplayScreen(
                    playerTimeoutSeconds = 10,
                    colorBlindModeEnabled = true,
                    onPlayerTimeoutChanged = {},
                    onColorBlindModeToggled = {},
                    onBackPressed = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun soundAndHapticsScreen_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.DARK) {
                SoundAndHapticsScreen(
                    currentSoundPack = SoundPack.STANDARD,
                    onSoundPackSelected = {},
                    onBackPressed = {}
                )
            }
        }
        rule.onNodeWithText("Sound Packs").assert(isHeading())
        checkAllWindows()
    }

    @Test
    fun lightTheme_gameScreen_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                SimonGameScreen(
                    uiState = SimonGameUiState(
                        gameState = GameState.GameOver,
                        soundsLoaded = true,
                        level = 8,
                        highScore4Button = 15,
                        sequence = listOf(SimonButton.GREEN, SimonButton.RED, SimonButton.YELLOW),
                        showGameOverText = true,
                        themeMode = ThemeMode.LIGHT
                    ),
                    onButtonClick = { _, _ -> },
                    onSettingsClick = {},
                    onStartNewGame = {},
                    onToggleSound = {},
                    onToggleVibration = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun lightTheme_settingsScreen_passesAccessibilityChecks() {
        var selectedTheme = ThemeMode.DARK
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                SettingsScreen(
                    currentSoundPack = SoundPack.STANDARD,
                    themeMode = selectedTheme,
                    onThemeModeChange = { selectedTheme = it },
                    onGameModesClick = {},
                    onGameplayClick = {},
                    onSoundAndHapticsClick = {},
                    onStatisticsClicked = {},
                    onResetHighScore = {},
                    onBackPressed = {}
                )
            }
        }
        rule.onNodeWithText("Light").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.LIGHT, selectedTheme)
        rule.onNodeWithText("System Default").assertIsDisplayed().performClick()
        assertEquals(ThemeMode.SYSTEM, selectedTheme)
        checkAllWindows()
    }

    @Test
    fun lightTheme_statisticsAndHeadings_passAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                StatisticsScreen(
                    statistics = GameStatistics(gamesPlayed = 10, totalScore = 88, bestStreak = 4),
                    currentHighScore = 14,
                    unlockedAchievements = setOf(Achievement.FirstWin.name, Achievement.Level10.name),
                    onBackPressed = {}
                )
            }
        }
        rule.onNodeWithText("Game Statistics").assert(isHeading())
        checkAllWindows()
    }

    @Test
    fun statisticsScreen_empty_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                StatisticsScreen(
                    statistics = GameStatistics(),
                    currentHighScore = 0,
                    unlockedAchievements = emptySet(),
                    onBackPressed = {}
                )
            }
        }
        checkAllWindows()
    }

    @Test
    fun statisticsScreen_populated_andResetDialog_passAccessibilityChecks_andNoCardClickTrap() {
        val restorationTester = StateRestorationTester(rule)
        restorationTester.setContent {
            MyApplicationTheme(themeMode = ThemeMode.DARK) {
                StatisticsScreen(
                    statistics = GameStatistics(
                        gamesPlayed = 24,
                        totalScore = 186,
                        bestStreak = 6
                    ),
                    currentHighScore = 15,
                    unlockedAchievements = setOf(
                        Achievement.FirstWin.name,
                        Achievement.Level10.name,
                        Achievement.Streak3.name
                    ),
                    onBackPressed = {}
                )
            }
        }
        checkAllWindows()

        // Tapping the Reset card title must NOT open the dialog (Wave A #4: no nested clickable trap).
        rule.onNodeWithText("Reset All Statistics").performScrollTo().performClick()
        rule.onNodeWithText("Reset Statistics").assertDoesNotExist()

        // Tapping the Reset button opens the confirmation dialog.
        rule.onNodeWithText("Reset").performScrollTo().performClick()
        rule.onNodeWithText("Reset Statistics").assertIsDisplayed()
        checkAllWindows()

        // Dialog state survives process recreation (Wave B #8: rememberSaveable).
        restorationTester.emulateSavedInstanceStateRestore()
        rule.onNodeWithText("Reset Statistics").assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun resetStatisticsDialog_amoled_passesAccessibilityChecks() {
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                ResetStatisticsDialog(onConfirm = {}, onDismiss = {})
            }
        }
        checkAllWindows()
    }

    @Test
    fun particleEffect_withReducedMotion_completesImmediately() {
        var completions = 0
        rule.setContent {
            MyApplicationTheme {
                ParticleEffect(
                    isActive = true,
                    reducedMotion = true,
                    onComplete = { completions++ }
                )
            }
        }
        rule.waitForIdle()
        assertEquals("Reduced motion should complete ParticleEffect immediately", 1, completions)
    }

    @Test
    fun gameModesScreen_2xFontScale_filterChipsWrapAndPassAccessibilityChecks() {
        var selectedMode = GameMode.CLASSIC
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(themeMode = ThemeMode.DARK) {
                    Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
                        GameModesScreen(
                            difficultyEnabled = true,
                            reverseModeEnabled = false,
                            practiceModeEnabled = false,
                            audioOnlyModeEnabled = false,
                            memoryLightsPlusEnabled = false,
                            dailyChallengeEnabled = false,
                            dailyCompletedToday = false,
                            dailyBestLevel = 0,
                            gameMode = selectedMode,
                            hasActiveGame = false,
                            onDifficultyToggled = {},
                            onReverseModeToggled = {},
                            onPracticeModeToggled = {},
                            onAudioOnlyModeToggled = {},
                            onMemoryLightsPlusToggled = {},
                            onDailyChallengeToggled = {},
                            onGameModeSelected = { selectedMode = it },
                            onBackPressed = {}
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("Classic").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Speed Blitz").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(GameMode.SPEED_BLITZ, selectedMode)
        checkAllWindows()
    }

    @Test
    fun gameplayScreen_2xFontScale_timeoutChipsWrapAndPassAccessibilityChecks() {
        var selectedTimeout = 10
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                    Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
                        GameplayScreen(
                            playerTimeoutSeconds = selectedTimeout,
                            colorBlindModeEnabled = true,
                            onPlayerTimeoutChanged = { selectedTimeout = it },
                            onColorBlindModeToggled = {},
                            onBackPressed = {}
                        )
                    }
                }
            }
        }
        listOf("5s", "10s", "15s", "30s").forEach { label ->
            rule.onNodeWithText(label).performScrollTo().assertIsDisplayed()
        }
        rule.onNodeWithText("30s").performClick()
        assertEquals(30, selectedTimeout)
        checkAllWindows()
    }

    @Test
    fun settingsScreen_2xFontScale_resetFlowRowPassesAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                    Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
                        SettingsScreen(
                            currentSoundPack = SoundPack.RETRO,
                            themeMode = ThemeMode.AMOLED,
                            onThemeModeChange = {},
                            onGameModesClick = {},
                            onGameplayClick = {},
                            onSoundAndHapticsClick = {},
                            onStatisticsClicked = {},
                            onResetHighScore = {},
                            onBackPressed = {},
                            unlockedAchievements = setOf(Achievement.FirstWin.name)
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("Reset Score & Statistics").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Reset").performScrollTo().assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun statisticsScreen_2xFontScale_flowRowsPassAccessibilityChecks() {
        rule.setContent {
            val baseDensity = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density = baseDensity.density, fontScale = 2.0f)
            ) {
                MyApplicationTheme(themeMode = ThemeMode.LIGHT) {
                    Box(modifier = Modifier.size(width = 360.dp, height = 640.dp)) {
                        StatisticsScreen(
                            statistics = GameStatistics(gamesPlayed = 24, totalScore = 186, bestStreak = 6),
                            currentHighScore = 15,
                            unlockedAchievements = setOf(Achievement.FirstWin.name),
                            onBackPressed = {}
                        )
                    }
                }
            }
        }
        rule.onNodeWithText("Games Played").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("24").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Average Score").performScrollTo().assertIsDisplayed()
        rule.onNodeWithText("Reset").performScrollTo().assertIsDisplayed()
        checkAllWindows()
    }

    @Test
    fun levelUpIntoShowingSequence_preservesLiveRegionAnnouncement() {
        var uiState by mutableStateOf(
            SimonGameUiState(
                gameState = GameState.PlayerRepeating,
                soundsLoaded = true,
                level = 1,
                sequence = listOf(SimonButton.GREEN),
                playerSequence = listOf(SimonButton.GREEN)
            )
        )

        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.AMOLED) {
                SimonGameScreen(
                    uiState = uiState,
                    onButtonClick = { _, _ -> },
                    onSettingsClick = {},
                    onStartNewGame = {},
                    onToggleSound = {},
                    onToggleVibration = {}
                )
            }
        }
        rule.waitForIdle()

        // Atomic transition to (level = 2, ShowingSequence) must preserve "Level 2"
        // on the permanently mounted liveRegion node for TalkBack.
        rule.runOnIdle {
            uiState = uiState.copy(
                level = 2,
                gameState = GameState.ShowingSequence,
                sequence = listOf(SimonButton.GREEN, SimonButton.RED),
                playerSequence = emptyList()
            )
        }
        rule.waitForIdle()

        val liveRegionNode = rule.onNode(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)
        )
        liveRegionNode.assert(hasContentDescription("Level 2", substring = true))
        checkAllWindows()
    }
}

/**
 * Adaptive wide-landscape accessibility and 840.dp width-cap checks at true
 * 1:1 physical display density (avoids ForcedSize density downscaling).
 */
@RunWith(AndroidJUnit4::class)
class AdaptiveScreenAccessibilityTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        rule.enableAccessibilityChecks()
    }

    @After
    fun restoreOrientation() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            ActivityLifecycleMonitorRegistry.getInstance()
                .getActivitiesInStage(Stage.RESUMED)
                .filterIsInstance<ComponentActivity>()
                .forEach { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
        }
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    private fun switchToWideLandscape() {
        rule.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        val deadlineMs = SystemClock.elapsedRealtime() + 10_000L
        var isWideLandscape = false
        while (!isWideLandscape && SystemClock.elapsedRealtime() < deadlineMs) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                val resumed = ActivityLifecycleMonitorRegistry.getInstance()
                    .getActivitiesInStage(Stage.RESUMED)
                    .firstOrNull { it is ComponentActivity }
                if (resumed != null) {
                    val config = resumed.resources.configuration
                    isWideLandscape =
                        config.orientation == Configuration.ORIENTATION_LANDSCAPE &&
                            config.screenWidthDp >= 600
                }
            }
            if (!isWideLandscape) SystemClock.sleep(50L)
        }
        assertTrue("Expected wide landscape width >= 600dp", isWideLandscape)
    }

    @Test
    fun wideLandscapeSettings_passesAccessibilityChecks_andCapsContentWidth() {
        switchToWideLandscape()
        rule.setContent {
            MyApplicationTheme(themeMode = ThemeMode.DARK) {
                SettingsScreen(
                    currentSoundPack = SoundPack.STANDARD,
                    themeMode = ThemeMode.DARK,
                    onThemeModeChange = {},
                    onGameModesClick = {},
                    onGameplayClick = {},
                    onSoundAndHapticsClick = {},
                    onStatisticsClicked = {},
                    onResetHighScore = {},
                    onBackPressed = {}
                )
            }
        }
        rule.waitForIdle()
        val cardBounds = rule.onNodeWithText("Game Modes").getUnclippedBoundsInRoot()
        val cardWidth = cardBounds.right - cardBounds.left
        assertTrue(
            "Settings content width ($cardWidth) must stay capped at <= 840.dp",
            cardWidth <= 840.dp
        )
        rule.onAllNodes(isRoot()).tryPerformAccessibilityChecks()
    }
}

/**
 * Cold-start verification that MainActivity installs Jetpack core-splashscreen
 * and transitions cleanly from Theme.MemoryLights.Starting into the Compose UI.
 */
@RunWith(AndroidJUnit4::class)
class StartupSplashInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun coldStart_transitionsPastSplashScreenToGameUi() {
        rule.waitForIdle()
        rule.onNodeWithText("Memory Lights").assertIsDisplayed()
    }
}
