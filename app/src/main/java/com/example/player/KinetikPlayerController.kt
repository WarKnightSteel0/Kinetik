package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.repository.MediaRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class PlaybackUiState(
    val activeItem: MediaItemEntity? = null,
    val queue: List<MediaItemEntity> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffleEnabled: Boolean = false,
    val audioOnlyMode: Boolean = false,
    val isOfflineSource: Boolean = false,
    val isVideoTrackSuspended: Boolean = false,
    val backgroundAudioLocked: Boolean = true,
    val skipSilenceEnabled: Boolean = false,
    val isConnected: Boolean = false,
    val errorMessage: String? = null
)

class KinetikPlayerController(
    private val context: Context,
    private val repository: MediaRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null
    private var lastSavedAtMs: Long = 0L
    private var currentQueue: List<MediaItemEntity> = emptyList()
    private var defaultSpeed: Float = 1.0f
    private var skipIntervalSeconds: Int = 10
    private var autoPlayNext: Boolean = true
    private var backgroundAudioEnabled: Boolean = true
    private var skipSilenceEnabled: Boolean = false
    private var isAppInForeground: Boolean = true

    private val _uiState = MutableStateFlow(PlaybackUiState())
    val uiState: StateFlow<PlaybackUiState> = _uiState.asStateFlow()

    val playerInstance: Player?
        get() = mediaController

    private val _playerRef = MutableStateFlow<Player?>(null)
    val playerRef: StateFlow<Player?> = _playerRef.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _uiState.update { it.copy(isPlaying = isPlaying, errorMessage = if (isPlaying) null else it.errorMessage) }
            if (isPlaying) startProgressLoop() else persistCurrentPosition()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val controller = mediaController ?: return
            val buffering = playbackState == Player.STATE_BUFFERING
            val duration = controller.duration.takeIf { it > 0L } ?: (_uiState.value.activeItem?.durationMs ?: 0L)
            _uiState.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = duration,
                    bufferedPositionMs = controller.bufferedPosition.coerceAtLeast(0L)
                )
            }
            if (playbackState == Player.STATE_READY) {
                startProgressLoop()
                repository.refreshStorageMetrics()
            } else if (playbackState == Player.STATE_ENDED) {
                persistCurrentPosition()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val mediaId = mediaItem?.mediaId ?: return
            val matched = currentQueue.firstOrNull { it.id == mediaId } ?: return
            val isLocalFile = resolvePlayableUri(matched).first
            val nextAudioOnly = if (matched.kind == MediaKind.AUDIO) true else _uiState.value.audioOnlyMode
            _uiState.update {
                it.copy(
                    activeItem = matched,
                    isOfflineSource = isLocalFile,
                    audioOnlyMode = nextAudioOnly,
                    errorMessage = null
                )
            }
            applyVideoTrackPolicy()
            scope.launch(Dispatchers.IO) {
                repository.markPlayed(matched.id, 0L)
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val active = _uiState.value.activeItem
            // If network stream errored while an offline file exists, retry immediately on local copy
            if (active != null && !_uiState.value.isOfflineSource && resolvePlayableUri(active).first) {
                hotSwapActiveSourceToOffline(active)
                return
            }
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Playback interrupted (${error.errorCodeName}). Cache offline for zero-interruption playback."
                )
            }
        }
    }

    init {
        // Watch completed downloads to hot-swap active stream -> local file seamlessly!
        scope.launch {
            repository.completedDownloads.collect { completed ->
                val active = _uiState.value.activeItem
                if (active?.id == completed.id && !_uiState.value.isOfflineSource) {
                    hotSwapActiveSourceToOffline(completed)
                }
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, KinetikPlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching {
                    val controller = future.get()
                    mediaController = controller
                    _playerRef.value = controller
                    controller.addListener(listener)
                    _uiState.update {
                        it.copy(
                            isConnected = true,
                            isPlaying = controller.isPlaying,
                            playbackSpeed = controller.playbackParameters.speed,
                            repeatMode = controller.repeatMode,
                            shuffleEnabled = controller.shuffleModeEnabled,
                            backgroundAudioLocked = backgroundAudioEnabled,
                            skipSilenceEnabled = skipSilenceEnabled
                        )
                    }
                    sendCustomPolicyCommands()
                    applyVideoTrackPolicy()
                    if (controller.isPlaying) startProgressLoop()
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    fun applySettings(
        defaultSpeed: Float,
        skipSeconds: Int,
        autoPlayNext: Boolean,
        backgroundAudioEnabled: Boolean,
        skipSilenceEnabled: Boolean
    ) {
        this.defaultSpeed = defaultSpeed
        this.skipIntervalSeconds = skipSeconds
        this.autoPlayNext = autoPlayNext
        this.backgroundAudioEnabled = backgroundAudioEnabled
        this.skipSilenceEnabled = skipSilenceEnabled
        _uiState.update {
            it.copy(
                backgroundAudioLocked = backgroundAudioEnabled,
                skipSilenceEnabled = skipSilenceEnabled
            )
        }
        sendCustomPolicyCommands()
    }

    fun onAppForegroundChanged(inForeground: Boolean) {
        isAppInForeground = inForeground
        if (!inForeground) {
            persistCurrentPosition()
            if (!backgroundAudioEnabled) {
                mediaController?.pause()
            }
        }
        applyVideoTrackPolicy()
    }

    fun playMedia(
        item: MediaItemEntity,
        queue: List<MediaItemEntity> = listOf(item),
        startAudioOnly: Boolean = item.kind == MediaKind.AUDIO
    ) {
        connect()
        val effectiveQueue = if (queue.any { it.id == item.id }) queue else listOf(item) + queue
        currentQueue = effectiveQueue

        val (isOffline, _) = resolvePlayableUri(item)
        _uiState.update {
            it.copy(
                activeItem = item,
                queue = effectiveQueue,
                audioOnlyMode = startAudioOnly,
                isOfflineSource = isOffline,
                durationMs = item.durationMs,
                positionMs = item.lastPositionMs,
                errorMessage = null,
                playbackSpeed = defaultSpeed
            )
        }

        scope.launch {
            val controller = awaitController() ?: return@launch
            val mediaItems = effectiveQueue.map { toMediaItem(it) }
            val startIndex = effectiveQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
            val resumePos = if (item.lastPositionMs > 3_000L &&
                (item.durationMs <= 0L || item.lastPositionMs < item.durationMs - 5_000L)
            ) item.lastPositionMs else 0L

            controller.setMediaItems(mediaItems, startIndex, resumePos)
            controller.setPlaybackSpeed(defaultSpeed)
            applyVideoTrackPolicy()
            sendCustomPolicyCommands()
            controller.prepare()
            controller.play()
            repository.markPlayed(item.id, resumePos)
            startProgressLoop()
        }
    }

    private fun hotSwapActiveSourceToOffline(updated: MediaItemEntity) {
        val controller = mediaController ?: return
        val index = currentQueue.indexOfFirst { it.id == updated.id }
        if (index < 0 || index >= controller.mediaItemCount) return
        val (isOffline, _) = resolvePlayableUri(updated)
        if (!isOffline) return

        val wasPlaying = controller.isPlaying
        val currentPos = controller.currentPosition.coerceAtLeast(0L)
        currentQueue = currentQueue.map { if (it.id == updated.id) updated else it }
        controller.replaceMediaItem(index, toMediaItem(updated))
        if (controller.currentMediaItemIndex == index) {
            controller.seekTo(currentPos)
            if (wasPlaying) controller.play()
        }
        _uiState.update {
            it.copy(
                activeItem = updated,
                queue = currentQueue,
                isOfflineSource = true,
                errorMessage = null
            )
        }
    }

    fun playFromQueue(item: MediaItemEntity) {
        val controller = mediaController
        val idx = currentQueue.indexOfFirst { it.id == item.id }
        if (controller != null && idx >= 0 && idx < controller.mediaItemCount) {
            val (isOffline, _) = resolvePlayableUri(item)
            _uiState.update {
                it.copy(
                    activeItem = item,
                    isOfflineSource = isOffline,
                    audioOnlyMode = if (item.kind == MediaKind.AUDIO) true else it.audioOnlyMode,
                    errorMessage = null
                )
            }
            applyVideoTrackPolicy()
            controller.seekToDefaultPosition(idx)
            controller.play()
        } else {
            playMedia(item, currentQueue)
        }
    }

    fun addToQueue(item: MediaItemEntity) {
        if (currentQueue.any { it.id == item.id }) return
        currentQueue = currentQueue + item
        mediaController?.addMediaItem(toMediaItem(item))
        _uiState.update { it.copy(queue = currentQueue) }
    }

    fun removeFromQueue(mediaId: String) {
        val index = currentQueue.indexOfFirst { it.id == mediaId }
        if (index < 0) return
        val controller = mediaController
        if (controller != null && index < controller.mediaItemCount && currentQueue.size > 1) {
            controller.removeMediaItem(index)
        }
        currentQueue = currentQueue.filterNot { it.id == mediaId }
        _uiState.update { it.copy(queue = currentQueue) }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: run {
            _uiState.value.activeItem?.let { playMedia(it, currentQueue, _uiState.value.audioOnlyMode) }
            return
        }
        if (controller.isPlaying) {
            controller.pause()
        } else {
            if (controller.playbackState == Player.STATE_ENDED) {
                controller.seekTo(0L)
            }
            controller.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        val clamped = positionMs.coerceAtLeast(0L)
        controller.seekTo(clamped)
        _uiState.update { it.copy(positionMs = clamped) }
    }

    fun seekRelative(deltaMs: Long) {
        val controller = mediaController ?: return
        val duration = controller.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (controller.currentPosition + deltaMs).coerceIn(0L, duration)
        controller.seekTo(target)
        _uiState.update { it.copy(positionMs = target) }
    }

    fun skipForward() = seekRelative(skipIntervalSeconds * 1000L)
    fun skipBack() = seekRelative(-skipIntervalSeconds * 1000L)

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 4_000L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.5f)
        mediaController?.setPlaybackSpeed(safe)
        _uiState.update { it.copy(playbackSpeed = safe) }
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
        _uiState.update { it.copy(repeatMode = next) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        val next = !controller.shuffleModeEnabled
        controller.shuffleModeEnabled = next
        _uiState.update { it.copy(shuffleEnabled = next) }
    }

    fun toggleAudioOnlyMode() {
        val item = _uiState.value.activeItem ?: return
        if (item.kind == MediaKind.AUDIO) return
        _uiState.update { it.copy(audioOnlyMode = !it.audioOnlyMode) }
        applyVideoTrackPolicy()
    }

    fun stopAndDismiss() {
        persistCurrentPosition()
        mediaController?.stop()
        mediaController?.clearMediaItems()
        progressJob?.cancel()
        currentQueue = emptyList()
        _uiState.update {
            PlaybackUiState(
                isConnected = it.isConnected,
                playbackSpeed = defaultSpeed,
                backgroundAudioLocked = backgroundAudioEnabled,
                skipSilenceEnabled = skipSilenceEnabled
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun syncUpdatedItem(updated: MediaItemEntity) {
        currentQueue = currentQueue.map { if (it.id == updated.id) updated else it }
        val active = _uiState.value.activeItem
        if (active?.id == updated.id) {
            val (isOffline, _) = resolvePlayableUri(updated)
            _uiState.update {
                it.copy(
                    activeItem = updated,
                    queue = currentQueue,
                    isOfflineSource = isOffline
                )
            }
        } else {
            _uiState.update { it.copy(queue = currentQueue) }
        }
    }

    fun release() {
        persistCurrentPosition()
        progressJob?.cancel()
        mediaController?.removeListener(listener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        mediaController = null
        _playerRef.value = null
    }

    private fun applyVideoTrackPolicy() {
        val controller = mediaController ?: return
        val audioOnly = _uiState.value.audioOnlyMode
        val shouldEnableVideo = isAppInForeground && !audioOnly && _uiState.value.activeItem?.kind != MediaKind.AUDIO
        val args = Bundle().apply { putBoolean(KinetikPlaybackService.ARG_ENABLED, shouldEnableVideo) }
        controller.sendCustomCommand(SessionCommand(KinetikPlaybackService.CMD_SET_VIDEO_TRACK_ENABLED, Bundle.EMPTY), args)
        _uiState.update { it.copy(isVideoTrackSuspended = !shouldEnableVideo) }
    }

    private fun sendCustomPolicyCommands() {
        val controller = mediaController ?: return
        val bgArgs = Bundle().apply { putBoolean(KinetikPlaybackService.ARG_ENABLED, backgroundAudioEnabled) }
        controller.sendCustomCommand(SessionCommand(KinetikPlaybackService.CMD_SET_BG_AUDIO_POLICY, Bundle.EMPTY), bgArgs)
        val silenceArgs = Bundle().apply { putBoolean(KinetikPlaybackService.ARG_ENABLED, skipSilenceEnabled) }
        controller.sendCustomCommand(SessionCommand(KinetikPlaybackService.CMD_SET_SKIP_SILENCE, Bundle.EMPTY), silenceArgs)
    }

    private suspend fun awaitController(): MediaController? {
        mediaController?.let { return it }
        repeat(40) {
            delay(50L)
            mediaController?.let { return it }
        }
        return null
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (true) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val buf = controller.bufferedPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: (_uiState.value.activeItem?.durationMs ?: 0L)
                    _uiState.update {
                        it.copy(
                            positionMs = pos,
                            bufferedPositionMs = buf,
                            durationMs = dur
                        )
                    }
                    val now = System.currentTimeMillis()
                    if (now - lastSavedAtMs >= 5_000L && controller.isPlaying) {
                        lastSavedAtMs = now
                        persistCurrentPosition()
                        repository.refreshStorageMetrics()
                    }
                }
                delay(250L)
            }
        }
    }

    private fun persistCurrentPosition() {
        val active = _uiState.value.activeItem ?: return
        val pos = mediaController?.currentPosition ?: _uiState.value.positionMs
        if (pos > 0L) {
            scope.launch(Dispatchers.IO) {
                repository.saveProgress(active.id, pos)
            }
        }
    }

    private fun toMediaItem(item: MediaItemEntity): MediaItem {
        val (_, uri) = resolvePlayableUri(item)
        val metadata = MediaMetadata.Builder()
            .setTitle(item.title)
            .setArtist(item.creator)
            .setAlbumTitle(item.category)
            .setDescription(item.description)
            .build()

        return MediaItem.Builder()
            .setMediaId(item.id)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun resolvePlayableUri(item: MediaItemEntity): Pair<Boolean, Uri> {
        val localPath = item.localFilePath
        if (!localPath.isNullOrBlank()) {
            if (localPath.startsWith("content://") || localPath.startsWith("file://")) {
                return true to Uri.parse(localPath)
            }
            val file = File(localPath)
            if (file.exists() && file.length() > 0L) {
                return true to Uri.fromFile(file)
            }
        }
        return item.isLocalImport to Uri.parse(item.streamUrl)
    }
}
