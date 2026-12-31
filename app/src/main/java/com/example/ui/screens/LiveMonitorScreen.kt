package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FacebookDestination
import com.example.data.model.LiveBroadcastState
import com.example.data.model.OverlayConfig
import com.example.data.model.RtmpStatus
import com.example.ui.components.BroadcastPreviewStage
import com.example.ui.components.GradientActionButton
import com.example.ui.components.LivePulseDot
import com.example.ui.components.RtmpStatusBadge
import com.example.ui.components.SourceLinkBar
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatElapsed
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.RoseError

@Composable
fun LiveMonitorScreen(
    state: LiveBroadcastState,
    overlay: OverlayConfig,
    onBack: () -> Unit,
    onOpenRtmpSetup: () -> Unit,
    onGoLiveToBoth: () -> Unit,
    onStopLive: () -> Unit,
    onToggleMute: () -> Unit,
    onNextClip: () -> Unit,
    onReconnectSlot: (Int) -> Unit,
    onUpdateOverlay: (OverlayConfig) -> Unit,
    onUpdateTicker: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var liveTickerDraft by remember(overlay.tickerText) { mutableStateOf(overlay.tickerText) }
    var showStopConfirm by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LivePulseDot(isLive = state.isLive)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (state.isLive) "Live Monitor • ON AIR" else "Live Monitor • Standby",
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    Text(
                        text = state.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenRtmpSetup) {
                    Icon(Icons.Default.Cast, stringResource(R.string.cd_rtmp_setup), tint = ElectricViolet)
                }
            }
        }

        // Preview Stage
        item {
            BroadcastPreviewStage(
                mediaUri = state.activeMediaUri,
                sourceType = state.activeSourceType,
                thumbnailUrl = null,
                overlay = overlay,
                isPlaying = state.isLive,
                isMuted = state.isMuted,
                isLive = state.isLive,
                elapsedSeconds = state.elapsedSeconds,
                showFireworks = state.isCountdownBroadcast && state.isLive,
                showConfetti = state.isCountdownBroadcast && state.isLive
            )
        }

        // Elapsed Uptime + Controls
        item {
            StudioSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("UPTIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatElapsed(state.elapsedSeconds),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (state.isLive) NeonCrimson else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onToggleMute) {
                            Icon(
                                if (state.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = "Toggle audio mute"
                            )
                        }
                        IconButton(onClick = onNextClip) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next clip in loop")
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (state.isLive) {
                    Button(
                        onClick = { showStopConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("stop_live_button")
                    ) {
                        Icon(Icons.Default.Stop, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("STOP LIVE BROADCAST", fontWeight = FontWeight.Bold)
                    }
                } else {
                    GradientActionButton(
                        text = "GO LIVE TO BOTH",
                        icon = Icons.Default.Videocam,
                        onClick = onGoLiveToBoth,
                        testTag = "monitor_go_live_button"
                    )
                }
            }
        }

        // Dual Facebook RTMP Telemetry Cards
        item {
            DestinationTelemetryCard(state.fb1, onReconnect = { onReconnectSlot(1) })
        }
        item {
            DestinationTelemetryCard(state.fb2, onReconnect = { onReconnectSlot(2) })
        }

        // Live On-Air Controls
        item {
            StudioSectionCard {
                Text("Live On-Air Controls", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Scrolling Ticker", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = overlay.tickerEnabled,
                        onCheckedChange = { onUpdateOverlay(overlay.copy(tickerEnabled = it)) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("LIVE Badge", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = overlay.showLiveBadge,
                        onCheckedChange = { onUpdateOverlay(overlay.copy(showLiveBadge = it)) }
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = liveTickerDraft,
                    onValueChange = { liveTickerDraft = it },
                    label = { Text("Update Scrolling Text Live") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onUpdateTicker(liveTickerDraft) },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Push Ticker Text Live")
                }
            }
        }

        // Pinned Source Link at bottom
        item {
            SourceLinkBar(
                sourceLink = state.activeSourceLink,
                onCopy = {
                    copyToClipboard(context, "Source Link", state.activeSourceLink)
                    onMessage("Source link copied")
                },
                onOpen = { openExternalUrl(context, state.activeSourceLink) }
            )
        }
    }

    if (showStopConfirm) {
        AlertDialog(
            onDismissRequest = { showStopConfirm = false },
            title = { Text("Stop Live Broadcast?") },
            text = { Text("This will disconnect both Facebook Account 1 and Facebook Account 2 RTMP streams.") },
            confirmButton = {
                TextButton(onClick = {
                    showStopConfirm = false
                    onStopLive()
                }) {
                    Text("Stop Live", color = RoseError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStopConfirm = false }) { Text("Keep Live") }
            }
        )
    }
}

@Composable
private fun DestinationTelemetryCard(
    dest: FacebookDestination,
    onReconnect: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.75f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dest.label, style = MaterialTheme.typography.titleMedium)
                RtmpStatusBadge(label = "FB${dest.slot}", status = dest.status)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TelemetryMetric("BITRATE", "${dest.currentBitrateKbps} kbps", Modifier.weight(1f))
                TelemetryMetric("FPS", "${dest.currentFps}", Modifier.weight(1f))
                TelemetryMetric("RECONNECTS", "${dest.reconnectCount}", Modifier.weight(1f))
            }
            if (!dest.lastError.isNullOrBlank()) {
                Text(
                    dest.lastError,
                    style = MaterialTheme.typography.bodySmall,
                    color = RoseError
                )
            }
            if (dest.isConfigured && dest.status != RtmpStatus.CONNECTED) {
                OutlinedButton(
                    onClick = onReconnect,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reconnect FB ${dest.slot}")
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
