package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.MediaItemEntity
import com.example.data.model.CropAspect
import com.example.data.model.OverlayConfig
import com.example.data.model.OverlayPosition
import com.example.data.model.SourceType
import com.example.data.model.TickerPosition
import com.example.data.model.TimerMode
import com.example.data.model.VideoFilterPreset
import com.example.data.network.LinkParser
import com.example.ui.components.BroadcastPreviewStage
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SourceLinkBar
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson

@Composable
fun StudioEditorScreen(
    playlist: List<MediaItemEntity>,
    selectedMediaId: Long?,
    overlay: OverlayConfig,
    isLive: Boolean,
    elapsedSeconds: Long,
    onSelectMedia: (Long?) -> Unit,
    onImportLocalVideo: (Uri) -> Unit,
    onUpdateMedia: (MediaItemEntity, String?) -> Unit,
    onDeleteMedia: (Long) -> Unit,
    onReorderPlaylist: (Int, Int) -> Unit,
    onSaveOverlay: (OverlayConfig, Boolean) -> Unit,
    onGoLiveNow: (MediaItemEntity?) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var isPreviewPlaying by remember { mutableStateOf(true) }
    var showFullPreview by remember { mutableStateOf(false) }

    val activeItem = remember(playlist, selectedMediaId) {
        playlist.firstOrNull { it.id == selectedMediaId } ?: playlist.firstOrNull()
    }
    val activeType = remember(activeItem) {
        activeItem?.let { runCatching { SourceType.valueOf(it.sourceType) }.getOrDefault(SourceType.UNKNOWN) }
            ?: SourceType.MP4
    }
    val activeCrop = remember(activeItem) {
        activeItem?.let { runCatching { CropAspect.valueOf(it.cropAspect) }.getOrDefault(CropAspect.RATIO_16_9) }
            ?: CropAspect.RATIO_16_9
    }
    val activeFilter = remember(activeItem) {
        activeItem?.let { runCatching { VideoFilterPreset.valueOf(it.filterPreset) }.getOrDefault(VideoFilterPreset.NONE) }
            ?: VideoFilterPreset.NONE
    }

    // Zero-permission Photo Picker for videos & logo overlays
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onImportLocalVideo) }

    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onSaveOverlay(overlay.copy(logoUri = it.toString()), false)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && activeItem != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onUpdateMedia(activeItem.copy(musicUri = uri.toString()), "Background music track attached")
        }
    }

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
                Column {
                    Text(
                        text = "Studio Editor",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Text(
                        text = activeItem?.title ?: "Edit video, overlays, ticker & clock before live",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { showFullPreview = true },
                    modifier = Modifier.testTag("studio_fullscreen_preview")
                ) {
                    Icon(Icons.Default.Fullscreen, contentDescription = "Preview before live")
                }
            }
        }

        // Live Compositor Preview Stage
        item {
            BroadcastPreviewStage(
                mediaUri = if (activeType.isDirectlyPlayable) activeItem?.playbackUri else null,
                sourceType = activeType,
                thumbnailUrl = activeItem?.thumbnailUrl,
                overlay = overlay,
                cropAspect = activeCrop,
                filterPreset = activeFilter,
                isPlaying = isPreviewPlaying,
                isMuted = activeItem?.isMuted ?: false,
                isLive = isLive,
                elapsedSeconds = elapsedSeconds
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { isPreviewPlaying = !isPreviewPlaying }) {
                        Icon(
                            if (isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(R.string.cd_preview_play)
                        )
                    }
                    if (activeItem != null) {
                        IconButton(onClick = {
                            onUpdateMedia(
                                activeItem.copy(isMuted = !activeItem.isMuted),
                                if (!activeItem.isMuted) "Audio muted" else "Audio unmuted"
                            )
                        }) {
                            Icon(
                                if (activeItem.isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                contentDescription = "Toggle audio mute"
                            )
                        }
                    }
                }
                Button(
                    onClick = { onGoLiveNow(activeItem) },
                    modifier = Modifier.testTag("studio_go_live_button")
                ) {
                    Icon(Icons.Default.Videocam, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Go Live")
                }
            }
        }

        // Section Tabs
        item {
            TabRow(
                selectedTabIndex = activeTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.clip(RoundedCornerShape(14.dp))
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    text = { Text("Overlays & Ticker", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    text = { Text("Edit & Crop", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
                Tab(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2 },
                    text = { Text("24/7 Queue", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        when (activeTab) {
            // OVERLAYS, SCROLLING TEXT, TIMER CLOCK, STICKERS
            0 -> {
                item {
                    StudioSectionCard {
                        Text("Logo & Overlay Image", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_logo_button")
                            ) {
                                Icon(Icons.Default.Image, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Logo")
                            }
                            if (overlay.logoUri != null) {
                                OutlinedButton(
                                    onClick = { onSaveOverlay(overlay.copy(logoUri = null), false) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Clear")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OverlayPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = overlay.logoPosition == pos,
                                    onClick = { onSaveOverlay(overlay.copy(logoPosition = pos), true) },
                                    label = { Text(pos.label, maxLines = 1) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Show 24/7 App Logo", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = overlay.showAppLogoFallback,
                                onCheckedChange = { onSaveOverlay(overlay.copy(showAppLogoFallback = it), true) }
                            )
                        }
                        Text(
                            "Logo Opacity: ${(overlay.logoOpacity * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = overlay.logoOpacity,
                            onValueChange = { onSaveOverlay(overlay.copy(logoOpacity = it), true) },
                            valueRange = 0.25f..1.0f
                        )
                    }
                }

                item {
                    StudioSectionCard {
                        var tickerInput by remember(overlay.tickerText) { mutableStateOf(overlay.tickerText) }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Scrolling Text / Ticker", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = overlay.tickerEnabled,
                                onCheckedChange = { onSaveOverlay(overlay.copy(tickerEnabled = it), true) }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = tickerInput,
                            onValueChange = { tickerInput = it },
                            label = { Text("Ticker message") },
                            maxLines = 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ticker_text_input")
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TickerPosition.entries.forEach { pos ->
                                FilterChip(
                                    selected = overlay.tickerPosition == pos,
                                    onClick = { onSaveOverlay(overlay.copy(tickerPosition = pos), true) },
                                    label = { Text("Position: ${pos.label}") }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Ticker Color", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        val bgSwatches = listOf(0xCCFF2A4DL, 0xCC8B2DFFL, 0xCC0D0A14L, 0xCC007E50L, 0xCCD97706L)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            bgSwatches.forEach { bgHex ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(bgHex))
                                        .border(
                                            width = if (overlay.tickerBgHex == bgHex) 2.5.dp else 1.dp,
                                            color = if (overlay.tickerBgHex == bgHex) Color.White else Color.Gray,
                                            shape = CircleShape
                                        )
                                        .clickable { onSaveOverlay(overlay.copy(tickerBgHex = bgHex), true) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Scroll Speed: ${String.format("%.1f", overlay.tickerSpeed)}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = overlay.tickerSpeed,
                            onValueChange = { onSaveOverlay(overlay.copy(tickerSpeed = it), true) },
                            valueRange = 0.5f..2.5f
                        )
                        GradientActionButton(
                            text = "Apply Scrolling Text Live",
                            onClick = { onSaveOverlay(overlay.copy(tickerText = tickerInput, tickerEnabled = true), false) },
                            testTag = "apply_ticker_button"
                        )
                    }
                }

                item {
                    StudioSectionCard {
                        var ltTitle by remember(overlay.lowerThirdTitle) { mutableStateOf(overlay.lowerThirdTitle) }
                        var ltSubtitle by remember(overlay.lowerThirdSubtitle) { mutableStateOf(overlay.lowerThirdSubtitle) }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Timer Clock", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = overlay.timerEnabled,
                                onCheckedChange = { onSaveOverlay(overlay.copy(timerEnabled = it), true) }
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TimerMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = overlay.timerMode == mode,
                                    onClick = { onSaveOverlay(overlay.copy(timerMode = mode), true) },
                                    label = { Text(mode.label) }
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Show LIVE Badge", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = overlay.showLiveBadge,
                                onCheckedChange = { onSaveOverlay(overlay.copy(showLiveBadge = it), true) }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Lower-Third Banner", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Switch(
                                checked = overlay.lowerThirdEnabled,
                                onCheckedChange = { onSaveOverlay(overlay.copy(lowerThirdEnabled = it), true) }
                            )
                        }
                        if (overlay.lowerThirdEnabled) {
                            OutlinedTextField(
                                value = ltTitle,
                                onValueChange = { ltTitle = it },
                                label = { Text("Banner headline") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = ltSubtitle,
                                onValueChange = { ltSubtitle = it },
                                label = { Text("Banner subtitle") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    onSaveOverlay(overlay.copy(lowerThirdTitle = ltTitle, lowerThirdSubtitle = ltSubtitle), false)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Update Banner")
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Stickers & Emojis", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        val emojiPalette = listOf("🔴", "🔥", "🎉", "🎆", "🎶", "⭐", "❤️", "🙌")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            emojiPalette.forEach { emoji ->
                                val selected = overlay.stickers.contains(emoji)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        val next = if (selected) overlay.stickers - emoji else (overlay.stickers + emoji).take(4)
                                        onSaveOverlay(overlay.copy(stickers = next), true)
                                    },
                                    label = { Text(emoji, fontSize = 18.sp) }
                                )
                            }
                        }
                    }
                }
            }

            // PRE-RECORDED EDIT & CROP
            1 -> {
                if (activeItem == null) {
                    item {
                        StudioSectionCard {
                            EmptyStudioState(
                                icon = Icons.Default.UploadFile,
                                title = "Select or import a video first",
                                subtitle = "Pick a video from your device or add a link to trim, split, crop, filter, and attach music.",
                                actionLabel = "Import Local Video",
                                onAction = {
                                    videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                                }
                            )
                        }
                    }
                } else {
                    item {
                        val maxDurMs = activeItem.durationMs.takeIf { it > 1000L } ?: 60_000L
                        var trimStart by remember(activeItem.id, activeItem.trimStartMs) {
                            mutableStateOf(activeItem.trimStartMs.toFloat().coerceIn(0f, maxDurMs.toFloat()))
                        }
                        var trimEnd by remember(activeItem.id, activeItem.trimEndMs) {
                            val raw = if (activeItem.trimEndMs > 0L) activeItem.trimEndMs else maxDurMs
                            mutableStateOf(raw.toFloat().coerceIn(0f, maxDurMs.toFloat()))
                        }
                        var introText by remember(activeItem.id, activeItem.introTitle) { mutableStateOf(activeItem.introTitle) }
                        var outroText by remember(activeItem.id, activeItem.outroTitle) { mutableStateOf(activeItem.outroTitle) }

                        StudioSectionCard {
                            Text("Crop Aspect Ratio", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CropAspect.entries.forEach { aspect ->
                                    FilterChip(
                                        selected = activeCrop == aspect,
                                        onClick = { onUpdateMedia(activeItem.copy(cropAspect = aspect.name), "Crop set to ${aspect.label}") },
                                        label = { Text(aspect.label) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text("Visual Filter Preset", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VideoFilterPreset.entries.forEach { filter ->
                                    FilterChip(
                                        selected = activeFilter == filter,
                                        onClick = { onUpdateMedia(activeItem.copy(filterPreset = filter.name), "Filter: ${filter.label}") },
                                        label = { Text(filter.label) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Text(
                                "Trim Start: ${LinkParser.formatDurationMs(trimStart.toLong())}   •   Trim End: ${LinkParser.formatDurationMs(trimEnd.toLong())}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Slider(
                                value = trimStart,
                                onValueChange = { trimStart = it.coerceAtMost(trimEnd - 1000f) },
                                valueRange = 0f..maxDurMs.toFloat()
                            )
                            Slider(
                                value = trimEnd,
                                onValueChange = { trimEnd = it.coerceAtLeast(trimStart + 1000f) },
                                valueRange = 0f..maxDurMs.toFloat()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val mid = ((trimStart + trimEnd) / 2f).toLong()
                                        val markers = (activeItem.splitMarkersCsv.split(",").filter { it.isNotBlank() } + mid.toString())
                                            .distinct()
                                            .joinToString(",")
                                        onUpdateMedia(
                                            activeItem.copy(splitMarkersCsv = markers, trimStartMs = trimStart.toLong(), trimEndMs = trimEnd.toLong()),
                                            "Split marker added at ${LinkParser.formatDurationMs(mid)}"
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.ContentCut, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Split / Cut")
                                }
                                Button(
                                    onClick = {
                                        onUpdateMedia(
                                            activeItem.copy(trimStartMs = trimStart.toLong(), trimEndMs = trimEnd.toLong()),
                                            "Trim range saved"
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Save Trim")
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = introText,
                                onValueChange = { introText = it },
                                label = { Text("Intro Slate Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = outroText,
                                onValueChange = { outroText = it },
                                label = { Text("Outro Slate Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Default.MusicNote, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (activeItem.musicUri != null) "Music Added" else "Add Music")
                                }
                                Button(
                                    onClick = {
                                        onUpdateMedia(
                                            activeItem.copy(introTitle = introText, outroTitle = outroText),
                                            "Intro & outro saved"
                                        )
                                    },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Save Slates")
                                }
                            }

                            if (activeItem.splitMarkersCsv.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "Split markers: " + activeItem.splitMarkersCsv.split(",")
                                        .mapNotNull { it.toLongOrNull() }
                                        .joinToString(" • ") { LinkParser.formatDurationMs(it) },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricViolet
                                )
                            }

                            Spacer(Modifier.height(12.dp))
                            SourceLinkBar(
                                sourceLink = activeItem.sourceLink,
                                onCopy = {
                                    copyToClipboard(context, "Source Link", activeItem.sourceLink)
                                    onMessage("Source link copied")
                                },
                                onOpen = { openExternalUrl(context, activeItem.sourceLink) }
                            )
                        }
                    }
                }
            }

            // 24/7 LOOP QUEUE & LOCAL IMPORT
            2 -> {
                item {
                    GradientActionButton(
                        text = "Upload Unlimited Videos (Photo Picker)",
                        icon = Icons.Default.UploadFile,
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        testTag = "studio_import_video_button"
                    )
                }

                if (playlist.isEmpty()) {
                    item {
                        StudioSectionCard {
                            EmptyStudioState(
                                icon = Icons.Default.VideoLibrary,
                                title = "No videos in queue",
                                subtitle = "Import local videos or paste stream links to merge them into a seamless 24/7 loop."
                            )
                        }
                    }
                } else {
                    itemsIndexed(playlist, key = { _, it -> it.id }) { idx, item ->
                        val isSelected = item.id == activeItem?.id
                        val sType = runCatching { SourceType.valueOf(item.sourceType) }.getOrDefault(SourceType.UNKNOWN)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectMedia(item.id) },
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (isSelected) NeonCrimson else MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) NeonCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        SourceTypeBadge(sType)
                                        Text(item.durationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(
                                    onClick = { onReorderPlaylist(idx, idx - 1) },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Default.ArrowUpward, stringResource(R.string.cd_move_up), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { onReorderPlaylist(idx, idx + 1) },
                                    enabled = idx < playlist.lastIndex
                                ) {
                                    Icon(Icons.Default.ArrowDownward, stringResource(R.string.cd_move_down), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteMedia(item.id) }) {
                                    Icon(Icons.Default.Delete, stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFullPreview) {
        Dialog(
            onDismissRequest = { showFullPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                BroadcastPreviewStage(
                    mediaUri = if (activeType.isDirectlyPlayable) activeItem?.playbackUri else null,
                    sourceType = activeType,
                    thumbnailUrl = activeItem?.thumbnailUrl,
                    overlay = overlay,
                    cropAspect = activeCrop,
                    filterPreset = activeFilter,
                    isPlaying = true,
                    isMuted = activeItem?.isMuted ?: false,
                    isLive = isLive,
                    elapsedSeconds = elapsedSeconds
                )
                OutlinedButton(
                    onClick = { showFullPreview = false },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 20.dp)
                ) {
                    Text("Close Preview")
                }
            }
        }
    }
}
