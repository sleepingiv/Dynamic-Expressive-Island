package com.example.engine

import android.accessibilityservice.AccessibilityService
import android.os.Build
import com.example.model.GestureActionType
import com.example.model.GestureCondition
import com.example.model.GestureRule
import com.example.model.GestureTrigger
import com.example.model.LiveActivity
import com.example.model.QuickControlMode

class GestureRuleExecutor(
    private val coordinator: IslandStateCoordinator
) {
    fun handleGesture(trigger: GestureTrigger) {
        val settings = coordinator.settingsState.value
        val runtime = coordinator.runtimeState.value

        val matchingRule = selectBestRule(
            rules = settings.gestureRules,
            trigger = trigger,
            runtimeMediaPlaying = runtime.allActivities.any { it is LiveActivity.Media && it.isPlaying },
            runtimeCharging = runtime.allActivities.any { it is LiveActivity.Charging && it.isCharging },
            runtimeTimer = runtime.allActivities.any { it is LiveActivity.TimerActivity },
            runtimeFlashlight = runtime.allActivities.any { it is LiveActivity.Flashlight && it.isOn },
            foregroundPkg = runtime.foregroundPackage
        )

        if (matchingRule == null) {
            if (trigger == GestureTrigger.TAP) {
                coordinator.hardwareController.playHaptic(settings.hapticEnabled, settings.hapticPattern)
                coordinator.handleExpandOrCollapse()
            }
            return
        }

        coordinator.hardwareController.playHaptic(settings.hapticEnabled, settings.hapticPattern)
        executeAction(matchingRule.action, matchingRule.actionPayload)
    }

    private fun selectBestRule(
        rules: List<GestureRule>,
        trigger: GestureTrigger,
        runtimeMediaPlaying: Boolean,
        runtimeCharging: Boolean,
        runtimeTimer: Boolean,
        runtimeFlashlight: Boolean,
        foregroundPkg: String
    ): GestureRule? {
        val candidates = rules.filter { it.enabled && it.trigger == trigger }
        val specificMatched = candidates.firstOrNull { rule ->
            when (rule.condition) {
                GestureCondition.SPECIFIC_APP -> rule.conditionPackage.isNotBlank() && rule.conditionPackage == foregroundPkg
                GestureCondition.MEDIA_PLAYING -> runtimeMediaPlaying
                GestureCondition.CHARGING -> runtimeCharging
                GestureCondition.TIMER_RUNNING -> runtimeTimer
                GestureCondition.FLASHLIGHT_ON -> runtimeFlashlight
                GestureCondition.ALWAYS -> false
            }
        }
        return specificMatched ?: candidates.firstOrNull { it.condition == GestureCondition.ALWAYS }
    }

    fun executeAction(action: GestureActionType, payload: String = "") {
        val hw = coordinator.hardwareController
        when (action) {
            GestureActionType.EXPAND_OR_COLLAPSE -> coordinator.handleExpandOrCollapse()
            GestureActionType.DISMISS_CURRENT -> coordinator.dismissCurrentPrimary()
            GestureActionType.MEDIA_PLAY_PAUSE -> hw.mediaPlayPause()
            GestureActionType.MEDIA_NEXT -> hw.mediaNext()
            GestureActionType.MEDIA_PREVIOUS -> hw.mediaPrevious()
            GestureActionType.TOGGLE_FLASHLIGHT -> hw.toggleFlashlight()
            GestureActionType.CYCLE_RINGER -> {
                hw.cycleRingerMode()
                coordinator.openQuickControlCard(QuickControlMode.RINGER)
            }
            GestureActionType.OPEN_VOLUME_CARD -> coordinator.openQuickControlCard(QuickControlMode.VOLUME)
            GestureActionType.OPEN_BRIGHTNESS_CARD -> coordinator.openQuickControlCard(QuickControlMode.BRIGHTNESS)
            GestureActionType.TOGGLE_DND -> hw.toggleDnd()
            GestureActionType.TOGGLE_ROTATION_LOCK -> hw.toggleRotationLock()
            GestureActionType.LAUNCH_APP -> hw.launchApp(payload)
            GestureActionType.SHOW_WIDGET_CARD -> coordinator.openWidgetShortcutCard()
            GestureActionType.LAUNCH_ASSISTANT -> hw.launchAssistant()
            GestureActionType.RUN_TASKER_TASK -> hw.triggerTaskerTask(payload)
            GestureActionType.GLOBAL_BACK -> coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            GestureActionType.GLOBAL_HOME -> coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            GestureActionType.GLOBAL_RECENTS -> coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
            GestureActionType.OPEN_NOTIFICATIONS -> coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            GestureActionType.OPEN_QUICK_SETTINGS -> coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            GestureActionType.LOCK_SCREEN -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
            }
            GestureActionType.TAKE_SCREENSHOT -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                coordinator.performAccessibilityGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
            }
        }
        coordinator.reportGestureFeedback(action.label)
    }
}
