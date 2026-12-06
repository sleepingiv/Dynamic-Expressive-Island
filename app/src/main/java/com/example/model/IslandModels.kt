package com.example.model

import android.app.PendingIntent
import android.graphics.Bitmap
import com.squareup.moshi.JsonClass

enum class IslandDesignStyle(
    val displayName: String,
    val oemTag: String,
    val description: String
) {
    HYPER_OS_FROSTED(
        displayName = "HyperOS Frosted",
        oemTag = "Xiaomi HyperOS / MIUI",
        description = "Airy pearlescent glass capsule with crisp specular rim and centered symmetry"
    ),
    COLOR_OS_AQUA(
        displayName = "Aqua Dynamics",
        oemTag = "OPPO ColorOS / OnePlus",
        description = "Fluid liquid-glass capsule with luminous dual-tone sheen and soft organic corners"
    ),
    ORIGIN_OS_ATOMIC(
        displayName = "Atomic Capsule",
        oemTag = "vivo OriginOS / iQOO",
        description = "Structured modular capsule with tactile status pills and editorial clarity"
    ),
    MATERIAL_3_EXPRESSIVE(
        displayName = "Material 3 Expressive",
        oemTag = "Android Expressive",
        description = "Dynamic tonal surface container with playful squircle geometry and bold badges"
    )
}

enum class IslandPalette(val displayName: String, val subtitle: String) {
    HYPER_SKY("Hyper Sky", "Frosted sky blue & cobalt sheen"),
    MATERIAL_YOU("Material You", "Follows your Android wallpaper"),
    AQUA_GLASS("Aqua Glass", "Fluid seafoam & luminous teal"),
    ATOMIC_CORAL("Atomic Coral", "Warm coral rose & peach glow"),
    EXPRESSIVE_VIOLET("Expressive Violet", "Soft iris & aurora lavender"),
    JADE_MIST("Jade Mist", "Crisp emerald & sage glass"),
    SOLAR_AMBER("Solar Amber", "Golden citrus & warm honey")
}

enum class OemDeviceProfile(
    val brandTitle: String,
    val osSubtitle: String
) {
    XIAOMI("Xiaomi / Redmi / POCO", "MIUI 14 & HyperOS"),
    OPPO_ONEPLUS("OPPO / OnePlus / Realme", "ColorOS & OxygenOS"),
    VIVO_IQOO("vivo / iQOO", "OriginOS & FuntouchOS"),
    GENERIC_ANDROID("Pixel / Stock Android", "Android 12–15");

    companion object {
        fun detectFromDevice(manufacturer: String = android.os.Build.MANUFACTURER.orEmpty()): OemDeviceProfile {
            val lower = manufacturer.lowercase()
            return when {
                lower.contains("xiaomi") || lower.contains("redmi") || lower.contains("poco") -> XIAOMI
                lower.contains("oppo") || lower.contains("oneplus") || lower.contains("realme") -> OPPO_ONEPLUS
                lower.contains("vivo") || lower.contains("iqoo") -> VIVO_IQOO
                else -> GENERIC_ANDROID
            }
        }
    }
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class OverlayRenderMode(val label: String, val description: String) {
    HYBRID_AUTO("Hybrid Auto", "Uses Accessibility overlay above status bar when enabled, with standard overlay fallback"),
    ACCESSIBILITY_PREFERRED("Accessibility Overlay", "Renders directly over status bar & enables global gestures"),
    OVERLAY_FALLBACK("Standard Overlay", "Uses Draw Over Other Apps foreground service without Accessibility")
}

enum class CutoutEdge(val label: String) {
    CENTER("Center Cutout"),
    LEFT("Left Punch-hole"),
    RIGHT("Right Punch-hole")
}

enum class DisplayOrientation(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class FoldablePosture(val label: String) {
    DEFAULT_OR_COVER("Outer / Standard"),
    UNFOLDED_INNER("Inner Unfolded")
}

@JsonClass(generateAdapter = true)
data class CutoutProfileKey(
    val edge: CutoutEdge = CutoutEdge.CENTER,
    val orientation: DisplayOrientation = DisplayOrientation.PORTRAIT,
    val posture: FoldablePosture = FoldablePosture.DEFAULT_OR_COVER
) {
    fun storageKey(): String = "${edge.name}_${orientation.name}_${posture.name}"
}

@JsonClass(generateAdapter = true)
data class CutoutCalibration(
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 8f,
    val widthDp: Float = 140f,
    val heightDp: Float = 36f,
    val cornerRadiusDp: Float = 24f,
    val edge: CutoutEdge = CutoutEdge.CENTER
)

enum class LiveIntegrationType(
    val title: String,
    val description: String,
    val defaultPackages: List<String> = emptyList()
) {
    MEDIA_PLAYER("Media Player", "Music, podcasts, audiobooks, artwork & synced lyrics"),
    CLOCK("Clock", "Timers and stopwatches from Google & OEM Clock", listOf("com.google.android.deskclock", "com.android.deskclock")),
    GRAVL("Gravl", "Workout rest timers from Gravl", listOf("com.gravl.app", "com.gains.gravl")),
    NAVIGATION("Navigation", "Google Maps turn-by-turn directions", listOf("com.google.android.apps.maps")),
    FLASHLIGHT("Flashlight", "Torch status and Android 13+ multi-level brightness slider"),
    CHARGING("Charging", "Battery percentage, charging tier & cable status"),
    SPORTS_SCORELINE("Sports Scoreline", "Google Sports live scores and match updates", listOf("com.google.android.googlequicksearchbox")),
    VOICE_RECORDING("Voice Recording", "Google & OEM Recorder live status", listOf("com.google.android.apps.recorder", "com.android.soundrecorder")),
    PROGRESS_INDICATION("Progress Indication", "Downloads, app installs, copying and uploads"),
    RIDES_DELIVERIES("Rides & Deliveries", "Live ETA updates from ride-share and delivery apps", listOf("com.ubercab", "com.olacabs.customer", "com.application.zomato", "in.swiggy.android")),
    PRIVACY_INDICATORS("Mic & Camera Privacy", "Live hardware microphone and camera usage badges")
}

@JsonClass(generateAdapter = true)
data class LiveIntegrationConfig(
    val type: LiveIntegrationType,
    val enabled: Boolean = true,
    val orderIndex: Int = 0
)

enum class AlertType(
    val title: String,
    val defaultIconKey: String,
    val defaultColorHex: Long
) {
    LOW_BATTERY("Low Battery", "battery_low", 0xFFEF4444),
    BATTERY_FULL("Battery Full", "battery_full", 0xFF10B981),
    BATTERY_SAVER("Battery Saver", "battery_saver", 0xFFF59E0B),
    NO_SIGNAL("No Signal / Airplane", "signal_off", 0xFFF43F5E),
    USB_MODE("USB Connection", "usb", 0xFF2563EB),
    DO_NOT_DISTURB("Do Not Disturb", "dnd", 0xFF7C3AED),
    ALARM_UPCOMING("Alarms", "alarm", 0xFFF97316),
    ROTATION_LOCK("Rotation Lock", "rotation", 0xFF0284C7),
    SCREEN_RECORDING("Screen Recording", "screen_record", 0xFFEF4444),
    SCREENSHOT("Screenshot Captured", "screenshot", 0xFF0D9488),
    HEADPHONES("Audio Device Connected", "headphones", 0xFF059669),
    VOLUME_BRIGHTNESS("Volume & Brightness HUD", "tune", 0xFF0284C7)
}

enum class AlertAnimationStyle(val label: String) {
    SPRING_POP("Spring Pop"),
    GLOW_PULSE("Glow Pulse"),
    SLIDE_DROP("Slide Drop"),
    BREATHE("Smooth Breathe")
}

@JsonClass(generateAdapter = true)
data class AlertConfig(
    val type: AlertType,
    val enabled: Boolean = true,
    val iconKey: String = type.defaultIconKey,
    val accentColorHex: Long = type.defaultColorHex,
    val animationStyle: AlertAnimationStyle = AlertAnimationStyle.SPRING_POP,
    val durationMs: Long = 3200L
)

enum class GestureTrigger(val label: String) {
    TAP("Single Tap"),
    LONG_PRESS("Long Press"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down")
}

enum class GestureCondition(val label: String) {
    ALWAYS("Always"),
    MEDIA_PLAYING("When Music is Playing"),
    CHARGING("When Charging"),
    TIMER_RUNNING("When Timer / Live Card Active"),
    FLASHLIGHT_ON("When Flashlight is On"),
    SPECIFIC_APP("When Specific App is Open")
}

enum class GestureActionType(val label: String, val requiresAccessibility: Boolean = false) {
    EXPAND_OR_COLLAPSE("Expand / Collapse Island", false),
    DISMISS_CURRENT("Dismiss Current Pill", false),
    MEDIA_PLAY_PAUSE("Play / Pause Media", false),
    MEDIA_NEXT("Next Track", false),
    MEDIA_PREVIOUS("Previous Track", false),
    TOGGLE_FLASHLIGHT("Toggle Flashlight", false),
    CYCLE_RINGER("Cycle Sound / Vibrate / Silent", false),
    OPEN_VOLUME_CARD("Open Volume Card", false),
    OPEN_BRIGHTNESS_CARD("Open Brightness Card", false),
    TOGGLE_DND("Toggle Do Not Disturb", false),
    TOGGLE_ROTATION_LOCK("Toggle Rotation Lock", false),
    LAUNCH_APP("Launch App", false),
    SHOW_WIDGET_CARD("Show Widget Shortcut Card", false),
    LAUNCH_ASSISTANT("Launch Device Assistant", false),
    RUN_TASKER_TASK("Run Tasker Task", false),
    GLOBAL_BACK("System Back", true),
    GLOBAL_HOME("System Home", true),
    GLOBAL_RECENTS("Recent Apps", true),
    OPEN_NOTIFICATIONS("Open Notification Shade", true),
    OPEN_QUICK_SETTINGS("Open Quick Settings", true),
    LOCK_SCREEN("Lock Screen", true),
    TAKE_SCREENSHOT("Take Screenshot", true)
}

@JsonClass(generateAdapter = true)
data class GestureRule(
    val id: String,
    val trigger: GestureTrigger,
    val condition: GestureCondition = GestureCondition.ALWAYS,
    val conditionPackage: String = "",
    val action: GestureActionType,
    val actionPayload: String = "",
    val enabled: Boolean = true
)

enum class HapticPattern(val label: String, val timings: LongArray) {
    NONE("Off", longArrayOf()),
    CRISP_CLICK("Crisp Click", longArrayOf(0, 14)),
    DOUBLE_TICK("Double Tick", longArrayOf(0, 12, 42, 16)),
    SOFT_SPRING("Soft Spring", longArrayOf(0, 22)),
    HEAVY_THUD("Heavy Thud", longArrayOf(0, 38))
}

@JsonClass(generateAdapter = true)
data class IslandSettings(
    val schemaVersion: Int = 2,
    val onboardingCompleted: Boolean = false,
    val accessibilityDisclosureAccepted: Boolean = false,
    val islandEnabled: Boolean = true,
    val overlayRenderMode: OverlayRenderMode = OverlayRenderMode.HYBRID_AUTO,
    val designStyle: IslandDesignStyle = IslandDesignStyle.HYPER_OS_FROSTED,
    val palette: IslandPalette = IslandPalette.HYPER_SKY,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val secondaryPillEnabled: Boolean = true,
    val hideInFullscreen: Boolean = true,
    val excludedPackages: List<String> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val expandedNotificationCards: Boolean = true,
    val filterSilentNotifications: Boolean = true,
    val collapsedNotificationDurationMs: Long = 4500L,
    val notificationAllowedPackages: List<String> = emptyList(),
    val allowAllNotificationApps: Boolean = true,
    val hapticEnabled: Boolean = true,
    val hapticPattern: HapticPattern = HapticPattern.CRISP_CLICK,
    val showQuickControlsOnChange: Boolean = true,
    val activeCalibrationKey: String = CutoutProfileKey().storageKey(),
    val cutoutProfiles: Map<String, CutoutCalibration> = defaultCutoutProfiles(),
    val integrations: List<LiveIntegrationConfig> = defaultIntegrations(),
    val alerts: List<AlertConfig> = defaultAlerts(),
    val gestureRules: List<GestureRule> = defaultGestureRules()
) {
    companion object {
        fun defaultCutoutProfiles(): Map<String, CutoutCalibration> = mapOf(
            CutoutProfileKey(CutoutEdge.CENTER, DisplayOrientation.PORTRAIT, FoldablePosture.DEFAULT_OR_COVER).storageKey() to
                CutoutCalibration(offsetXDp = 0f, offsetYDp = 8f, widthDp = 140f, heightDp = 36f, cornerRadiusDp = 24f, edge = CutoutEdge.CENTER),
            CutoutProfileKey(CutoutEdge.CENTER, DisplayOrientation.LANDSCAPE, FoldablePosture.DEFAULT_OR_COVER).storageKey() to
                CutoutCalibration(offsetXDp = 0f, offsetYDp = 6f, widthDp = 152f, heightDp = 32f, cornerRadiusDp = 20f, edge = CutoutEdge.CENTER),
            CutoutProfileKey(CutoutEdge.CENTER, DisplayOrientation.PORTRAIT, FoldablePosture.UNFOLDED_INNER).storageKey() to
                CutoutCalibration(offsetXDp = 0f, offsetYDp = 10f, widthDp = 152f, heightDp = 36f, cornerRadiusDp = 24f, edge = CutoutEdge.CENTER)
        )

        fun defaultIntegrations(): List<LiveIntegrationConfig> =
            LiveIntegrationType.entries.mapIndexed { index, type ->
                LiveIntegrationConfig(type = type, enabled = true, orderIndex = index)
            }

        fun defaultAlerts(): List<AlertConfig> =
            AlertType.entries.map { AlertConfig(type = it, enabled = true) }

        fun defaultGestureRules(): List<GestureRule> = listOf(
            GestureRule(
                id = "default_tap",
                trigger = GestureTrigger.TAP,
                condition = GestureCondition.ALWAYS,
                action = GestureActionType.EXPAND_OR_COLLAPSE
            ),
            GestureRule(
                id = "default_long_press",
                trigger = GestureTrigger.LONG_PRESS,
                condition = GestureCondition.ALWAYS,
                action = GestureActionType.TOGGLE_FLASHLIGHT
            ),
            GestureRule(
                id = "music_swipe_left",
                trigger = GestureTrigger.SWIPE_LEFT,
                condition = GestureCondition.MEDIA_PLAYING,
                action = GestureActionType.MEDIA_NEXT
            ),
            GestureRule(
                id = "music_swipe_right",
                trigger = GestureTrigger.SWIPE_RIGHT,
                condition = GestureCondition.MEDIA_PLAYING,
                action = GestureActionType.MEDIA_PREVIOUS
            ),
            GestureRule(
                id = "default_swipe_up",
                trigger = GestureTrigger.SWIPE_UP,
                condition = GestureCondition.ALWAYS,
                action = GestureActionType.DISMISS_CURRENT
            ),
            GestureRule(
                id = "default_swipe_down",
                trigger = GestureTrigger.SWIPE_DOWN,
                condition = GestureCondition.ALWAYS,
                action = GestureActionType.OPEN_NOTIFICATIONS
            )
        )
    }
}

sealed class LiveActivity(
    open val id: String,
    open val integrationType: LiveIntegrationType?,
    open val priority: Int
) {
    data class Media(
        override val id: String = "media",
        val packageName: String,
        val appName: String,
        val title: String,
        val artist: String,
        val album: String = "",
        val lyricLine: String? = null,
        val isPlaying: Boolean,
        val positionMs: Long = 0L,
        val durationMs: Long = 0L,
        val artwork: Bitmap? = null,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(id, LiveIntegrationType.MEDIA_PLAYER, priority = 80)

    data class Charging(
        override val id: String = "charging",
        val level: Int,
        val isCharging: Boolean,
        val chargeTier: String,
        val wattageLabel: String,
        val temperatureC: Float = 31.5f
    ) : LiveActivity(id, LiveIntegrationType.CHARGING, priority = 70)

    data class Flashlight(
        override val id: String = "flashlight",
        val isOn: Boolean,
        val brightnessLevel: Int,
        val maxBrightnessLevel: Int
    ) : LiveActivity(id, LiveIntegrationType.FLASHLIGHT, priority = 75)

    data class TimerActivity(
        override val id: String,
        val label: String,
        val remainingText: String,
        val isStopwatch: Boolean = false,
        val isGravlRest: Boolean = false,
        val progress: Float = 0.5f,
        val baseTimeMs: Long = System.currentTimeMillis(),
        val isPaused: Boolean = false,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(
        id,
        if (isGravlRest) LiveIntegrationType.GRAVL else LiveIntegrationType.CLOCK,
        priority = 85
    )

    data class Navigation(
        override val id: String = "navigation",
        val instruction: String,
        val distanceText: String,
        val etaText: String,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(id, LiveIntegrationType.NAVIGATION, priority = 88)

    data class SportsScore(
        override val id: String = "sports",
        val league: String,
        val homeTeam: String,
        val awayTeam: String,
        val scoreLine: String,
        val matchClock: String,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(id, LiveIntegrationType.SPORTS_SCORELINE, priority = 76)

    data class VoiceRecorder(
        override val id: String = "recorder",
        val title: String,
        val elapsedText: String,
        val isRecording: Boolean = true,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(id, LiveIntegrationType.VOICE_RECORDING, priority = 86)

    data class ProgressTask(
        override val id: String,
        val title: String,
        val detail: String,
        val progress: Int,
        val max: Int,
        val indeterminate: Boolean = false,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(id, LiveIntegrationType.PROGRESS_INDICATION, priority = 72)

    data class RideOrDelivery(
        override val id: String,
        val serviceName: String,
        val statusTitle: String,
        val etaText: String,
        val progress: Float = 0.6f,
        val contentIntent: PendingIntent? = null
    ) : LiveActivity(id, LiveIntegrationType.RIDES_DELIVERIES, priority = 82)

    data class QuickControl(
        override val id: String = "quick_control",
        val mode: QuickControlMode,
        val volumePercent: Int,
        val maxVolume: Int,
        val currentVolume: Int,
        val ringerMode: Int,
        val brightnessPercent: Int,
        val adaptiveBrightness: Boolean
    ) : LiveActivity(id, null, priority = 92)

    data class IncomingNotification(
        override val id: String,
        val packageName: String,
        val appName: String,
        val title: String,
        val text: String,
        val timestampMs: Long = System.currentTimeMillis(),
        val appIcon: Bitmap? = null,
        val contentIntent: PendingIntent? = null,
        val actionTitles: List<Pair<String, PendingIntent>> = emptyList()
    ) : LiveActivity(id, null, priority = 95)

    data class SystemAlertBanner(
        override val id: String,
        val alertType: AlertType,
        val title: String,
        val subtitle: String,
        val iconKey: String,
        val accentColorHex: Long,
        val animationStyle: AlertAnimationStyle,
        val durationMs: Long
    ) : LiveActivity(id, null, priority = 98)
}

enum class QuickControlMode {
    VOLUME, RINGER, BRIGHTNESS
}

data class PrivacyUsageState(
    val micInUse: Boolean = false,
    val cameraInUse: Boolean = false,
    val activeSourceLabel: String = ""
)

data class IslandRuntimeState(
    val primaryActivity: LiveActivity? = null,
    val secondaryActivity: LiveActivity? = null,
    val allActivities: List<LiveActivity> = emptyList(),
    val privacyUsage: PrivacyUsageState = PrivacyUsageState(),
    val isExpanded: Boolean = false,
    val showWidgetCard: Boolean = false,
    val foregroundPackage: String = "",
    val isFullscreenApp: Boolean = false,
    val lastGestureFeedback: String = ""
)

data class ServiceReadinessState(
    val accessibilityEnabled: Boolean = false,
    val overlayPermissionGranted: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val postNotificationsGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val dndPolicyAccessGranted: Boolean = false
) {
    val canRenderOverlay: Boolean get() = accessibilityEnabled || overlayPermissionGranted
}

data class InstalledAppInfo(
    val packageName: String,
    val label: String
)
