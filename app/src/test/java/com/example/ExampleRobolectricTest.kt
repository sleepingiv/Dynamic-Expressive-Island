package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.IslandSettingsRepository
import com.example.model.GestureTrigger
import com.example.model.IslandDesignStyle
import com.example.model.IslandPalette
import com.example.model.IslandSettings
import com.example.model.LiveIntegrationType
import com.example.model.OemDeviceProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Expressive Dynamic Island", appName)
    }

    @Test
    fun `island coordinator prioritizes and splits secondary pill`() {
        val app = ApplicationProvider.getApplicationContext<IslandApplication>()
        val coordinator = app.stateCoordinator

        coordinator.triggerInteractiveDemo(LiveIntegrationType.MEDIA_PLAYER)
        coordinator.triggerInteractiveDemo(LiveIntegrationType.NAVIGATION)

        val state = coordinator.runtimeState.value
        assertNotNull(state.primaryActivity)
        assertNotNull(state.secondaryActivity)
        assertTrue(state.allActivities.size >= 2)
    }

    @Test
    fun `contextual gesture executor expands on tap and triggers media next on swipe left`() {
        val app = ApplicationProvider.getApplicationContext<IslandApplication>()
        val coordinator = app.stateCoordinator
        val executor = app.gestureExecutor

        coordinator.setExpanded(false)
        executor.handleGesture(GestureTrigger.TAP)
        assertTrue(coordinator.runtimeState.value.isExpanded)

        coordinator.triggerInteractiveDemo(LiveIntegrationType.MEDIA_PLAYER)
        executor.handleGesture(GestureTrigger.SWIPE_LEFT)
        assertEquals("Next Track", coordinator.runtimeState.value.lastGestureFeedback)
    }

    @Test
    fun `settings backup json round trip and legacy palette migration work safely`() {
        val moshi = IslandSettingsRepository.buildMoshi()
        val adapter = moshi.adapter(IslandSettings::class.java)
        val original = IslandSettings(
            onboardingCompleted = true,
            designStyle = IslandDesignStyle.COLOR_OS_AQUA,
            palette = IslandPalette.AQUA_GLASS,
            secondaryPillEnabled = true,
            hideInFullscreen = true,
            excludedPackages = listOf("com.miui.videoplayer")
        )
        val json = adapter.toJson(original)
        val decoded = IslandSettingsRepository.parseBackupJson(json).getOrThrow()
        assertEquals(original, decoded)

        // Legacy backup with removed OBSIDIAN_OLED palette must migrate cleanly to HYPER_SKY
        val legacyJson = """{"palette":"OBSIDIAN_OLED","islandEnabled":true}"""
        val migrated = IslandSettingsRepository.parseBackupJson(legacyJson).getOrThrow()
        assertEquals(IslandPalette.HYPER_SKY, migrated.palette)
        assertEquals(IslandDesignStyle.HYPER_OS_FROSTED, migrated.designStyle)

        // Invalid JSON fails cleanly without throwing uncaught exceptions
        assertTrue(IslandSettingsRepository.parseBackupJson("").isFailure)
        assertTrue(IslandSettingsRepository.parseBackupJson("{bad json").isFailure)
    }

    @Test
    fun `multi oem profile detection and router actions cover xiaomi oppo vivo and stock`() {
        assertEquals(OemDeviceProfile.XIAOMI, OemDeviceProfile.detectFromDevice("Xiaomi"))
        assertEquals(OemDeviceProfile.XIAOMI, OemDeviceProfile.detectFromDevice("POCO"))
        assertEquals(OemDeviceProfile.OPPO_ONEPLUS, OemDeviceProfile.detectFromDevice("OnePlus"))
        assertEquals(OemDeviceProfile.OPPO_ONEPLUS, OemDeviceProfile.detectFromDevice("OPPO"))
        assertEquals(OemDeviceProfile.VIVO_IQOO, OemDeviceProfile.detectFromDevice("vivo"))
        assertEquals(OemDeviceProfile.VIVO_IQOO, OemDeviceProfile.detectFromDevice("iQOO"))
        assertEquals(OemDeviceProfile.GENERIC_ANDROID, OemDeviceProfile.detectFromDevice("Google"))

        val app = ApplicationProvider.getApplicationContext<IslandApplication>()
        OemDeviceProfile.entries.forEach { profile ->
            val actions = app.oemSetupRouter.actionsFor(profile)
            assertFalse("Expected setup actions for $profile", actions.isEmpty())
        }
    }

    @Test
    fun `overlay hides automatically when idle and reveals for live activity or privacy dot`() {
        val app = ApplicationProvider.getApplicationContext<IslandApplication>()
        val coordinator = app.stateCoordinator

        // Reset to completely idle state
        coordinator.clearTransientNotifications()
        coordinator.runtimeState.value.allActivities.forEach { coordinator.removeActivity(it.id) }
        coordinator.updatePrivacyUsage(micInUse = false, cameraInUse = false, sourceLabel = "")
        coordinator.setExpanded(false)

        assertTrue("Expected idle state when no activity or privacy dot is active", coordinator.isIdle())
        assertTrue("Expected overlay hidden automatically while idle", coordinator.shouldHideOverlay())

        // Live activity immediately reveals the overlay
        coordinator.triggerInteractiveDemo(LiveIntegrationType.MEDIA_PLAYER)
        assertFalse(coordinator.isIdle())
        assertFalse(coordinator.shouldHideOverlay())

        // Dismissing returns to idle auto-hide
        coordinator.dismissCurrentPrimary()
        assertTrue(coordinator.isIdle())
        assertTrue(coordinator.shouldHideOverlay())

        // Active mic privacy dot reveals overlay even without a primary card
        coordinator.updatePrivacyUsage(micInUse = true, sourceLabel = "Microphone in use")
        assertFalse(coordinator.isIdle())
        assertFalse(coordinator.shouldHideOverlay())

        coordinator.updatePrivacyUsage(micInUse = false, sourceLabel = "")
        assertTrue(coordinator.shouldHideOverlay())
    }

    @Test
    fun `notification tap honors expandedNotificationCards preference`() {
        val app = ApplicationProvider.getApplicationContext<IslandApplication>()
        val coordinator = app.stateCoordinator

        // Default expandedNotificationCards = true -> expands card on tap
        coordinator.setExpanded(false)
        coordinator.upsertActivity(
            com.example.model.LiveActivity.IncomingNotification(
                id = "notif_pref_test",
                packageName = "com.example.chat",
                appName = "Chat",
                title = "Hello",
                text = "Tap to expand"
            )
        )
        coordinator.handleExpandOrCollapse()
        assertTrue(coordinator.runtimeState.value.isExpanded)

        // Collapse and clean up
        coordinator.dismissCurrentPrimary()
        assertFalse(coordinator.runtimeState.value.isExpanded)
    }
}
