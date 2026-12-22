package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MediaItemEntity
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistItemCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface KinetikDao {

    @Query("SELECT * FROM media_items ORDER BY isFeatured DESC, addedAt ASC")
    fun observeAllMedia(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 30")
    fun observeHistory(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isLiked = 1 ORDER BY lastPlayedAt DESC, addedAt DESC")
    fun observeLiked(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE downloadState IN ('QUEUED', 'DOWNLOADING', 'PAUSED', 'COMPLETED', 'FAILED') OR isLocalImport = 1 ORDER BY isLocalImport DESC, addedAt DESC")
    fun observeVaultItems(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items ORDER BY addedAt ASC")
    suspend fun getAllMediaOnce(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE downloadState = 'COMPLETED' AND isLocalImport = 0 ORDER BY lastPlayedAt ASC, addedAt ASC")
    suspend fun getCompletedDownloadsOldestFirst(): List<MediaItemEntity>

    @Query("SELECT * FROM media_items WHERE lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 1")
    suspend fun getLastPlayedItem(): MediaItemEntity?

    @Query("SELECT COUNT(*) FROM media_items")
    suspend fun countMedia(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<MediaItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(item: MediaItemEntity)

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteMediaById(id: String)

    @Query(
        "UPDATE media_items SET title = :title, creator = :creator, category = :category, " +
            "description = :description, streamUrl = :streamUrl, resolutionLabel = :resolutionLabel, " +
            "durationMs = :durationMs, totalBytes = :totalBytes WHERE id = :id"
    )
    suspend fun refreshSeedMetadata(
        id: String,
        title: String,
        creator: String,
        category: String,
        description: String,
        streamUrl: String,
        resolutionLabel: String,
        durationMs: Long,
        totalBytes: Long
    )

    @Query("UPDATE media_items SET isLiked = :liked WHERE id = :id")
    suspend fun updateLiked(id: String, liked: Boolean)

    @Query("UPDATE media_items SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updatePlaybackProgress(id: String, positionMs: Long, playedAt: Long)

    @Query(
        "UPDATE media_items SET downloadState = :state, downloadProgress = :progress, " +
            "downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, localFilePath = :localPath " +
            "WHERE id = :id"
    )
    suspend fun updateDownloadStatus(
        id: String,
        state: String,
        progress: Float,
        downloadedBytes: Long,
        totalBytes: Long,
        localPath: String?
    )

    @Query("UPDATE media_items SET downloadState = 'NONE', downloadProgress = 0, downloadedBytes = 0, localFilePath = NULL WHERE isLocalImport = 0")
    suspend fun clearAllDownloadsMetadata()

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY position ASC")
    fun observeAllPlaylistRefs(): Flow<List<PlaylistItemCrossRef>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addItemToPlaylist(ref: PlaylistItemCrossRef)

    @Query("DELETE FROM playlist_items WHERE playlist_id = :playlistId AND media_id = :mediaId")
    suspend fun removeItemFromPlaylist(playlistId: Long, mediaId: String)
}
