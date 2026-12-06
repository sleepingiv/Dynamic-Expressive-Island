package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AlertAnimationStyle
import com.example.model.AlertConfig
import com.example.model.InstalledAppInfo
import com.example.model.IslandSettings
import com.example.ui.StudioViewModel
import com.example.ui.overlay.alertIconVector
import java.util.Locale

private enum class CardsSubTab(val label: String) {
    LIVE_CARDS("Live Cards"),
    ALERTS("Alerts"),
    NOTIFICATIONS("Notifications")
}

@Composable
fun IntegrationsAlertsScreen(
    viewModel: StudioViewModel,
    settings: IslandSettings,
    installedApps: List<InstalledAppInfo>,
    modifier: Modifier = Modifier
) {
    var selectedSubTab by remember { mutableStateOf(CardsSubTab.LIVE_CARDS) }
    var editingAlert by remember { mutableStateOf<AlertConfig?>(null) }
    var appSearch by remember { mutableStateOf("") }

    val orderedIntegrations = remember(settings.integrations) {
        settings.integrations.sortedBy { it.orderIndex }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Live Cards, Alerts & Notifications", style = MaterialTheme.typography.headlineMedium)

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                CardsSubTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedSubTab == tab,
                        onClick = { selectedSubTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(index, CardsSubTab.entries.size),
                        modifier = Modifier.testTag("subtab_${tab.name.lowercase()}")
                    ) {
                        Text(tab.label, maxLines = 1)
                    }
                }
            }

            when (selectedSubTab) {
                CardsSubTab.LIVE_CARDS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Text(
                                "Enable, preview, and reorder priority of live activity integrations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        itemsIndexed(orderedIntegrations, key = { _, item -> item.type.name }) { index, config ->
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(config.type.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            config.type.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.coordinator.triggerInteractiveDemo(config.type) }
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Preview ${config.type.title}")
                                    }
                                    IconButton(
                                        onClick = { viewModel.moveIntegration(index, index - 1) },
                                        enabled = index > 0
                                    ) {
                                        Icon(Icons.Default.ArrowUpward, contentDescription = "Move up")
                                    }
                                    IconButton(
                                        onClick = { viewModel.moveIntegration(index, index + 1) },
                                        enabled = index < orderedIntegrations.lastIndex
                                    ) {
                                        Icon(Icons.Default.ArrowDownward, contentDescription = "Move down")
                                    }
                                    Switch(
                                        checked = config.enabled,
                                        onCheckedChange = { viewModel.toggleIntegration(config.type, it) }
                                    )
                                }
                            }
                        }
                    }
                }

                CardsSubTab.ALERTS -> {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Text(
                                "Pick which system events the island announces and tune each alert's color, animation, and timing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(settings.alerts, key = { it.type.name }) { alert ->
                            Card(
                                shape = RoundedCornerShape(22.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(alert.accentColorHex).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            alertIconVector(alert.type),
                                            contentDescription = null,
                                            tint = Color(alert.accentColorHex)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(alert.type.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${alert.animationStyle.label} • ${alert.durationMs / 1000f}s",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { viewModel.fireTestAlert(alert.type) }) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = "Test ${alert.type.title}")
                                    }
                                    IconButton(onClick = { editingAlert = alert }) {
                                        Icon(Icons.Default.Tune, contentDescription = "Tune ${alert.type.title}")
                                    }
                                    Switch(
                                        checked = alert.enabled,
                                        onCheckedChange = {
                                            viewModel.updateAlertConfig(alert.copy(enabled = it))
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                CardsSubTab.NOTIFICATIONS -> {
                    val filteredApps = remember(installedApps, appSearch) {
                        if (appSearch.isBlank()) installedApps
                        else installedApps.filter { it.label.contains(appSearch, ignoreCase = true) }
                    }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Island Notifications", style = MaterialTheme.typography.titleMedium)
                                            Text("Show incoming notifications in the pill", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = settings.notificationsEnabled,
                                            onCheckedChange = { viewModel.updateNotificationPrefs(enabled = it) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Expanded Notification Cards", style = MaterialTheme.typography.titleSmall)
                                            Text("Allow tapping to expand full reply/open actions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = settings.expandedNotificationCards,
                                            onCheckedChange = { viewModel.updateNotificationPrefs(expandedCards = it) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Filter Silent & Low Importance", style = MaterialTheme.typography.titleSmall)
                                            Text("Reduce clutter from silent background alerts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = settings.filterSilentNotifications,
                                            onCheckedChange = { viewModel.updateNotificationPrefs(filterSilent = it) }
                                        )
                                    }

                                    var durationSec by remember(settings.collapsedNotificationDurationMs) {
                                        mutableFloatStateOf(settings.collapsedNotificationDurationMs / 1000f)
                                    }
                                    Text(
                                        "Collapsed Pill Duration: ${String.format(Locale.US, "%.1fs", durationSec)}",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Slider(
                                        value = durationSec,
                                        onValueChange = { durationSec = it },
                                        onValueChangeFinished = {
                                            viewModel.updateNotificationPrefs(durationMs = (durationSec * 1000f).toLong())
                                        },
                                        valueRange = 2f..10f
                                    )

                                    Button(
                                        onClick = { viewModel.coordinator.sendTestNotificationAndPreview() },
                                        modifier = Modifier.fillMaxWidth().testTag("send_test_notification_button")
                                    ) {
                                        Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Send Test Notification")
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Allow All Apps", style = MaterialTheme.typography.titleMedium)
                                            Text("Turn off to pick specific apps allowed to trigger the island", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = settings.allowAllNotificationApps,
                                            onCheckedChange = { viewModel.updateNotificationPrefs(allowAllApps = it) }
                                        )
                                    }
                                    if (!settings.allowAllNotificationApps) {
                                        OutlinedTextField(
                                            value = appSearch,
                                            onValueChange = { appSearch = it },
                                            label = { Text("Search installed apps") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        if (!settings.allowAllNotificationApps) {
                            items(filteredApps, key = { it.packageName }) { appInfo ->
                                val allowed = appInfo.packageName in settings.notificationAllowedPackages
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { viewModel.toggleNotificationApp(appInfo.packageName) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(appInfo.label, style = MaterialTheme.typography.titleSmall)
                                            Text(appInfo.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Checkbox(
                                            checked = allowed,
                                            onCheckedChange = { viewModel.toggleNotificationApp(appInfo.packageName) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingAlert?.let { alert ->
        AlertTuningDialog(
            alert = alert,
            onDismiss = { editingAlert = null },
            onSave = { updated ->
                viewModel.updateAlertConfig(updated)
                editingAlert = null
            }
        )
    }
}

@Composable
private fun AlertTuningDialog(
    alert: AlertConfig,
    onDismiss: () -> Unit,
    onSave: (AlertConfig) -> Unit
) {
    var selectedColor by remember { mutableLongStateOf(alert.accentColorHex) }
    var selectedAnim by remember { mutableStateOf(alert.animationStyle) }
    var durationSec by remember { mutableFloatStateOf(alert.durationMs / 1000f) }

    val colorChoices = listOf(
        0xFF06B6D4L, 0xFF3B82F6L, 0xFF10B981L,
        0xFFF59E0BL, 0xFFEF4444L, 0xFF8B5CF6L, 0xFFF43F5EL
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tune ${alert.type.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colorChoices.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (selectedColor == hex) 3.dp else 0.dp,
                                    color = if (selectedColor == hex) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }

                Text("Animation Style", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AlertAnimationStyle.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { style ->
                                FilterChip(
                                    selected = selectedAnim == style,
                                    onClick = { selectedAnim = style },
                                    label = { Text(style.label) }
                                )
                            }
                        }
                    }
                }

                Text("Display Timing: ${String.format(Locale.US, "%.1fs", durationSec)}", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = durationSec,
                    onValueChange = { durationSec = it },
                    valueRange = 1.5f..8.0f
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    alert.copy(
                        accentColorHex = selectedColor,
                        animationStyle = selectedAnim,
                        durationMs = (durationSec * 1000f).toLong()
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
