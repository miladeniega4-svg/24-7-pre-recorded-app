package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CountdownConfig
import com.example.data.model.CountdownTemplate
import com.example.data.model.OverlayConfig
import com.example.data.model.SourceType
import com.example.ui.components.BroadcastPreviewStage
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.neonBrandBrush
import com.example.ui.components.readFromClipboard
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonMagenta
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun NewYearCountdownScreen(
    config: CountdownConfig,
    baseOverlay: OverlayConfig,
    onSaveConfig: (CountdownConfig, String?) -> Unit,
    onSelectTemplate: (CountdownTemplate) -> Unit,
    onResetToNewYear: () -> Unit,
    onScheduleDec31: () -> Unit,
    onGoLiveToBoth: (String, SourceType) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var linkDraft by remember(config.countdownLink) { mutableStateOf(config.countdownLink) }
    var isPreviewRunning by remember { mutableStateOf(false) }
    var previewSecondsLeft by remember(config.selectedTemplate) {
        mutableLongStateOf(config.selectedTemplate.seconds.toLong())
    }
    var realSecondsLeft by remember(config.targetEpochMillis) {
        mutableLongStateOf(((config.targetEpochMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    // Real clock ticker to Jan 1, 00:00:00
    LaunchedEffect(config.targetEpochMillis) {
        while (true) {
            realSecondsLeft = ((config.targetEpochMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            delay(1000L)
        }
    }

    // Template preview countdown ticker
    LaunchedEffect(isPreviewRunning, config.selectedTemplate) {
        if (isPreviewRunning) {
            previewSecondsLeft = config.selectedTemplate.seconds.toLong()
            while (previewSecondsLeft > 0 && isPreviewRunning) {
                delay(1000L)
                previewSecondsLeft--
            }
        }
    }

    val activeRemaining = if (isPreviewRunning || config.useTemplateMode) previewSecondsLeft else realSecondsLeft
    val isCelebration = activeRemaining <= 0L
    val days = activeRemaining / 86400L
    val hours = (activeRemaining % 86400L) / 3600L
    val minutes = (activeRemaining % 3600L) / 60L
    val seconds = activeRemaining % 60L

    val previewOverlay = baseOverlay.copy(
        tickerEnabled = config.happyNewYearTickerEnabled,
        tickerText = "${config.celebrationText}! Celebrating live across Facebook 1 & Facebook 2!",
        timerEnabled = config.timerClockEnabled
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Celebration, null, tint = AmberWarning, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("New Year Countdown", style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(
                        text = if (isPreviewRunning) "Previewing ${config.selectedTemplate.label} template"
                        else "Auto-targets Jan 1, 00:00:00",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        isPreviewRunning = false
                        onResetToNewYear()
                    },
                    modifier = Modifier.testTag("countdown_sync_jan1")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Sync to Jan 1")
                }
            }
        }

        // Big Clock Hero Card: DAYS : HOURS : MINUTES : SECONDS
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF330C22), Color(0xFF1F0E3D), Color(0xFF0E0B18))
                        )
                    )
                    .border(1.5.dp, neonBrandBrush(), RoundedCornerShape(24.dp))
                    .padding(18.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isCelebration) "🎆 ${config.celebrationText} 🎆" else "COUNTING DOWN TO MIDNIGHT",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AmberWarning,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClockUnitCard(String.format(Locale.US, "%02d", days), "DAYS", Modifier.weight(1f))
                        ClockUnitCard(String.format(Locale.US, "%02d", hours), "HOURS", Modifier.weight(1f))
                        ClockUnitCard(String.format(Locale.US, "%02d", minutes), "MINS", Modifier.weight(1f))
                        ClockUnitCard(String.format(Locale.US, "%02d", seconds), "SECS", Modifier.weight(1f))
                    }
                }
            }
        }

        // Live Countdown Preview Stage
        item {
            val isDirectMp4 = linkDraft.contains(".mp4", true) || linkDraft.contains(".m3u8", true)
            BroadcastPreviewStage(
                mediaUri = if (isDirectMp4) linkDraft else null,
                sourceType = if (isDirectMp4) SourceType.MP4 else SourceType.YOUTUBE_VIDEO,
                thumbnailUrl = null,
                overlay = previewOverlay,
                isPlaying = true,
                countdownRemainingSeconds = activeRemaining,
                showFireworks = config.fireworksEnabled && (isCelebration || isPreviewRunning),
                showConfetti = config.confettiEnabled && (isCelebration || isPreviewRunning),
                celebrationBanner = if (isCelebration) config.celebrationText else null
            )
        }

        // Paste Countdown Link + Templates
        item {
            StudioSectionCard {
                Text("Countdown Video Link (Optional)", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = linkDraft,
                    onValueChange = { linkDraft = it },
                    placeholder = { Text("YouTube Countdown Link or MP4 URL...") },
                    trailingIcon = {
                        IconButton(onClick = {
                            val clip = readFromClipboard(context)
                            if (clip.isNotBlank()) {
                                linkDraft = clip
                                onSaveConfig(config.copy(countdownLink = clip, useTemplateMode = false), "Countdown link pasted & saved")
                            } else {
                                onMessage("Clipboard is empty")
                            }
                        }) {
                            Icon(Icons.Default.ContentPaste, stringResource(R.string.cd_paste_clipboard))
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("countdown_link_input")
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Default Templates (if no link)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountdownTemplate.entries.forEach { tmpl ->
                        FilterChip(
                            selected = config.selectedTemplate == tmpl && config.useTemplateMode,
                            onClick = {
                                onSelectTemplate(tmpl)
                                previewSecondsLeft = tmpl.seconds.toLong()
                                isPreviewRunning = false
                            },
                            label = { Text(tmpl.label) }
                        )
                    }
                }
            }
        }

        // Overlay Toggles
        item {
            StudioSectionCard {
                Text("Midnight Celebration Overlays", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(4.dp))
                CountdownSwitchRow("Fireworks Animation", config.fireworksEnabled) {
                    onSaveConfig(config.copy(fireworksEnabled = it), null)
                }
                CountdownSwitchRow("Confetti Burst", config.confettiEnabled) {
                    onSaveConfig(config.copy(confettiEnabled = it), null)
                }
                CountdownSwitchRow("HAPPY NEW YEAR Scrolling Text", config.happyNewYearTickerEnabled) {
                    onSaveConfig(config.copy(happyNewYearTickerEnabled = it), null)
                }
                CountdownSwitchRow("Timer Clock Overlay", config.timerClockEnabled) {
                    onSaveConfig(config.copy(timerClockEnabled = it), null)
                }
            }
        }

        // 4 Requested Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = readFromClipboard(context)
                            if (clip.isNotBlank()) {
                                linkDraft = clip
                                onSaveConfig(config.copy(countdownLink = clip, useTemplateMode = false), "Countdown link saved")
                            } else {
                                onSaveConfig(config.copy(countdownLink = linkDraft), "Countdown link saved")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_paste_countdown_link")
                    ) {
                        Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste Link", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = {
                            if (isPreviewRunning) {
                                isPreviewRunning = false
                            } else {
                                previewSecondsLeft = config.selectedTemplate.seconds.toLong()
                                isPreviewRunning = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("btn_preview_countdown")
                    ) {
                        Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isPreviewRunning) "Stop Preview" else "Preview", maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onScheduleDec31,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("btn_schedule_dec31")
                ) {
                    Icon(Icons.Default.CalendarMonth, null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Schedule for Dec 31")
                }

                GradientActionButton(
                    text = "Go Live to Facebook 1 + Facebook 2",
                    icon = Icons.Default.Videocam,
                    onClick = {
                        val isDirect = linkDraft.contains(".mp4", true) || linkDraft.contains(".m3u8", true)
                        onGoLiveToBoth(
                            linkDraft.trim(),
                            if (isDirect) SourceType.MP4 else SourceType.YOUTUBE_VIDEO
                        )
                    },
                    testTag = "btn_countdown_go_live_both"
                )
            }
        }
    }
}

@Composable
private fun ClockUnitCard(value: String, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color(0xFF0D0A14),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, NeonMagenta.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp
                ),
                color = Color.White
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = NeonCrimson
            )
        }
    }
}

@Composable
private fun CountdownSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
