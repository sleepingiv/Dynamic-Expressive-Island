package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.GestureActionType
import com.example.model.GestureCondition
import com.example.model.GestureRule
import com.example.model.GestureTrigger
import com.example.model.HapticPattern
import com.example.model.InstalledAppInfo
import com.example.model.IslandSettings
import com.example.ui.StudioViewModel
import java.util.UUID

@Composable
fun GesturesRulesScreen(
    viewModel: StudioViewModel,
    settings: IslandSettings,
    installedApps: List<InstalledAppInfo>,
    modifier: Modifier = Modifier
) {
    var editingRule by remember { mutableStateOf<GestureRule?>(null) }
    var showNewDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showNewDialog = true },
                modifier = Modifier.testTag("add_gesture_rule_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add gesture rule")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text("Gestures & Haptics", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Map taps, long presses, and 4-way swipes—plus contextual rules depending on what your phone is doing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Haptics Card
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Vibration, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Haptic Feedback", style = MaterialTheme.typography.titleMedium)
                                        Text("Tap a pattern below to feel it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Switch(
                                    checked = settings.hapticEnabled,
                                    onCheckedChange = { enabled ->
                                        viewModel.setHapticConfig(enabled, settings.hapticPattern)
                                    }
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                HapticPattern.entries.forEach { pattern ->
                                    FilterChip(
                                        selected = settings.hapticPattern == pattern,
                                        onClick = { viewModel.setHapticConfig(pattern != HapticPattern.NONE, pattern) },
                                        label = { Text(pattern.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Configured Gesture Rules (${settings.gestureRules.size})", style = MaterialTheme.typography.titleLarge)
                }

                items(settings.gestureRules, key = { it.id }) { rule ->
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
                            Icon(
                                Icons.Default.Gesture,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AssistChip(
                                        onClick = { editingRule = rule },
                                        label = { Text(rule.trigger.label) }
                                    )
                                    Text("→", style = MaterialTheme.typography.titleSmall)
                                }
                                Text(rule.action.label, style = MaterialTheme.typography.titleMedium)
                                val condLabel = if (rule.condition == GestureCondition.SPECIFIC_APP && rule.conditionPackage.isNotBlank()) {
                                    "When ${rule.conditionPackage} is open"
                                } else {
                                    rule.condition.label
                                }
                                val payloadSuffix = if (rule.actionPayload.isNotBlank()) " • ${rule.actionPayload}" else ""
                                Text(
                                    "$condLabel$payloadSuffix",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { editingRule = rule }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit rule")
                            }
                            IconButton(onClick = { viewModel.deleteGestureRule(rule.id) }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete rule")
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { viewModel.upsertGestureRule(rule.copy(enabled = it)) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNewDialog) {
        GestureRuleEditorDialog(
            initialRule = GestureRule(
                id = UUID.randomUUID().toString(),
                trigger = GestureTrigger.TAP,
                condition = GestureCondition.ALWAYS,
                action = GestureActionType.TOGGLE_FLASHLIGHT
            ),
            installedApps = installedApps,
            onDismiss = { showNewDialog = false },
            onSave = { rule ->
                viewModel.upsertGestureRule(rule)
                showNewDialog = false
            }
        )
    }

    editingRule?.let { rule ->
        GestureRuleEditorDialog(
            initialRule = rule,
            installedApps = installedApps,
            onDismiss = { editingRule = null },
            onSave = { updated ->
                viewModel.upsertGestureRule(updated)
                editingRule = null
            }
        )
    }
}

@Composable
private fun GestureRuleEditorDialog(
    initialRule: GestureRule,
    installedApps: List<InstalledAppInfo>,
    onDismiss: () -> Unit,
    onSave: (GestureRule) -> Unit
) {
    var trigger by remember { mutableStateOf(initialRule.trigger) }
    var condition by remember { mutableStateOf(initialRule.condition) }
    var conditionPkg by remember { mutableStateOf(initialRule.conditionPackage) }
    var action by remember { mutableStateOf(initialRule.action) }
    var payload by remember { mutableStateOf(initialRule.actionPayload) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Gesture Rule") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 320.dp, max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("1. Gesture Trigger", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GestureTrigger.entries.forEach { t ->
                        FilterChip(
                            selected = trigger == t,
                            onClick = { trigger = t },
                            label = { Text(t.label) }
                        )
                    }
                }

                Text("2. Context Condition", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GestureCondition.entries.forEach { c ->
                        FilterChip(
                            selected = condition == c,
                            onClick = { condition = c },
                            label = { Text(c.label) }
                        )
                    }
                }

                if (condition == GestureCondition.SPECIFIC_APP) {
                    Text("Pick Trigger App", style = MaterialTheme.typography.labelMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        installedApps.take(20).forEach { app ->
                            FilterChip(
                                selected = conditionPkg == app.packageName,
                                onClick = { conditionPkg = app.packageName },
                                label = { Text(app.label) }
                            )
                        }
                    }
                }

                Text("3. Action", style = MaterialTheme.typography.titleSmall)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    GestureActionType.entries.forEach { a ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (action == a) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { action = a }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(a.label, style = MaterialTheme.typography.bodyMedium)
                                if (a.requiresAccessibility) {
                                    Text("Accessibility", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }

                if (action == GestureActionType.LAUNCH_APP) {
                    Text("Pick App to Launch", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        installedApps.take(25).forEach { app ->
                            FilterChip(
                                selected = payload == app.packageName,
                                onClick = { payload = app.packageName },
                                label = { Text(app.label) }
                            )
                        }
                    }
                } else if (action == GestureActionType.RUN_TASKER_TASK) {
                    OutlinedTextField(
                        value = payload,
                        onValueChange = { payload = it },
                        label = { Text("Tasker Task Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initialRule.copy(
                        trigger = trigger,
                        condition = condition,
                        conditionPackage = conditionPkg,
                        action = action,
                        actionPayload = payload
                    )
                )
            }) {
                Text("Save Rule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
