package com.example.data.download

import android.content.Context
import android.os.StatFs
import com.example.data.local.KinetikDao
import com.example.data.model.CacheStorageBreakdown
import com.example.data.model.DownloadState
import com.example.data.model.MediaItemEntity
import com.example.data.model.TransferMetrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.pow

class OfflineDownloadManager(
    private val context: Context,
    private val dao: KinetikDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<String>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .retryOnConnectionFailure(true)
        .build()

    private val vaultDir: File
        get() = File(context.filesDir, "offline_media").apply { if (!exists()) mkdirs() }

    private val _totalVaultBytes = MutableStateFlow(0L)
    val totalVaultBytes: StateFlow<Long> = _totalVaultBytes.asStateFlow()

    private val _storageBreakdown = MutableStateFlow(CacheStorageBreakdown())
    val storageBreakdown: StateFlow<CacheStorageBreakdown> = _storageBreakdown.asStateFlow()

    private val _transferMetrics = MutableStateFlow<Map<String, TransferMetrics>>(emptyMap())
    val transferMetrics: StateFlow<Map<String, TransferMetrics>> = _transferMetrics.asStateFlow()

    // Emits completed MediaItemEntity so active playback can seamlessly swap from stream -> local file
    private val _completedEvents = MutableSharedFlow<MediaItemEntity>(extraBufferCapacity = 16)
    val completedEvents: SharedFlow<MediaItemEntity> = _completedEvents.asSharedFlow()

    init {
        refreshStorageMetrics()
    }

    /**
     * Reconciles database download entries with physical files in app-private storage.
     * Repairs missing/corrupt entries and removes orphaned unreferenced files.
     */
    suspend fun reconcileStorageIntegrity() = withContext(Dispatchers.IO) {
        val allItems = dao.getAllMediaOnce()
        val validFilePaths = mutableSetOf<String>()

        for (item in allItems) {
            if (item.isLocalImport) continue
            val safeName = sanitizeFileId(item.id)
            val partFile = File(vaultDir, "$safeName.part")

            when (item.dlState) {
                DownloadState.COMPLETED -> {
                    val file = item.localFilePath?.let { File(it) }
                    if (file != null && file.exists() && file.length() > 0L) {
                        validFilePaths.add(file.absolutePath)
                        if (item.downloadedBytes != file.length()) {
                            dao.updateDownloadStatus(
                                id = item.id,
                                state = DownloadState.COMPLETED.name,
                                progress = 1f,
                                downloadedBytes = file.length(),
                                totalBytes = file.length(),
                                localPath = file.absolutePath
                            )
                        }
                    } else {
                        // Local file vanished — reset metadata so user can re-download cleanly
                        dao.updateDownloadStatus(
                            id = item.id,
                            state = DownloadState.NONE.name,
                            progress = 0f,
                            downloadedBytes = 0L,
                            totalBytes = item.totalBytes,
                            localPath = null
                        )
                    }
                }
                DownloadState.DOWNLOADING, DownloadState.QUEUED -> {
                    if (!activeJobs.containsKey(item.id)) {
                        if (partFile.exists() && partFile.length() > 0L) {
                            validFilePaths.add(partFile.absolutePath)
                            val prog = if (item.totalBytes > 0L) {
                                (partFile.length().toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 0.99f)
                            } else 0f
                            dao.updateDownloadStatus(
                                id = item.id,
                                state = DownloadState.PAUSED.name,
                                progress = prog,
                                downloadedBytes = partFile.length(),
                                totalBytes = item.totalBytes,
                                localPath = null
                            )
                        } else {
                            dao.updateDownloadStatus(
                                id = item.id,
                                state = DownloadState.NONE.name,
                                progress = 0f,
                                downloadedBytes = 0L,
                                totalBytes = item.totalBytes,
                                localPath = null
                            )
                        }
                    }
                }
                DownloadState.PAUSED -> {
                    if (partFile.exists() && partFile.length() > 0L) {
                        validFilePaths.add(partFile.absolutePath)
                    } else {
                        dao.updateDownloadStatus(
                            id = item.id,
                            state = DownloadState.NONE.name,
                            progress = 0f,
                            downloadedBytes = 0L,
                            totalBytes = item.totalBytes,
                            localPath = null
                        )
                    }
                }
                else -> Unit
            }
        }

        // Remove orphaned files not referenced by any active or completed record
        vaultDir.listFiles()?.forEach { file ->
            if (file.isFile && file.absolutePath !in validFilePaths && activeJobs.isEmpty()) {
                runCatching { file.delete() }
            }
        }
        refreshStorageMetrics()
    }

    fun enqueueDownload(
        item: MediaItemEntity,
        vaultLimitMb: Int = 1024,
        autoPrune: Boolean = true,
        activeMediaId: String? = null
    ) {
        if (item.isLocalImport || activeJobs.containsKey(item.id)) return
        if (!item.streamUrl.startsWith("https://")) return

        pausedIds.remove(item.id)

        val job = scope.launch {
            if (autoPrune) {
                val limitBytes = vaultLimitMb.toLong() * 1024L * 1024L
                val projected = computeVaultDownloadsBytes() + item.totalBytes.coerceAtLeast(0L)
                if (projected > limitBytes) {
                    trimToBudget(
                        maxBytes = (limitBytes - item.totalBytes.coerceAtLeast(0L)).coerceAtLeast(0L),
                        protectedMediaId = activeMediaId
                    )
                }
            }

            val safeName = sanitizeFileId(item.id)
            val ext = guessExtension(item.streamUrl)
            val tempFile = File(vaultDir, "$safeName.part")
            val targetFile = File(vaultDir, "$safeName.$ext")

            val maxAttempts = 3
            var attempt = 1
            var succeeded = false

            while (attempt <= maxAttempts && !succeeded) {
                try {
                    val existingBytes = if (tempFile.exists()) tempFile.length() else 0L
                    val initProgress = if (item.totalBytes > 0L && existingBytes > 0L) {
                        (existingBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0.01f, 0.99f)
                    } else 0.01f

                    dao.updateDownloadStatus(
                        id = item.id,
                        state = DownloadState.DOWNLOADING.name,
                        progress = initProgress,
                        downloadedBytes = existingBytes,
                        totalBytes = item.totalBytes,
                        localPath = null
                    )

                    val reqBuilder = Request.Builder()
                        .url(item.streamUrl)
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) Kinetik/1.0")
                    if (existingBytes > 0L) {
                        reqBuilder.addHeader("Range", "bytes=$existingBytes-")
                    }

                    client.newCall(reqBuilder.build()).execute().use { response ->
                        // Handle already-complete range response (416)
                        if (response.code == 416 && tempFile.exists() && tempFile.length() > 0L) {
                            finalizeCompletedFile(item, tempFile, targetFile)
                            succeeded = true
                            return@use
                        }
                        if (!response.isSuccessful) {
                            throw IOException("HTTP ${response.code}")
                        }

                        val isPartial = response.code == 206
                        val body = response.body ?: throw IOException("Empty response body")
                        val startOffset = if (isPartial) existingBytes else 0L
                        val bodyLength = body.contentLength()
                        val totalBytes = when {
                            isPartial && bodyLength > 0L -> startOffset + bodyLength
                            !isPartial && bodyLength > 0L -> bodyLength
                            else -> item.totalBytes
                        }

                        val appendMode = isPartial && existingBytes > 0L
                        var bytesRead = startOffset
                        var lastEmitTime = System.currentTimeMillis()
                        var windowStartBytes = bytesRead
                        var windowStartTime = lastEmitTime

                        body.byteStream().use { input ->
                            FileOutputStream(tempFile, appendMode).use { output ->
                                val buffer = ByteArray(32 * 1024)
                                while (true) {
                                    val read = input.read(buffer)
                                    if (read == -1) break
                                    output.write(buffer, 0, read)
                                    bytesRead += read

                                    val now = System.currentTimeMillis()
                                    val elapsedSinceEmit = now - lastEmitTime
                                    if (elapsedSinceEmit >= 200L) {
                                        lastEmitTime = now
                                        val windowElapsedMs = (now - windowStartTime).coerceAtLeast(1L)
                                        val speedBps = ((bytesRead - windowStartBytes) * 1000L) / windowElapsedMs
                                        if (windowElapsedMs >= 1_500L) {
                                            windowStartTime = now
                                            windowStartBytes = bytesRead
                                        }
                                        val remaining = (totalBytes - bytesRead).coerceAtLeast(0L)
                                        val etaSec = if (speedBps > 0L && totalBytes > 0L) remaining / speedBps else -1L

                                        _transferMetrics.update { map ->
                                            map + (item.id to TransferMetrics(
                                                bytesPerSecond = speedBps.coerceAtLeast(0L),
                                                etaSeconds = etaSec,
                                                attempt = attempt,
                                                supportsRangeResume = isPartial || response.header("Accept-Ranges") == "bytes"
                                            ))
                                        }

                                        val progress = if (totalBytes > 0L) {
                                            (bytesRead.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                        } else 0.5f

                                        dao.updateDownloadStatus(
                                            id = item.id,
                                            state = DownloadState.DOWNLOADING.name,
                                            progress = progress,
                                            downloadedBytes = bytesRead,
                                            totalBytes = totalBytes.coerceAtLeast(bytesRead),
                                            localPath = null
                                        )
                                        refreshStorageMetrics()
                                    }
                                }
                                output.flush()
                            }
                        }

                        finalizeCompletedFile(item, tempFile, targetFile)
                        succeeded = true
                    }
                } catch (ce: CancellationException) {
                    if (pausedIds.contains(item.id)) {
                        // Preserve .part file for HTTP Range resume!
                        val partialLen = if (tempFile.exists()) tempFile.length() else 0L
                        val prog = if (item.totalBytes > 0L) {
                            (partialLen.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 0.99f)
                        } else item.downloadProgress
                        dao.updateDownloadStatus(
                            id = item.id,
                            state = DownloadState.PAUSED.name,
                            progress = prog,
                            downloadedBytes = partialLen,
                            totalBytes = item.totalBytes.coerceAtLeast(partialLen),
                            localPath = null
                        )
                    } else {
                        if (tempFile.exists()) tempFile.delete()
                        dao.updateDownloadStatus(
                            id = item.id,
                            state = DownloadState.NONE.name,
                            progress = 0f,
                            downloadedBytes = 0L,
                            totalBytes = item.totalBytes,
                            localPath = null
                        )
                    }
                    _transferMetrics.update { it - item.id }
                    refreshStorageMetrics()
                    throw ce
                } catch (_: Exception) {
                    if (attempt >= maxAttempts) {
                        val partialLen = if (tempFile.exists()) tempFile.length() else 0L
                        val prog = if (item.totalBytes > 0L && partialLen > 0L) {
                            (partialLen.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 0.99f)
                        } else 0f
                        dao.updateDownloadStatus(
                            id = item.id,
                            state = DownloadState.FAILED.name,
                            progress = prog,
                            downloadedBytes = partialLen,
                            totalBytes = item.totalBytes.coerceAtLeast(partialLen),
                            localPath = null
                        )
                        _transferMetrics.update { it - item.id }
                        refreshStorageMetrics()
                    } else {
                        val backoffMs = (1_200L * 2.0.pow(attempt - 1)).toLong()
                        delay(backoffMs)
                    }
                    attempt++
                }
            }
            activeJobs.remove(item.id)
            pausedIds.remove(item.id)
        }
        activeJobs[item.id] = job
    }

    private suspend fun finalizeCompletedFile(
        item: MediaItemEntity,
        tempFile: File,
        targetFile: File
    ) {
        if (targetFile.exists()) targetFile.delete()
        if (!tempFile.renameTo(targetFile)) {
            tempFile.copyTo(targetFile, overwrite = true)
            tempFile.delete()
        }
        val finalSize = targetFile.length()
        dao.updateDownloadStatus(
            id = item.id,
            state = DownloadState.COMPLETED.name,
            progress = 1f,
            downloadedBytes = finalSize,
            totalBytes = finalSize,
            localPath = targetFile.absolutePath
        )
        _transferMetrics.update { it - item.id }
        refreshStorageMetrics()
        dao.getMediaById(item.id)?.let { updated ->
            _completedEvents.tryEmit(updated)
        }
    }

    fun pauseDownload(mediaId: String) {
        pausedIds.add(mediaId)
        activeJobs[mediaId]?.cancel()
        activeJobs.remove(mediaId)
    }

    fun cancelDownload(mediaId: String) {
        pausedIds.remove(mediaId)
        activeJobs[mediaId]?.cancel()
        activeJobs.remove(mediaId)
        val safeName = sanitizeFileId(mediaId)
        val partFile = File(vaultDir, "$safeName.part")
        scope.launch {
            if (partFile.exists()) runCatching { partFile.delete() }
            dao.getMediaById(mediaId)?.let { item ->
                dao.updateDownloadStatus(
                    id = item.id,
                    state = DownloadState.NONE.name,
                    progress = 0f,
                    downloadedBytes = 0L,
                    totalBytes = item.totalBytes,
                    localPath = null
                )
            }
            _transferMetrics.update { it - mediaId }
            refreshStorageMetrics()
        }
    }

    suspend fun deleteOfflineFile(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        pausedIds.remove(item.id)
        activeJobs[item.id]?.cancel()
        activeJobs.remove(item.id)
        item.localFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        val safeName = sanitizeFileId(item.id)
        runCatching { File(vaultDir, "$safeName.part").delete() }
        dao.updateDownloadStatus(
            id = item.id,
            state = DownloadState.NONE.name,
            progress = 0f,
            downloadedBytes = 0L,
            totalBytes = item.totalBytes,
            localPath = null
        )
        _transferMetrics.update { it - item.id }
        refreshStorageMetrics()
    }

    /**
     * Evicts least-recently-played cached downloads until total vault size fits within maxBytes.
     * Returns the number of evicted items.
     */
    suspend fun trimToBudget(maxBytes: Long, protectedMediaId: String? = null): Int = withContext(Dispatchers.IO) {
        var currentBytes = computeVaultDownloadsBytes()
        if (currentBytes <= maxBytes) return@withContext 0

        val candidates = dao.getCompletedDownloadsOldestFirst()
            .filterNot { it.id == protectedMediaId }

        var evicted = 0
        for (candidate in candidates) {
            if (currentBytes <= maxBytes) break
            val size = candidate.localFilePath?.let { File(it).length() } ?: candidate.downloadedBytes
            deleteOfflineFile(candidate)
            currentBytes = (currentBytes - size).coerceAtLeast(0L)
            evicted++
        }
        refreshStorageMetrics()
        evicted
    }

    suspend fun clearStreamCacheOnly() = withContext(Dispatchers.IO) {
        StreamCacheProvider.clearStreamCache(context)
        refreshStorageMetrics()
    }

    suspend fun purgeAllOfflineMedia() = withContext(Dispatchers.IO) {
        pausedIds.clear()
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        vaultDir.listFiles()?.forEach { runCatching { it.delete() } }
        StreamCacheProvider.clearStreamCache(context)
        dao.clearAllDownloadsMetadata()
        _transferMetrics.value = emptyMap()
        refreshStorageMetrics()
    }

    fun refreshStorageMetrics() {
        val vaultBytes = computeVaultDownloadsBytes()
        val partialBytes = computeTempPartialBytes()
        val streamBytes = StreamCacheProvider.getCacheUsageBytes(context)
        val freeBytes = runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            stat.availableBytes
        }.getOrDefault(0L)

        _totalVaultBytes.value = vaultBytes + partialBytes
        _storageBreakdown.value = CacheStorageBreakdown(
            vaultDownloadsBytes = vaultBytes,
            streamCacheBytes = streamBytes,
            tempPartialBytes = partialBytes,
            deviceFreeBytes = freeBytes
        )
    }

    private fun computeVaultDownloadsBytes(): Long {
        return vaultDir.listFiles()
            ?.filter { it.isFile && !it.name.endsWith(".part") }
            ?.sumOf { it.length() }
            ?: 0L
    }

    private fun computeTempPartialBytes(): Long {
        return vaultDir.listFiles()
            ?.filter { it.isFile && it.name.endsWith(".part") }
            ?.sumOf { it.length() }
            ?: 0L
    }

    private fun sanitizeFileId(id: String): String = id.replace(Regex("[^a-zA-Z0-9._-]"), "_")

    private fun guessExtension(url: String): String {
        val clean = url.substringBefore('?').lowercase()
        return when {
            clean.endsWith(".mp3") -> "mp3"
            clean.endsWith(".m4a") -> "m4a"
            clean.endsWith(".aac") -> "aac"
            clean.endsWith(".ogg") -> "ogg"
            clean.endsWith(".webm") -> "webm"
            clean.endsWith(".mkv") -> "mkv"
            else -> "mp4"
        }
    }
}
