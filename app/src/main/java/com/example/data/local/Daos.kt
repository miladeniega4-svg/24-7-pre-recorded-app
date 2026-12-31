package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaItemDao {
    @Query("SELECT * FROM media_items ORDER BY playlistOrder ASC, createdAt DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE inPlaylist = 1 ORDER BY playlistOrder ASC, createdAt DESC")
    fun observePlaylist(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MediaItemEntity?

    @Query("SELECT COALESCE(MAX(playlistOrder), -1) + 1 FROM media_items")
    suspend fun nextOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaItemEntity): Long

    @Update
    suspend fun update(item: MediaItemEntity)

    @Delete
    suspend fun delete(item: MediaItemEntity)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface SourceHistoryDao {
    @Query("SELECT * FROM source_history ORDER BY pastedAt DESC LIMIT 50")
    fun observeHistory(): Flow<List<SourceHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: SourceHistoryEntity): Long

    @Query("DELETE FROM source_history WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM source_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM source_history")
    suspend fun clearAll()
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM broadcast_schedules ORDER BY startEpochMillis ASC")
    fun observeAll(): Flow<List<BroadcastScheduleEntity>>

    @Query("SELECT * FROM broadcast_schedules WHERE enabled = 1 ORDER BY startEpochMillis ASC")
    suspend fun getEnabledOnce(): List<BroadcastScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: BroadcastScheduleEntity): Long

    @Update
    suspend fun update(schedule: BroadcastScheduleEntity)

    @Query("DELETE FROM broadcast_schedules WHERE id = :id")
    suspend fun deleteById(id: Long)
}
