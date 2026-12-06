package com.example.system

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.net.toUri
import com.example.model.HapticPattern
import com.example.service.IslandNotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TorchHardwareState(
    val available: Boolean = false,
    val cameraId: String? = null,
    val isOn: Boolean = false,
    val currentLevel: Int = 1,
    val maxLevel: Int = 1
)

class SystemHardwareController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager

    private val _torchState = MutableStateFlow(initTorchInfo())
    val torchState: StateFlow<TorchHardwareState> = _torchState.asStateFlow()

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == _torchState.value.cameraId) {
                _torchState.value = _torchState.value.copy(isOn = enabled)
            }
        }

        override fun onTorchStrengthLevelChanged(cameraId: String, newStrengthLevel: Int) {
            if (cameraId == _torchState.value.cameraId) {
                _torchState.value = _torchState.value.copy(
                    currentLevel = newStrengthLevel.coerceAtLeast(1)
                )
            }
        }
    }

    init {
        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, null)
        }
    }

    fun release() {
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }

    private fun initTorchInfo(): TorchHardwareState {
        val cm = cameraManager ?: return TorchHardwareState()
        return runCatching {
            for (id in cm.cameraIdList) {
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    val maxLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                    } else 1
                    val defaultLevel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        chars.get(CameraCharacteristics.FLASH_INFO_STRENGTH_DEFAULT_LEVEL) ?: 1
                    } else 1
                    return@runCatching TorchHardwareState(
                        available = true,
                        cameraId = id,
                        isOn = false,
                        currentLevel = defaultLevel.coerceIn(1, maxLevel.coerceAtLeast(1)),
                        maxLevel = maxLevel.coerceAtLeast(1)
                    )
                }
            }
            TorchHardwareState()
        }.getOrDefault(TorchHardwareState())
    }

    fun toggleFlashlight(): TorchHardwareState {
        val state = _torchState.value
        val id = state.cameraId ?: return state
        val cm = cameraManager ?: return state
        val targetOn = !state.isOn
        runCatching {
            if (targetOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && state.maxLevel > 1) {
                cm.turnOnTorchWithStrengthLevel(id, state.currentLevel.coerceIn(1, state.maxLevel))
            } else {
                cm.setTorchMode(id, targetOn)
            }
            _torchState.value = state.copy(isOn = targetOn)
        }
        return _torchState.value
    }

    fun setFlashlightStrength(level: Int): TorchHardwareState {
        val state = _torchState.value
        val id = state.cameraId ?: return state
        val cm = cameraManager ?: return state
        val clamped = level.coerceIn(1, state.maxLevel.coerceAtLeast(1))
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && state.maxLevel > 1) {
                cm.turnOnTorchWithStrengthLevel(id, clamped)
            } else {
                cm.setTorchMode(id, true)
            }
            _torchState.value = state.copy(isOn = true, currentLevel = clamped)
        }
        return _torchState.value
    }

    fun playHaptic(enabled: Boolean, pattern: HapticPattern) {
        if (!enabled || pattern == HapticPattern.NONE) return
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() != true) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = pattern.timings
                if (timings.size == 2) {
                    vibrator.vibrate(VibrationEffect.createOneShot(timings[1], VibrationEffect.DEFAULT_AMPLITUDE))
                } else if (timings.size > 2) {
                    vibrator.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern.timings.lastOrNull() ?: 16L)
            }
        }
    }

    fun getVolumePercent(): Triple<Int, Int, Int> {
        val am = audioManager ?: return Triple(50, 15, 7)
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        val pct = ((current.toFloat() / max) * 100f).toInt().coerceIn(0, 100)
        return Triple(pct, max, current)
    }

    fun setVolumePercent(percent: Int) {
        val am = audioManager ?: return
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100f) * max).toInt().coerceIn(0, max)
        runCatching {
            am.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun getRingerMode(): Int = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

    fun cycleRingerMode(): Int {
        val am = audioManager ?: return AudioManager.RINGER_MODE_NORMAL
        val next = when (am.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
            AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
            else -> AudioManager.RINGER_MODE_NORMAL
        }
        runCatching { am.ringerMode = next }
        return next
    }

    fun getBrightnessPercent(): Pair<Int, Boolean> {
        val raw = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)
        val mode = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
        }.getOrDefault(Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        val pct = ((raw / 255f) * 100f).toInt().coerceIn(1, 100)
        return pct to (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
    }

    fun setBrightnessPercent(percent: Int): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val value = ((percent.coerceIn(1, 100) / 100f) * 255f).toInt().coerceIn(4, 255)
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            true
        }.getOrDefault(false)
    }

    fun toggleAdaptiveBrightness(): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val (_, isAdaptive) = getBrightnessPercent()
        val nextMode = if (isAdaptive) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        } else {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }
        return runCatching {
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, nextMode)
            true
        }.getOrDefault(false)
    }

    fun toggleDnd(): Boolean {
        val nm = notificationManager ?: return false
        if (!nm.isNotificationPolicyAccessGranted) return false
        val next = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
            NotificationManager.INTERRUPTION_FILTER_PRIORITY
        } else {
            NotificationManager.INTERRUPTION_FILTER_ALL
        }
        nm.setInterruptionFilter(next)
        return next != NotificationManager.INTERRUPTION_FILTER_ALL
    }

    fun toggleRotationLock(): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val current = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 1)
        }.getOrDefault(1)
        val next = if (current == 1) 0 else 1
        Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
        return next == 0
    }

    fun activeMediaController(): MediaController? {
        return runCatching {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val comp = ComponentName(context, IslandNotificationListenerService::class.java)
            val list = msm?.getActiveSessions(comp) ?: return@runCatching null
            list.firstOrNull {
                it.playbackState?.state == android.media.session.PlaybackState.STATE_PLAYING
            } ?: list.firstOrNull()
        }.getOrNull()
    }

    fun mediaPlayPause() {
        val controller = activeMediaController() ?: return
        val state = controller.playbackState?.state
        if (state == android.media.session.PlaybackState.STATE_PLAYING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    fun mediaNext() {
        activeMediaController()?.transportControls?.skipToNext()
    }

    fun mediaPrevious() {
        activeMediaController()?.transportControls?.skipToPrevious()
    }

    fun mediaSeekTo(positionMs: Long) {
        activeMediaController()?.transportControls?.seekTo(positionMs)
    }

    fun launchApp(packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrDefault(false)
    }

    fun launchAssistant(): Boolean {
        val intent = Intent(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(intent); true }.getOrElse {
            val voice = Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(voice); true }.getOrDefault(false)
        }
    }

    fun triggerTaskerTask(taskName: String): Boolean {
        if (taskName.isBlank()) return false
        val intent = Intent("net.dinglisch.android.tasker.ACTION_TASK").apply {
            putExtra("task_name", taskName)
        }
        return runCatching { context.sendBroadcast(intent); true }.getOrDefault(false)
    }

    // Settings & MIUI 14 Deep Links
    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openNotificationListenerSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            "package:${context.packageName}".toUri()
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openDndPolicySettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openMiuiAutostartSettings() {
        val intents = listOf(
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                putExtra("extra_pkgname", context.packageName)
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        )
        for (candidate in intents) {
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(candidate); true }.getOrDefault(false)) break
        }
    }

    fun openMiuiBatterySaverSettings() {
        val intents = listOf(
            Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")).apply {
                putExtra("package_name", context.packageName)
                putExtra("package_label", "Expressive Dynamic Island")
            },
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        )
        for (candidate in intents) {
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(candidate); true }.getOrDefault(false)) break
        }
    }

    fun openMiuiPopupPermissionsSettings() {
        val intents = listOf(
            Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                putExtra("extra_pkgname", context.packageName)
            },
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
        )
        for (candidate in intents) {
            candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { context.startActivity(candidate); true }.getOrDefault(false)) break
        }
    }
}
