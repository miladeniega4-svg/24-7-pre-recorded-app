package com.example.data.model

import androidx.compose.runtime.Immutable

enum class SourceType(val label: String) {
    YOUTUBE_VIDEO("YouTube"),
    YOUTUBE_LIVE("YouTube Live"),
    FACEBOOK("Facebook"),
    MP4("MP4 Video"),
    M3U8("HLS M3U8"),
    RTMP("RTMP Feed"),
    LOCAL_VIDEO("Local File"),
    UNKNOWN("Web Link");

    val isDirectlyPlayable: Boolean
        get() = this == MP4 || this == M3U8 || this == LOCAL_VIDEO || this == RTMP

    val isYouTube: Boolean
        get() = this == YOUTUBE_VIDEO || this == YOUTUBE_LIVE
}

enum class CropAspect(val label: String, val ratio: Float) {
    RATIO_16_9("16:9", 16f / 9f),
    RATIO_9_16("9:16", 9f / 16f),
    RATIO_1_1("1:1", 1f)
}

enum class VideoFilterPreset(val label: String) {
    NONE("Original"),
    CINEMA("Cinema"),
    VIVID("Vivid"),
    WARM("Warm Glow"),
    NOIR("Noir"),
    COOL("Studio Cool")
}

enum class OverlayPosition(val label: String) {
    TOP_LEFT("Top Left"),
    TOP_RIGHT("Top Right"),
    BOTTOM("Bottom")
}

enum class TickerPosition(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom")
}

enum class TimerMode(val label: String) {
    COUNTDOWN("Countdown"),
    ELAPSED("Elapsed Live"),
    CLOCK("Date & Time")
}

enum class RepeatRule(val label: String) {
    ONCE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    CUSTOM("Custom Days")
}

enum class RtmpStatus(val label: String) {
    NOT_SET("NOT SET"),
    READY("READY"),
    CONNECTING("CONNECTING"),
    CONNECTED("CONNECTED"),
    RECONNECTING("RECONNECTING"),
    ERROR("ERROR")
}

enum class VideoResolution(val label: String, val width: Int, val height: Int) {
    HD_720P("720p HD", 1280, 720),
    FHD_1080P("1080p FHD", 1920, 1080)
}

enum class VideoFps(val label: String, val fps: Int) {
    FPS_30("30 fps", 30),
    FPS_60("60 fps", 60)
}

enum class CountdownTemplate(val label: String, val seconds: Int) {
    SEC_10("10-sec", 10),
    SEC_60("60-sec", 60),
    MIN_5("5-min", 300)
}

@Immutable
data class OverlayConfig(
    val logoUri: String? = null,
    val logoPosition: OverlayPosition = OverlayPosition.TOP_LEFT,
    val logoOpacity: Float = 0.9f,
    val showAppLogoFallback: Boolean = false,
    val tickerEnabled: Boolean = true,
    val tickerText: String = "LIVE 24/7 • Welcome to our broadcast! Stay tuned and share the stream.",
    val tickerColorHex: Long = 0xFFFFFFFFL,
    val tickerBgHex: Long = 0xCCFF2A4DL,
    val tickerSpeed: Float = 1.0f,
    val tickerPosition: TickerPosition = TickerPosition.BOTTOM,
    val timerEnabled: Boolean = true,
    val timerMode: TimerMode = TimerMode.ELAPSED,
    val showLiveBadge: Boolean = true,
    val lowerThirdEnabled: Boolean = false,
    val lowerThirdTitle: String = "24/7 Live Broadcast",
    val lowerThirdSubtitle: String = "Pre-Recorded Studio Stream",
    val stickers: List<String> = emptyList()
)

@Immutable
data class CountdownConfig(
    val countdownLink: String = "",
    val targetEpochMillis: Long = 0L,
    val selectedTemplate: CountdownTemplate = CountdownTemplate.SEC_60,
    val useTemplateMode: Boolean = false,
    val fireworksEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val happyNewYearTickerEnabled: Boolean = true,
    val timerClockEnabled: Boolean = true,
    val celebrationText: String = "HAPPY NEW YEAR"
)

@Immutable
data class StreamSettings(
    val resolution: VideoResolution = VideoResolution.HD_720P,
    val fps: VideoFps = VideoFps.FPS_30,
    val bitrateKbps: Int = 4500,
    val autoReconnect: Boolean = true,
    val reconnectDelaySec: Int = 5,
    val backgroundStreaming: Boolean = true,
    val defaultTimezoneId: String = "UTC",
    val isMuted: Boolean = false
)

@Immutable
data class FacebookDestination(
    val slot: Int, // 1 or 2
    val label: String,
    val rtmpUrl: String,
    val streamKey: String,
    val enabled: Boolean = true,
    val status: RtmpStatus = RtmpStatus.NOT_SET,
    val lastError: String? = null,
    val currentBitrateKbps: Int = 0,
    val currentFps: Int = 0,
    val droppedFrames: Int = 0,
    val reconnectCount: Int = 0
) {
    val isConfigured: Boolean
        get() = rtmpUrl.trim().isNotEmpty() && streamKey.trim().isNotEmpty()

    val fullEndpoint: String
        get() {
            val base = rtmpUrl.trim().trimEnd('/')
            val key = streamKey.trim().trimStart('/')
            return if (base.isEmpty() || key.isEmpty()) "" else "$base/$key"
        }

    val maskedKey: String
        get() {
            if (streamKey.isBlank()) return "Not configured"
            return if (streamKey.length <= 6) "••••••"
            else "••••••" + streamKey.takeLast(4)
        }
}

@Immutable
data class LiveBroadcastState(
    val isLive: Boolean = false,
    val isCountdownBroadcast: Boolean = false,
    val activeTitle: String = "",
    val activeSourceLink: String = "",
    val activeMediaUri: String? = null,
    val activeSourceType: SourceType = SourceType.MP4,
    val elapsedSeconds: Long = 0L,
    val isMuted: Boolean = false,
    val loopIndex: Int = 0,
    val loopCount: Int = 0,
    val fb1: FacebookDestination = FacebookDestination(
        slot = 1,
        label = "Facebook Account 1",
        rtmpUrl = "rtmps://live-api-s.facebook.com:443/rtmp/",
        streamKey = ""
    ),
    val fb2: FacebookDestination = FacebookDestination(
        slot = 2,
        label = "Facebook Account 2",
        rtmpUrl = "rtmps://live-api-s.facebook.com:443/rtmp/",
        streamKey = ""
    ),
    val statusMessage: String = "Standby • Ready to broadcast"
)

sealed interface LinkParseState {
    data object Idle : LinkParseState
    data object Loading : LinkParseState
    data class Success(val result: LinkParseResult) : LinkParseState
    data class Error(val message: String) : LinkParseState
}

@Immutable
data class LinkParseResult(
    val originalUrl: String,
    val normalizedUrl: String,
    val sourceType: SourceType,
    val title: String,
    val author: String = "",
    val videoId: String? = null,
    val thumbnailUrl: String? = null,
    val durationLabel: String = "Live / Loop",
    val durationMs: Long = 0L
)
