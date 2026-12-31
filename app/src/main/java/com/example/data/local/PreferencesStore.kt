package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.CountdownConfig
import com.example.data.model.CountdownTemplate
import com.example.data.model.FacebookDestination
import com.example.data.model.OverlayConfig
import com.example.data.model.OverlayPosition
import com.example.data.model.RtmpStatus
import com.example.data.model.StreamSettings
import com.example.data.model.TickerPosition
import com.example.data.model.TimerMode
import com.example.data.model.VideoFps
import com.example.data.model.VideoResolution
import com.example.data.security.KeystoreCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.TimeZone

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "live247_prefs")

class PreferencesStore(private val context: Context) {

    private object Keys {
        // FB Account 1
        val FB1_LABEL = stringPreferencesKey("fb1_label")
        val FB1_URL = stringPreferencesKey("fb1_url")
        val FB1_KEY_ENC = stringPreferencesKey("fb1_key_enc")
        val FB1_ENABLED = booleanPreferencesKey("fb1_enabled")

        // FB Account 2
        val FB2_LABEL = stringPreferencesKey("fb2_label")
        val FB2_URL = stringPreferencesKey("fb2_url")
        val FB2_KEY_ENC = stringPreferencesKey("fb2_key_enc")
        val FB2_ENABLED = booleanPreferencesKey("fb2_enabled")

        // Stream Settings
        val RESOLUTION = stringPreferencesKey("stream_resolution")
        val FPS = stringPreferencesKey("stream_fps")
        val BITRATE_KBPS = intPreferencesKey("stream_bitrate_kbps")
        val AUTO_RECONNECT = booleanPreferencesKey("stream_auto_reconnect")
        val RECONNECT_DELAY = intPreferencesKey("stream_reconnect_delay")
        val BACKGROUND_STREAM = booleanPreferencesKey("stream_background")
        val TIMEZONE_ID = stringPreferencesKey("default_timezone_id")
        val IS_MUTED = booleanPreferencesKey("stream_is_muted")

        // Overlay Config
        val LOGO_URI = stringPreferencesKey("ov_logo_uri")
        val LOGO_POS = stringPreferencesKey("ov_logo_pos")
        val LOGO_OPACITY = floatPreferencesKey("ov_logo_opacity")
        val SHOW_APP_LOGO = booleanPreferencesKey("ov_show_app_logo")
        val TICKER_ENABLED = booleanPreferencesKey("ov_ticker_enabled")
        val TICKER_TEXT = stringPreferencesKey("ov_ticker_text")
        val TICKER_COLOR = longPreferencesKey("ov_ticker_color")
        val TICKER_BG = longPreferencesKey("ov_ticker_bg")
        val TICKER_SPEED = floatPreferencesKey("ov_ticker_speed")
        val TICKER_POS = stringPreferencesKey("ov_ticker_pos")
        val TIMER_ENABLED = booleanPreferencesKey("ov_timer_enabled")
        val TIMER_MODE = stringPreferencesKey("ov_timer_mode")
        val SHOW_LIVE_BADGE = booleanPreferencesKey("ov_show_live_badge")
        val LT_ENABLED = booleanPreferencesKey("ov_lt_enabled")
        val LT_TITLE = stringPreferencesKey("ov_lt_title")
        val LT_SUBTITLE = stringPreferencesKey("ov_lt_subtitle")
        val STICKERS_CSV = stringPreferencesKey("ov_stickers_csv")

        // Countdown Config
        val CD_LINK = stringPreferencesKey("cd_link")
        val CD_TARGET = longPreferencesKey("cd_target")
        val CD_TEMPLATE = stringPreferencesKey("cd_template")
        val CD_USE_TEMPLATE = booleanPreferencesKey("cd_use_template")
        val CD_FIREWORKS = booleanPreferencesKey("cd_fireworks")
        val CD_CONFETTI = booleanPreferencesKey("cd_confetti")
        val CD_TICKER = booleanPreferencesKey("cd_ticker")
        val CD_CLOCK = booleanPreferencesKey("cd_clock")
        val CD_TEXT = stringPreferencesKey("cd_celebration_text")
    }

    val destinationsFlow: Flow<Pair<FacebookDestination, FacebookDestination>> =
        context.studioDataStore.data.map { prefs ->
            val fb1Url = prefs[Keys.FB1_URL] ?: DEFAULT_FB_RTMP_URL
            val fb1Key = KeystoreCrypto.decrypt(prefs[Keys.FB1_KEY_ENC].orEmpty())
            val fb1 = FacebookDestination(
                slot = 1,
                label = prefs[Keys.FB1_LABEL] ?: "Facebook Account 1",
                rtmpUrl = fb1Url,
                streamKey = fb1Key,
                enabled = prefs[Keys.FB1_ENABLED] ?: true,
                status = if (fb1Url.isNotBlank() && fb1Key.isNotBlank()) RtmpStatus.READY else RtmpStatus.NOT_SET
            )

            val fb2Url = prefs[Keys.FB2_URL] ?: DEFAULT_FB_RTMP_URL
            val fb2Key = KeystoreCrypto.decrypt(prefs[Keys.FB2_KEY_ENC].orEmpty())
            val fb2 = FacebookDestination(
                slot = 2,
                label = prefs[Keys.FB2_LABEL] ?: "Facebook Account 2",
                rtmpUrl = fb2Url,
                streamKey = fb2Key,
                enabled = prefs[Keys.FB2_ENABLED] ?: true,
                status = if (fb2Url.isNotBlank() && fb2Key.isNotBlank()) RtmpStatus.READY else RtmpStatus.NOT_SET
            )
            fb1 to fb2
        }

    val streamSettingsFlow: Flow<StreamSettings> =
        context.studioDataStore.data.map { prefs ->
            StreamSettings(
                resolution = enumOrDefault(prefs[Keys.RESOLUTION], VideoResolution.HD_720P),
                fps = enumOrDefault(prefs[Keys.FPS], VideoFps.FPS_30),
                bitrateKbps = prefs[Keys.BITRATE_KBPS] ?: 4500,
                autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
                reconnectDelaySec = prefs[Keys.RECONNECT_DELAY] ?: 5,
                backgroundStreaming = prefs[Keys.BACKGROUND_STREAM] ?: true,
                defaultTimezoneId = prefs[Keys.TIMEZONE_ID] ?: TimeZone.getDefault().id,
                isMuted = prefs[Keys.IS_MUTED] ?: false
            )
        }

    val overlayConfigFlow: Flow<OverlayConfig> =
        context.studioDataStore.data.map { prefs ->
            val stickersCsv = prefs[Keys.STICKERS_CSV].orEmpty()
            OverlayConfig(
                logoUri = prefs[Keys.LOGO_URI]?.takeIf { it.isNotBlank() },
                logoPosition = enumOrDefault(prefs[Keys.LOGO_POS], OverlayPosition.TOP_LEFT),
                logoOpacity = prefs[Keys.LOGO_OPACITY] ?: 0.9f,
                showAppLogoFallback = prefs[Keys.SHOW_APP_LOGO] ?: true,
                tickerEnabled = prefs[Keys.TICKER_ENABLED] ?: true,
                tickerText = prefs[Keys.TICKER_TEXT]
                    ?: "LIVE 24/7 • Welcome to our broadcast! Stay tuned and share the stream.",
                tickerColorHex = prefs[Keys.TICKER_COLOR] ?: 0xFFFFFFFFL,
                tickerBgHex = prefs[Keys.TICKER_BG] ?: 0xCCFF2A4DL,
                tickerSpeed = prefs[Keys.TICKER_SPEED] ?: 1.0f,
                tickerPosition = enumOrDefault(prefs[Keys.TICKER_POS], TickerPosition.BOTTOM),
                timerEnabled = prefs[Keys.TIMER_ENABLED] ?: true,
                timerMode = enumOrDefault(prefs[Keys.TIMER_MODE], TimerMode.ELAPSED),
                showLiveBadge = prefs[Keys.SHOW_LIVE_BADGE] ?: true,
                lowerThirdEnabled = prefs[Keys.LT_ENABLED] ?: false,
                lowerThirdTitle = prefs[Keys.LT_TITLE] ?: "24/7 Live Broadcast",
                lowerThirdSubtitle = prefs[Keys.LT_SUBTITLE] ?: "Pre-Recorded Studio Stream",
                stickers = if (stickersCsv.isBlank()) emptyList() else stickersCsv.split("|")
            )
        }

    val countdownConfigFlow: Flow<CountdownConfig> =
        context.studioDataStore.data.map { prefs ->
            val savedTarget = prefs[Keys.CD_TARGET] ?: 0L
            CountdownConfig(
                countdownLink = prefs[Keys.CD_LINK].orEmpty(),
                targetEpochMillis = if (savedTarget > System.currentTimeMillis() - 3600_000L) {
                    savedTarget
                } else {
                    nextNewYearEpochMillis()
                },
                selectedTemplate = enumOrDefault(prefs[Keys.CD_TEMPLATE], CountdownTemplate.SEC_60),
                useTemplateMode = prefs[Keys.CD_USE_TEMPLATE] ?: false,
                fireworksEnabled = prefs[Keys.CD_FIREWORKS] ?: true,
                confettiEnabled = prefs[Keys.CD_CONFETTI] ?: true,
                happyNewYearTickerEnabled = prefs[Keys.CD_TICKER] ?: true,
                timerClockEnabled = prefs[Keys.CD_CLOCK] ?: true,
                celebrationText = prefs[Keys.CD_TEXT] ?: "HAPPY NEW YEAR"
            )
        }

    suspend fun saveFacebookDestination(
        slot: Int,
        label: String,
        rtmpUrl: String,
        streamKey: String,
        enabled: Boolean
    ) {
        val encryptedKey = KeystoreCrypto.encrypt(streamKey.trim())
        context.studioDataStore.edit { prefs ->
            if (slot == 1) {
                prefs[Keys.FB1_LABEL] = label.trim().ifBlank { "Facebook Account 1" }
                prefs[Keys.FB1_URL] = rtmpUrl.trim()
                prefs[Keys.FB1_KEY_ENC] = encryptedKey
                prefs[Keys.FB1_ENABLED] = enabled
            } else {
                prefs[Keys.FB2_LABEL] = label.trim().ifBlank { "Facebook Account 2" }
                prefs[Keys.FB2_URL] = rtmpUrl.trim()
                prefs[Keys.FB2_KEY_ENC] = encryptedKey
                prefs[Keys.FB2_ENABLED] = enabled
            }
        }
    }

    suspend fun saveStreamSettings(settings: StreamSettings) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.RESOLUTION] = settings.resolution.name
            prefs[Keys.FPS] = settings.fps.name
            prefs[Keys.BITRATE_KBPS] = settings.bitrateKbps
            prefs[Keys.AUTO_RECONNECT] = settings.autoReconnect
            prefs[Keys.RECONNECT_DELAY] = settings.reconnectDelaySec
            prefs[Keys.BACKGROUND_STREAM] = settings.backgroundStreaming
            prefs[Keys.TIMEZONE_ID] = settings.defaultTimezoneId
            prefs[Keys.IS_MUTED] = settings.isMuted
        }
    }

    suspend fun saveOverlayConfig(config: OverlayConfig) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.LOGO_URI] = config.logoUri.orEmpty()
            prefs[Keys.LOGO_POS] = config.logoPosition.name
            prefs[Keys.LOGO_OPACITY] = config.logoOpacity
            prefs[Keys.SHOW_APP_LOGO] = config.showAppLogoFallback
            prefs[Keys.TICKER_ENABLED] = config.tickerEnabled
            prefs[Keys.TICKER_TEXT] = config.tickerText
            prefs[Keys.TICKER_COLOR] = config.tickerColorHex
            prefs[Keys.TICKER_BG] = config.tickerBgHex
            prefs[Keys.TICKER_SPEED] = config.tickerSpeed
            prefs[Keys.TICKER_POS] = config.tickerPosition.name
            prefs[Keys.TIMER_ENABLED] = config.timerEnabled
            prefs[Keys.TIMER_MODE] = config.timerMode.name
            prefs[Keys.SHOW_LIVE_BADGE] = config.showLiveBadge
            prefs[Keys.LT_ENABLED] = config.lowerThirdEnabled
            prefs[Keys.LT_TITLE] = config.lowerThirdTitle
            prefs[Keys.LT_SUBTITLE] = config.lowerThirdSubtitle
            prefs[Keys.STICKERS_CSV] = config.stickers.joinToString("|")
        }
    }

    suspend fun saveCountdownConfig(config: CountdownConfig) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.CD_LINK] = config.countdownLink.trim()
            prefs[Keys.CD_TARGET] = config.targetEpochMillis
            prefs[Keys.CD_TEMPLATE] = config.selectedTemplate.name
            prefs[Keys.CD_USE_TEMPLATE] = config.useTemplateMode
            prefs[Keys.CD_FIREWORKS] = config.fireworksEnabled
            prefs[Keys.CD_CONFETTI] = config.confettiEnabled
            prefs[Keys.CD_TICKER] = config.happyNewYearTickerEnabled
            prefs[Keys.CD_CLOCK] = config.timerClockEnabled
            prefs[Keys.CD_TEXT] = config.celebrationText
        }
    }

    suspend fun clearAllSettings() {
        context.studioDataStore.edit { it.clear() }
    }

    companion object {
        const val DEFAULT_FB_RTMP_URL = "rtmps://live-api-s.facebook.com:443/rtmp/"

        fun nextNewYearEpochMillis(timeZone: TimeZone = TimeZone.getDefault()): Long {
            val now = Calendar.getInstance(timeZone)
            val nextYear = now.get(Calendar.YEAR) + 1
            return Calendar.getInstance(timeZone).apply {
                set(Calendar.YEAR, nextYear)
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, fallback: T): T {
            if (raw.isNullOrBlank()) return fallback
            return enumValues<T>().firstOrNull { it.name == raw } ?: fallback
        }
    }
}
