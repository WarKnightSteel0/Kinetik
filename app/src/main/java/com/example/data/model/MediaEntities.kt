package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class MediaKind {
    VIDEO,
    AUDIO
}

enum class DownloadState {
    NONE,
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED
}

data class TransferMetrics(
    val bytesPerSecond: Long = 0L,
    val etaSeconds: Long = -1L,
    val attempt: Int = 1,
    val supportsRangeResume: Boolean = false
)

data class CacheStorageBreakdown(
    val vaultDownloadsBytes: Long = 0L,
    val streamCacheBytes: Long = 0L,
    val tempPartialBytes: Long = 0L,
    val deviceFreeBytes: Long = 0L
) {
    val totalAppCacheBytes: Long
        get() = vaultDownloadsBytes + streamCacheBytes + tempPartialBytes
}

@Entity(tableName = "media_items")
data class MediaItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val creator: String,
    val category: String,
    val description: String,
    val streamUrl: String,
    val localFilePath: String? = null,
    val artworkKey: String = "cosmos",
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val resolutionLabel: String = "1080p",
    val codecLabel: String = "H.264 • AAC",
    val mediaKind: String = MediaKind.VIDEO.name,
    val isFeatured: Boolean = false,
    val isLocalImport: Boolean = false,
    val isLiked: Boolean = false,
    val downloadState: String = DownloadState.NONE.name,
    val downloadProgress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val lastPositionMs: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis()
) {
    val isOfflineReady: Boolean
        get() = (downloadState == DownloadState.COMPLETED.name && !localFilePath.isNullOrBlank()) || isLocalImport

    val kind: MediaKind
        get() = runCatching { MediaKind.valueOf(mediaKind) }.getOrDefault(MediaKind.VIDEO)

    val dlState: DownloadState
        get() = runCatching { DownloadState.valueOf(downloadState) }.getOrDefault(DownloadState.NONE)
}

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_items",
    primaryKeys = ["playlist_id", "media_id"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlist_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MediaItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["media_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("media_id")]
)
data class PlaylistItemCrossRef(
    @ColumnInfo(name = "playlist_id") val playlistId: Long,
    @ColumnInfo(name = "media_id") val mediaId: String,
    val position: Int = 0
)

data class PlaylistSummary(
    val playlist: PlaylistEntity,
    val items: List<MediaItemEntity>
)
