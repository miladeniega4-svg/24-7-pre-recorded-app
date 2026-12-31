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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.SourceHistoryEntity
import com.example.data.model.LinkParseResult
import com.example.data.model.LinkParseState
import com.example.data.model.SourceType
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SourceLinkBar
import com.example.ui.components.SourceTypeBadge
import com.example.ui.components.StudioSectionCard
import com.example.ui.components.copyToClipboard
import com.example.ui.components.openExternalUrl
import com.example.ui.components.readFromClipboard
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCrimson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PasteLinkScreen(
    parseState: LinkParseState,
    history: List<SourceHistoryEntity>,
    onParseLink: (String) -> Unit,
    onClearParse: () -> Unit,
    onAddToPlaylist: (LinkParseResult, Boolean, (Long) -> Unit) -> Unit,
    onEditBeforeLive: (Long) -> Unit,
    onScheduleLink: (LinkParseResult) -> Unit,
    onGoLiveNow: (LinkParseResult) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var inputUrl by remember { mutableStateOf("") }
    var searchQuery by remember { mutableStateOf("") }
    var showEditSourceDialog by remember { mutableStateOf<LinkParseResult?>(null) }
    var editedSourceText by remember { mutableStateOf("") }

    val filteredHistory = remember(history, searchQuery) {
        if (searchQuery.isBlank()) history
        else history.filter {
            it.title.contains(searchQuery, true) || it.url.contains(searchQuery, true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Paste Link & Source",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "YouTube Video, YouTube Live, Facebook, MP4, M3U8, or RTMP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Big Paste Box
        item {
            StudioSectionCard(borderColor = NeonCrimson.copy(alpha = 0.5f)) {
                OutlinedTextField(
                    value = inputUrl,
                    onValueChange = { inputUrl = it },
                    placeholder = { Text("Paste YouTube Video / Live Link Here...") },
                    label = { Text("Source / Video Link") },
                    trailingIcon = {
                        if (inputUrl.isNotEmpty()) {
                            IconButton(onClick = {
                                inputUrl = ""
                                onClearParse()
                            }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear link")
                            }
                        }
                    },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("paste_link_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val clip = readFromClipboard(context)
                            if (clip.isNotBlank()) {
                                inputUrl = clip
                                onParseLink(clip)
                            } else {
                                onMessage("Clipboard is empty")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auto_paste_button")
                    ) {
                        Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Auto-Paste", maxLines = 1)
                    }
                    Button(
                        onClick = { onParseLink(inputUrl) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("parse_link_button")
                    ) {
                        Icon(Icons.Default.AddLink, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fetch Link", maxLines = 1)
                    }
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Supports youtube.com/watch?v=xxx • youtu.be/xxx • YouTube Live • MP4 • M3U8 • RTMP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Parse Result Card
        when (parseState) {
            LinkParseState.Idle -> Unit
            LinkParseState.Loading -> {
                item {
                    StudioSectionCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                            Text("Parsing link and fetching preview metadata...")
                        }
                    }
                }
            }

            is LinkParseState.Error -> {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = parseState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            is LinkParseState.Success -> {
                val parsed = parseState.result
                item {
                    StudioSectionCard(borderColor = ElectricViolet.copy(alpha = 0.6f)) {
                        if (!parsed.thumbnailUrl.isNullOrBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.Black)
                            ) {
                                AsyncImage(
                                    model = parsed.thumbnailUrl,
                                    contentDescription = parsed.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp)
                                ) {
                                    Text(
                                        text = parsed.durationLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SourceTypeBadge(parsed.sourceType)
                            if (parsed.author.isNotBlank()) {
                                Text(
                                    text = parsed.author,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = parsed.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Spacer(Modifier.height(10.dp))
                        SourceLinkBar(
                            sourceLink = parsed.originalUrl,
                            onCopy = {
                                copyToClipboard(context, "Source Link", parsed.originalUrl)
                                onMessage("Source link copied")
                            },
                            onOpen = {
                                if (!openExternalUrl(context, parsed.normalizedUrl)) {
                                    onMessage("Cannot open link")
                                }
                            },
                            onEdit = {
                                editedSourceText = parsed.originalUrl
                                showEditSourceDialog = parsed
                            }
                        )

                        if (parsed.sourceType.isYouTube) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = AmberContainer,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = AmberWarning,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "YouTube metadata and thumbnail are linked and saved. For direct 24/7 loop playback into RTMP, pair an MP4, M3U8, or local video inside Studio Editor.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AmberWarning
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // 4 Requested Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onAddToPlaylist(parsed, false) {} },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("add_to_playlist_button")
                            ) {
                                Icon(Icons.Default.PlaylistAdd, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Playlist", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    onAddToPlaylist(parsed, true) { id ->
                                        onEditBeforeLive(id)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_before_live_button")
                            ) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit Pre-Live", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onScheduleLink(parsed) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("schedule_link_button")
                            ) {
                                Icon(Icons.Default.CalendarMonth, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Schedule", maxLines = 1)
                            }
                            GradientActionButton(
                                text = "Go Live Now",
                                icon = Icons.Default.Videocam,
                                onClick = { onGoLiveNow(parsed) },
                                testTag = "go_live_now_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Paste History Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Paste History (${history.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                }
                if (history.isNotEmpty()) {
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_history_button")
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter saved source links...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filteredHistory.isEmpty()) {
            item {
                StudioSectionCard {
                    EmptyStudioState(
                        icon = Icons.Default.History,
                        title = "No pasted links yet",
                        subtitle = "Every YouTube, Facebook, MP4, M3U8, or RTMP link you paste is saved here for instant reuse."
                    )
                }
            }
        } else {
            items(filteredHistory, key = { it.id }) { entry ->
                val fmt = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.US) }
                val sType = runCatching { SourceType.valueOf(entry.sourceType) }.getOrDefault(SourceType.UNKNOWN)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            inputUrl = entry.url
                            onParseLink(entry.url)
                        },
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SourceTypeBadge(sType)
                                    Text(
                                        text = fmt.format(Date(entry.pastedAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = entry.url,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, "Source Link", entry.url)
                                    onMessage("Source link copied")
                                }
                            ) {
                                Icon(Icons.Default.ContentCopy, stringResource(R.string.cd_copy_source), modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { openExternalUrl(context, entry.url) }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.cd_open_source), modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteHistory(entry.id) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    stringResource(R.string.cd_delete_item),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    showEditSourceDialog?.let {
        AlertDialog(
            onDismissRequest = { showEditSourceDialog = null },
            title = { Text("Edit Source Link") },
            text = {
                OutlinedTextField(
                    value = editedSourceText,
                    onValueChange = { editedSourceText = it },
                    label = { Text("Source URL") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        inputUrl = editedSourceText
                        onParseLink(editedSourceText)
                        showEditSourceDialog = null
                    }
                ) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditSourceDialog = null }) { Text("Cancel") }
            }
        )
    }
}
