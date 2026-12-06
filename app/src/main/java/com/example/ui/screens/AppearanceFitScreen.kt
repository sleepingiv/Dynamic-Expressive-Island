package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CutoutCalibration
import com.example.model.CutoutEdge
import com.example.model.CutoutProfileKey
import com.example.model.DisplayOrientation
import com.example.model.FoldablePosture
import com.example.model.InstalledAppInfo
import com.example.model.IslandDesignStyle
import com.example.model.IslandPalette
import com.example.model.IslandSettings
import com.example.model.ThemeMode
import com.example.ui.StudioViewModel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.resolveAdaptiveIslandTokens

@Composable
fun AppearanceFitScreen(
    viewModel: StudioViewModel,
    settings: IslandSettings,
    selectedProfileKey: CutoutProfileKey,
    installedApps: List<InstalledAppInfo>,
    modifier: Modifier = Modifier
) {
    val activeCalibration = settings.cutoutProfiles[selectedProfileKey.storageKey()]
        ?: CutoutCalibration(edge = selectedProfileKey.edge)
    var appFilterSearch by remember { mutableStateOf("") }
    var showExcludedApps by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri -> uri?.let { viewModel.exportBackup(it) } }
    )
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri -> uri?.let { viewModel.importBackup(it) } }
    )

    val isDark = when (settings.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Cutout Fit & OEM Style", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Switch OEM & Material Expressive capsules, tune adaptive palettes, and calibrate per display.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 1. Island Design Language (4 OEM + M3 Expressive Styles)
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Island Design Language", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Adaptive frosted light & dark surfaces across Xiaomi, OPPO, vivo, and Material 3 Expressive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        IslandDesignStyle.entries.forEach { style ->
                            val selected = settings.designStyle == style
                            val previewTokens = resolveAdaptiveIslandTokens(style, settings.palette, isDark)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { viewModel.setDesignStyle(style) }
                                    .testTag("style_card_${style.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(56.dp)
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
                                        Text(style.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            style.oemTag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            style.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Cutout Calibration Studio
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Cutout Calibration", style = MaterialTheme.typography.titleLarge)
                            TextButton(onClick = { viewModel.resetActiveCalibration() }) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset")
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CutoutEdge.entries.forEach { edge ->
                                FilterChip(
                                    selected = selectedProfileKey.edge == edge,
                                    onClick = {
                                        val nextKey = selectedProfileKey.copy(edge = edge)
                                        viewModel.selectCalibrationProfile(nextKey)
                                        viewModel.updateCalibration(activeCalibration.copy(edge = edge))
                                    },
                                    label = { Text(edge.label) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DisplayOrientation.entries.forEach { orient ->
                                FilterChip(
                                    selected = selectedProfileKey.orientation == orient,
                                    onClick = { viewModel.selectCalibrationProfile(selectedProfileKey.copy(orientation = orient)) },
                                    label = { Text(orient.label) }
                                )
                            }
                            FoldablePosture.entries.forEach { posture ->
                                FilterChip(
                                    selected = selectedProfileKey.posture == posture,
                                    onClick = { viewModel.selectCalibrationProfile(selectedProfileKey.copy(posture = posture)) },
                                    label = { Text(posture.label) }
                                )
                            }
                        }

                        val previewTokens = resolveAdaptiveIslandTokens(settings.designStyle, settings.palette, isDark)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
                                .padding(horizontal = 16.dp)
                        ) {
                            val boxAlign = when (activeCalibration.edge) {
                                CutoutEdge.LEFT -> Alignment.TopStart
                                CutoutEdge.RIGHT -> Alignment.TopEnd
                                CutoutEdge.CENTER -> Alignment.TopCenter
                            }
                            Box(
                                modifier = Modifier
                                    .align(boxAlign)
                                    .padding(top = 12.dp)
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF475569))
                            )
                            Box(
                                modifier = Modifier
                                    .align(boxAlign)
                                    .offset(x = (activeCalibration.offsetXDp * 0.4f).dp, y = activeCalibration.offsetYDp.dp)
                                    .width(activeCalibration.widthDp.dp)
                                    .height(activeCalibration.heightDp.dp)
                                    .clip(RoundedCornerShape(activeCalibration.cornerRadiusDp.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(previewTokens.containerTop, previewTokens.containerBottom)
                                        )
                                    )
                                    .border(
                                        1.dp,
                                        previewTokens.borderTop,
                                        RoundedCornerShape(activeCalibration.cornerRadiusDp.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${activeCalibration.widthDp.toInt()}×${activeCalibration.heightDp.toInt()}",
                                    color = previewTokens.onContainer,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        CalibrationSliderRow("Horizontal X Offset", activeCalibration.offsetXDp, -120f..120f, "dp") {
                            viewModel.updateCalibration(activeCalibration.copy(offsetXDp = it))
                        }
                        CalibrationSliderRow("Vertical Y Offset", activeCalibration.offsetYDp, 0f..48f, "dp") {
                            viewModel.updateCalibration(activeCalibration.copy(offsetYDp = it))
                        }
                        CalibrationSliderRow("Pill Width", activeCalibration.widthDp, 96f..220f, "dp") {
                            viewModel.updateCalibration(activeCalibration.copy(widthDp = it))
                        }
                        CalibrationSliderRow("Pill Height", activeCalibration.heightDp, 26f..52f, "dp") {
                            viewModel.updateCalibration(activeCalibration.copy(heightDp = it))
                        }
                        CalibrationSliderRow("Corner Roundness", activeCalibration.cornerRadiusDp, 10f..32f, "dp") {
                            viewModel.updateCalibration(activeCalibration.copy(cornerRadiusDp = it))
                        }
                    }
                }
            }

            // 3. Seven Adaptive Non-AMOLED Palettes + Material You + Light/Dark
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Theme & 7 Adaptive Palettes", style = MaterialTheme.typography.titleLarge)

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { viewModel.setThemeMode(mode) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IslandPalette.entries.forEach { palette ->
                                val tokens = resolveAdaptiveIslandTokens(settings.designStyle, palette, isDark)
                                val selected = settings.palette == palette
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .width(150.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { viewModel.setPalette(palette) }
                                        .testTag("palette_${palette.name.lowercase()}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .background(tokens.containerTop)
                                                    .border(1.dp, tokens.borderTop, CircleShape)
                                            )
                                            Box(Modifier.size(22.dp).clip(CircleShape).background(tokens.accent))
                                            Box(Modifier.size(22.dp).clip(CircleShape).background(tokens.secondaryAccent))
                                        }
                                        Text(palette.displayName, style = MaterialTheme.typography.titleSmall)
                                        Text(palette.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Secondary Pill & Visibility Rules
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Behavior & App Visibility", style = MaterialTheme.typography.titleLarge)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Secondary Simultaneous Pill", style = MaterialTheme.typography.titleMedium)
                                Text("Split into primary + secondary pill when multiple activities run", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.secondaryPillEnabled,
                                onCheckedChange = { viewModel.setSecondaryPillEnabled(it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Hide in Fullscreen Apps", style = MaterialTheme.typography.titleMedium)
                                Text("Automatically hides during fullscreen games & videos", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = settings.hideInFullscreen,
                                onCheckedChange = { viewModel.setHideInFullscreen(it) }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Excluded Apps (${settings.excludedPackages.size})", style = MaterialTheme.typography.titleSmall)
                            TextButton(onClick = { showExcludedApps = !showExcludedApps }) {
                                Text(if (showExcludedApps) "Hide List" else "Choose Apps")
                            }
                        }

                        if (showExcludedApps) {
                            OutlinedTextField(
                                value = appFilterSearch,
                                onValueChange = { appFilterSearch = it },
                                label = { Text("Search apps to hide island in") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (showExcludedApps) {
                val matched = installedApps.filter {
                    appFilterSearch.isBlank() || it.label.contains(appFilterSearch, ignoreCase = true)
                }
                items(matched, key = { "excl_${it.packageName}" }) { appInfo ->
                    val excluded = appInfo.packageName in settings.excludedPackages
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { viewModel.toggleExcludedPackage(appInfo.packageName) }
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
                                checked = excluded,
                                onCheckedChange = { viewModel.toggleExcludedPackage(appInfo.packageName) }
                            )
                        }
                    }
                }
            }

            // 5. Local Backup & Restore
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Local Backup & Restore", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Export your entire setup (OEM style, cutout profiles, alerts, gesture rules, palettes) as local JSON, or restore anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { exportLauncher.launch("expressive_island_backup.json") },
                                modifier = Modifier.weight(1f).testTag("export_backup_button")
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).testTag("import_backup_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore JSON")
                            }
                        }
                        TextButton(
                            onClick = { viewModel.resetAllDefaults() },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Reset All Settings to Defaults")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    unit: String,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                "${value.toInt()} $unit",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range
        )
    }
}
