package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.download.OfflineDownloadManager
import com.example.data.local.KinetikDao
import com.example.data.local.PlayerSettings
import com.example.data.local.SeedCatalog
import com.example.data.local.SettingsDataStore
import com.example.data.model.CacheStorageBreakdown
import com.example.data.model.DownloadState
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.PlaylistEntity
import com.example.data.model.PlaylistItemCrossRef
import com.example.data.model.PlaylistSummary
import com.example.data.model.TransferMetrics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import java.util.UUID

class MediaRepository(
    private val context: Context,
    private val dao: KinetikDao,
    val downloadManager: OfflineDownloadManager,
    val settingsStore: SettingsDataStore
) {
    val allMedia: Flow<List<MediaItemEntity>> = dao.observeAllMedia()
    val historyMedia: Flow<List<MediaItemEntity>> = dao.observeHistory()
    val likedMedia: Flow<List<MediaItemEntity>> = dao.observeLiked()
    val vaultMedia: Flow<List<MediaItemEntity>> = dao.observeVaultItems()
    val settings: Flow<PlayerSettings> = settingsStore.settingsFlow
    val vaultDiskBytes: StateFlow<Long> = downloadManager.totalVaultBytes
    val storageBreakdown: StateFlow<CacheStorageBreakdown> = downloadManager.storageBreakdown
    val transferMetrics: StateFlow<Map<String, TransferMetrics>> = downloadManager.transferMetrics
    val completedDownloads: SharedFlow<MediaItemEntity> = downloadManager.completedEvents

    val playlistSummaries: Flow<List<PlaylistSummary>> = combine(
        dao.observePlaylists(),
        dao.observeAllPlaylistRefs(),
        dao.observeAllMedia()
    ) { playlists, refs, media ->
        val byId = media.associateBy { it.id }
        playlists.map { playlist ->
            val items = refs.filter { it.playlistId == playlist.id }
                .sortedBy { it.position }
                .mapNotNull { byId[it.mediaId] }
            PlaylistSummary(playlist = playlist, items = items)
        }
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val seedItems = SeedCatalog.initialItems()
        if (dao.countMedia() == 0) {
            dao.insertAllIgnore(seedItems)
            val demoDeckId = dao.insertPlaylist(
                PlaylistEntity(
                    name = "Late Night Audio",
                    description = "Continuous background-ready synth and cinema scores"
                )
            )
            seedItems
                .filter { it.mediaKind == MediaKind.AUDIO.name }
                .forEachIndexed { index, item ->
                    dao.addItemToPlaylist(PlaylistItemCrossRef(demoDeckId, item.id, index))
                }
        } else {
            // Migrate any pre-existing seed rows pointing to 403-blocked hosts
            val existingById = dao.getAllMediaOnce().associateBy { it.id }
            for (seed in seedItems) {
                val existing = existingById[seed.id]
                if (existing != null &&
                    (existing.streamUrl.contains("commondatastorage.googleapis.com") ||
                        existing.streamUrl.contains("media.w3.org"))
                ) {
                    dao.refreshSeedMetadata(
                        id = seed.id,
                        title = seed.title,
                        creator = seed.creator,
                        category = seed.category,
                        description = seed.description,
                        streamUrl = seed.streamUrl,
                        resolutionLabel = seed.resolutionLabel,
                        durationMs = seed.durationMs,
                        totalBytes = seed.totalBytes
                    )
                }
            }
        }
        downloadManager.reconcileStorageIntegrity()
    }

    suspend fun getMediaById(id: String): MediaItemEntity? = dao.getMediaById(id)

    suspend fun getLastPlayedItem(): MediaItemEntity? = dao.getLastPlayedItem()

    suspend fun toggleLike(item: MediaItemEntity) {
        dao.updateLiked(item.id, !item.isLiked)
    }

    suspend fun saveProgress(mediaId: String, positionMs: Long) {
        if (positionMs < 0L) return
        dao.updatePlaybackProgress(mediaId, positionMs, System.currentTimeMillis())
        settingsStore.saveResumption(mediaId, positionMs)
    }

    suspend fun markPlayed(mediaId: String, positionMs: Long = 0L) {
        dao.updatePlaybackProgress(mediaId, positionMs, System.currentTimeMillis())
        settingsStore.saveResumption(mediaId, positionMs)
    }

    fun startOfflineDownload(
        item: MediaItemEntity,
        vaultLimitMb: Int = 1024,
        autoPrune: Boolean = true,
        activeMediaId: String? = null
    ) {
        downloadManager.enqueueDownload(
            item = item,
            vaultLimitMb = vaultLimitMb,
            autoPrune = autoPrune,
            activeMediaId = activeMediaId
        )
    }

    fun pauseDownload(mediaId: String) {
        downloadManager.pauseDownload(mediaId)
    }

    fun cancelDownload(mediaId: String) {
        downloadManager.cancelDownload(mediaId)
    }

    suspend fun removeOfflineDownload(item: MediaItemEntity) {
        downloadManager.deleteOfflineFile(item)
    }

    suspend fun trimVaultToBudget(limitMb: Int, protectedMediaId: String?): Int {
        return downloadManager.trimToBudget(limitMb.toLong() * 1024L * 1024L, protectedMediaId)
    }

    suspend fun clearStreamCacheOnly() {
        downloadManager.clearStreamCacheOnly()
    }

    suspend fun purgeVault() {
        downloadManager.purgeAllOfflineMedia()
    }

    fun refreshStorageMetrics() {
        downloadManager.refreshStorageMetrics()
    }

    suspend fun importLocalMedia(uri: Uri): MediaItemEntity? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            runCatching {
                resolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = "Local Media"
            var sizeBytes = 0L
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
            val mimeType = resolver.getType(uri) ?: ""
            val isAudio = mimeType.startsWith("audio/") ||
                displayName.lowercase().endsWith(".mp3") ||
                displayName.lowercase().endsWith(".m4a") ||
                displayName.lowercase().endsWith(".wav") ||
                displayName.lowercase().endsWith(".flac")

            val entity = MediaItemEntity(
                id = "local_${UUID.randomUUID().toString().take(8)}",
                title = displayName.substringBeforeLast('.').ifBlank { "Local Import" },
                creator = "On Device",
                category = "Local",
                description = "Zero-permission imported local file stored on your device for instant offline background playback.",
                streamUrl = uri.toString(),
                localFilePath = uri.toString(),
                artworkKey = if (isAudio) "synth" else "brutalist",
                durationMs = 0L,
                resolutionLabel = if (isAudio) "LOCAL AUDIO" else "LOCAL VIDEO",
                codecLabel = mimeType.substringAfter('/').uppercase().ifBlank { "MEDIA" },
                mediaKind = if (isAudio) MediaKind.AUDIO.name else MediaKind.VIDEO.name,
                isLocalImport = true,
                downloadState = DownloadState.COMPLETED.name,
                downloadProgress = 1f,
                downloadedBytes = sizeBytes,
                totalBytes = sizeBytes,
                addedAt = System.currentTimeMillis()
            )
            dao.upsertMedia(entity)
            entity
        }.getOrNull()
    }

    suspend fun addDirectStream(
        title: String,
        creator: String,
        url: String,
        isAudio: Boolean
    ): Result<MediaItemEntity> = withContext(Dispatchers.IO) {
        val trimmedUrl = url.trim()
        if (!trimmedUrl.startsWith("https://")) {
            return@withContext Result.failure(IllegalArgumentException("Only secure https:// stream URLs are supported."))
        }
        val cleanTitle = title.trim().ifBlank { "Custom Stream" }
        val cleanCreator = creator.trim().ifBlank { "Direct Stream" }
        val entity = MediaItemEntity(
            id = "stream_${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            creator = cleanCreator,
            category = if (isAudio) "Audio Decks" else "Open Cinema",
            description = "Custom direct HTTPS stream added to your Kinetik library with zero ads.",
            streamUrl = trimmedUrl,
            artworkKey = if (isAudio) "synth" else "cosmos",
            resolutionLabel = if (isAudio) "STREAM AUDIO" else "DIRECT HD",
            codecLabel = if (trimmedUrl.contains(".m3u8", ignoreCase = true)) "HLS" else if (isAudio) "AUDIO" else "MP4",
            mediaKind = if (isAudio) MediaKind.AUDIO.name else MediaKind.VIDEO.name,
            addedAt = System.currentTimeMillis()
        )
        dao.upsertMedia(entity)
        Result.success(entity)
    }

    suspend fun deleteCustomItem(item: MediaItemEntity) {
        downloadManager.deleteOfflineFile(item)
        dao.deleteMediaById(item.id)
    }

    suspend fun createPlaylist(name: String, description: String): Long {
        return dao.insertPlaylist(
            PlaylistEntity(name = name.trim(), description = description.trim())
        )
    }

    suspend fun deletePlaylist(playlistId: Long) {
        dao.deletePlaylist(playlistId)
    }

    suspend fun addItemToPlaylist(playlistId: Long, mediaId: String, position: Int = 0) {
        dao.addItemToPlaylist(PlaylistItemCrossRef(playlistId, mediaId, position))
    }

    suspend fun removeItemFromPlaylist(playlistId: Long, mediaId: String) {
        dao.removeItemFromPlaylist(playlistId, mediaId)
    }
}
