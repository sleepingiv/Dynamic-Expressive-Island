package com.example

import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import com.example.data.AppDiscoveryRepository
import com.example.data.IslandSettingsRepository
import com.example.engine.GestureRuleExecutor
import com.example.engine.IslandStateCoordinator
import com.example.model.OverlayRenderMode
import com.example.service.IslandOverlayService
import com.example.system.OemSetupRouter
import com.example.system.SystemHardwareController
import com.example.system.SystemMonitors

class IslandApplication : Application() {

    lateinit var settingsRepository: IslandSettingsRepository
        private set
    lateinit var appDiscoveryRepository: AppDiscoveryRepository
        private set
    lateinit var hardwareController: SystemHardwareController
        private set
    lateinit var oemSetupRouter: OemSetupRouter
        private set
    lateinit var stateCoordinator: IslandStateCoordinator
        private set
    lateinit var gestureExecutor: GestureRuleExecutor
        private set
    lateinit var systemMonitors: SystemMonitors
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = IslandSettingsRepository(this)
        appDiscoveryRepository = AppDiscoveryRepository(this)
        hardwareController = SystemHardwareController(this)
        oemSetupRouter = OemSetupRouter(this)
        stateCoordinator = IslandStateCoordinator(this, settingsRepository, hardwareController)
        gestureExecutor = GestureRuleExecutor(stateCoordinator)
        systemMonitors = SystemMonitors(this, stateCoordinator)
        systemMonitors.start()

        stateCoordinator.overlaySyncCallback = { enabled ->
            syncFallbackOverlayService(enabled)
        }
    }

    fun syncFallbackOverlayService(enabled: Boolean = stateCoordinator.settingsState.value.islandEnabled) {
        stateCoordinator.refreshReadiness()
        val readiness = stateCoordinator.readinessState.value
        val mode = stateCoordinator.settingsState.value.overlayRenderMode
        val shouldRunFallback = enabled &&
            !readiness.accessibilityEnabled &&
            readiness.overlayPermissionGranted &&
            mode != OverlayRenderMode.ACCESSIBILITY_PREFERRED

        val intent = Intent(this, IslandOverlayService::class.java)
        if (shouldRunFallback) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
            }
        } else {
            runCatching { stopService(intent) }
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        systemMonitors.stop()
        hardwareController.release()
    }
}
