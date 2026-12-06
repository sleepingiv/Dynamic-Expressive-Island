package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.IslandApplication
import com.example.model.AlertConfig
import com.example.model.AlertType
import com.example.model.CutoutCalibration
import com.example.model.CutoutProfileKey
import com.example.model.GestureRule
import com.example.model.HapticPattern
import com.example.model.InstalledAppInfo
import com.example.model.IslandDesignStyle
import com.example.model.IslandPalette
import com.example.model.IslandRuntimeState
import com.example.model.IslandSettings
import com.example.model.LiveIntegrationType
import com.example.model.OemDeviceProfile
import com.example.model.OverlayRenderMode
import com.example.model.ServiceReadinessState
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as IslandApplication
    val settingsRepo = app.settingsRepository
    val coordinator = app.stateCoordinator
    val hardware = app.hardwareController
    val oemRouter = app.oemSetupRouter
    val gestureExecutor = app.gestureExecutor

    val settings: StateFlow<IslandSettings> = coordinator.settingsState
    val isSettingsLoaded: StateFlow<Boolean> = coordinator.isSettingsLoaded
    val runtime: StateFlow<IslandRuntimeState> = coordinator.runtimeState
    val readiness: StateFlow<ServiceReadinessState> = coordinator.readinessState

    val detectedOem: OemDeviceProfile = OemDeviceProfile.detectFromDevice()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()
    private var appsLoadRequested = false

    private val _selectedProfileKey = MutableStateFlow(CutoutProfileKey())
    val selectedProfileKey: StateFlow<CutoutProfileKey> = _selectedProfileKey.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _showAccessibilityDisclosure = MutableStateFlow(false)
    val showAccessibilityDisclosure: StateFlow<Boolean> = _showAccessibilityDisclosure.asStateFlow()

    fun ensureInstalledAppsLoaded() {
        if (appsLoadRequested) return
        appsLoadRequested = true
        viewModelScope.launch {
            _installedApps.value = app.appDiscoveryRepository.loadLaunchableApps()
        }
    }

    fun refreshReadiness() {
        coordinator.refreshReadiness()
        app.syncFallbackOverlayService()
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun requestAccessibilityPermissionFlow() {
        _showAccessibilityDisclosure.value = true
    }

    fun dismissAccessibilityDisclosure() {
        _showAccessibilityDisclosure.value = false
    }

    fun acceptAccessibilityDisclosureAndOpenSettings() {
        _showAccessibilityDisclosure.value = false
        viewModelScope.launch {
            settingsRepo.setAccessibilityDisclosureAccepted(true)
        }
        hardware.openAccessibilitySettings()
    }

    fun declineAccessibilityAndUseFallback() {
        _showAccessibilityDisclosure.value = false
        viewModelScope.launch {
            settingsRepo.setOverlayRenderMode(OverlayRenderMode.OVERLAY_FALLBACK)
        }
        hardware.openOverlayPermissionSettings()
    }

    fun completeOnboarding() {
        viewModelScope.launch { settingsRepo.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { settingsRepo.setOnboardingCompleted(false) }
    }

    fun setIslandEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setIslandEnabled(enabled)
            app.syncFallbackOverlayService(enabled)
        }
    }

    fun setOverlayRenderMode(mode: OverlayRenderMode) {
        viewModelScope.launch {
            settingsRepo.setOverlayRenderMode(mode)
            app.syncFallbackOverlayService()
        }
    }

    fun setDesignStyle(style: IslandDesignStyle) {
        viewModelScope.launch { settingsRepo.setDesignStyle(style) }
    }

    fun setPalette(palette: IslandPalette) {
        viewModelScope.launch { settingsRepo.setPalette(palette) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepo.setThemeMode(mode) }
    }

    fun setSecondaryPillEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepo.setSecondaryPillEnabled(enabled) }
    }

    fun setHideInFullscreen(hide: Boolean) {
        viewModelScope.launch { settingsRepo.setHideInFullscreen(hide) }
    }

    fun toggleExcludedPackage(pkg: String) {
        viewModelScope.launch { settingsRepo.toggleExcludedPackage(pkg) }
    }

    fun updateNotificationPrefs(
        enabled: Boolean? = null,
        expandedCards: Boolean? = null,
        filterSilent: Boolean? = null,
        durationMs: Long? = null,
        allowAllApps: Boolean? = null
    ) {
        viewModelScope.launch {
            settingsRepo.updateSettings { cur ->
                cur.copy(
                    notificationsEnabled = enabled ?: cur.notificationsEnabled,
                    expandedNotificationCards = expandedCards ?: cur.expandedNotificationCards,
                    filterSilentNotifications = filterSilent ?: cur.filterSilentNotifications,
                    collapsedNotificationDurationMs = durationMs ?: cur.collapsedNotificationDurationMs,
                    allowAllNotificationApps = allowAllApps ?: cur.allowAllNotificationApps
                )
            }
        }
    }

    fun toggleNotificationApp(pkg: String) {
        viewModelScope.launch { settingsRepo.toggleNotificationApp(pkg) }
    }

    fun selectCalibrationProfile(key: CutoutProfileKey) {
        _selectedProfileKey.value = key
        viewModelScope.launch { settingsRepo.setActiveCalibrationKey(key) }
    }

    fun updateCalibration(calibration: CutoutCalibration) {
        val key = _selectedProfileKey.value
        viewModelScope.launch { settingsRepo.updateCutoutCalibration(key, calibration) }
    }

    fun resetActiveCalibration() {
        val key = _selectedProfileKey.value
        updateCalibration(CutoutCalibration(edge = key.edge))
        showMessage("Cutout profile reset to default")
    }

    fun toggleIntegration(type: LiveIntegrationType, enabled: Boolean) {
        viewModelScope.launch { settingsRepo.toggleIntegration(type, enabled) }
    }

    fun moveIntegration(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch { settingsRepo.moveIntegration(fromIndex, toIndex) }
    }

    fun updateAlertConfig(alert: AlertConfig) {
        viewModelScope.launch { settingsRepo.updateAlertConfig(alert) }
    }

    fun fireTestAlert(type: AlertType) {
        coordinator.emitSystemAlert(
            type = type,
            title = "${type.title} Preview",
            subtitle = "Custom icon, color & animation active"
        )
    }

    fun upsertGestureRule(rule: GestureRule) {
        viewModelScope.launch { settingsRepo.upsertGestureRule(rule) }
    }

    fun deleteGestureRule(id: String) {
        viewModelScope.launch { settingsRepo.deleteGestureRule(id) }
    }

    fun setHapticConfig(enabled: Boolean, pattern: HapticPattern) {
        hardware.playHaptic(enabled, pattern)
        viewModelScope.launch { settingsRepo.setHapticConfig(enabled, pattern) }
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            settingsRepo.exportBackupToUri(uri)
                .onSuccess { showMessage("Backup saved locally as JSON") }
                .onFailure { showMessage("Backup failed: ${it.localizedMessage}") }
        }
    }

    fun importBackup(uri: Uri) {
        viewModelScope.launch {
            settingsRepo.importBackupFromUri(uri)
                .onSuccess { showMessage("Configuration restored from backup") }
                .onFailure { showMessage("Restore failed: ${it.localizedMessage}") }
        }
    }

    fun resetAllDefaults() {
        viewModelScope.launch {
            settingsRepo.resetAllDefaults()
            showMessage("All settings reset to defaults")
        }
    }
}
