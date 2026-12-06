package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.model.CutoutCalibration
import com.example.model.IslandDesignStyle
import com.example.model.IslandRuntimeState
import com.example.model.IslandSettings
import com.example.model.LiveActivity
import com.example.model.ServiceReadinessState
import com.example.model.ThemeMode
import com.example.ui.components.AccessibilityDisclosureDialog
import com.example.ui.overlay.DynamicIslandSurface
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.theme.ExpressiveIslandTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExpressiveIslandUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `onboarding 3 step flow switches OEM style and finishes`() {
        var currentSettings by mutableStateOf(IslandSettings(onboardingCompleted = false))
        var disclosureRequested = false
        var finished = false

        composeTestRule.setContent {
            ExpressiveIslandTheme(palette = currentSettings.palette, themeMode = currentSettings.themeMode) {
                OnboardingFlowScreen(
                    settings = currentSettings,
                    runtime = IslandRuntimeState(),
                    readiness = ServiceReadinessState(),
                    onSelectDesignStyle = { currentSettings = currentSettings.copy(designStyle = it) },
                    onTriggerDemo = {},
                    onGesture = {},
                    onRequestAccessibility = { disclosureRequested = true },
                    onOpenOverlayPermission = {},
                    onOpenNotificationListener = {},
                    onFinish = { finished = true },
                    onQuickControl = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_step1_title").assertIsDisplayed()

        // Step 1 -> Step 2
        composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_step2_title").assertIsDisplayed()

        // Select ColorOS Aqua Dynamics style
        composeTestRule.onNodeWithTag("onboarding_style_color_os_aqua").performClick()
        composeTestRule.waitForIdle()
        assertEquals(IslandDesignStyle.COLOR_OS_AQUA, currentSettings.designStyle)

        // Step 2 -> Step 3
        composeTestRule.onNodeWithTag("onboarding_next_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("onboarding_step3_title").assertIsDisplayed()

        // Tap Accessibility row -> triggers Play disclosure callback
        composeTestRule.onNodeWithTag("onboarding_perm_accessibility").performClick()
        composeTestRule.waitForIdle()
        assertTrue(disclosureRequested)

        // Finish onboarding
        composeTestRule.onNodeWithTag("onboarding_finish_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(finished)
    }

    @Test
    fun `accessibility disclosure dialog enforces explicit consent or fallback path`() {
        var agreed = false
        var fallbackChosen = false

        composeTestRule.setContent {
            ExpressiveIslandTheme {
                AccessibilityDisclosureDialog(
                    onAgreeAndOpenSettings = { agreed = true },
                    onUseOverlayFallback = { fallbackChosen = true },
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("accessibility_disclosure_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("accessibility_fallback_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(fallbackChosen)

        composeTestRule.onNodeWithTag("accessibility_agree_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(agreed)
    }

    @Test
    fun `adaptive island surface renders all 4 OEM styles in light and dark modes`() {
        var style by mutableStateOf(IslandDesignStyle.HYPER_OS_FROSTED)
        var themeMode by mutableStateOf(ThemeMode.LIGHT)

        val sampleRuntime = IslandRuntimeState(
            primaryActivity = LiveActivity.Media(
                packageName = "com.spotify.music",
                appName = "Music",
                title = "Aurora Drift",
                artist = "Hyper Sound",
                isPlaying = true
            ),
            isExpanded = true
        )

        composeTestRule.setContent {
            val settings = IslandSettings(designStyle = style, themeMode = themeMode)
            ExpressiveIslandTheme(palette = settings.palette, themeMode = themeMode) {
                DynamicIslandSurface(
                    runtimeState = sampleRuntime,
                    settings = settings,
                    calibration = CutoutCalibration(),
                    onGesture = {},
                    onPlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onSeek = {},
                    onTorchToggle = {},
                    onTorchStrengthChange = {},
                    onVolumeChange = {},
                    onBrightnessChange = {},
                    onToggleAdaptiveBrightness = {},
                    onCycleRinger = {},
                    onDismiss = {},
                    onQuickWidgetAction = {}
                )
            }
        }

        for (mode in listOf(ThemeMode.LIGHT, ThemeMode.DARK)) {
            themeMode = mode
            for (oemStyle in IslandDesignStyle.entries) {
                style = oemStyle
                composeTestRule.waitForIdle()
                composeTestRule.onNodeWithTag("dynamic_island_capsule").assertIsDisplayed()
            }
        }
    }
}
