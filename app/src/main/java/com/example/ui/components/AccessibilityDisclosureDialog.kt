package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable
fun AccessibilityDisclosureDialog(
    onAgreeAndOpenSettings: () -> Unit,
    onUseOverlayFallback: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("accessibility_disclosure_dialog"),
        icon = {
            Icon(
                Icons.Default.AccessibilityNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Accessibility Service Disclosure",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Expressive Dynamic Island uses Android's AccessibilityService API strictly to power optional overlay and gesture features:",
                    style = MaterialTheme.typography.bodyMedium
                )

                DisclosureBullet(
                    title = "Draw Above the Status Bar",
                    detail = "Renders the frosted island capsule cleanly around your camera cutout across Xiaomi HyperOS/MIUI, ColorOS, OriginOS, and Android."
                )
                DisclosureBullet(
                    title = "Auto-Hide in Fullscreen & Excluded Apps",
                    detail = "Checks only the foreground app package name so the island stays out of the way during games or videos."
                )
                DisclosureBullet(
                    title = "Run Your Configured Island Gestures",
                    detail = "Executes optional global actions like Back, Home, Recents, Lock Screen, Screenshot, or Notification Shade when you swipe or tap."
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Default.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Strict Privacy Pledge: Expressive Dynamic Island never reads typed text, passwords, or private screen content, and never collects, stores remotely, or shares any data. This permission is optional—you may decline and use Standard Overlay mode instead.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onAgreeAndOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accessibility_agree_button")
                ) {
                    Text("Agree & Open Accessibility Settings")
                }
                OutlinedButton(
                    onClick = onUseOverlayFallback,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("accessibility_fallback_button")
                ) {
                    Text("Use Overlay Fallback Instead")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("accessibility_decline_button")
                ) {
                    Text("Not Now")
                }
            }
        }
    )
}

@Composable
private fun DisclosureBullet(title: String, detail: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF059669),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(1.dp))
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
