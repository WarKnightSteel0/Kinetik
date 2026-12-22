package com.example.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.example.KinetikApplication
import com.example.MainActivity
import com.example.R
import com.example.data.download.StreamCacheProvider
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File

class KinetikPlaybackService : MediaSessionService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var backgroundAudioAllowed: Boolean = true

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val appContainer = (application as KinetikApplication).container
        val cacheFactory = StreamCacheProvider.buildCacheDataSourceFactory(
            context = this,
            maxBytes = 256L * 1024L * 1024L
        )
        val mediaSourceFactory = DefaultMediaSourceFactory(this)
            .setDataSourceFactory(cacheFactory)

        // Tuned LoadControl for rapid start and deep buffer resilience against flaky networks
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 20_000,
                /* maxBufferMs = */ 120_000,
                /* bufferForPlaybackMs = */ 1_000,
                /* bufferForPlaybackAfterRebufferMs = */ 2_000
            )
            .setBackBuffer(30_000, /* retainBackBufferFromKeyframe = */ true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val renderersFactory = DefaultRenderersFactory(this)
            .setEnableDecoderFallback(true)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .setUsage(C.USAGE_MEDIA)
            .build()

        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setPauseAtEndOfMediaItems(false)
            .setSeekBackIncrementMs(10_000L)
            .setSeekForwardIncrementMs(10_000L)
            .build()

        exoPlayer = player

        val sessionActivityIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            sessionActivityIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val callback = object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo
            ): MediaSession.ConnectionResult {
                val customCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(SessionCommand(CMD_SET_VIDEO_TRACK_ENABLED, Bundle.EMPTY))
                    .add(SessionCommand(CMD_SET_SKIP_SILENCE, Bundle.EMPTY))
                    .add(SessionCommand(CMD_SET_BG_AUDIO_POLICY, Bundle.EMPTY))
                    .build()
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(customCommands)
                    .build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                customCommand: SessionCommand,
                args: Bundle
            ): ListenableFuture<SessionResult> {
                when (customCommand.customAction) {
                    CMD_SET_VIDEO_TRACK_ENABLED -> {
                        val enabled = args.getBoolean(ARG_ENABLED, true)
                        player.trackSelectionParameters = player.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, !enabled)
                            .build()
                    }
                    CMD_SET_SKIP_SILENCE -> {
                        val enabled = args.getBoolean(ARG_ENABLED, false)
                        player.skipSilenceEnabled = enabled
                    }
                    CMD_SET_BG_AUDIO_POLICY -> {
                        backgroundAudioAllowed = args.getBoolean(ARG_ENABLED, true)
                        val wakeMode = if (backgroundAudioAllowed) C.WAKE_MODE_NETWORK else C.WAKE_MODE_NONE
                        player.setWakeMode(wakeMode)
                    }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            override fun onPlaybackResumption(
                mediaSession: MediaSession,
                controller: MediaSession.ControllerInfo
            ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
                val future = SettableFuture.create<MediaSession.MediaItemsWithStartPosition>()
                serviceScope.launch {
                    try {
                        val snapshot = appContainer.settingsStore.getResumptionSnapshot()
                        val item = snapshot?.let { appContainer.repository.getMediaById(it.mediaId) }
                            ?: appContainer.repository.getLastPlayedItem()
                        if (item != null) {
                            val localFile = item.localFilePath?.let { path ->
                                when {
                                    path.startsWith("content://") || path.startsWith("file://") -> Uri.parse(path)
                                    else -> File(path).takeIf { it.exists() && it.length() > 0L }?.let { Uri.fromFile(it) }
                                }
                            }
                            val mediaItem = MediaItem.Builder()
                                .setMediaId(item.id)
                                .setUri(localFile ?: Uri.parse(item.streamUrl))
                                .setMediaMetadata(
                                    MediaMetadata.Builder()
                                        .setTitle(item.title)
                                        .setArtist(item.creator)
                                        .setAlbumTitle(item.category)
                                        .build()
                                )
                                .build()
                            val startPos = snapshot?.positionMs ?: item.lastPositionMs
                            future.set(MediaSession.MediaItemsWithStartPosition(listOf(mediaItem), 0, startPos))
                        } else {
                            future.setException(IllegalStateException("No resumable media"))
                        }
                    } catch (t: Throwable) {
                        future.setException(t)
                    }
                }
                return future
            }
        }

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setCallback(callback)
            .build()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .build()
        setMediaNotificationProvider(notificationProvider)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !backgroundAudioAllowed || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.playback_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.playback_channel_desc)
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "kinetik_media_playback_channel"
        const val CMD_SET_VIDEO_TRACK_ENABLED = "com.example.kinetik.CMD_SET_VIDEO_TRACK_ENABLED"
        const val CMD_SET_SKIP_SILENCE = "com.example.kinetik.CMD_SET_SKIP_SILENCE"
        const val CMD_SET_BG_AUDIO_POLICY = "com.example.kinetik.CMD_SET_BG_AUDIO_POLICY"
        const val ARG_ENABLED = "enabled"
    }
}
