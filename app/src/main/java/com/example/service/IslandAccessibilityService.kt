package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.Rect
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import com.example.IslandApplication
import com.example.model.OverlayRenderMode
import com.example.ui.overlay.IslandOverlayHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class IslandAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var modeObserverJob: Job? = null
    private var overlayHost: IslandOverlayHost? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = applicationContext as IslandApplication
        val coordinator = app.stateCoordinator
        coordinator.refreshReadiness()

        coordinator.accessibilityActionHandler = { action ->
            performGlobalAction(action)
        }

        modeObserverJob?.cancel()
        modeObserverJob = serviceScope.launch {
            coordinator.settingsState
                .map { it.overlayRenderMode }
                .distinctUntilChanged()
                .collect { mode ->
                    syncAccessibilityOverlay(mode)
                    app.syncFallbackOverlayService()
                }
        }
    }

    private fun syncAccessibilityOverlay(mode: OverlayRenderMode) {
        if (mode == OverlayRenderMode.OVERLAY_FALLBACK) {
            overlayHost?.detach()
            overlayHost = null
        } else if (overlayHost == null) {
            overlayHost = IslandOverlayHost(
                context = this,
                windowType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            ).also { it.attach() }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val app = applicationContext as? IslandApplication ?: return
        val coordinator = app.stateCoordinator
        if (!coordinator.settingsState.value.islandEnabled) return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val pkg = event.packageName?.toString().orEmpty()
            if (pkg.isNotBlank() && pkg != "com.android.systemui" && pkg != packageName) {
                val isFullscreen = checkFullscreenWindow()
                coordinator.updateForegroundApp(pkg, isFullscreen)
            }
        }
    }

    private fun checkFullscreenWindow(): Boolean {
        return runCatching {
            val metrics = resources.displayMetrics
            val screenW = metrics.widthPixels
            val screenH = metrics.heightPixels
            val appWindow = windows?.firstOrNull {
                it.type == AccessibilityWindowInfo.TYPE_APPLICATION && it.isActive
            } ?: return@runCatching false
            val rect = Rect()
            appWindow.getBoundsInScreen(rect)
            // Fullscreen video/game windows typically occupy >= 98% of screen height without status bar gap
            rect.top <= 4 && rect.height() >= (screenH * 0.98f) && rect.width() >= (screenW * 0.95f)
        }.getOrDefault(false)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        overlayHost?.updateConfiguration()
    }

    override fun onInterrupt() {
        // No-op
    }

    override fun onDestroy() {
        super.onDestroy()
        modeObserverJob?.cancel()
        serviceScope.cancel()
        val app = applicationContext as? IslandApplication
        app?.stateCoordinator?.accessibilityActionHandler = null
        overlayHost?.detach()
        overlayHost = null
        app?.syncFallbackOverlayService()
    }
}
