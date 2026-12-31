package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.StreamSettings
import com.example.data.model.VideoFps
import com.example.data.model.VideoResolution
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.StudioSectionCard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.RoseError
import java.util.TimeZone

@Composable
fun SettingsScreen(
    settings: StreamSettings,
    onBack: () -> Unit,
    onSaveSettings: (StreamSettings) -> Unit,
    onClearHistory: () -> Unit,
    onResetAll: () -> Unit
) {
    var showResetConfirm by remember { mutableStateOf(false) }
    val timezones = remember {
        listOf(
            TimeZone.getDefault().id,
            "UTC",
            "Asia/Manila",
            "America/New_York",
            "America/Los_Angeles",
            "Europe/London",
            "Asia/Tokyo"
        ).distinct()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                }
                Text("Settings", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Brand / Privacy card
        item {
            StudioSectionCard(borderColor = EmeraldConnected.copy(alpha = 0.4f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppLogoBadge(sizeDp = 50)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("24/7 Live Video Studio", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "No watermark • No credit • On-device only",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldConnected
                        )
                    }
                    Icon(Icons.Default.VerifiedUser, null, tint = EmeraldConnected)
                }
            }
        }

        // Broadcast Defaults
        item {
            StudioSectionCard {
                Text("Default Broadcast Profile", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResolution.entries.forEach { res ->
                        FilterChip(
                            selected = settings.resolution == res,
                            onClick = { onSaveSettings(settings.copy(resolution = res)) },
                            label = { Text(res.label) }
                        )
                    }
                    VideoFps.entries.forEach { fps ->
                        FilterChip(
                            selected = settings.fps == fps,
                            onClick = { onSaveSettings(settings.copy(fps = fps)) },
                            label = { Text(fps.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Default Bitrate: ${settings.bitrateKbps} kbps",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.bitrateKbps.toFloat(),
                    onValueChange = { onSaveSettings(settings.copy(bitrateKbps = it.toInt())) },
                    valueRange = 1500f..8000f
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Auto-Reconnect on Drop", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.autoReconnect,
                        onCheckedChange = { onSaveSettings(settings.copy(autoReconnect = it)) }
                    )
                }
                Text(
                    "Reconnect Delay: ${settings.reconnectDelaySec}s",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.reconnectDelaySec.toFloat(),
                    onValueChange = { onSaveSettings(settings.copy(reconnectDelaySec = it.toInt())) },
                    valueRange = 2f..30f
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Background Streaming Service", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.backgroundStreaming,
                        onCheckedChange = { onSaveSettings(settings.copy(backgroundStreaming = it)) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("Default Timezone", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    timezones.forEach { tz ->
                        FilterChip(
                            selected = settings.defaultTimezoneId == tz,
                            onClick = { onSaveSettings(settings.copy(defaultTimezoneId = tz)) },
                            label = { Text(tz.substringAfterLast('/')) }
                        )
                    }
                }
            }
        }

        // Built-in SDK Reference Card
        item {
            StudioSectionCard(borderColor = ElectricViolet.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Code, null, tint = ElectricViolet, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Integrated LiveStreamSdk", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "• startLive()\n• stopLive()\n• scheduleLive()\n• addOverlay()\n• addScrollingText()",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        // Data Controls
        item {
            StudioSectionCard {
                Text("Local Privacy & Data", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onClearHistory,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Clear Paste Link History")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showResetConfirm = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.DeleteForever, null, tint = RoseError, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reset Saved Keys & Settings", color = RoseError)
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Local Data?") },
            text = { Text("This clears saved Facebook RTMP keys, overlay presets, paste history, and settings on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetAll()
                }) {
                    Text("Reset", color = RoseError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
