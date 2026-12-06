package com.example.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AlertConfig
import com.example.model.CutoutCalibration
import com.example.model.CutoutProfileKey
import com.example.model.GestureRule
import com.example.model.HapticPattern
import com.example.model.IslandDesignStyle
import com.example.model.IslandPalette
import com.example.model.IslandSettings
import com.example.model.LiveIntegrationType
import com.example.model.OverlayRenderMode
import com.example.model.ThemeMode
import com.squareup.moshi.FromJson
import com.squareup.moshi.Moshi
import com.squareup.moshi.ToJson
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(name = "expressive_island_prefs")

class IslandPaletteMigrationAdapter {
    @FromJson
    fun fromJson(raw: String): IslandPalette = when (raw.uppercase()) {
        "OBSIDIAN_OLED", "MIUI_HYPER_CYAN", "HYPER_SKY" -> IslandPalette.HYPER_SKY
        "MATERIAL_YOU" -> IslandPalette.MATERIAL_YOU
        "AQUA_GLASS" -> IslandPalette.AQUA_GLASS
        "EXPRESSIVE_CORAL", "ATOMIC_CORAL" -> IslandPalette.ATOMIC_CORAL
        "MIDNIGHT_INDIGO", "EXPRESSIVE_VIOLET" -> IslandPalette.EXPRESSIVE_VIOLET
        "EMERALD_PULSE", "JADE_MIST" -> IslandPalette.JADE_MIST
        "AMBER_SOLAR", "SOLAR_AMBER" -> IslandPalette.SOLAR_AMBER
        else -> IslandPalette.HYPER_SKY
    }

    @ToJson
    fun toJson(palette: IslandPalette): String = palette.name
}

class IslandDesignStyleAdapter {
    @FromJson
    fun fromJson(raw: String): IslandDesignStyle =
        IslandDesignStyle.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
            ?: IslandDesignStyle.HYPER_OS_FROSTED

    @ToJson
    fun toJson(style: IslandDesignStyle): String = style.name
}

class IslandSettingsRepository(private val context: Context) {

    private val moshi: Moshi = buildMoshi()
    private val settingsAdapter = moshi.adapter(IslandSettings::class.java).indent("  ")
    private val settingsKey = stringPreferencesKey("island_settings_json_v1")

    val settingsFlow: Flow<IslandSettings> = context.islandDataStore.data.map { prefs ->
        val raw = prefs[settingsKey]
        if (raw.isNullOrBlank()) {
            IslandSettings()
        } else {
            runCatching { settingsAdapter.fromJson(raw) }.getOrNull() ?: IslandSettings()
        }
    }

    suspend fun currentSettings(): IslandSettings = settingsFlow.first()

    suspend fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
        context.islandDataStore.edit { prefs ->
            val current = prefs[settingsKey]?.let {
                runCatching { settingsAdapter.fromJson(it) }.getOrNull()
            } ?: IslandSettings()
            val updated = transform(current)
            prefs[settingsKey] = settingsAdapter.toJson(updated)
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        updateSettings { it.copy(onboardingCompleted = completed) }
    }

    suspend fun setAccessibilityDisclosureAccepted(accepted: Boolean) {
        updateSettings { it.copy(accessibilityDisclosureAccepted = accepted) }
    }

    suspend fun setIslandEnabled(enabled: Boolean) {
        updateSettings { it.copy(islandEnabled = enabled) }
    }

    suspend fun setOverlayRenderMode(mode: OverlayRenderMode) {
        updateSettings { it.copy(overlayRenderMode = mode) }
    }

    suspend fun setDesignStyle(style: IslandDesignStyle) {
        updateSettings { it.copy(designStyle = style) }
    }

    suspend fun setPalette(palette: IslandPalette) {
        updateSettings { it.copy(palette = palette) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        updateSettings { it.copy(themeMode = mode) }
    }

    suspend fun setSecondaryPillEnabled(enabled: Boolean) {
        updateSettings { it.copy(secondaryPillEnabled = enabled) }
    }

    suspend fun setHideInFullscreen(hide: Boolean) {
        updateSettings { it.copy(hideInFullscreen = hide) }
    }

    suspend fun toggleExcludedPackage(packageName: String) {
        updateSettings { settings ->
            val updated = if (packageName in settings.excludedPackages) {
                settings.excludedPackages - packageName
            } else {
                settings.excludedPackages + packageName
            }
            settings.copy(excludedPackages = updated)
        }
    }

    suspend fun toggleNotificationApp(packageName: String) {
        updateSettings { settings ->
            val updated = if (packageName in settings.notificationAllowedPackages) {
                settings.notificationAllowedPackages - packageName
            } else {
                settings.notificationAllowedPackages + packageName
            }
            settings.copy(notificationAllowedPackages = updated)
        }
    }

    suspend fun updateCutoutCalibration(key: CutoutProfileKey, calibration: CutoutCalibration) {
        updateSettings { settings ->
            val keyStr = key.storageKey()
            val newMap = settings.cutoutProfiles.toMutableMap().apply {
                put(keyStr, calibration)
            }
            settings.copy(
                activeCalibrationKey = keyStr,
                cutoutProfiles = newMap
            )
        }
    }

    suspend fun setActiveCalibrationKey(key: CutoutProfileKey) {
        updateSettings { settings ->
            val keyStr = key.storageKey()
            val newMap = if (settings.cutoutProfiles.containsKey(keyStr)) {
                settings.cutoutProfiles
            } else {
                settings.cutoutProfiles + (keyStr to CutoutCalibration(edge = key.edge))
            }
            settings.copy(activeCalibrationKey = keyStr, cutoutProfiles = newMap)
        }
    }

    suspend fun toggleIntegration(type: LiveIntegrationType, enabled: Boolean) {
        updateSettings { settings ->
            val updated = settings.integrations.map {
                if (it.type == type) it.copy(enabled = enabled) else it
            }
            settings.copy(integrations = updated)
        }
    }

    suspend fun moveIntegration(fromIndex: Int, toIndex: Int) {
        updateSettings { settings ->
            val list = settings.integrations.sortedBy { it.orderIndex }.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices) return@updateSettings settings
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            val reindexed = list.mapIndexed { idx, config -> config.copy(orderIndex = idx) }
            settings.copy(integrations = reindexed)
        }
    }

    suspend fun updateAlertConfig(updatedAlert: AlertConfig) {
        updateSettings { settings ->
            val list = settings.alerts.map {
                if (it.type == updatedAlert.type) updatedAlert else it
            }
            settings.copy(alerts = list)
        }
    }

    suspend fun upsertGestureRule(rule: GestureRule) {
        updateSettings { settings ->
            val existingIdx = settings.gestureRules.indexOfFirst { it.id == rule.id }
            val updated = if (existingIdx >= 0) {
                settings.gestureRules.toMutableList().apply { set(existingIdx, rule) }
            } else {
                settings.gestureRules + rule
            }
            settings.copy(gestureRules = updated)
        }
    }

    suspend fun deleteGestureRule(ruleId: String) {
        updateSettings { settings ->
            settings.copy(gestureRules = settings.gestureRules.filterNot { it.id == ruleId })
        }
    }

    suspend fun setHapticConfig(enabled: Boolean, pattern: HapticPattern) {
        updateSettings { it.copy(hapticEnabled = enabled, hapticPattern = pattern) }
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val current = currentSettings()
            val json = settingsAdapter.toJson(current)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open output stream for backup.")
        }
    }

    suspend fun importBackupFromUri(uri: Uri): Result<IslandSettings> = withContext(Dispatchers.IO) {
        runCatching {
            val json = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to open backup file.")
            val parsed = parseBackupJson(json).getOrThrow()
            updateSettings { parsed.copy(onboardingCompleted = true) }
            parsed
        }
    }

    suspend fun resetAllDefaults() {
        updateSettings { IslandSettings(onboardingCompleted = true) }
    }

    companion object {
        fun buildMoshi(): Moshi = Moshi.Builder()
            .add(IslandPaletteMigrationAdapter())
            .add(IslandDesignStyleAdapter())
            .addLast(KotlinJsonAdapterFactory())
            .build()

        fun parseBackupJson(json: String): Result<IslandSettings> = runCatching {
            require(json.isNotBlank() && json.length <= 512_000) { "Backup file is empty or too large." }
            val adapter = buildMoshi().adapter(IslandSettings::class.java)
            val parsed = adapter.fromJson(json) ?: error("Backup JSON does not match Expressive Dynamic Island format.")
            parsed.copy(
                schemaVersion = 2,
                collapsedNotificationDurationMs = parsed.collapsedNotificationDurationMs.coerceIn(1500L, 12_000L)
            )
        }
    }
}
