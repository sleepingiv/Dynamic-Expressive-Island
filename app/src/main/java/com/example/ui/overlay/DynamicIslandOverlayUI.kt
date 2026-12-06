package com.example.ui.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CutoutCalibration
import com.example.model.GestureTrigger
import com.example.model.IslandRuntimeState
import com.example.model.IslandSettings
import com.example.model.LiveActivity
import com.example.model.PrivacyUsageState
import com.example.model.QuickControlMode
import com.example.model.ThemeMode
import com.example.ui.theme.AdaptiveIslandSurfaceTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PrivacyCamGreen
import com.example.ui.theme.PrivacyMicOrange
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.resolveAdaptiveIslandTokens
import kotlin.math.abs

@Composable
fun DynamicIslandSurface(
    runtimeState: IslandRuntimeState,
    settings: IslandSettings,
    calibration: CutoutCalibration,
    onGesture: (GestureTrigger) -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onTorchToggle: () -> Unit,
    onTorchStrengthChange: (Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onBrightnessChange: (Int) -> Unit,
    onToggleAdaptiveBrightness: () -> Unit,
    onCycleRinger: () -> Unit,
    onDismiss: () -> Unit,
    onQuickWidgetAction: (String) -> Unit,
    isSystemOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val tokens = resolveAdaptiveIslandTokens(
        designStyle = settings.designStyle,
        palette = settings.palette,
        isDark = isDark
    )
    val primary = runtimeState.primaryActivity
    val secondary = runtimeState.secondaryActivity

    val currentOnGesture by rememberUpdatedState(onGesture)
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }

    val gestureModifier = Modifier
        .pointerInput(Unit) {
            detectTapGestures(
                onTap = { currentOnGesture(GestureTrigger.TAP) },
                onLongPress = { currentOnGesture(GestureTrigger.LONG_PRESS) }
            )
        }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = {
                    dragX = 0f
                    dragY = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    dragX += dragAmount.x
                    dragY += dragAmount.y
                },
                onDragEnd = {
                    val threshold = 42f
                    if (abs(dragX) > abs(dragY)) {
                        if (dragX < -threshold) currentOnGesture(GestureTrigger.SWIPE_LEFT)
                        else if (dragX > threshold) currentOnGesture(GestureTrigger.SWIPE_RIGHT)
                    } else {
                        if (dragY < -threshold) currentOnGesture(GestureTrigger.SWIPE_UP)
                        else if (dragY > threshold) currentOnGesture(GestureTrigger.SWIPE_DOWN)
                    }
                }
            )
        }

    Row(
        modifier = modifier.testTag("dynamic_island_root"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val cornerDp = if (runtimeState.isExpanded) {
            tokens.expandedCornerDp
        } else {
            calibration.cornerRadiusDp.dp
        }
        val shape = remember(cornerDp) { RoundedCornerShape(cornerDp) }

        val activeAccent = when (primary) {
            is LiveActivity.SystemAlertBanner -> Color(primary.accentColorHex)
            is LiveActivity.Charging -> Color(0xFF059669)
            is LiveActivity.Flashlight -> Color(0xFFD97706)
            is LiveActivity.VoiceRecorder -> Color(0xFFE11D48)
            else -> tokens.accent
        }

        val sizeModifier = if (isSystemOverlay) {
            Modifier
        } else {
            Modifier.animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }

        val hasAccentBorder = primary != null || runtimeState.isExpanded
        val backgroundBrush = remember(tokens.containerTop, tokens.containerBottom) {
            Brush.verticalGradient(listOf(tokens.containerTop, tokens.containerBottom))
        }
        val borderBrush = remember(tokens.borderTop, tokens.borderBottom, activeAccent, hasAccentBorder) {
            Brush.verticalGradient(
                listOf(
                    tokens.borderTop,
                    if (hasAccentBorder) activeAccent.copy(alpha = 0.55f) else tokens.borderBottom
                )
            )
        }

        Box(
            modifier = Modifier
                .shadow(
                    elevation = if (runtimeState.isExpanded) tokens.elevationDp + 4.dp else tokens.elevationDp,
                    shape = shape,
                    ambientColor = activeAccent.copy(alpha = 0.28f),
                    spotColor = activeAccent.copy(alpha = 0.34f)
                )
                .clip(shape)
                .background(brush = backgroundBrush)
                .drawWithCache {
                    if (!tokens.showLiquidHighlight) {
                        onDrawBehind {}
                    } else {
                        val primaryGlow = Brush.radialGradient(
                            colors = listOf(
                                activeAccent.copy(alpha = if (isDark) 0.24f else 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.18f, size.height * 0.2f),
                            radius = (size.width * 0.58f).coerceAtLeast(1f)
                        )
                        val secondaryGlow = Brush.radialGradient(
                            colors = listOf(
                                tokens.secondaryAccent.copy(alpha = if (isDark) 0.18f else 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.85f, size.height * 0.85f),
                            radius = (size.width * 0.45f).coerceAtLeast(1f)
                        )
                        onDrawBehind {
                            drawCircle(brush = primaryGlow)
                            drawCircle(brush = secondaryGlow)
                        }
                    }
                }
                .border(
                    width = tokens.borderWidthDp,
                    brush = borderBrush,
                    shape = shape
                )
                .then(sizeModifier)
                .then(gestureModifier)
                .testTag("dynamic_island_capsule")
        ) {
            if (runtimeState.isExpanded) {
                ExpandedIslandCard(
                    runtimeState = runtimeState,
                    designStyle = settings.designStyle,
                    tokens = tokens,
                    onPlayPause = onPlayPause,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onSeek = onSeek,
                    onTorchToggle = onTorchToggle,
                    onTorchStrengthChange = onTorchStrengthChange,
                    onVolumeChange = onVolumeChange,
                    onBrightnessChange = onBrightnessChange,
                    onToggleAdaptiveBrightness = onToggleAdaptiveBrightness,
                    onCycleRinger = onCycleRinger,
                    onDismiss = onDismiss,
                    onQuickWidgetAction = onQuickWidgetAction
                )
            } else {
                CollapsedIslandPill(
                    primary = primary,
                    privacy = runtimeState.privacyUsage,
                    calibration = calibration,
                    tokens = tokens,
                    isSystemOverlay = isSystemOverlay
                )
            }
        }

        // Secondary simultaneous pill when enabled & collapsed
        if (isSystemOverlay) {
            if (!runtimeState.isExpanded && secondary != null) {
                SecondaryMiniPill(
                    activity = secondary,
                    tokens = tokens,
                    onClick = { currentOnGesture(GestureTrigger.TAP) }
                )
            }
        } else {
            AnimatedVisibility(
                visible = !runtimeState.isExpanded && secondary != null,
                enter = scaleIn(spring(0.7f, 400f)) + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                if (secondary != null) {
                    SecondaryMiniPill(
                        activity = secondary,
                        tokens = tokens,
                        onClick = { currentOnGesture(GestureTrigger.TAP) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CollapsedIslandPill(
    primary: LiveActivity?,
    privacy: PrivacyUsageState,
    calibration: CutoutCalibration,
    tokens: AdaptiveIslandSurfaceTokens,
    isSystemOverlay: Boolean
) {
    val minW = calibration.widthDp.coerceAtLeast(104f).dp
    val minH = calibration.heightDp.coerceAtLeast(28f).dp

    Box(
        modifier = Modifier
            .widthIn(min = minW, max = 332.dp)
            .height(if (primary == null) minH else (minH + 4.dp).coerceAtLeast(38.dp))
            .padding(horizontal = 13.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = primary,
            transitionSpec = {
                if (isSystemOverlay) {
                    (fadeIn(tween(140)) togetherWith fadeOut(tween(110))).apply {
                        targetContentZIndex = 1f
                    } using null
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                }
            },
            label = "pill_content"
        ) { activity ->
            if (activity == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(tokens.accent)
                        )
                        if (tokens.showAtomicDividerBadge) {
                            Text(
                                text = "LIVE",
                                color = tokens.onContainerMuted,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (privacy.micInUse) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(PrivacyMicOrange)
                            )
                        }
                        if (privacy.cameraInUse) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(PrivacyCamGreen)
                            )
                        }
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityLeadingBadge(activity = activity, tokens = tokens)
                    when (activity) {
                        is LiveActivity.Media -> {
                            Text(
                                text = activity.title,
                                color = tokens.onContainer,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 152.dp)
                            )
                            AudioWaveformBars(isPlaying = activity.isPlaying, color = tokens.accent)
                        }
                        is LiveActivity.Charging -> {
                            Text(
                                text = "${activity.level}%",
                                color = Color(0xFF059669),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = activity.wattageLabel,
                                color = tokens.onContainerMuted,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                        }
                        is LiveActivity.Flashlight -> {
                            Text(
                                text = "Torch ${activity.brightnessLevel}/${activity.maxBrightnessLevel}",
                                color = Color(0xFFD97706),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                        is LiveActivity.TimerActivity -> {
                            Text(
                                text = if (activity.isGravlRest) "Rest" else activity.label,
                                color = tokens.onContainerMuted,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 88.dp)
                            )
                            Text(
                                text = activity.remainingText,
                                color = tokens.accent,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                        is LiveActivity.Navigation -> {
                            Text(
                                text = activity.distanceText,
                                color = tokens.accent,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = activity.instruction,
                                color = tokens.onContainer,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 124.dp)
                            )
                        }
                        is LiveActivity.SportsScore -> {
                            Text(
                                text = "${activity.homeTeam} ${activity.scoreLine} ${activity.awayTeam}",
                                color = tokens.onContainer,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = activity.matchClock,
                                color = Color(0xFF059669),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp
                            )
                        }
                        is LiveActivity.VoiceRecorder -> {
                            Text(
                                text = "REC",
                                color = Color(0xFFE11D48),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = activity.elapsedText,
                                color = tokens.onContainer,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp
                            )
                        }
                        is LiveActivity.ProgressTask -> {
                            val pct = if (activity.max > 0) (activity.progress * 100 / activity.max) else 0
                            Text(
                                text = activity.title,
                                color = tokens.onContainer,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 112.dp)
                            )
                            Text(
                                text = "$pct%",
                                color = tokens.accent,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        is LiveActivity.RideOrDelivery -> {
                            Text(
                                text = activity.serviceName,
                                color = tokens.onContainer,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = activity.etaText,
                                color = tokens.accent,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                        is LiveActivity.QuickControl -> {
                            val label = when (activity.mode) {
                                QuickControlMode.VOLUME -> "Vol ${activity.volumePercent}%"
                                QuickControlMode.BRIGHTNESS -> "Bright ${activity.brightnessPercent}%"
                                QuickControlMode.RINGER -> ringerLabel(activity.ringerMode)
                            }
                            Text(
                                text = label,
                                color = tokens.onContainer,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        }
                        is LiveActivity.IncomingNotification -> {
                            Text(
                                text = activity.title,
                                color = tokens.onContainer,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 155.dp)
                            )
                        }
                        is LiveActivity.SystemAlertBanner -> {
                            Text(
                                text = activity.title,
                                color = Color(activity.accentColorHex),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (privacy.micInUse || privacy.cameraInUse) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            if (privacy.micInUse) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(PrivacyMicOrange))
                            }
                            if (privacy.cameraInUse) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(PrivacyCamGreen))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecondaryMiniPill(
    activity: LiveActivity,
    tokens: AdaptiveIslandSurfaceTokens,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = tokens.containerTop,
        border = BorderStroke(1.dp, tokens.borderTop),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .padding(4.dp),
            contentAlignment = Alignment.Center
        ) {
            ActivityLeadingBadge(activity = activity, tokens = tokens)
        }
    }
}
