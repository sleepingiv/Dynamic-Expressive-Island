package com.example.system

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.MediaStore
import android.provider.Settings
import android.view.Display
import androidx.core.content.ContextCompat
import com.example.engine.IslandStateCoordinator
import com.example.model.AlertType
import com.example.model.LiveActivity
import com.example.model.QuickControlMode

class SystemMonitors(
    private val context: Context,
    private val coordinator: IslandStateCoordinator
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private var started = false
    private var lastChargingState: Boolean? = null
    private var lastBatteryPct: Int = -1
    private var lastBatteryPlugged: Int = -1
    private var lastBatteryStatus: Int = -1
    private var lastLowBatteryAlertLevel: Int = -1
    private var lastFullAlertTriggered = false
    private var lastHeadphoneAlertConnected = false
    private var lastVolume: Int = -1
    private var lastScreenshotTimestampMs: Long = 0L

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val settings = coordinator.settingsState.value
            if (!settings.islandEnabled && intent?.action != Intent.ACTION_POWER_DISCONNECTED) return
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                Intent.ACTION_POWER_CONNECTED -> {
                    val sticky = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                    if (sticky != null) handleBatteryChanged(sticky, forceShow = true)
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    lastChargingState = false
                    lastFullAlertTriggered = false
                    lastBatteryPlugged = 0
                    coordinator.removeActivity("charging")
                }
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> {
                    if (powerManager?.isPowerSaveMode == true) {
                        coordinator.emitSystemAlert(
                            AlertType.BATTERY_SAVER,
                            "Battery Saver On",
                            "Background limits & efficiency active"
                        )
                    }
                }
                "android.media.VOLUME_CHANGED_ACTION" -> {
                    val cur = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: return
                    if (lastVolume != -1 && cur != lastVolume && settings.showQuickControlsOnChange) {
                        coordinator.openQuickControlCard(QuickControlMode.VOLUME, autoDismissMs = 2800L)
                    }
                    lastVolume = cur
                }
                AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                    if (settings.showQuickControlsOnChange) {
                        coordinator.openQuickControlCard(QuickControlMode.RINGER, autoDismissMs = 2800L)
                    }
                }
                "android.hardware.usb.action.USB_STATE" -> {
                    val connected = intent.getBooleanExtra("connected", false)
                    val mtp = intent.getBooleanExtra("mtp", false)
                    val ptp = intent.getBooleanExtra("ptp", false)
                    if (connected) {
                        val modeLabel = when {
                            mtp -> "File Transfer (MTP)"
                            ptp -> "Photo Transfer (PTP)"
                            else -> "Charging Only"
                        }
                        coordinator.emitSystemAlert(AlertType.USB_MODE, "USB Connected", modeLabel)
                    }
                }
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                    val filter = notificationManager?.currentInterruptionFilter ?: return
                    if (filter != NotificationManager.INTERRUPTION_FILTER_ALL) {
                        coordinator.emitSystemAlert(
                            AlertType.DO_NOT_DISTURB,
                            "Do Not Disturb",
                            "Notifications silenced"
                        )
                    }
                }
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                    val isAirplane = intent.getBooleanExtra("state", false)
                    if (isAirplane) {
                        coordinator.emitSystemAlert(
                            AlertType.NO_SIGNAL,
                            "Airplane Mode",
                            "Cellular & wireless radios off"
                        )
                    }
                }
            }
        }
    }

    private val brightnessObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            val settings = coordinator.settingsState.value
            if (settings.islandEnabled && settings.showQuickControlsOnChange) {
                coordinator.openQuickControlCard(QuickControlMode.BRIGHTNESS, autoDismissMs = 2600L)
            }
        }
    }

    private val rotationObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            if (!coordinator.settingsState.value.islandEnabled) return
            val autoRotate = runCatching {
                Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
            }.getOrDefault(1)
            coordinator.emitSystemAlert(
                AlertType.ROTATION_LOCK,
                if (autoRotate == 0) "Rotation Locked" else "Auto-Rotate Enabled",
                if (autoRotate == 0) "Portrait lock active" else "Screen rotates freely"
            )
        }
    }

    private val screenshotObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean, uri: android.net.Uri?) {
            val settings = coordinator.settingsState.value
            if (!settings.islandEnabled) return
            val screenshotEnabled = settings.alerts.find { it.type == AlertType.SCREENSHOT }?.enabled == true
            if (!screenshotEnabled || uri == null) return
            if (!uri.toString().contains("images", ignoreCase = true)) return

            val now = System.currentTimeMillis()
            if (now - lastScreenshotTimestampMs < 2500L) return

            val isLikelyScreenshot = runCatching {
                val projection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    arrayOf(MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    arrayOf(MediaStore.Images.Media.DISPLAY_NAME)
                }
                context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use false
                    val name = cursor.getString(0).orEmpty()
                    val relPath = if (projection.size > 1) cursor.getString(1).orEmpty() else ""
                    name.contains("screenshot", ignoreCase = true) ||
                        relPath.contains("screenshot", ignoreCase = true)
                } ?: false
            }.getOrDefault(false)

            if (isLikelyScreenshot) {
                lastScreenshotTimestampMs = now
                coordinator.emitSystemAlert(
                    AlertType.SCREENSHOT,
                    "Screenshot Captured",
                    "Saved to your gallery"
                )
            }
        }
    }

    private val recordingCallback = object : AudioManager.AudioRecordingCallback() {
        override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>?) {
            val active = !configs.isNullOrEmpty()
            coordinator.updatePrivacyUsage(
                micInUse = active,
                sourceLabel = if (active) "Microphone in use" else ""
            )
        }
    }

    private val cameraAvailabilityCallback = object : CameraManager.AvailabilityCallback() {
        override fun onCameraUnavailable(cameraId: String) {
            // Avoid triggering privacy dot solely for back flash torch
            val torchState = coordinator.hardwareController.torchState.value
            if (torchState.isOn && torchState.cameraId == cameraId) return
            coordinator.updatePrivacyUsage(cameraInUse = true, sourceLabel = "Camera in use")
        }

        override fun onCameraAvailable(cameraId: String) {
            coordinator.updatePrivacyUsage(cameraInUse = false)
        }
    }

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            if (!coordinator.settingsState.value.islandEnabled) return
            val hasExternal = addedDevices?.any { isExternalHeadsetDevice(it.type) } == true
            if (hasExternal && !lastHeadphoneAlertConnected) {
                lastHeadphoneAlertConnected = true
                val name = addedDevices.firstOrNull { isExternalHeadsetDevice(it.type) }
                    ?.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Audio Device"
                coordinator.emitSystemAlert(AlertType.HEADPHONES, "Audio Connected", name)
            }
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            if (removedDevices?.any { isExternalHeadsetDevice(it.type) } == true) {
                lastHeadphoneAlertConnected = false
            }
        }

        private fun isExternalHeadsetDevice(type: Int): Boolean {
            if (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES
            ) {
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && type == AudioDeviceInfo.TYPE_USB_HEADSET) {
                return true
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && type == AudioDeviceInfo.TYPE_BLE_HEADSET) {
                return true
            }
            return false
        }
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onLost(network: Network) {
            if (!coordinator.settingsState.value.islandEnabled) return
            val active = connectivityManager?.activeNetwork
            val caps = connectivityManager?.getNetworkCapabilities(active)
            val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            if (!hasInternet) {
                coordinator.emitSystemAlert(AlertType.NO_SIGNAL, "No Connection", "Mobile & Wi-Fi offline")
            }
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) {
            if (!coordinator.settingsState.value.islandEnabled) return
            val display = displayManager?.getDisplay(displayId)
            if (display != null && (display.flags and Display.FLAG_PRESENTATION) == 0 && displayId != Display.DEFAULT_DISPLAY) {
                coordinator.emitSystemAlert(
                    AlertType.SCREEN_RECORDING,
                    "Screen Cast / Recording",
                    "Virtual display capture active"
                )
            }
        }
        override fun onDisplayRemoved(displayId: Int) {}
        override fun onDisplayChanged(displayId: Int) {}
    }

    fun start() {
        if (started) return
        started = true
        lastVolume = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.hardware.usb.action.USB_STATE")
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }
        ContextCompat.registerReceiver(context, systemReceiver, filter, ContextCompat.RECEIVER_EXPORTED)

        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS),
                false,
                brightnessObserver
            )
            context.contentResolver.registerContentObserver(
                Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION),
                false,
                rotationObserver
            )
            context.contentResolver.registerContentObserver(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                true,
                screenshotObserver
            )
        }

        runCatching { audioManager?.registerAudioRecordingCallback(recordingCallback, mainHandler) }
        runCatching { cameraManager?.registerAvailabilityCallback(cameraAvailabilityCallback, mainHandler) }
        runCatching { audioManager?.registerAudioDeviceCallback(audioDeviceCallback, mainHandler) }
        runCatching { connectivityManager?.registerDefaultNetworkCallback(networkCallback) }
        runCatching { displayManager?.registerDisplayListener(displayListener, mainHandler) }
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { context.unregisterReceiver(systemReceiver) }
        runCatching { context.contentResolver.unregisterContentObserver(brightnessObserver) }
        runCatching { context.contentResolver.unregisterContentObserver(rotationObserver) }
        runCatching { context.contentResolver.unregisterContentObserver(screenshotObserver) }
        runCatching { audioManager?.unregisterAudioRecordingCallback(recordingCallback) }
        runCatching { cameraManager?.unregisterAvailabilityCallback(cameraAvailabilityCallback) }
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
    }

    private fun handleBatteryChanged(intent: Intent, forceShow: Boolean = false) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        if (level < 0) return
        val pct = ((level / scale.toFloat()) * 100f).toInt().coerceIn(0, 100)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)

        if (!forceShow && pct == lastBatteryPct && plugged == lastBatteryPlugged && status == lastBatteryStatus) {
            return
        }
        lastBatteryPct = pct
        lastBatteryPlugged = plugged
        lastBatteryStatus = status

        val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 300)
        val tempC = tempTenths / 10f
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0

        if (isCharging) {
            val tier = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "Fast / Turbo Charge"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless Charge"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB Standard Charge"
                else -> "Charging"
            }
            val wattLabel = when (plugged) {
                BatteryManager.BATTERY_PLUGGED_AC -> "AC Adapter"
                BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Qi Pad"
                BatteryManager.BATTERY_PLUGGED_USB -> "USB-C"
                else -> "Power"
            }

            if (forceShow || lastChargingState == false || lastChargingState == null) {
                coordinator.upsertActivity(
                    LiveActivity.Charging(
                        level = pct,
                        isCharging = true,
                        chargeTier = tier,
                        wattageLabel = wattLabel,
                        temperatureC = tempC
                    ),
                    autoDismissMs = 7000L
                )
            }
            if (pct >= 100 && !lastFullAlertTriggered) {
                lastFullAlertTriggered = true
                coordinator.emitSystemAlert(AlertType.BATTERY_FULL, "Battery Full", "100% charged")
            }
        } else {
            lastFullAlertTriggered = false
            if (pct <= 15 && lastLowBatteryAlertLevel != pct) {
                lastLowBatteryAlertLevel = pct
                coordinator.emitSystemAlert(AlertType.LOW_BATTERY, "Low Battery", "$pct% remaining")
            }
        }
        lastChargingState = isCharging
    }
}
