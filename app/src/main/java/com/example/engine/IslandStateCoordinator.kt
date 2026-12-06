package com.example.engine

import android.Manifest
import android.accessibilityservice.AccessibilityService
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.IslandSettingsRepository
import com.example.model.AlertAnimationStyle
import com.example.model.AlertType
import com.example.model.IslandRuntimeState
import com.example.model.IslandSettings
import com.example.model.LiveActivity
import com.example.model.LiveIntegrationType
import com.example.model.PrivacyUsageState
import com.example.model.QuickControlMode
import com.example.model.ServiceReadinessState
import com.example.service.IslandAccessibilityService
import com.example.service.IslandNotificationListenerService
import com.example.system.SystemHardwareController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class IslandStateCoordinator(
    private val context: Context,
    private val settingsRepository: IslandSettingsRepository,
    val hardwareController: SystemHardwareController
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _runtimeState = MutableStateFlow(IslandRuntimeState())
    val runtimeState: StateFlow<IslandRuntimeState> = _runtimeState.asStateFlow()

    private val _readinessState = MutableStateFlow(ServiceReadinessState())
    val readinessState: StateFlow<ServiceReadinessState> = _readinessState.asStateFlow()

    private val _settingsState = MutableStateFlow(IslandSettings())
    val settingsState: StateFlow<IslandSettings> = _settingsState.asStateFlow()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    private val activeActivities = LinkedHashMap<String, LiveActivity>()
    private var dismissJobs = mutableMapOf<String, Job>()

    var accessibilityActionHandler: ((Int) -> Boolean)? = null
    var overlaySyncCallback: ((Boolean) -> Unit)? = null

    init {
        scope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                _settingsState.value = settings
                if (!_isSettingsLoaded.value) {
                    _isSettingsLoaded.value = true
                }
                recomputeState()
                overlaySyncCallback?.invoke(settings.islandEnabled)
            }
        }
        scope.launch {
            hardwareController.torchState.collectLatest { torch ->
                if (torch.isOn) {
                    upsertActivity(
                        LiveActivity.Flashlight(
                            isOn = true,
                            brightnessLevel = torch.currentLevel,
                            maxBrightnessLevel = torch.maxLevel
                        )
                    )
                } else {
                    removeActivity("flashlight")
                }
            }
        }
        refreshReadiness()
    }

    fun refreshReadiness() {
        val accEnabled = isAccessibilityServiceEnabled()
        val overlayGranted = Settings.canDrawOverlays(context)
        val notifListenerEnabled = isNotificationListenerEnabled()
        val postNotifsGranted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
        val writeSettings = Settings.System.canWrite(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val dndAccess = nm?.isNotificationPolicyAccessGranted == true

        _readinessState.value = ServiceReadinessState(
            accessibilityEnabled = accEnabled,
            overlayPermissionGranted = overlayGranted,
            notificationListenerEnabled = notifListenerEnabled,
            postNotificationsGranted = postNotifsGranted,
            writeSettingsGranted = writeSettings,
            dndPolicyAccessGranted = dndAccess
        )
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = ComponentName(context, IslandAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    private fun isNotificationListenerEnabled(): Boolean {
        val expected = ComponentName(context, IslandNotificationListenerService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }

    fun upsertActivity(activity: LiveActivity, autoDismissMs: Long? = null) {
        activeActivities[activity.id] = activity
        dismissJobs.remove(activity.id)?.cancel()
        if (autoDismissMs != null && autoDismissMs > 0L) {
            dismissJobs[activity.id] = scope.launch {
                delay(autoDismissMs)
                if (!_runtimeState.value.isExpanded || _runtimeState.value.primaryActivity?.id != activity.id) {
                    removeActivity(activity.id)
                }
            }
        }
        recomputeState()
    }

    fun removeActivity(id: String) {
        dismissJobs.remove(id)?.cancel()
        activeActivities.remove(id)
        recomputeState()
    }

    fun removeActivitiesByPrefix(prefix: String) {
        val keys = activeActivities.keys.filter { it.startsWith(prefix) }
        keys.forEach {
            dismissJobs.remove(it)?.cancel()
            activeActivities.remove(it)
        }
        recomputeState()
    }

    fun clearTransientNotifications() {
        val keys = activeActivities.keys.filter { it.startsWith("notif_") || it.startsWith("alert_") || it == "quick_control" }
        keys.forEach {
            dismissJobs.remove(it)?.cancel()
            activeActivities.remove(it)
        }
        _runtimeState.value = _runtimeState.value.copy(isExpanded = false, showWidgetCard = false)
        recomputeState()
    }

    fun updatePrivacyUsage(micInUse: Boolean? = null, cameraInUse: Boolean? = null, sourceLabel: String? = null) {
        val current = _runtimeState.value.privacyUsage
        val next = current.copy(
            micInUse = micInUse ?: current.micInUse,
            cameraInUse = cameraInUse ?: current.cameraInUse,
            activeSourceLabel = sourceLabel ?: current.activeSourceLabel
        )
        if (next == current) return
        _runtimeState.value = _runtimeState.value.copy(privacyUsage = next)
    }

    fun updateForegroundApp(packageName: String, isFullscreen: Boolean) {
        val current = _runtimeState.value
        if (current.foregroundPackage == packageName && current.isFullscreenApp == isFullscreen) return
        _runtimeState.value = current.copy(
            foregroundPackage = packageName,
            isFullscreenApp = isFullscreen
        )
    }

    fun setExpanded(expanded: Boolean) {
        val current = _runtimeState.value
        val nextShowWidget = if (!expanded) false else current.showWidgetCard
        if (current.isExpanded == expanded && current.showWidgetCard == nextShowWidget) return
        _runtimeState.value = current.copy(
            isExpanded = expanded,
            showWidgetCard = nextShowWidget
        )
    }

    fun toggleExpanded() {
        setExpanded(!_runtimeState.value.isExpanded)
    }

    fun handleExpandOrCollapse() {
        val state = _runtimeState.value
        val settings = _settingsState.value
        val primary = state.primaryActivity
        if (!state.isExpanded && primary is LiveActivity.IncomingNotification && !settings.expandedNotificationCards) {
            val sent = runCatching {
                primary.contentIntent?.send()
                primary.contentIntent != null
            }.getOrDefault(false)
            if (!sent) {
                hardwareController.launchApp(primary.packageName)
            }
            removeActivity(primary.id)
            return
        }
        toggleExpanded()
    }

    fun openWidgetShortcutCard() {
        _runtimeState.value = _runtimeState.value.copy(
            isExpanded = true,
            showWidgetCard = true
        )
    }

    fun openQuickControlCard(mode: QuickControlMode, autoDismissMs: Long = 3500L) {
        val (volPct, maxVol, curVol) = hardwareController.getVolumePercent()
        val ringer = hardwareController.getRingerMode()
        val (brightPct, adaptive) = hardwareController.getBrightnessPercent()
        upsertActivity(
            LiveActivity.QuickControl(
                mode = mode,
                volumePercent = volPct,
                maxVolume = maxVol,
                currentVolume = curVol,
                ringerMode = ringer,
                brightnessPercent = brightPct,
                adaptiveBrightness = adaptive
            ),
            autoDismissMs = autoDismissMs
        )
    }

    fun emitSystemAlert(type: AlertType, title: String, subtitle: String) {
        val config = _settingsState.value.alerts.find { it.type == type }
        if (config != null && !config.enabled) return
        val banner = LiveActivity.SystemAlertBanner(
            id = "alert_${type.name}",
            alertType = type,
            title = title,
            subtitle = subtitle,
            iconKey = config?.iconKey ?: type.defaultIconKey,
            accentColorHex = config?.accentColorHex ?: type.defaultColorHex,
            animationStyle = config?.animationStyle ?: AlertAnimationStyle.SPRING_POP,
            durationMs = config?.durationMs ?: 3200L
        )
        upsertActivity(banner, autoDismissMs = banner.durationMs)
    }

    fun dismissCurrentPrimary() {
        val primary = _runtimeState.value.primaryActivity
        if (primary != null) {
            removeActivity(primary.id)
        }
        _runtimeState.value = _runtimeState.value.copy(isExpanded = false, showWidgetCard = false)
    }

    fun reportGestureFeedback(label: String) {
        _runtimeState.value = _runtimeState.value.copy(lastGestureFeedback = label)
        scope.launch {
            delay(1800L)
            if (_runtimeState.value.lastGestureFeedback == label) {
                _runtimeState.value = _runtimeState.value.copy(lastGestureFeedback = "")
            }
        }
    }

    fun performAccessibilityGlobalAction(action: Int): Boolean {
        return accessibilityActionHandler?.invoke(action) == true
    }

    fun sendTestNotificationAndPreview() {
        val settings = _settingsState.value
        upsertActivity(
            LiveActivity.IncomingNotification(
                id = "notif_test_${System.currentTimeMillis()}",
                packageName = context.packageName,
                appName = "Expressive Island",
                title = "MIUI 14 Live Preview",
                text = "Tap to expand card, swipe left/right or long-press to test gestures.",
                appIcon = null
            ),
            autoDismissMs = settings.collapsedNotificationDurationMs
        )

        // Also post a real Android notification if permitted so NotificationListener pipeline can be verified
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    val channel = android.app.NotificationChannel(
                        "island_test_channel",
                        context.getString(R.string.channel_test_notifications_name),
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = context.getString(R.string.channel_test_notifications_desc)
                    }
                    nm.createNotificationChannel(channel)
                }
                val builder = NotificationCompat.Builder(context, "island_test_channel")
                    .setSmallIcon(R.drawable.ic_tile_island)
                    .setContentTitle("Expressive Island Test")
                    .setContentText("Your Dynamic Island notification card is active.")
                    .setAutoCancel(true)
                NotificationManagerCompat.from(context).notify(9042, builder.build())
            }
        }
    }

    fun triggerInteractiveDemo(type: LiveIntegrationType) {
        when (type) {
            LiveIntegrationType.MEDIA_PLAYER -> upsertActivity(
                LiveActivity.Media(
                    id = "demo_media",
                    packageName = "com.spotify.music",
                    appName = "Music",
                    title = "Midnight City (Hyper Mix)",
                    artist = "M83",
                    album = "Hurry Up, We're Dreaming",
                    lyricLine = "Waiting in a car, waiting for a ride in the dark",
                    isPlaying = true,
                    positionMs = 74_000L,
                    durationMs = 243_000L
                )
            )
            LiveIntegrationType.CLOCK -> upsertActivity(
                LiveActivity.TimerActivity(
                    id = "demo_timer",
                    label = "Focus Timer",
                    remainingText = "14:32",
                    progress = 0.64f
                )
            )
            LiveIntegrationType.GRAVL -> upsertActivity(
                LiveActivity.TimerActivity(
                    id = "demo_gravl",
                    label = "Gravl Rest • Bench Press",
                    remainingText = "01:15",
                    isGravlRest = true,
                    progress = 0.72f
                )
            )
            LiveIntegrationType.NAVIGATION -> upsertActivity(
                LiveActivity.Navigation(
                    id = "demo_nav",
                    instruction = "Turn right onto MG Road",
                    distanceText = "240 m",
                    etaText = "12 min • 4.2 km"
                )
            )
            LiveIntegrationType.FLASHLIGHT -> {
                val torch = hardwareController.toggleFlashlight()
                if (!torch.available) {
                    upsertActivity(
                        LiveActivity.Flashlight(
                            isOn = true,
                            brightnessLevel = 3,
                            maxBrightnessLevel = 5
                        ),
                        autoDismissMs = 8000L
                    )
                }
            }
            LiveIntegrationType.CHARGING -> upsertActivity(
                LiveActivity.Charging(
                    level = 84,
                    isCharging = true,
                    chargeTier = "MIUI Turbo Charge",
                    wattageLabel = "67W Max",
                    temperatureC = 33.2f
                ),
                autoDismissMs = 7000L
            )
            LiveIntegrationType.SPORTS_SCORELINE -> upsertActivity(
                LiveActivity.SportsScore(
                    id = "demo_sports",
                    league = "Premier League",
                    homeTeam = "ARS",
                    awayTeam = "MCI",
                    scoreLine = "2 - 1",
                    matchClock = "78'"
                )
            )
            LiveIntegrationType.VOICE_RECORDING -> upsertActivity(
                LiveActivity.VoiceRecorder(
                    id = "demo_rec",
                    title = "Voice Memo #14",
                    elapsedText = "03:41"
                )
            )
            LiveIntegrationType.PROGRESS_INDICATION -> upsertActivity(
                LiveActivity.ProgressTask(
                    id = "demo_prog",
                    title = "Downloading MIUI_Update.zip",
                    detail = "412 MB / 620 MB",
                    progress = 66,
                    max = 100
                )
            )
            LiveIntegrationType.RIDES_DELIVERIES -> upsertActivity(
                LiveActivity.RideOrDelivery(
                    id = "demo_ride",
                    serviceName = "Cab Ride",
                    statusTitle = "Driver arriving in 3 min",
                    etaText = "3 min away",
                    progress = 0.78f
                )
            )
            LiveIntegrationType.PRIVACY_INDICATORS -> {
                val cur = _runtimeState.value.privacyUsage
                val next = !(cur.micInUse || cur.cameraInUse)
                updatePrivacyUsage(
                    micInUse = next,
                    cameraInUse = next,
                    sourceLabel = if (next) "Camera & Mic Active" else ""
                )
            }
        }
    }

    private fun recomputeState() {
        val settings = _settingsState.value
        val orderMap = settings.integrations.associate { it.type to it }

        val filtered = activeActivities.values
            .filter { activity ->
                val integration = activity.integrationType
                integration == null || (orderMap[integration]?.enabled ?: true)
            }
            .sortedWith(
                compareByDescending<LiveActivity> { activity ->
                    // User's preferred integration order boosts priority subtly while keeping urgent alerts on top
                    val orderPenalty = activity.integrationType?.let { orderMap[it]?.orderIndex ?: 10 } ?: 0
                    activity.priority * 10 - orderPenalty
                }
            )

        val primary = filtered.firstOrNull()
        val secondary = if (settings.secondaryPillEnabled && filtered.size > 1) filtered[1] else null

        _runtimeState.value = _runtimeState.value.copy(
            primaryActivity = primary,
            secondaryActivity = secondary,
            allActivities = filtered
        )
    }

    fun isIdle(state: IslandRuntimeState = _runtimeState.value): Boolean {
        return state.primaryActivity == null &&
            !state.isExpanded &&
            !state.showWidgetCard &&
            !state.privacyUsage.micInUse &&
            !state.privacyUsage.cameraInUse
    }

    fun shouldHideOverlay(): Boolean {
        val settings = _settingsState.value
        if (!settings.islandEnabled) return true
        val state = _runtimeState.value
        if (settings.hideInFullscreen && state.isFullscreenApp) return true
        if (state.foregroundPackage.isNotBlank() && state.foregroundPackage in settings.excludedPackages) return true
        if (isIdle(state)) return true
        return false
    }
}
