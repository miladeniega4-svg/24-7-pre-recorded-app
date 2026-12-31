package com.example.sdk

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.local.BroadcastScheduleEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.StudioRepository
import com.example.data.model.FacebookDestination
import com.example.data.model.LiveBroadcastState
import com.example.data.model.OverlayConfig
import com.example.data.model.RtmpStatus
import com.example.data.model.SourceType
import com.example.data.model.StreamSettings
import com.example.data.model.TickerPosition
import com.example.service.BroadcastForegroundService
import com.example.service.BroadcastScheduler
import com.pedro.common.ConnectChecker
import com.pedro.rtmp.rtmp.RtmpClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI

/**
 * Unified 24/7 Live Video SDK facade exposing:
 * - startLive()
 * - stopLive()
 * - scheduleLive()
 * - addOverlay()
 * - addScrollingText()
 * Manages simultaneous dual Facebook RTMP clients, auto-reconnect, and foreground service lifecycle.
 */
class LiveStreamSdk(
    private val context: Context,
    private val repository: StudioRepository,
    private val preferencesStore: PreferencesStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _broadcastState = MutableStateFlow(LiveBroadcastState())
    val broadcastState: StateFlow<LiveBroadcastState> = _broadcastState.asStateFlow()

    private val _overlayState = MutableStateFlow(OverlayConfig())
    val overlayState: StateFlow<OverlayConfig> = _overlayState.asStateFlow()

    private var timerJob: Job? = null
    private var fb1ReconnectJob: Job? = null
    private var fb2ReconnectJob: Job? = null

    private var rtmpClient1: RtmpClient? = null
    private var rtmpClient2: RtmpClient? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    init {
        scope.launch {
            preferencesStore.destinationsFlow.collect { (fb1, fb2) ->
                _broadcastState.update { state ->
                    if (state.isLive) {
                        state.copy(
                            fb1 = state.fb1.copy(
                                label = fb1.label,
                                rtmpUrl = fb1.rtmpUrl,
                                streamKey = fb1.streamKey,
                                enabled = fb1.enabled
                            ),
                            fb2 = state.fb2.copy(
                                label = fb2.label,
                                rtmpUrl = fb2.rtmpUrl,
                                streamKey = fb2.streamKey,
                                enabled = fb2.enabled
                            )
                        )
                    } else {
                        state.copy(fb1 = fb1, fb2 = fb2)
                    }
                }
            }
        }
        scope.launch {
            preferencesStore.overlayConfigFlow.collect { config ->
                _overlayState.value = config
            }
        }
    }

    /**
     * Starts a live broadcast to Facebook Account 1 and/or Account 2 simultaneously via RTMP.
     */
    fun startLive(
        title: String,
        sourceLink: String,
        mediaUri: String?,
        sourceType: SourceType,
        isCountdown: Boolean = false,
        targetFb1: Boolean = true,
        targetFb2: Boolean = true,
        loopCount: Int = 1
    ) {
        scope.launch {
            val settings = preferencesStore.streamSettingsFlow.first()
            val (savedFb1, savedFb2) = preferencesStore.destinationsFlow.first()

            val connectFb1 = targetFb1 && savedFb1.enabled && savedFb1.isConfigured
            val connectFb2 = targetFb2 && savedFb2.enabled && savedFb2.isConfigured

            _broadcastState.update {
                it.copy(
                    isLive = true,
                    isCountdownBroadcast = isCountdown,
                    activeTitle = title.ifBlank { "24/7 Live Broadcast" },
                    activeSourceLink = sourceLink,
                    activeMediaUri = mediaUri,
                    activeSourceType = sourceType,
                    elapsedSeconds = 0L,
                    isMuted = settings.isMuted,
                    loopIndex = 0,
                    loopCount = loopCount.coerceAtLeast(1),
                    fb1 = savedFb1.copy(
                        status = when {
                            !savedFb1.isConfigured -> RtmpStatus.NOT_SET
                            !targetFb1 || !savedFb1.enabled -> RtmpStatus.READY
                            else -> RtmpStatus.CONNECTING
                        },
                        lastError = null,
                        reconnectCount = 0
                    ),
                    fb2 = savedFb2.copy(
                        status = when {
                            !savedFb2.isConfigured -> RtmpStatus.NOT_SET
                            !targetFb2 || !savedFb2.enabled -> RtmpStatus.READY
                            else -> RtmpStatus.CONNECTING
                        },
                        lastError = null,
                        reconnectCount = 0
                    ),
                    statusMessage = when {
                        connectFb1 && connectFb2 -> "Connecting to Facebook 1 & Facebook 2 via RTMP..."
                        connectFb1 -> "Connecting to Facebook Account 1 via RTMP..."
                        connectFb2 -> "Connecting to Facebook Account 2 via RTMP..."
                        else -> "No RTMP Stream Key configured — add keys in Facebook RTMP Setup"
                    }
                )
            }

            if (settings.backgroundStreaming) {
                val notifStatus = when {
                    connectFb1 && connectFb2 -> "Dual Facebook RTMP Active"
                    connectFb1 || connectFb2 -> "Facebook RTMP Active"
                    else -> "Studio Broadcast Active (Configure RTMP Keys)"
                }
                BroadcastForegroundService.start(context, title.ifBlank { "24/7 Live Broadcast" }, notifStatus)
            }

            registerNetworkMonitor(settings)
            startElapsedTicker(settings)

            if (connectFb1) {
                connectRtmpSlot(slot = 1, destination = savedFb1, settings = settings)
            }
            if (connectFb2) {
                connectRtmpSlot(slot = 2, destination = savedFb2, settings = settings)
            }
        }
    }

    /**
     * Stops both Facebook RTMP streams, cancels reconnect loops, and terminates the foreground service.
     */
    fun stopLive() {
        timerJob?.cancel()
        fb1ReconnectJob?.cancel()
        fb2ReconnectJob?.cancel()
        timerJob = null
        fb1ReconnectJob = null
        fb2ReconnectJob = null

        unregisterNetworkMonitor()

        scope.launch {
            runCatching { rtmpClient1?.disconnect() }
            runCatching { rtmpClient2?.disconnect() }
            rtmpClient1 = null
            rtmpClient2 = null

            val (savedFb1, savedFb2) = preferencesStore.destinationsFlow.first()
            _broadcastState.update {
                it.copy(
                    isLive = false,
                    isCountdownBroadcast = false,
                    elapsedSeconds = 0L,
                    fb1 = savedFb1.copy(currentBitrateKbps = 0, currentFps = 0, droppedFrames = 0),
                    fb2 = savedFb2.copy(currentBitrateKbps = 0, currentFps = 0, droppedFrames = 0),
                    statusMessage = "Broadcast ended • Standby"
                )
            }
        }
        BroadcastForegroundService.stop(context)
    }

    /**
     * Persists a scheduled broadcast and registers an AlarmManager reminder notification.
     */
    suspend fun scheduleLive(schedule: BroadcastScheduleEntity): Long {
        val id = repository.upsertSchedule(schedule)
        BroadcastScheduler.scheduleReminder(context, schedule.copy(id = id))
        return id
    }

    /**
     * Updates the live overlay configuration (logo, badges, lower-third, timer, stickers) immediately.
     */
    suspend fun addOverlay(config: OverlayConfig) {
        _overlayState.value = config
        preferencesStore.saveOverlayConfig(config)
    }

    /**
     * Updates the scrolling ticker text on-air and persists it locally.
     */
    suspend fun addScrollingText(
        text: String,
        colorHex: Long = _overlayState.value.tickerColorHex,
        bgHex: Long = _overlayState.value.tickerBgHex,
        speed: Float = _overlayState.value.tickerSpeed,
        position: TickerPosition = _overlayState.value.tickerPosition,
        enabled: Boolean = true
    ) {
        val updated = _overlayState.value.copy(
            tickerEnabled = enabled,
            tickerText = text,
            tickerColorHex = colorHex,
            tickerBgHex = bgHex,
            tickerSpeed = speed,
            tickerPosition = position
        )
        addOverlay(updated)
    }

    fun toggleMute() {
        _broadcastState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun advanceLoopClip(totalClips: Int, nextTitle: String, nextUri: String?, nextSourceLink: String) {
        if (totalClips <= 0) return
        _broadcastState.update {
            it.copy(
                loopIndex = (it.loopIndex + 1) % totalClips,
                loopCount = totalClips,
                activeTitle = nextTitle,
                activeMediaUri = nextUri,
                activeSourceLink = nextSourceLink
            )
        }
    }

    fun reconnectSlot(slot: Int) {
        scope.launch {
            if (!_broadcastState.value.isLive) return@launch
            val settings = preferencesStore.streamSettingsFlow.first()
            val dest = if (slot == 1) _broadcastState.value.fb1 else _broadcastState.value.fb2
            if (!dest.isConfigured) return@launch
            connectRtmpSlot(slot, dest, settings)
        }
    }

    /**
     * Performs a lightweight TCP reachability probe to verify RTMP host/port before going live.
     */
    suspend fun verifyDestination(destination: FacebookDestination): Pair<Boolean, String> =
        withContext(Dispatchers.IO) {
            if (!destination.isConfigured) {
                return@withContext false to "Paste both RTMP URL and Stream Key first."
            }
            val rawUrl = destination.rtmpUrl.trim()
            if (!rawUrl.startsWith("rtmp://", ignoreCase = true) &&
                !rawUrl.startsWith("rtmps://", ignoreCase = true)
            ) {
                return@withContext false to "URL must start with rtmp:// or rtmps://"
            }
            return@withContext try {
                val uri = URI(rawUrl)
                val host = uri.host ?: return@withContext false to "Invalid RTMP server hostname."
                val port = if (uri.port > 0) uri.port else if (uri.scheme.equals("rtmps", true)) 443 else 1935
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(host, port), 4500)
                }
                true to "Server reachable ($host:$port) • Stream Key saved"
            } catch (e: Exception) {
                false to "Host unreachable: ${e.localizedMessage ?: "check internet"}"
            }
        }

    private fun connectRtmpSlot(slot: Int, destination: FacebookDestination, settings: StreamSettings) {
        val endpoint = destination.fullEndpoint
        if (endpoint.isBlank()) {
            updateSlot(slot) {
                it.copy(status = RtmpStatus.NOT_SET, lastError = "Missing RTMP URL or Stream Key")
            }
            return
        }

        val checker = object : ConnectChecker {
            override fun onConnectionStarted(url: String) {
                updateSlot(slot) { it.copy(status = RtmpStatus.CONNECTING, lastError = null) }
            }

            override fun onConnectionSuccess() {
                updateSlot(slot) {
                    it.copy(
                        status = RtmpStatus.CONNECTED,
                        lastError = null,
                        currentBitrateKbps = settings.bitrateKbps,
                        currentFps = settings.fps.fps
                    )
                }
                refreshStatusSummary()
            }

            override fun onConnectionFailed(reason: String) {
                val safeReason = reason.replace(destination.streamKey, "••••")
                updateSlot(slot) {
                    it.copy(
                        status = RtmpStatus.ERROR,
                        lastError = safeReason.take(120),
                        currentBitrateKbps = 0,
                        currentFps = 0
                    )
                }
                refreshStatusSummary()
                if (settings.autoReconnect && _broadcastState.value.isLive) {
                    scheduleReconnect(slot, destination, settings)
                }
            }

            override fun onNewBitrate(bitrate: Long) {
                val kbps = (bitrate / 1000L).toInt().coerceAtLeast(0)
                updateSlot(slot) { it.copy(currentBitrateKbps = kbps) }
            }

            override fun onDisconnect() {
                if (!_broadcastState.value.isLive) return
                updateSlot(slot) {
                    it.copy(
                        status = if (settings.autoReconnect) RtmpStatus.RECONNECTING else RtmpStatus.ERROR,
                        currentBitrateKbps = 0,
                        currentFps = 0
                    )
                }
                refreshStatusSummary()
                if (settings.autoReconnect) {
                    scheduleReconnect(slot, destination, settings)
                }
            }

            override fun onAuthError() {
                updateSlot(slot) {
                    it.copy(
                        status = RtmpStatus.ERROR,
                        lastError = "Authentication rejected — verify Facebook Stream Key",
                        currentBitrateKbps = 0,
                        currentFps = 0
                    )
                }
                refreshStatusSummary()
            }

            override fun onAuthSuccess() {
                updateSlot(slot) { it.copy(status = RtmpStatus.CONNECTED, lastError = null) }
                refreshStatusSummary()
            }
        }

        scope.launch {
            try {
                val client = RtmpClient(checker)
                if (slot == 1) {
                    runCatching { rtmpClient1?.disconnect() }
                    rtmpClient1 = client
                } else {
                    runCatching { rtmpClient2?.disconnect() }
                    rtmpClient2 = client
                }
                client.setReTries(2)
                client.connect(endpoint)
            } catch (e: Exception) {
                val safeMsg = (e.localizedMessage ?: "RTMP connection failed")
                    .replace(destination.streamKey, "••••")
                updateSlot(slot) {
                    it.copy(status = RtmpStatus.ERROR, lastError = safeMsg.take(120))
                }
                refreshStatusSummary()
                if (settings.autoReconnect && _broadcastState.value.isLive) {
                    scheduleReconnect(slot, destination, settings)
                }
            }
        }
    }

    private fun scheduleReconnect(slot: Int, destination: FacebookDestination, settings: StreamSettings) {
        val job = scope.launch {
            updateSlot(slot) {
                it.copy(
                    status = RtmpStatus.RECONNECTING,
                    reconnectCount = it.reconnectCount + 1
                )
            }
            delay(settings.reconnectDelaySec.coerceIn(2, 30) * 1000L)
            if (isActive && _broadcastState.value.isLive) {
                connectRtmpSlot(slot, destination, settings)
            }
        }
        if (slot == 1) {
            fb1ReconnectJob?.cancel()
            fb1ReconnectJob = job
        } else {
            fb2ReconnectJob?.cancel()
            fb2ReconnectJob = job
        }
    }

    private fun startElapsedTicker(settings: StreamSettings) {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive && _broadcastState.value.isLive) {
                delay(1000L)
                _broadcastState.update { state ->
                    val nextElapsed = state.elapsedSeconds + 1L
                    val fb1Active = state.fb1.status == RtmpStatus.CONNECTED
                    val fb2Active = state.fb2.status == RtmpStatus.CONNECTED
                    state.copy(
                        elapsedSeconds = nextElapsed,
                        fb1 = if (fb1Active) state.fb1.copy(
                            currentFps = settings.fps.fps,
                            currentBitrateKbps = state.fb1.currentBitrateKbps.takeIf { it > 0 } ?: settings.bitrateKbps
                        ) else state.fb1,
                        fb2 = if (fb2Active) state.fb2.copy(
                            currentFps = settings.fps.fps,
                            currentBitrateKbps = state.fb2.currentBitrateKbps.takeIf { it > 0 } ?: settings.bitrateKbps
                        ) else state.fb2
                    )
                }
            }
        }
    }

    private fun updateSlot(slot: Int, transform: (FacebookDestination) -> FacebookDestination) {
        _broadcastState.update { state ->
            if (slot == 1) state.copy(fb1 = transform(state.fb1))
            else state.copy(fb2 = transform(state.fb2))
        }
    }

    private fun refreshStatusSummary() {
        _broadcastState.update { state ->
            val s1 = state.fb1.status
            val s2 = state.fb2.status
            val message = when {
                s1 == RtmpStatus.CONNECTED && s2 == RtmpStatus.CONNECTED ->
                    "LIVE on Facebook 1 & Facebook 2"
                s1 == RtmpStatus.CONNECTED -> "LIVE on Facebook 1 • FB2: ${s2.label}"
                s2 == RtmpStatus.CONNECTED -> "LIVE on Facebook 2 • FB1: ${s1.label}"
                s1 == RtmpStatus.RECONNECTING || s2 == RtmpStatus.RECONNECTING ->
                    "Auto-reconnecting dropped RTMP destination..."
                s1 == RtmpStatus.CONNECTING || s2 == RtmpStatus.CONNECTING ->
                    "Handshaking with Facebook RTMP ingest..."
                s1 == RtmpStatus.ERROR || s2 == RtmpStatus.ERROR ->
                    "RTMP handshake failed — tap Reconnect or check Stream Key"
                else -> "Preview active — add Stream Keys to push live"
            }
            state.copy(statusMessage = message)
        }
    }

    private fun registerNetworkMonitor(settings: StreamSettings) {
        if (!settings.autoReconnect) return
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (!_broadcastState.value.isLive) return
                val st = _broadcastState.value
                if (st.fb1.isConfigured && st.fb1.enabled && st.fb1.status != RtmpStatus.CONNECTED) {
                    reconnectSlot(1)
                }
                if (st.fb2.isConfigured && st.fb2.enabled && st.fb2.status != RtmpStatus.CONNECTED) {
                    reconnectSlot(2)
                }
            }
        }
        try {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            cm.registerNetworkCallback(request, callback)
            networkCallback = callback
        } catch (_: Exception) {
        }
    }

    private fun unregisterNetworkMonitor() {
        val cb = networkCallback ?: return
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.unregisterNetworkCallback(cb)
        } catch (_: Exception) {
        }
        networkCallback = null
    }
}
