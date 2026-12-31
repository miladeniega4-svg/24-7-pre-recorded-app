package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.Live247Application
import com.example.data.local.BroadcastScheduleEntity
import com.example.data.local.MediaItemEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.SourceHistoryEntity
import com.example.data.model.CountdownConfig
import com.example.data.model.CountdownTemplate
import com.example.data.model.CropAspect
import com.example.data.model.FacebookDestination
import com.example.data.model.LinkParseResult
import com.example.data.model.LinkParseState
import com.example.data.model.LiveBroadcastState
import com.example.data.model.OverlayConfig
import com.example.data.model.RepeatRule
import com.example.data.model.SourceType
import com.example.data.model.StreamSettings
import com.example.data.model.TickerPosition
import com.example.data.model.VideoFilterPreset
import com.example.di.AppContainer
import com.example.service.BroadcastScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class StudioViewModel(
    application: Application,
    private val container: AppContainer
) : AndroidViewModel(application) {

    private val repo = container.repository
    private val prefs = container.preferencesStore
    private val parser = container.linkParser
    private val sdk = container.liveStreamSdk

    val allMedia: StateFlow<List<MediaItemEntity>> = repo.allMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playlist: StateFlow<List<MediaItemEntity>> = repo.playlist
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sourceHistory: StateFlow<List<SourceHistoryEntity>> = repo.sourceHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val schedules: StateFlow<List<BroadcastScheduleEntity>> = repo.schedules
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val streamSettings: StateFlow<StreamSettings> = prefs.streamSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StreamSettings())

    val overlayConfig: StateFlow<OverlayConfig> = sdk.overlayState
    val broadcastState: StateFlow<LiveBroadcastState> = sdk.broadcastState

    val countdownConfig: StateFlow<CountdownConfig> = prefs.countdownConfigFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            CountdownConfig(targetEpochMillis = PreferencesStore.nextNewYearEpochMillis())
        )

    private val _linkParseState = MutableStateFlow<LinkParseState>(LinkParseState.Idle)
    val linkParseState: StateFlow<LinkParseState> = _linkParseState.asStateFlow()

    private val _selectedMediaId = MutableStateFlow<Long?>(null)
    val selectedMediaId: StateFlow<Long?> = _selectedMediaId.asStateFlow()

    private val _rtmpVerifyMessage = MutableStateFlow<Map<Int, Pair<Boolean, String>>>(emptyMap())
    val rtmpVerifyMessage: StateFlow<Map<Int, Pair<Boolean, String>>> = _rtmpVerifyMessage.asStateFlow()

    private val _snackbars = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbars: SharedFlow<String> = _snackbars.asSharedFlow()

    fun emitMessage(message: String) {
        _snackbars.tryEmit(message)
    }

    fun selectMediaForEditing(mediaId: Long?) {
        _selectedMediaId.value = mediaId
    }

    fun parseLink(rawUrl: String, autoAddHistory: Boolean = true) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            _linkParseState.value = LinkParseState.Error("Paste a YouTube, Facebook, MP4, M3U8, or RTMP link.")
            return
        }
        viewModelScope.launch {
            _linkParseState.value = LinkParseState.Loading
            val result = parser.parseLink(trimmed)
            result.onSuccess { parsed ->
                _linkParseState.value = LinkParseState.Success(parsed)
                if (autoAddHistory) {
                    repo.recordHistory(parsed)
                }
            }.onFailure { err ->
                _linkParseState.value = LinkParseState.Error(err.message ?: "Unable to parse link")
            }
        }
    }

    fun clearLinkParse() {
        _linkParseState.value = LinkParseState.Idle
    }

    fun addParsedLinkToPlaylist(parsed: LinkParseResult, selectForEdit: Boolean = false, onAdded: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.addParsedLinkToLibrary(parsed, inPlaylist = true)
            if (selectForEdit) _selectedMediaId.value = id
            emitMessage("Added \"${parsed.title}\" to 24/7 loop playlist")
            onAdded(id)
        }
    }

    fun updateMediaSourceLink(item: MediaItemEntity, newUrl: String) {
        viewModelScope.launch {
            val result = parser.parseLink(newUrl)
            result.onSuccess { parsed ->
                repo.updateMediaItem(
                    item.copy(
                        sourceLink = parsed.originalUrl,
                        playbackUri = parsed.normalizedUrl,
                        sourceType = parsed.sourceType.name,
                        thumbnailUrl = parsed.thumbnailUrl ?: item.thumbnailUrl,
                        durationLabel = parsed.durationLabel
                    )
                )
                repo.recordHistory(parsed)
                emitMessage("Source link updated")
            }.onFailure { err ->
                emitMessage(err.message ?: "Invalid link")
            }
        }
    }

    fun importLocalVideo(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val (name, durationMs, durationLabel) = parser.inspectLocalVideo(getApplication(), uri)
            val id = repo.addLocalVideoToLibrary(uri.toString(), name, durationMs, durationLabel)
            _selectedMediaId.value = id
            emitMessage("Imported \"$name\" into 24/7 loop queue")
        }
    }

    fun updateMediaItem(item: MediaItemEntity, toast: String? = null) {
        viewModelScope.launch {
            repo.updateMediaItem(item)
            if (!toast.isNullOrBlank()) emitMessage(toast)
        }
    }

    fun updateMediaCropAndFilter(item: MediaItemEntity, crop: CropAspect, filter: VideoFilterPreset) {
        updateMediaItem(item.copy(cropAspect = crop.name, filterPreset = filter.name))
    }

    fun deleteMediaItem(id: Long) {
        viewModelScope.launch {
            repo.deleteMediaItem(id)
            if (_selectedMediaId.value == id) _selectedMediaId.value = null
            emitMessage("Removed from library")
        }
    }

    fun reorderPlaylist(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            repo.swapPlaylistOrder(playlist.value, fromIndex, toIndex)
        }
    }

    fun deleteHistoryEntry(id: Long) {
        viewModelScope.launch {
            repo.deleteHistoryItem(id)
        }
    }

    fun clearSourceHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            emitMessage("Paste history cleared")
        }
    }

    fun saveOverlay(config: OverlayConfig, silent: Boolean = false) {
        viewModelScope.launch {
            sdk.addOverlay(config)
            if (!silent) emitMessage("Overlay applied")
        }
    }

    fun updateScrollingTicker(
        text: String,
        colorHex: Long = overlayConfig.value.tickerColorHex,
        bgHex: Long = overlayConfig.value.tickerBgHex,
        speed: Float = overlayConfig.value.tickerSpeed,
        position: TickerPosition = overlayConfig.value.tickerPosition,
        enabled: Boolean = true
    ) {
        viewModelScope.launch {
            sdk.addScrollingText(text, colorHex, bgHex, speed, position, enabled)
            emitMessage("Scrolling ticker updated live")
        }
    }

    fun saveCountdownConfig(config: CountdownConfig, toast: String? = null) {
        viewModelScope.launch {
            prefs.saveCountdownConfig(config)
            if (!toast.isNullOrBlank()) emitMessage(toast)
        }
    }

    fun applyCountdownTemplate(template: CountdownTemplate) {
        val current = countdownConfig.value
        saveCountdownConfig(
            current.copy(
                selectedTemplate = template,
                useTemplateMode = true
            ),
            toast = "Template ready: ${template.label} countdown"
        )
    }

    fun resetCountdownToNewYear() {
        val tz = TimeZone.getTimeZone(streamSettings.value.defaultTimezoneId)
        val nextNy = PreferencesStore.nextNewYearEpochMillis(tz)
        saveCountdownConfig(
            countdownConfig.value.copy(
                targetEpochMillis = nextNy,
                useTemplateMode = false
            ),
            toast = "Countdown synced to Jan 1, 00:00:00"
        )
    }

    fun scheduleDec31Countdown() {
        viewModelScope.launch {
            val tz = TimeZone.getTimeZone(streamSettings.value.defaultTimezoneId)
            val nextYear = Calendar.getInstance(tz).get(Calendar.YEAR) + 1
            val startCal = Calendar.getInstance(tz).apply {
                set(Calendar.YEAR, nextYear - 1)
                set(Calendar.MONTH, Calendar.DECEMBER)
                set(Calendar.DAY_OF_MONTH, 31)
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 50)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMillis = if (startCal.timeInMillis > System.currentTimeMillis()) {
                startCal.timeInMillis
            } else {
                System.currentTimeMillis() + 5 * 60_000L
            }
            val endMillis = startMillis + 25 * 60_000L
            sdk.scheduleLive(
                BroadcastScheduleEntity(
                    title = "New Year $nextYear Live Countdown",
                    sourceLink = countdownConfig.value.countdownLink,
                    isCountdownEvent = true,
                    startEpochMillis = startMillis,
                    endEpochMillis = endMillis,
                    repeatRule = RepeatRule.ONCE.name,
                    timezoneId = tz.id,
                    autoStart = true,
                    autoStop = true,
                    reminderMinutesBefore = 10,
                    targetBothFacebook = true,
                    enabled = true
                )
            )
            emitMessage("New Year Countdown scheduled for Dec 31")
        }
    }

    fun saveSchedule(schedule: BroadcastScheduleEntity) {
        viewModelScope.launch {
            sdk.scheduleLive(schedule)
            emitMessage("Broadcast schedule saved")
        }
    }

    fun toggleSchedule(schedule: BroadcastScheduleEntity, enabled: Boolean) {
        viewModelScope.launch {
            val updated = schedule.copy(enabled = enabled)
            repo.updateSchedule(updated)
            BroadcastScheduler.scheduleReminder(getApplication(), updated)
        }
    }

    fun deleteSchedule(id: Long) {
        viewModelScope.launch {
            BroadcastScheduler.cancelReminder(getApplication(), id)
            repo.deleteSchedule(id)
            emitMessage("Schedule deleted")
        }
    }

    fun saveFacebookDestination(
        slot: Int,
        label: String,
        rtmpUrl: String,
        streamKey: String,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            prefs.saveFacebookDestination(slot, label, rtmpUrl, streamKey, enabled)
            emitMessage("Facebook Account $slot saved securely on-device")
        }
    }

    fun verifyFacebookDestination(destination: FacebookDestination) {
        viewModelScope.launch {
            _rtmpVerifyMessage.value = _rtmpVerifyMessage.value + (destination.slot to (true to "Checking RTMP server..."))
            val result = sdk.verifyDestination(destination)
            _rtmpVerifyMessage.value = _rtmpVerifyMessage.value + (destination.slot to result)
            emitMessage(result.second)
        }
    }

    fun saveStreamSettings(settings: StreamSettings, toast: String? = null) {
        viewModelScope.launch {
            prefs.saveStreamSettings(settings)
            if (!toast.isNullOrBlank()) emitMessage(toast)
        }
    }

    fun goLiveToBoth(
        title: String? = null,
        sourceLink: String? = null,
        mediaUri: String? = null,
        sourceType: SourceType? = null,
        isCountdown: Boolean = false
    ) {
        val activePlaylist = playlist.value
        val firstPlayable = activePlaylist.firstOrNull {
            runCatching { SourceType.valueOf(it.sourceType) }.getOrDefault(SourceType.UNKNOWN).isDirectlyPlayable
        } ?: activePlaylist.firstOrNull()

        val resolvedType = sourceType
            ?: firstPlayable?.let { runCatching { SourceType.valueOf(it.sourceType) }.getOrDefault(SourceType.MP4) }
            ?: SourceType.MP4

        sdk.startLive(
            title = title ?: firstPlayable?.title ?: if (isCountdown) "New Year Countdown Live" else "24/7 Live Broadcast",
            sourceLink = sourceLink ?: firstPlayable?.sourceLink.orEmpty(),
            mediaUri = mediaUri ?: firstPlayable?.playbackUri,
            sourceType = resolvedType,
            isCountdown = isCountdown,
            targetFb1 = true,
            targetFb2 = true,
            loopCount = activePlaylist.size.coerceAtLeast(1)
        )
        emitMessage("Starting dual Facebook RTMP broadcast...")
    }

    fun goLiveFromParsedLink(parsed: LinkParseResult) {
        viewModelScope.launch {
            val id = repo.addParsedLinkToLibrary(parsed, inPlaylist = true)
            _selectedMediaId.value = id
            goLiveToBoth(
                title = parsed.title,
                sourceLink = parsed.originalUrl,
                mediaUri = if (parsed.sourceType.isDirectlyPlayable) parsed.normalizedUrl else null,
                sourceType = parsed.sourceType
            )
        }
    }

    fun stopLive() {
        sdk.stopLive()
        emitMessage("Live broadcast stopped")
    }

    fun toggleMute() {
        sdk.toggleMute()
    }

    fun reconnectSlot(slot: Int) {
        sdk.reconnectSlot(slot)
        emitMessage("Reconnecting Facebook Account $slot...")
    }

    fun nextLoopClip() {
        val list = playlist.value
        if (list.isEmpty()) return
        val nextIdx = (broadcastState.value.loopIndex + 1) % list.size
        val next = list[nextIdx]
        val nextType = runCatching { SourceType.valueOf(next.sourceType) }.getOrDefault(SourceType.UNKNOWN)
        sdk.advanceLoopClip(
            totalClips = list.size,
            nextTitle = next.title,
            nextUri = if (nextType.isDirectlyPlayable) next.playbackUri else null,
            nextSourceLink = next.sourceLink
        )
    }

    fun resetAllLocalData() {
        viewModelScope.launch {
            prefs.clearAllSettings()
            repo.clearHistory()
            emitMessage("Settings and paste history reset")
        }
    }

    companion object {
        fun factory(application: Live247Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StudioViewModel(application, application.container) as T
                }
            }
    }
}
