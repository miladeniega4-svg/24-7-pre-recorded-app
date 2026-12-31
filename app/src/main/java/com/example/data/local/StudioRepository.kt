package com.example.data.local

import com.example.data.model.LinkParseResult
import com.example.data.model.SourceType
import kotlinx.coroutines.flow.Flow

class StudioRepository(
    private val mediaItemDao: MediaItemDao,
    private val sourceHistoryDao: SourceHistoryDao,
    private val scheduleDao: ScheduleDao
) {
    val allMedia: Flow<List<MediaItemEntity>> = mediaItemDao.observeAll()
    val playlist: Flow<List<MediaItemEntity>> = mediaItemDao.observePlaylist()
    val sourceHistory: Flow<List<SourceHistoryEntity>> = sourceHistoryDao.observeHistory()
    val schedules: Flow<List<BroadcastScheduleEntity>> = scheduleDao.observeAll()

    suspend fun getMediaById(id: Long): MediaItemEntity? = mediaItemDao.getById(id)

    suspend fun addParsedLinkToLibrary(
        parsed: LinkParseResult,
        inPlaylist: Boolean = true
    ): Long {
        val nextOrder = mediaItemDao.nextOrder()
        val id = mediaItemDao.insert(
            MediaItemEntity(
                title = parsed.title,
                sourceLink = parsed.originalUrl,
                playbackUri = parsed.normalizedUrl,
                sourceType = parsed.sourceType.name,
                thumbnailUrl = parsed.thumbnailUrl,
                author = parsed.author,
                durationMs = parsed.durationMs,
                durationLabel = parsed.durationLabel,
                inPlaylist = inPlaylist,
                loopEnabled = true,
                playlistOrder = nextOrder
            )
        )
        recordHistory(parsed)
        return id
    }

    suspend fun addLocalVideoToLibrary(
        uri: String,
        title: String,
        durationMs: Long,
        durationLabel: String
    ): Long {
        val nextOrder = mediaItemDao.nextOrder()
        val id = mediaItemDao.insert(
            MediaItemEntity(
                title = title,
                sourceLink = uri,
                playbackUri = uri,
                sourceType = SourceType.LOCAL_VIDEO.name,
                durationMs = durationMs,
                durationLabel = durationLabel,
                inPlaylist = true,
                loopEnabled = true,
                playlistOrder = nextOrder
            )
        )
        sourceHistoryDao.deleteByUrl(uri)
        sourceHistoryDao.insert(
            SourceHistoryEntity(
                url = uri,
                title = title,
                sourceType = SourceType.LOCAL_VIDEO.name,
                durationLabel = durationLabel
            )
        )
        return id
    }

    suspend fun recordHistory(parsed: LinkParseResult) {
        sourceHistoryDao.deleteByUrl(parsed.originalUrl)
        sourceHistoryDao.insert(
            SourceHistoryEntity(
                url = parsed.originalUrl,
                title = parsed.title,
                sourceType = parsed.sourceType.name,
                thumbnailUrl = parsed.thumbnailUrl,
                durationLabel = parsed.durationLabel
            )
        )
    }

    suspend fun updateMediaItem(item: MediaItemEntity) = mediaItemDao.update(item)

    suspend fun deleteMediaItem(id: Long) = mediaItemDao.deleteById(id)

    suspend fun swapPlaylistOrder(items: List<MediaItemEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in items.indices || toIndex !in items.indices || fromIndex == toIndex) return
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        mutable.forEachIndexed { index, entity ->
            if (entity.playlistOrder != index) {
                mediaItemDao.update(entity.copy(playlistOrder = index))
            }
        }
    }

    suspend fun deleteHistoryItem(id: Long) = sourceHistoryDao.deleteById(id)

    suspend fun clearHistory() = sourceHistoryDao.clearAll()

    suspend fun upsertSchedule(schedule: BroadcastScheduleEntity): Long = scheduleDao.insert(schedule)

    suspend fun updateSchedule(schedule: BroadcastScheduleEntity) = scheduleDao.update(schedule)

    suspend fun deleteSchedule(id: Long) = scheduleDao.deleteById(id)

    suspend fun getEnabledSchedulesOnce(): List<BroadcastScheduleEntity> = scheduleDao.getEnabledOnce()
}
