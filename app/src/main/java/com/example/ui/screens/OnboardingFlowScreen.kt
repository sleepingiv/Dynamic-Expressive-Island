package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.model.QuickControlMode
import com.example.model.ServiceReadinessState
import com.example.model.ThemeMode
import com.example.ui.overlay.DynamicIslandSurface
import com.example.ui.theme.resolveAdaptiveIslandTokens

@Composable
fun OnboardingFlowScreen(
    settings: IslandSettings,
    runtime: IslandRuntimeState,
    readiness: ServiceReadinessState,
    onSelectDesignStyle: (IslandDesignStyle) -> Unit,
    onTriggerDemo: (LiveIntegrationType) -> Unit,
    onGesture: (com.example.model.GestureTrigger) -> Unit,
    onRequestAccessibility: () -> Unit,
    onOpenOverlayPermission: () -> Unit,
    onOpenNotificationListener: () -> Unit,
    onFinish: () -> Unit,
    onQuickControl: (QuickControlMode) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    val activeCal = settings.cutoutProfiles[settings.activeCalibrationKey] ?: CutoutCalibration()
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: step indicator + skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { idx ->
                        val active = idx == step
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 26.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline
                                )
                        )
                    }
                }
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier.testTag("onboarding_skip_button")
                ) {
                    Text("Skip")
                }
            }

            // Live Adaptive Island Preview Strip (always responsive across steps 1 & 2)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                    .padding(vertical = 14.dp, horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                DynamicIslandSurface(
                    runtimeState = runtime,
                    settings = settings,
                    calibration = activeCal,
                    onGesture = onGesture,
                    onPlayPause = {},
                    onNext = {},
                    onPrevious = {},
                    onSeek = {},
                    onTorchToggle = {},
                    onTorchStrengthChange = {},
                    onVolumeChange = {},
                    onBrightnessChange = {},
                    onToggleAdaptiveBrightness = {},
                    onCycleRinger = {},
                    onDismiss = {},
                    onQuickWidgetAction = { target ->
                        if (target == "volume") onQuickControl(QuickControlMode.VOLUME)
                        else onQuickControl(QuickControlMode.BRIGHTNESS)
                    }
                )
            }

            // Animated Step Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp)
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "onboarding_step"
                ) { currentStep ->
                    when (currentStep) {
                        0 -> Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(26.dp))
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_frosted_hero_1796553279201),
                                    contentDescription = "Frosted expressive dynamic island art",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Text(
                                text = "A Living Frosted Island for Android",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.testTag("onboarding_step1_title")
                            )
                            Text(
                                text = "Built for Xiaomi HyperOS/MIUI, OPPO ColorOS, vivo OriginOS, and Material 3 Expressive—with luminous adaptive light & dark capsules instead of harsh black bars.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text("Try tapping a live preview above:", style = MaterialTheme.typography.titleSmall)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AssistChip(
                                    onClick = { onTriggerDemo(LiveIntegrationType.MEDIA_PLAYER) },
                                    label = { Text("Music") },
                                    leadingIcon = { Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(16.dp)) },
                                    modifier = Modifier.testTag("onboarding_demo_music")
                                )
                                AssistChip(
                                    onClick = { onTriggerDemo(LiveIntegrationType.CHARGING) },
                                    label = { Text("Charging") }
                                )
                                AssistChip(
                                    onClick = { onTriggerDemo(LiveIntegrationType.CLOCK) },
                                    label = { Text("Timer") }
                                )
                            }
                        }

                        1 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Choose Your Island Design Language",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.testTag("onboarding_step2_title")
                            )
                            Text(
                                text = "Pick your favorite OEM or Material Expressive look. You can switch anytime in Fit & Style.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            IslandDesignStyle.entries.forEach { style ->
                                val selected = settings.designStyle == style
                                val previewTokens = resolveAdaptiveIslandTokens(style, settings.palette, isDark)
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { onSelectDesignStyle(style) }
                                        .testTag("onboarding_style_${style.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(54.dp)
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(previewTokens.containerTop, previewTokens.containerBottom)
                                                    )
                                                )
                                                .border(1.dp, previewTokens.borderTop, RoundedCornerShape(14.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(previewTokens.accent)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(style.displayName, style = MaterialTheme.typography.titleMedium)
                                            Text(
                                                "${style.oemTag} • ${style.description}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "Private, Local Permissions",
                                style = MaterialTheme.typography.headlineMedium,
                                modifier = Modifier.testTag("onboarding_step3_title")
                            )
                            Text(
                                text = "Enable either Hybrid Accessibility (recommended for status-bar rendering & gestures) or Overlay Fallback, plus Notification Access for live music & alerts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OnboardingPermRow(
                                title = "Hybrid Accessibility Overlay",
                                subtitle = "Shows Play disclosure first • Optional",
                                granted = readiness.accessibilityEnabled,
                                icon = Icons.Default.AccessibilityNew,
                                testTag = "onboarding_perm_accessibility",
                                onClick = onRequestAccessibility
                            )
                            OnboardingPermRow(
                                title = "Display Over Other Apps (Fallback)",
                                subtitle = "Works without Accessibility",
                                granted = readiness.overlayPermissionGranted,
                                icon = Icons.Default.Layers,
                                testTag = "onboarding_perm_overlay",
                                onClick = onOpenOverlayPermission
                            )
                            OnboardingPermRow(
                                title = "Notification Access",
                                subtitle = "Local sync for Music, Timers, Maps & Notifications",
                                granted = readiness.notificationListenerEnabled,
                                icon = Icons.Default.NotificationsActive,
                                testTag = "onboarding_perm_notif",
                                onClick = onOpenNotificationListener
                            )

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = "100% offline & private. Zero accounts, ads, or telemetry—every feature is unlocked locally.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        modifier = Modifier.testTag("onboarding_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back")
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                Button(
                    onClick = {
                        if (step < 2) step += 1 else onFinish()
                    },
                    modifier = Modifier.testTag(if (step < 2) "onboarding_next_button" else "onboarding_finish_button")
                ) {
                    Text(if (step < 2) "Continue" else "Enter Studio")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun OnboardingPermRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (granted) Color(0xFF059669) else MaterialTheme.colorScheme.primary
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(Icons.Default.CheckCircle, contentDescription = "Granted", tint = Color(0xFF059669))
            } else {
                Text("Enable", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
