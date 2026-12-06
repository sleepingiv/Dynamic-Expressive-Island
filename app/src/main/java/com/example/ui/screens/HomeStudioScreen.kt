package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SettingsBrightness
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CutoutCalibration
import com.example.model.IslandDesignStyle
import com.example.model.IslandRuntimeState
import com.example.model.IslandSettings
import com.example.model.LiveIntegrationType
import com.example.model.OemDeviceProfile
import com.example.model.OverlayRenderMode
import com.example.model.QuickControlMode
import com.example.model.ServiceReadinessState
import com.example.ui.StudioViewModel
import com.example.ui.overlay.DynamicIslandSurface

@Composable
fun HomeStudioScreen(
    viewModel: StudioViewModel,
    settings: IslandSettings,
    runtime: IslandRuntimeState,
    readiness: ServiceReadinessState,
    modifier: Modifier = Modifier
) {
    val notificationPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { viewModel.refreshReadiness() }
    )
    val activeCal = settings.cutoutProfiles[settings.activeCalibrationKey] ?: CutoutCalibration()
    var selectedOem by rememberSaveable { mutableStateOf(viewModel.detectedOem) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Bright Frosted Hero Header with Master Power Toggle
            item {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(178.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_frosted_hero_1796553279201),
                            contentDescription = "Expressive Dynamic Island frosted glass artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.28f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (readiness.canRenderOverlay && settings.islandEnabled) {
                                                        Color(0xFF059669)
                                                    } else {
                                                        MaterialTheme.colorScheme.primary
                                                    }
                                                )
                                        )
                                        Text(
                                            text = when {
                                                !settings.islandEnabled -> "Island Paused"
                                                readiness.accessibilityEnabled -> "Hybrid Accessibility Active"
                                                readiness.overlayPermissionGranted -> "Overlay Fallback Active"
                                                else -> "${settings.designStyle.displayName} • Ready"
                                            },
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                Switch(
                                    checked = settings.islandEnabled,
                                    onCheckedChange = { viewModel.setIslandEnabled(it) },
                                    modifier = Modifier.testTag("master_island_toggle")
                                )
                            }

                            Column {
                                Text(
                                    text = "Expressive Dynamic Island",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                Text(
                                    text = "${settings.designStyle.oemTag} • Adaptive frosted surface • 100% private",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            // 2. Live Interactive Simulator Stage + Instant OEM Style Switcher
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Live Island Playground", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Tap, long-press, or swipe • Switch OEM styles live",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (runtime.primaryActivity != null || runtime.privacyUsage.micInUse) {
                                TextButton(onClick = {
                                    viewModel.coordinator.clearTransientNotifications()
                                    viewModel.coordinator.removeActivitiesByPrefix("demo_")
                                    viewModel.coordinator.updatePrivacyUsage(micInUse = false, cameraInUse = false, sourceLabel = "")
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear")
                                }
                            }
                        }

                        // Frosted Preview Stage
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(22.dp)
                                )
                                .padding(vertical = 20.dp, horizontal = 12.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DynamicIslandSurface(
                                    runtimeState = runtime,
                                    settings = settings,
                                    calibration = activeCal,
                                    onGesture = { viewModel.gestureExecutor.handleGesture(it) },
                                    onPlayPause = { viewModel.hardware.mediaPlayPause() },
                                    onNext = { viewModel.hardware.mediaNext() },
                                    onPrevious = { viewModel.hardware.mediaPrevious() },
                                    onSeek = { viewModel.hardware.mediaSeekTo(it) },
                                    onTorchToggle = { viewModel.hardware.toggleFlashlight() },
                                    onTorchStrengthChange = { viewModel.hardware.setFlashlightStrength(it) },
                                    onVolumeChange = { viewModel.hardware.setVolumePercent(it) },
                                    onBrightnessChange = { viewModel.hardware.setBrightnessPercent(it) },
                                    onToggleAdaptiveBrightness = { viewModel.hardware.toggleAdaptiveBrightness() },
                                    onCycleRinger = {
                                        viewModel.hardware.cycleRingerMode()
                                        viewModel.coordinator.openQuickControlCard(QuickControlMode.RINGER)
                                    },
                                    onDismiss = { viewModel.coordinator.setExpanded(false) },
                                    onQuickWidgetAction = { target ->
                                        when (target) {
                                            "volume" -> viewModel.coordinator.openQuickControlCard(QuickControlMode.VOLUME)
                                            "brightness" -> viewModel.coordinator.openQuickControlCard(QuickControlMode.BRIGHTNESS)
                                        }
                                    }
                                )

                                if (runtime.lastGestureFeedback.isNotBlank()) {
                                    Text(
                                        text = "Gesture → ${runtime.lastGestureFeedback}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        // Instant 4-Style Switcher Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslandDesignStyle.entries.forEach { style ->
                                FilterChip(
                                    selected = settings.designStyle == style,
                                    onClick = { viewModel.setDesignStyle(style) },
                                    label = { Text(style.displayName) },
                                    modifier = Modifier.testTag("home_style_${style.name.lowercase()}")
                                )
                            }
                        }

                        // Quick Demo Triggers
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = { viewModel.coordinator.triggerInteractiveDemo(LiveIntegrationType.MEDIA_PLAYER) },
                                label = { Text("Music + Lyrics") },
                                leadingIcon = { Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("demo_music_chip")
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.triggerInteractiveDemo(LiveIntegrationType.CHARGING) },
                                label = { Text("Fast Charge") },
                                modifier = Modifier.testTag("demo_charging_chip")
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.triggerInteractiveDemo(LiveIntegrationType.FLASHLIGHT) },
                                label = { Text("Torch") }
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.triggerInteractiveDemo(LiveIntegrationType.CLOCK) },
                                label = { Text("Timer") }
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.triggerInteractiveDemo(LiveIntegrationType.GRAVL) },
                                label = { Text("Gravl Rest") }
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.triggerInteractiveDemo(LiveIntegrationType.NAVIGATION) },
                                label = { Text("Maps Turn") }
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.openQuickControlCard(QuickControlMode.VOLUME) },
                                label = { Text("Volume / Bright") }
                            )
                            AssistChip(
                                onClick = { viewModel.coordinator.sendTestNotificationAndPreview() },
                                label = { Text("Test Notification") }
                            )
                        }
                    }
                }
            }

            // 3. Hybrid Overlay Mode Selector
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Hybrid Overlay Engine", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Choose how Expressive Dynamic Island draws above your status bar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OverlayRenderMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.overlayRenderMode == mode,
                                    onClick = { viewModel.setOverlayRenderMode(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }
                        Text(
                            text = settings.overlayRenderMode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // 4. Permissions & Play-Compliant Readiness Checklist
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Permissions & System Access", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Optional permissions requested only when you enable them",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(onClick = { viewModel.refreshReadiness() }) {
                                Text("Refresh")
                            }
                        }

                        PermissionActionRow(
                            title = "Accessibility Service (Primary)",
                            subtitle = "Opens transparent disclosure first • Status-bar overlay & gestures",
                            granted = readiness.accessibilityEnabled,
                            icon = Icons.Default.AccessibilityNew,
                            testTag = "home_perm_accessibility",
                            onClick = { viewModel.requestAccessibilityPermissionFlow() }
                        )
                        PermissionActionRow(
                            title = "Display Over Other Apps (Fallback)",
                            subtitle = "Optional fallback overlay if Accessibility is off",
                            granted = readiness.overlayPermissionGranted,
                            icon = Icons.Default.Layers,
                            testTag = "home_perm_overlay",
                            onClick = { viewModel.hardware.openOverlayPermissionSettings() }
                        )
                        PermissionActionRow(
                            title = "Notification Access",
                            subtitle = "Reads live music, Clock timers, Maps, Gravl & notifications locally",
                            granted = readiness.notificationListenerEnabled,
                            icon = Icons.Default.NotificationsActive,
                            testTag = "home_perm_notif_listener",
                            onClick = { viewModel.hardware.openNotificationListenerSettings() }
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            PermissionActionRow(
                                title = "Post Notifications (Android 13+)",
                                subtitle = "Required for fallback service & test notifications",
                                granted = readiness.postNotificationsGranted,
                                icon = Icons.Default.Notifications,
                                testTag = "home_perm_post_notif",
                                onClick = {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            )
                        }
                        PermissionActionRow(
                            title = "Modify System Settings",
                            subtitle = "Enables Brightness slider & Rotation Lock quick actions",
                            granted = readiness.writeSettingsGranted,
                            icon = Icons.Default.SettingsBrightness,
                            testTag = "home_perm_write_settings",
                            onClick = { viewModel.hardware.openWriteSettingsPermission() }
                        )
                        PermissionActionRow(
                            title = "Do Not Disturb Access",
                            subtitle = "Lets gestures toggle Do Not Disturb mode",
                            granted = readiness.dndPolicyAccessGranted,
                            icon = Icons.Default.Shield,
                            testTag = "home_perm_dnd",
                            onClick = { viewModel.hardware.openDndPolicySettings() }
                        )
                    }
                }
            }

            // 5. Multi-OEM Background Reliability Hub (Xiaomi / OPPO / vivo / Stock)
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text("Multi-OEM Background Reliability", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Detected: ${viewModel.detectedOem.brandTitle}. Choose your device skin for direct background & battery shortcuts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OemDeviceProfile.entries.forEach { profile ->
                                FilterChip(
                                    selected = selectedOem == profile,
                                    onClick = { selectedOem = profile },
                                    label = { Text(profile.brandTitle.substringBefore(" /")) },
                                    modifier = Modifier.testTag("oem_tab_${profile.name.lowercase()}")
                                )
                            }
                        }

                        val actions = viewModel.oemRouter.actionsFor(selectedOem)
                        actions.forEachIndexed { idx, action ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(action.title, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        action.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { viewModel.oemRouter.launchAction(action.id) }
                                ) {
                                    Icon(Icons.Default.RocketLaunch, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(action.buttonLabel)
                                }
                            }
                            if (idx < actions.lastIndex) {
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }

            // 6. Privacy Guarantee & Replay Guide Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Private by Design • All Features Unlocked", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "No account, no ads, no analytics. Secondary pill, contextual gesture rules, swipe actions, and JSON backup run locally on your device.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = { viewModel.replayOnboarding() },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Replay 3-Step Welcome Guide")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (granted) Color(0xFF059669) else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = if (granted) "Enabled" else "Tap to configure",
                tint = if (granted) Color(0xFF059669) else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
