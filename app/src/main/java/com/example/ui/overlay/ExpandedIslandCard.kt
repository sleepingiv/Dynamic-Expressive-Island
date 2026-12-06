package com.example.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.IslandDesignStyle
import com.example.model.IslandRuntimeState
import com.example.model.LiveActivity
import com.example.ui.theme.AdaptiveIslandSurfaceTokens
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
internal fun ExpandedIslandCard(
    runtimeState: IslandRuntimeState,
    designStyle: IslandDesignStyle,
    tokens: AdaptiveIslandSurfaceTokens,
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
    onQuickWidgetAction: (String) -> Unit
) {
    val activity = runtimeState.primaryActivity
    Column(
        modifier = Modifier
            .width(328.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (tokens.showAtomicDividerBadge) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = designStyle.displayName.uppercase(),
                    color = tokens.accent,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
                Text(
                    text = designStyle.oemTag,
                    color = tokens.onContainerMuted,
                    fontSize = 10.sp
                )
            }
        }

        if (runtimeState.showWidgetCard) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Widgets, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Quick Widget Deck",
                        color = tokens.onContainer,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = tokens.onContainerMuted, modifier = Modifier.size(18.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetTileChip("Torch", Icons.Default.FlashlightOn, tokens, { onTorchToggle() }, Modifier.weight(1f))
                WidgetTileChip("Volume", Icons.AutoMirrored.Filled.VolumeUp, tokens, { onQuickWidgetAction("volume") }, Modifier.weight(1f))
                WidgetTileChip("Bright", Icons.Default.BrightnessHigh, tokens, { onQuickWidgetAction("brightness") }, Modifier.weight(1f))
                WidgetTileChip("Ringer", Icons.Default.NotificationsActive, tokens, { onCycleRinger() }, Modifier.weight(1f))
            }
            return@Column
        }

        if (activity == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = designStyle.displayName,
                        color = tokens.onContainer,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = if (runtimeState.privacyUsage.micInUse || runtimeState.privacyUsage.cameraInUse) {
                            runtimeState.privacyUsage.activeSourceLabel
                        } else {
                            "Tap quick controls or swipe for actions"
                        },
                        color = tokens.onContainerMuted,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Collapse", tint = tokens.onContainerMuted, modifier = Modifier.size(18.dp))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WidgetTileChip("Torch", Icons.Default.FlashlightOn, tokens, { onTorchToggle() }, Modifier.weight(1f))
                WidgetTileChip("Volume", Icons.AutoMirrored.Filled.VolumeUp, tokens, { onQuickWidgetAction("volume") }, Modifier.weight(1f))
                WidgetTileChip("Bright", Icons.Default.BrightnessHigh, tokens, { onQuickWidgetAction("brightness") }, Modifier.weight(1f))
            }
            return@Column
        }

        when (activity) {
            is LiveActivity.Media -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ArtworkSquare(bitmap = activity.artwork, tokens = tokens)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.title,
                            color = tokens.onContainer,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = activity.artist,
                            color = tokens.onContainerMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!activity.lyricLine.isNullOrBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "♪ ${activity.lyricLine}",
                                color = tokens.accent,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    AudioWaveformBars(isPlaying = activity.isPlaying, color = tokens.accent)
                }
                if (activity.durationMs > 0L) {
                    var scrub by remember(activity.positionMs) {
                        mutableFloatStateOf((activity.positionMs.toFloat() / activity.durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f))
                    }
                    Slider(
                        value = scrub,
                        onValueChange = { scrub = it },
                        onValueChangeFinished = { onSeek((scrub * activity.durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.accent,
                            activeTrackColor = tokens.accent,
                            inactiveTrackColor = tokens.onContainerMuted.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.height(22.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious) {
                        Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = tokens.onContainer)
                    }
                    FilledIconButton(
                        onClick = onPlayPause,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = tokens.accent,
                            contentColor = tokens.onAccent
                        )
                    ) {
                        Icon(
                            if (activity.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (activity.isPlaying) "Pause" else "Play"
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = tokens.onContainer)
                    }
                    IconButton(onClick = {
                        runCatching { activity.contentIntent?.send() }
                        onDismiss()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Collapse", tint = tokens.onContainerMuted)
                    }
                }
            }

            is LiveActivity.Flashlight -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.FlashlightOn, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(26.dp))
                        Column {
                            Text("Flashlight Active", color = tokens.onContainer, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                if (activity.maxBrightnessLevel > 1) "Brightness ${activity.brightnessLevel} of ${activity.maxBrightnessLevel}" else "Standard Torch",
                                color = tokens.onContainerMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                    TextButton(onClick = onTorchToggle) {
                        Text("Turn Off", color = Color(0xFFD97706))
                    }
                }
                if (activity.maxBrightnessLevel > 1) {
                    var level by remember(activity.brightnessLevel) { mutableFloatStateOf(activity.brightnessLevel.toFloat()) }
                    Slider(
                        value = level,
                        onValueChange = { level = it },
                        onValueChangeFinished = { onTorchStrengthChange(level.toInt()) },
                        valueRange = 1f..activity.maxBrightnessLevel.toFloat(),
                        steps = (activity.maxBrightnessLevel - 2).coerceAtLeast(0),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFD97706),
                            activeTrackColor = Color(0xFFF59E0B)
                        )
                    )
                }
            }

            is LiveActivity.Charging -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(28.dp))
                        Column {
                            Text(activity.chargeTier, color = tokens.onContainer, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${activity.wattageLabel} • ${activity.temperatureC}°C", color = tokens.onContainerMuted, fontSize = 12.sp)
                        }
                    }
                    Text(
                        text = "${activity.level}%",
                        color = Color(0xFF059669),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                }
                LinearProgressIndicator(
                    progress = { (activity.level / 100f).coerceIn(0f, 1f) },
                    color = Color(0xFF10B981),
                    trackColor = tokens.onContainerMuted.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                )
            }

            is LiveActivity.QuickControl -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Controls",
                        color = tokens.onContainer,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ringerLabel(activity.ringerMode),
                            color = tokens.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tokens.chipSurface)
                                .clickable { onCycleRinger() }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = tokens.onContainerMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                var vol by remember(activity.volumePercent) { mutableFloatStateOf(activity.volumePercent.toFloat()) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(18.dp))
                    Slider(
                        value = vol,
                        onValueChange = {
                            vol = it
                            onVolumeChange(it.toInt())
                        },
                        valueRange = 0f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = tokens.accent, activeTrackColor = tokens.accent)
                    )
                    Text(
                        "${vol.toInt()}%",
                        color = tokens.onContainerMuted,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        modifier = Modifier.width(34.dp)
                    )
                }
                var bright by remember(activity.brightnessPercent) { mutableFloatStateOf(activity.brightnessPercent.toFloat()) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.BrightnessHigh, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                    Slider(
                        value = bright,
                        onValueChange = {
                            bright = it
                            onBrightnessChange(it.toInt())
                        },
                        valueRange = 1f..100f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFD97706), activeTrackColor = Color(0xFFF59E0B))
                    )
                    Switch(
                        checked = activity.adaptiveBrightness,
                        onCheckedChange = { onToggleAdaptiveBrightness() }
                    )
                }
            }

            is LiveActivity.TimerActivity -> {
                CardHeaderRow(
                    title = activity.label,
                    subtitle = if (activity.isGravlRest) "Gravl Workout Rest" else if (activity.isStopwatch) "Stopwatch" else "Countdown Timer",
                    badge = activity.remainingText,
                    tokens = tokens,
                    onDismiss = onDismiss
                )
                LinearProgressIndicator(
                    progress = { activity.progress.coerceIn(0f, 1f) },
                    color = tokens.accent,
                    trackColor = tokens.onContainerMuted.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                )
            }

            is LiveActivity.Navigation -> {
                CardHeaderRow(
                    title = activity.instruction,
                    subtitle = activity.etaText,
                    badge = activity.distanceText,
                    tokens = tokens,
                    onDismiss = onDismiss
                )
            }

            is LiveActivity.SportsScore -> {
                CardHeaderRow(
                    title = "${activity.homeTeam}  ${activity.scoreLine}  ${activity.awayTeam}",
                    subtitle = activity.league,
                    badge = activity.matchClock,
                    tokens = tokens,
                    onDismiss = onDismiss
                )
            }

            is LiveActivity.VoiceRecorder -> {
                CardHeaderRow(
                    title = activity.title,
                    subtitle = "Recording audio locally",
                    badge = activity.elapsedText,
                    tokens = tokens,
                    onDismiss = onDismiss
                )
            }

            is LiveActivity.ProgressTask -> {
                val pct = if (activity.max > 0) (activity.progress * 100 / activity.max) else 0
                CardHeaderRow(
                    title = activity.title,
                    subtitle = activity.detail,
                    badge = "$pct%",
                    tokens = tokens,
                    onDismiss = onDismiss
                )
                LinearProgressIndicator(
                    progress = { if (activity.max > 0) (activity.progress.toFloat() / activity.max).coerceIn(0f, 1f) else 0f },
                    color = tokens.accent,
                    trackColor = tokens.onContainerMuted.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                )
            }

            is LiveActivity.RideOrDelivery -> {
                CardHeaderRow(
                    title = activity.statusTitle,
                    subtitle = activity.serviceName,
                    badge = activity.etaText,
                    tokens = tokens,
                    onDismiss = onDismiss
                )
                LinearProgressIndicator(
                    progress = { activity.progress.coerceIn(0f, 1f) },
                    color = tokens.accent,
                    trackColor = tokens.onContainerMuted.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                )
            }

            is LiveActivity.IncomingNotification -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    ActivityLeadingBadge(activity = activity, tokens = tokens)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(activity.appName, color = tokens.accent, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Text(activity.title, color = tokens.onContainer, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (activity.text.isNotBlank()) {
                            Text(activity.text, color = tokens.onContainerMuted, fontSize = 13.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = tokens.onContainerMuted, modifier = Modifier.size(18.dp))
                    }
                }
                if (activity.actionTitles.isNotEmpty() || activity.contentIntent != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        activity.actionTitles.take(2).forEach { (label, pending) ->
                            TextButton(onClick = {
                                runCatching { pending.send() }
                                onDismiss()
                            }) {
                                Text(label, color = tokens.accent, fontSize = 12.sp)
                            }
                        }
                        if (activity.contentIntent != null) {
                            TextButton(onClick = {
                                runCatching { activity.contentIntent.send() }
                                onDismiss()
                            }) {
                                Text("Open", color = tokens.onContainer, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            is LiveActivity.SystemAlertBanner -> {
                CardHeaderRow(
                    title = activity.title,
                    subtitle = activity.subtitle,
                    badge = "Alert",
                    tokens = tokens,
                    onDismiss = onDismiss
                )
            }
        }
    }
}

@Composable
private fun CardHeaderRow(
    title: String,
    subtitle: String,
    badge: String,
    tokens: AdaptiveIslandSurfaceTokens,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = tokens.onContainer,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(subtitle, color = tokens.onContainerMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = badge,
            color = tokens.accent,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Default.Close, contentDescription = "Close", tint = tokens.onContainerMuted, modifier = Modifier.size(18.dp))
        }
    }
}
