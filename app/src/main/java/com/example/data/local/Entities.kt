package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceLink: String,
    val playbackUri: String,
    val sourceType: String,
    val thumbnailUrl: String? = null,
    val author: String = "",
    val durationMs: Long = 0L,
    val durationLabel: String = "Loop Ready",
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val splitMarkersCsv: String = "",
    val introTitle: String = "",
    val outroTitle: String = "",
    val musicUri: String? = null,
    val isMuted: Boolean = false,
    val filterPreset: String = "NONE",
    val cropAspect: String = "RATIO_16_9",
    val inPlaylist: Boolean = true,
    val loopEnabled: Boolean = true,
    val playlistOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "source_history")
data class SourceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val url: String,
    val title: String,
    val sourceType: String,
    val thumbnailUrl: String? = null,
    val durationLabel: String = "Unknown",
    val pastedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "broadcast_schedules")
data class BroadcastScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val mediaItemId: Long? = null,
    val sourceLink: String = "",
    val isCountdownEvent: Boolean = false,
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val repeatRule: String = "ONCE",
    val customDaysMask: Int = 0, // bit 0=Sun..6=Sat
    val timezoneId: String = "UTC",
    val autoStart: Boolean = true,
    val autoStop: Boolean = true,
    val reminderMinutesBefore: Int = 10,
    val targetBothFacebook: Boolean = true,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
