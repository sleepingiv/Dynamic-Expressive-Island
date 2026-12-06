package com.example.ui.overlay

import android.graphics.Bitmap
import android.media.AudioManager
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccessAlarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.SignalCellularOff
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AlertType
import com.example.model.LiveActivity
import com.example.model.QuickControlMode
import com.example.ui.theme.AdaptiveIslandSurfaceTokens

@Composable
internal fun WidgetTileChip(
    label: String,
    icon: ImageVector,
    tokens: AdaptiveIslandSurfaceTokens,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .widthIn(min = 56.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(tokens.chipSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = label, tint = tokens.accent, modifier = Modifier.size(18.dp))
        Text(label, color = tokens.onContainer, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun ArtworkSquare(bitmap: Bitmap?, tokens: AdaptiveIslandSurfaceTokens) {
    if (bitmap != null) {
        val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
        Image(
            bitmap = imageBitmap,
            contentDescription = "Album artwork",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.chipSurface),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.MusicNote, contentDescription = "Media", tint = tokens.accent)
        }
    }
}

@Composable
internal fun ActivityLeadingBadge(activity: LiveActivity, tokens: AdaptiveIslandSurfaceTokens) {
    when (activity) {
        is LiveActivity.Media -> {
            if (activity.artwork != null) {
                val imageBitmap = remember(activity.artwork) { activity.artwork.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = "Artwork",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(Icons.Default.MusicNote, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
            }
        }
        is LiveActivity.Charging -> Icon(Icons.Default.BatteryChargingFull, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
        is LiveActivity.Flashlight -> Icon(Icons.Default.FlashlightOn, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(16.dp))
        is LiveActivity.TimerActivity -> Icon(
            if (activity.isGravlRest) Icons.Default.FitnessCenter else Icons.Default.Timer,
            contentDescription = null,
            tint = tokens.accent,
            modifier = Modifier.size(16.dp)
        )
        is LiveActivity.Navigation -> Icon(Icons.Default.Navigation, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
        is LiveActivity.SportsScore -> Icon(Icons.Default.SportsSoccer, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
        is LiveActivity.VoiceRecorder -> Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color(0xFFE11D48), modifier = Modifier.size(16.dp))
        is LiveActivity.ProgressTask -> Icon(Icons.Default.Download, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
        is LiveActivity.RideOrDelivery -> Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
        is LiveActivity.QuickControl -> Icon(
            when (activity.mode) {
                QuickControlMode.VOLUME -> Icons.AutoMirrored.Filled.VolumeUp
                QuickControlMode.BRIGHTNESS -> Icons.Default.BrightnessHigh
                QuickControlMode.RINGER -> if (activity.ringerMode == AudioManager.RINGER_MODE_SILENT) Icons.AutoMirrored.Filled.VolumeOff else Icons.Default.NotificationsActive
            },
            contentDescription = null,
            tint = tokens.accent,
            modifier = Modifier.size(16.dp)
        )
        is LiveActivity.IncomingNotification -> {
            if (activity.appIcon != null) {
                val imageBitmap = remember(activity.appIcon) { activity.appIcon.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = activity.appName,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = tokens.accent, modifier = Modifier.size(16.dp))
            }
        }
        is LiveActivity.SystemAlertBanner -> Icon(
            alertIconVector(activity.alertType),
            contentDescription = null,
            tint = Color(activity.accentColorHex),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
internal fun AudioWaveformBars(isPlaying: Boolean, color: Color) {
    if (!isPlaying) {
        // Static resting bars when paused — avoids keeping a 120Hz infinite transition alive
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(14.dp)
        ) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(5.5.dp)
                        .clip(CircleShape)
                        .background(color.copy(alpha = 0.65f))
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "wave")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(490, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        WaveformBar(fraction = bar1, color = color)
        WaveformBar(fraction = bar2, color = color)
        WaveformBar(fraction = bar3, color = color)
    }
}

@Composable
private fun WaveformBar(fraction: Float, color: Color) {
    Box(
        modifier = Modifier
            .width(2.5.dp)
            .height((14f * fraction).dp)
            .clip(CircleShape)
            .background(color)
    )
}

fun alertIconVector(type: AlertType): ImageVector = when (type) {
    AlertType.LOW_BATTERY, AlertType.BATTERY_FULL, AlertType.BATTERY_SAVER -> Icons.Default.BatteryChargingFull
    AlertType.NO_SIGNAL -> Icons.Default.SignalCellularOff
    AlertType.USB_MODE -> Icons.Default.Usb
    AlertType.DO_NOT_DISTURB -> Icons.Default.DoNotDisturbOn
    AlertType.ALARM_UPCOMING -> Icons.Default.AccessAlarm
    AlertType.ROTATION_LOCK -> Icons.Default.ScreenLockRotation
    AlertType.SCREEN_RECORDING -> Icons.Default.Videocam
    AlertType.SCREENSHOT -> Icons.Default.Screenshot
    AlertType.HEADPHONES -> Icons.Default.Headphones
    AlertType.VOLUME_BRIGHTNESS -> Icons.AutoMirrored.Filled.VolumeUp
}

internal fun ringerLabel(mode: Int): String = when (mode) {
    AudioManager.RINGER_MODE_SILENT -> "Silent"
    AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
    else -> "Sound"
}
