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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FacebookDestination
import com.example.data.model.StreamSettings
import com.example.data.model.VideoFps
import com.example.data.model.VideoResolution
import com.example.ui.components.GradientActionButton
import com.example.ui.components.RtmpStatusBadge
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.readFromClipboard
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.RoseError

@Composable
fun FacebookRtmpSetupScreen(
    fb1: FacebookDestination,
    fb2: FacebookDestination,
    settings: StreamSettings,
    verifyMessages: Map<Int, Pair<Boolean, String>>,
    onBack: () -> Unit,
    onSaveDestination: (Int, String, String, String, Boolean) -> Unit,
    onVerifyDestination: (FacebookDestination) -> Unit,
    onSaveSettings: (StreamSettings) -> Unit,
    onGoLiveToBoth: () -> Unit,
    onMessage: (String) -> Unit
) {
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
                    Text("Facebook Dual RTMP", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "NO Facebook Login needed • RTMP URL + Stream Key ONLY",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldConnected
                    )
                }
            }
        }

        // Security Assurance Banner
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldConnected.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Lock, null, tint = EmeraldConnected, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Stream Keys are encrypted on-device with Android Keystore AES/GCM. Nothing leaves your phone except the live RTMP broadcast.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Facebook Account 1 Card
        item {
            FacebookAccountCard(
                destination = fb1,
                accentColor = NeonCrimson,
                verifyResult = verifyMessages[1],
                onSave = { label, url, key, enabled -> onSaveDestination(1, label, url, key, enabled) },
                onVerify = onVerifyDestination,
                onMessage = onMessage
            )
        }

        // Facebook Account 2 Card
        item {
            FacebookAccountCard(
                destination = fb2,
                accentColor = ElectricViolet,
                verifyResult = verifyMessages[2],
                onSave = { label, url, key, enabled -> onSaveDestination(2, label, url, key, enabled) },
                onVerify = onVerifyDestination,
                onMessage = onMessage
            )
        }

        // Stream Output Quality Card
        item {
            StudioSectionCard {
                Text("Output Quality & Reliability", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Resolution", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResolution.entries.forEach { res ->
                        FilterChip(
                            selected = settings.resolution == res,
                            onClick = { onSaveSettings(settings.copy(resolution = res)) },
                            label = { Text(res.label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("Frame Rate", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    "Video Bitrate: ${settings.bitrateKbps} kbps",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = settings.bitrateKbps.toFloat(),
                    onValueChange = { onSaveSettings(settings.copy(bitrateKbps = it.toInt())) },
                    valueRange = 1500f..8000f
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Auto-Reconnect if internet drops", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.autoReconnect,
                        onCheckedChange = { onSaveSettings(settings.copy(autoReconnect = it)) }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Text("Background Streaming ON", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = settings.backgroundStreaming,
                        onCheckedChange = { onSaveSettings(settings.copy(backgroundStreaming = it)) }
                    )
                }
            }
        }

        // Hero Go Live to Both Button
        item {
            GradientActionButton(
                text = "GO LIVE TO BOTH",
                icon = Icons.Default.Videocam,
                onClick = onGoLiveToBoth,
                testTag = "rtmp_go_live_both_button"
            )
        }
    }
}

@Composable
private fun FacebookAccountCard(
    destination: FacebookDestination,
    accentColor: androidx.compose.ui.graphics.Color,
    verifyResult: Pair<Boolean, String>?,
    onSave: (String, String, String, Boolean) -> Unit,
    onVerify: (FacebookDestination) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var label by remember(destination.label) { mutableStateOf(destination.label) }
    var rtmpUrl by remember(destination.rtmpUrl) { mutableStateOf(destination.rtmpUrl) }
    var streamKey by remember(destination.streamKey) { mutableStateOf(destination.streamKey) }
    var enabled by remember(destination.enabled) { mutableStateOf(destination.enabled) }
    var showKey by remember { mutableStateOf(false) }

    StudioSectionCard(borderColor = accentColor.copy(alpha = 0.5f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            RtmpStatusBadge(
                label = "Facebook ${destination.slot}",
                status = destination.status
            )
            Switch(checked = enabled, onCheckedChange = { enabled = it })
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = label,
            onValueChange = { label = it },
            label = { Text("Page / Profile Label") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = rtmpUrl,
            onValueChange = { rtmpUrl = it },
            label = { Text("RTMP Server URL") },
            placeholder = { Text("rtmps://live-api-s.facebook.com:443/rtmp/") },
            trailingIcon = {
                IconButton(onClick = {
                    val clip = readFromClipboard(context)
                    if (clip.isNotBlank()) rtmpUrl = clip else onMessage("Clipboard is empty")
                }) {
                    Icon(Icons.Default.ContentPaste, stringResource(R.string.cd_paste_clipboard), modifier = Modifier.size(18.dp))
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fb${destination.slot}_rtmp_url")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = streamKey,
            onValueChange = { streamKey = it },
            label = { Text("Stream Key / Reach Code") },
            placeholder = { Text("Paste Facebook Stream Key") },
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                Row {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            stringResource(R.string.cd_toggle_visibility),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = {
                        val clip = readFromClipboard(context)
                        if (clip.isNotBlank()) streamKey = clip else onMessage("Clipboard is empty")
                    }) {
                        Icon(Icons.Default.ContentPaste, stringResource(R.string.cd_paste_clipboard), modifier = Modifier.size(18.dp))
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fb${destination.slot}_stream_key")
        )

        if (verifyResult != null) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.CheckCircle,
                    null,
                    tint = if (verifyResult.first) EmeraldConnected else RoseError,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    verifyResult.second,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (verifyResult.first) EmeraldConnected else RoseError
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val temp = destination.copy(label = label, rtmpUrl = rtmpUrl, streamKey = streamKey, enabled = enabled)
                    onSave(label, rtmpUrl, streamKey, enabled)
                    onVerify(temp)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("fb${destination.slot}_test_button")
            ) {
                Icon(Icons.Default.NetworkCheck, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Test Server", maxLines = 1)
            }
            Button(
                onClick = { onSave(label, rtmpUrl, streamKey, enabled) },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("fb${destination.slot}_save_button")
            ) {
                Icon(Icons.Default.Save, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save Key", maxLines = 1)
            }
        }
    }
}
