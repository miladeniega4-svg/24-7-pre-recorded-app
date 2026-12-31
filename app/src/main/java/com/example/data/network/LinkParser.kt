package com.example.data.network

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.LinkParseResult
import com.example.data.model.SourceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

class LinkParser {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    fun classifyUrl(rawUrl: String): SourceType {
        val url = rawUrl.trim().lowercase(Locale.US)
        return when {
            url.startsWith("content://") || url.startsWith("file://") -> SourceType.LOCAL_VIDEO
            url.startsWith("rtmp://") || url.startsWith("rtmps://") -> SourceType.RTMP
            url.contains(".m3u8") -> SourceType.M3U8
            url.contains(".mp4") || url.contains(".mov") || url.contains(".mkv") || url.contains(".webm") -> SourceType.MP4
            url.contains("youtube.com/live/") || url.contains("/live") && (url.contains("youtube.com") || url.contains("youtu.be")) -> SourceType.YOUTUBE_LIVE
            extractYouTubeId(rawUrl) != null -> SourceType.YOUTUBE_VIDEO
            url.contains("facebook.com/") || url.contains("fb.watch/") -> SourceType.FACEBOOK
            else -> SourceType.UNKNOWN
        }
    }

    fun extractYouTubeId(rawUrl: String): String? {
        val trimmed = rawUrl.trim()
        val patterns = listOf(
            Regex("(?:youtube\\.com/watch\\?.*v=|youtube\\.com/embed/|youtube\\.com/live/|youtube\\.com/shorts/|youtu\\.be/)([A-Za-z0-9_-]{11})"),
            Regex("^([A-Za-z0-9_-]{11})$")
        )
        for (regex in patterns) {
            val match = regex.find(trimmed)
            if (match != null) return match.groupValues[1]
        }
        return null
    }

    fun isValidUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return false
        val lower = trimmed.lowercase(Locale.US)
        return lower.startsWith("http://") ||
            lower.startsWith("https://") ||
            lower.startsWith("rtmp://") ||
            lower.startsWith("rtmps://") ||
            lower.startsWith("content://") ||
            lower.startsWith("file://")
    }

    suspend fun parseLink(rawUrl: String): Result<LinkParseResult> = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please paste a valid video or live stream link."))
        }
        val normalized = if (!isValidUrl(trimmed) && trimmed.contains(".")) {
            "https://$trimmed"
        } else if (!isValidUrl(trimmed)) {
            return@withContext Result.failure(
                IllegalArgumentException("Unsupported link format. Paste a YouTube, Facebook, MP4, M3U8, or RTMP URL.")
            )
        } else {
            trimmed
        }

        val sourceType = classifyUrl(normalized)
        when {
            sourceType.isYouTube -> {
                val videoId = extractYouTubeId(normalized)
                val fallbackThumb = videoId?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }
                val fallbackTitle = if (sourceType == SourceType.YOUTUBE_LIVE) {
                    "YouTube Live Stream${videoId?.let { " ($it)" }.orEmpty()}"
                } else {
                    "YouTube Video${videoId?.let { " ($it)" }.orEmpty()}"
                }
                val oembed = fetchYouTubeOEmbed(normalized)
                Result.success(
                    LinkParseResult(
                        originalUrl = trimmed,
                        normalizedUrl = normalized,
                        sourceType = sourceType,
                        title = oembed?.first?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                        author = oembed?.second.orEmpty(),
                        videoId = videoId,
                        thumbnailUrl = oembed?.third?.takeIf { it.isNotBlank() } ?: fallbackThumb,
                        durationLabel = if (sourceType == SourceType.YOUTUBE_LIVE) "LIVE" else "YouTube Link"
                    )
                )
            }

            sourceType == SourceType.FACEBOOK -> {
                Result.success(
                    LinkParseResult(
                        originalUrl = trimmed,
                        normalizedUrl = normalized,
                        sourceType = sourceType,
                        title = deriveTitleFromUrl(normalized, "Facebook Live / Video"),
                        durationLabel = "External Link"
                    )
                )
            }

            sourceType == SourceType.MP4 -> {
                Result.success(
                    LinkParseResult(
                        originalUrl = trimmed,
                        normalizedUrl = normalized,
                        sourceType = sourceType,
                        title = deriveTitleFromUrl(normalized, "Direct MP4 Video"),
                        durationLabel = "MP4 • Loop Ready"
                    )
                )
            }

            sourceType == SourceType.M3U8 -> {
                Result.success(
                    LinkParseResult(
                        originalUrl = trimmed,
                        normalizedUrl = normalized,
                        sourceType = sourceType,
                        title = deriveTitleFromUrl(normalized, "HLS Live Stream"),
                        durationLabel = "HLS • Live"
                    )
                )
            }

            sourceType == SourceType.RTMP -> {
                Result.success(
                    LinkParseResult(
                        originalUrl = trimmed,
                        normalizedUrl = normalized,
                        sourceType = sourceType,
                        title = deriveTitleFromUrl(normalized, "RTMP Source Feed"),
                        durationLabel = "RTMP • Live"
                    )
                )
            }

            else -> {
                Result.success(
                    LinkParseResult(
                        originalUrl = trimmed,
                        normalizedUrl = normalized,
                        sourceType = sourceType,
                        title = deriveTitleFromUrl(normalized, "Linked Media Source"),
                        durationLabel = "Source Link"
                    )
                )
            }
        }
    }

    suspend fun inspectLocalVideo(context: Context, uri: Uri): Triple<String, Long, String> =
        withContext(Dispatchers.IO) {
            var displayName = "Local Video"
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && cursor.moveToFirst()) {
                        cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let {
                            displayName = it.substringBeforeLast('.')
                        }
                    }
                }
            } catch (_: Exception) {
            }

            var durationMs = 0L
            try {
                val retriever = MediaMetadataRetriever()
                retriever.setDataSource(context, uri)
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                retriever.release()
            } catch (_: Exception) {
            }
            Triple(displayName, durationMs, formatDurationMs(durationMs))
        }

    private fun fetchYouTubeOEmbed(url: String): Triple<String, String, String>? {
        return try {
            val encoded = URLEncoder.encode(url, "UTF-8")
            val request = Request.Builder()
                .url("https://www.youtube.com/oembed?url=$encoded&format=json")
                .header("User-Agent", "Live247Studio/1.0")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return null
                val json = JSONObject(body)
                Triple(
                    json.optString("title"),
                    json.optString("author_name"),
                    json.optString("thumbnail_url")
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun deriveTitleFromUrl(url: String, fallback: String): String {
        return try {
            val uri = Uri.parse(url)
            val segment = uri.lastPathSegment
                ?.substringBeforeLast('.')
                ?.replace('_', ' ')
                ?.replace('-', ' ')
                ?.trim()
            if (!segment.isNullOrBlank() && segment.length >= 3) {
                segment.replaceFirstChar { it.uppercase(Locale.getDefault()) }
            } else {
                fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    companion object {
        fun formatDurationMs(ms: Long): String {
            if (ms <= 0L) return "Loop Ready"
            val totalSeconds = ms / 1000L
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format(Locale.US, "%02d:%02d", minutes, seconds)
            }
        }
    }
}
