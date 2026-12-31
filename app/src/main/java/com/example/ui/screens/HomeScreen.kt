package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.BroadcastScheduleEntity
import com.example.data.local.MediaItemEntity
import com.example.data.model.LiveBroadcastState
import com.example.data.model.SourceType
import com.example.ui.components.AppLogoBadge
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GradientActionButton
import com.example.ui.components.LivePulseDot
import com.example.ui.components.RtmpStatusBadge
import com.example.ui.components.SourceLinkBar
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.formatElapsed
import com.example.ui.components.neonBrandBrush
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldConnected
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonMagenta
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    broadcastState: LiveBroadcastState,
    playlist: List<MediaItemEntity>,
    schedules: List<BroadcastScheduleEntity>,
    onOpenPasteLink: () -> Unit,
    onOpenStudio: (Long?) -> Unit,
    onOpenCountdown: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenRtmpSetup: () -> Unit,
    onOpenLiveMonitor: () -> Unit,
    onOpenSettings: () -> Unit,
    onGoLiveToBoth: () -> Unit,
    onGoLiveItem: (MediaItemEntity) -> Unit,
    onUpdateSourceLink: (MediaItemEntity, String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var inspectedItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var editingSourceItem by remember { mutableStateOf<MediaItemEntity?>(null) }
    var editSourceUrl by remember { mutableStateOf("") }

    val nextSchedule = remember(schedules) {
        schedules.firstOrNull { it.enabled && it.endEpochMillis > System.currentTimeMillis() }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLogoBadge(sizeDp = 42)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "24/7 Live",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Facebook Dual RTMP Studio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onOpenRtmpSetup,
                    modifier = Modifier.testTag("home_rtmp_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Cast,
                        contentDescription = stringResource(R.string.cd_rtmp_setup),
                        tint = ElectricViolet
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = stringResource(R.string.cd_settings),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Hero Live Control Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = if (broadcastState.isLive) {
                                listOf(Color(0xFF3E0B1A), Color(0xFF211036), Color(0xFF130F1E))
                            } else {
                                listOf(Color(0xFF1A1326), Color(0xFF12101A))
                            }
                        )
                    )
                    .clickable {
                        if (broadcastState.isLive) onOpenLiveMonitor() else onOpenRtmpSetup()
                    }
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LivePulseDot(isLive = broadcastState.isLive)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (broadcastState.isLive) "ON AIR NOW" else "STANDBY • READY",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (broadcastState.isLive) NeonCrimson else EmeraldConnected
                            )
                        }
                        if (broadcastState.isLive) {
                            Text(
                                text = formatElapsed(broadcastState.elapsedSeconds),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = if (broadcastState.isLive) {
                            broadcastState.activeTitle.ifBlank { "24/7 Live Broadcast" }
                        } else {
                            "Stream 24/7 to Two Facebook Pages"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = broadcastState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RtmpStatusBadge(
                            label = "FB 1",
                            status = broadcastState.fb1.status,
                            modifier = Modifier.weight(1f)
                        )
                        RtmpStatusBadge(
                            label = "FB 2",
                            status = broadcastState.fb2.status,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    GradientActionButton(
                        text = if (broadcastState.isLive) "OPEN LIVE MONITOR" else "GO LIVE TO BOTH",
                        icon = if (broadcastState.isLive) Icons.Default.Radio else Icons.Default.Videocam,
                        onClick = {
                            if (broadcastState.isLive) {
                                onOpenLiveMonitor()
                            } else {
                                onGoLiveToBoth()
                                onOpenLiveMonitor()
                            }
                        },
                        testTag = "home_go_live_button"
                    )
                }
            }
        }

        // Quick Actions 2x2 Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "Paste Link",
                        subtitle = "YouTube • MP4 • M3U8",
                        icon = Icons.Default.AddLink,
                        accent = NeonCrimson,
                        onClick = onOpenPasteLink,
                        testTag = "home_quick_paste_link",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Studio Editor",
                        subtitle = "Overlays & Ticker",
                        icon = Icons.Default.Edit,
                        accent = ElectricViolet,
                        onClick = { onOpenStudio(null) },
                        testTag = "home_quick_studio",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        title = "New Year",
                        subtitle = "Countdown Live",
                        icon = Icons.Default.Celebration,
                        accent = AmberWarning,
                        onClick = onOpenCountdown,
                        testTag = "home_quick_countdown",
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        title = "Facebook RTMP",
                        subtitle = "2 Accounts • No Login",
                        icon = Icons.Default.Cast,
                        accent = NeonMagenta,
                        onClick = onOpenRtmpSetup,
                        testTag = "home_quick_rtmp",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Upcoming Schedule Card
        if (nextSchedule != null) {
            item {
                val fmt = remember { SimpleDateFormat("EEE, MMM dd • HH:mm", Locale.US) }
                StudioSectionCard(
                    borderColor = ElectricViolet.copy(alpha = 0.45f),
                    modifier = Modifier.clickable(onClick = onOpenSchedule)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricViolet.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = ElectricViolet
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "NEXT SCHEDULED LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricViolet
                            )
                            Text(
                                text = nextSchedule.title,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${fmt.format(Date(nextSchedule.startEpochMillis))} • ${nextSchedule.repeatRule}",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 24/7 Loop Playlist Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "24/7 Loop Playlist (${playlist.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = onOpenPasteLink,
                    modifier = Modifier.testTag("home_add_media_button")
                ) {
                    Text("Add Video")
                }
            }
        }

        if (playlist.isEmpty()) {
            item {
                StudioSectionCard {
                    EmptyStudioState(
                        icon = Icons.Default.VideoLibrary,
                        title = "Your 24/7 queue is empty",
                        subtitle = "Paste a YouTube, MP4, M3U8, or RTMP link—or import local videos inside Studio Editor—to start looping.",
                        actionLabel = "Paste First Link",
                        onAction = onOpenPasteLink
                    )
                }
            }
        } else {
            items(playlist, key = { it.id }) { item ->
                PlaylistItemCard(
                    item = item,
                    onClick = { inspectedItem = item },
                    onEdit = { onOpenStudio(item.id) }
                )
            }
        }
    }

    // Bottom sheet revealing original Source Link at bottom when user taps a video
    inspectedItem?.let { item ->
        val sType = runCatching { SourceType.valueOf(item.sourceType) }.getOrDefault(SourceType.UNKNOWN)
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!item.thumbnailUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PlayCircle, null, tint = NeonCrimson, modifier = Modifier.size(32.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        SourceTypeBadge(sType)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.durationLabel,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = {
                            inspectedItem = null
                            onOpenStudio(item.id)
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Edit Before Live")
                    }
                    TextButton(
                        onClick = {
                            onDeleteItem(item.id)
                            inspectedItem = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }

                GradientActionButton(
                    text = "GO LIVE WITH THIS VIDEO",
                    icon = Icons.Default.Videocam,
                    onClick = {
                        onGoLiveItem(item)
                        inspectedItem = null
                        onOpenLiveMonitor()
                    },
                    testTag = "sheet_go_live_button"
                )

                // Original Source Link pinned at the bottom
                SourceLinkBar(
                    sourceLink = item.sourceLink,
                    onCopy = {
                        copyToClipboard(context, "Source Link", item.sourceLink)
                        onCopyMessage("Source link copied")
                    },
                    onOpen = {
                        if (!openExternalUrl(context, item.sourceLink)) {
                            onCopyMessage("Could not open link on this device")
                        }
                    },
                    onEdit = {
                        editSourceUrl = item.sourceLink
                        editingSourceItem = item
                    }
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    editingSourceItem?.let { item ->
        AlertDialog(
            onDismissRequest = { editingSourceItem = null },
            title = { Text("Edit Source Link") },
            text = {
                OutlinedTextField(
                    value = editSourceUrl,
                    onValueChange = { editSourceUrl = it },
                    label = { Text("YouTube, Facebook, MP4, M3U8, or RTMP") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateSourceLink(item, editSourceUrl)
                        editingSourceItem = null
                        inspectedItem = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSourceItem = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PlaylistItemCard(
    item: MediaItemEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val sType = runCatching { SourceType.valueOf(item.sourceType) }.getOrDefault(SourceType.UNKNOWN)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!item.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.thumbnailUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 88.dp, height = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 88.dp, height = 56.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(NeonCrimson.copy(alpha = 0.25f), ElectricViolet.copy(alpha = 0.25f))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayCircle, null, tint = Color.White, modifier = Modifier.size(26.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SourceTypeBadge(sType)
                    Text(
                        text = item.durationLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.sourceLink,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("playlist_edit_${item.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit in Studio",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
