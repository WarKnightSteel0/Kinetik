package com.example.ui.player

import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.DownloadState
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.PlaylistSummary
import com.example.player.PlaybackUiState
import com.example.ui.components.CompactMediaRow
import com.example.ui.components.MechanicalWaveform
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TechPill
import com.example.ui.components.formatDuration
import com.example.ui.components.formatSpeed
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.VermilionPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SPEED_OPTIONS = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f)

@Composable
fun ExpandablePlayerOverlay(
    state: PlaybackUiState,
    player: Player?,
    isExpanded: Boolean,
    skipSeconds: Int,
    playlists: List<PlaylistSummary>,
    bottomBarHeight: Dp,
    onExpandedChange: (Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleAudioMode: () -> Unit,
    onToggleLike: (MediaItemEntity) -> Unit,
    onToggleDownload: (MediaItemEntity) -> Unit,
    onAddToPlaylist: (Long, String) -> Unit,
    onPlayQueueItem: (MediaItemEntity) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onDismissPlayer: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeItem = state.activeItem ?: return
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // 0f = collapsed mini-player, 1f = expanded full theater
    val expandAnim = remember { Animatable(if (isExpanded) 1f else 0f) }

    LaunchedEffect(isExpanded) {
        expandAnim.animateTo(
            targetValue = if (isExpanded) 1f else 0f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    BackHandler(enabled = isExpanded) {
        onExpandedChange(false)
    }

    val dragDistancePx = with(density) { 420.dp.toPx() }
    val progress = expandAnim.value.coerceIn(0f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        // Scrim when expanding
        if (progress > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianVoid.copy(alpha = (progress * 0.94f).coerceIn(0f, 0.94f)))
            )
        }

        // Full Player Theater Layer
        if (progress > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = ((progress - 0.08f) / 0.92f).coerceIn(0f, 1f)
                        translationY = (1f - progress) * with(density) { 120.dp.toPx() }
                        scaleX = 0.96f + 0.04f * progress
                        scaleY = 0.96f + 0.04f * progress
                    }
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch {
                                val next = (expandAnim.value - delta / dragDistancePx).coerceIn(0f, 1f)
                                expandAnim.snapTo(next)
                            }
                        },
                        onDragStopped = { velocity ->
                            scope.launch {
                                val shouldExpand = when {
                                    velocity > 750f -> false
                                    velocity < -750f -> true
                                    else -> expandAnim.value > 0.48f
                                }
                                expandAnim.animateTo(
                                    targetValue = if (shouldExpand) 1f else 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                onExpandedChange(shouldExpand)
                            }
                        }
                    )
            ) {
                FullPlayerTheater(
                    state = state,
                    item = activeItem,
                    player = player,
                    skipSeconds = skipSeconds,
                    playlists = playlists,
                    onCollapse = { onExpandedChange(false) },
                    onTogglePlayPause = onTogglePlayPause,
                    onSeekTo = onSeekTo,
                    onSkipBack = onSkipBack,
                    onSkipForward = onSkipForward,
                    onPrevious = onPrevious,
                    onNext = onNext,
                    onSpeedChange = onSpeedChange,
                    onCycleRepeat = onCycleRepeat,
                    onToggleShuffle = onToggleShuffle,
                    onToggleAudioMode = onToggleAudioMode,
                    onToggleLike = { onToggleLike(activeItem) },
                    onToggleDownload = { onToggleDownload(activeItem) },
                    onAddToPlaylist = { playlistId -> onAddToPlaylist(playlistId, activeItem.id) },
                    onPlayQueueItem = onPlayQueueItem,
                    onRemoveQueueItem = onRemoveQueueItem,
                    onDismissError = onDismissError
                )
            }
        }

        // Docked Mini-Player Layer
        if (progress < 0.95f) {
            val miniAlpha = (1f - progress * 2.1f).coerceIn(0f, 1f)
            val miniOffsetPx = with(density) { (bottomBarHeight + 8.dp).toPx() }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp)
                    .offset { IntOffset(0, (-miniOffsetPx + progress * with(density) { 48.dp.toPx() }).roundToInt()) }
                    .alpha(miniAlpha)
                    .draggable(
                        orientation = Orientation.Vertical,
                        state = rememberDraggableState { delta ->
                            scope.launch {
                                val next = (expandAnim.value - delta / dragDistancePx).coerceIn(0f, 1f)
                                expandAnim.snapTo(next)
                            }
                        },
                        onDragStopped = { velocity ->
                            scope.launch {
                                val shouldExpand = velocity < -600f || expandAnim.value > 0.25f
                                expandAnim.animateTo(
                                    targetValue = if (shouldExpand) 1f else 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                onExpandedChange(shouldExpand)
                            }
                        }
                    )
            ) {
                MiniPlayerBar(
                    item = activeItem,
                    state = state,
                    onExpand = { onExpandedChange(true) },
                    onTogglePlayPause = onTogglePlayPause,
                    onClose = onDismissPlayer
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerBar(
    item: MediaItemEntity,
    state: PlaybackUiState,
    onExpand: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onClose: () -> Unit
) {
    val progress = if (state.durationMs > 0L) {
        (state.positionMs.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onExpand,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xF015151E),
        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
        shadowElevation = 12.dp
    ) {
        Column {
            // Top progress hairline
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color(0x22FFFFFF))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(if (state.isOfflineSource) EmeraldOffline else VermilionPrimary)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 62.dp, height = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                ) {
                    MediaArtwork(item = item, modifier = Modifier.fillMaxSize())
                    if (state.audioOnlyMode) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianVoid.copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Audio deck active",
                                tint = VermilionPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (state.isOfflineSource) "OFFLINE" else if (state.audioOnlyMode) "AUDIO DECK" else "STREAM",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isOfflineSource) EmeraldOffline else VermilionPrimary
                        )
                        Text(
                            text = "• ${formatDuration(state.positionMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.testTag("mini_play_pause_btn")
                ) {
                    if (state.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = VermilionPrimary
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("mini_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Dismiss player",
                        tint = SlateSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FullPlayerTheater(
    state: PlaybackUiState,
    item: MediaItemEntity,
    player: Player?,
    skipSeconds: Int,
    playlists: List<PlaylistSummary>,
    onCollapse: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipBack: () -> Unit,
    onSkipForward: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSpeedChange: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleAudioMode: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onAddToPlaylist: (Long) -> Unit,
    onPlayQueueItem: (MediaItemEntity) -> Unit,
    onRemoveQueueItem: (String) -> Unit,
    onDismissError: () -> Unit
) {
    var showSpeedMenu by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var doubleTapHint by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val durationMs = state.durationMs.coerceAtLeast(1L)
    val displayFraction = if (isScrubbing) {
        scrubFraction
    } else {
        (state.positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
    val bufferedFraction = (state.bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    if (showPlaylistDialog) {
        AlertDialog(
            onDismissRequest = { showPlaylistDialog = false },
            containerColor = ObsidianSurfaceHigh,
            title = {
                Text("Add to Deck", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                if (playlists.isEmpty()) {
                    Text(
                        "Create a deck in the Decks tab to organize offline playlists.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateSecondary
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        playlists.forEach { summary ->
                            Surface(
                                onClick = {
                                    onAddToPlaylist(summary.playlist.id)
                                    showPlaylistDialog = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianSurface,
                                border = BorderStroke(0.75.dp, Color(0x18FFFFFF)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlaylistAdd,
                                        contentDescription = null,
                                        tint = VermilionPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = summary.playlist.name,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "${summary.items.size} items",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPlaylistDialog = false }) {
                    Text("Done", color = VermilionPrimary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF15121B),
                    0.38f to ObsidianVoid,
                    1f to ObsidianVoid
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            // Grab handle + Header
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color(0x3DFFFFFF))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.testTag("player_collapse_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Minimize player",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.isOfflineSource) "OFFLINE VAULT ENGINE" else "ZERO-AD STREAM ENGINE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.isOfflineSource) EmeraldOffline else VermilionPrimary
                        )
                        Text(
                            text = "${item.codecLabel} • ${formatSpeed(state.playbackSpeed)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (item.kind == MediaKind.VIDEO) {
                        Surface(
                            onClick = onToggleAudioMode,
                            shape = CircleShape,
                            color = if (state.audioOnlyMode) VermilionPrimary.copy(alpha = 0.22f) else ObsidianSurfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (state.audioOnlyMode) VermilionPrimary else Color(0x22FFFFFF)
                            ),
                            modifier = Modifier.testTag("toggle_audio_deck_btn")
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (state.audioOnlyMode) Icons.Rounded.Videocam else Icons.Rounded.GraphicEq,
                                    contentDescription = if (state.audioOnlyMode) "Switch to video" else "Switch to audio deck",
                                    tint = if (state.audioOnlyMode) VermilionPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }
        }

        item {
            // Video / Audio Deck Stage with smooth morph transition
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                AnimatedContent(
                    targetState = state.audioOnlyMode,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f, animationSpec = spring())) togetherWith
                            (fadeOut(tween(180)) + scaleOut(targetScale = 0.95f))
                    },
                    label = "playerStageMorph"
                ) { audioMode ->
                    if (audioMode) {
                        AudioDeckVisualizerStage(
                            item = item,
                            isPlaying = state.isPlaying,
                            isOffline = state.isOfflineSource
                        )
                    } else {
                        VideoPlaybackStage(
                            item = item,
                            player = player,
                            isBuffering = state.isBuffering,
                            skipSeconds = skipSeconds,
                            doubleTapHint = doubleTapHint,
                            onDoubleTapLeft = {
                                onSkipBack()
                                doubleTapHint = "-${skipSeconds}s"
                                scope.launch {
                                    delay(650L)
                                    doubleTapHint = null
                                }
                            },
                            onDoubleTapRight = {
                                onSkipForward()
                                doubleTapHint = "+${skipSeconds}s"
                                scope.launch {
                                    delay(650L)
                                    doubleTapHint = null
                                }
                            }
                        )
                    }
                }
            }
        }

        // Error banner if playback hits a snag
        if (state.errorMessage != null) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, VermilionPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { onDismissError() }
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            // Title, creator, and telemetry badges
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TechPill(
                        text = if (state.isOfflineSource) "LOCAL • 0 BUFFER" else "AD-FREE",
                        containerColor = if (state.isOfflineSource) EmeraldContainer else Color(0xFF281515),
                        contentColor = if (state.isOfflineSource) EmeraldOffline else VermilionPrimary
                    )
                    TechPill(text = item.category.uppercase())
                    if (state.audioOnlyMode) {
                        TechPill(
                            text = "BACKGROUND READY",
                            containerColor = Color(0xFF1A1E2A),
                            contentColor = Color(0xFF9AC0FF)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.creator,
                    style = MaterialTheme.typography.bodyLarge,
                    color = SlateSecondary
                )
            }
        }

        item {
            // Mechanical Precision Scrubber
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Subtle buffered range bar behind slider track
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(horizontal = 10.dp)
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(Color(0x1FFFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(bufferedFraction)
                                .height(4.dp)
                                .background(Color(0x45FFFFFF))
                        )
                    }
                    Slider(
                        value = displayFraction,
                        onValueChange = { fraction ->
                            isScrubbing = true
                            scrubFraction = fraction
                        },
                        onValueChangeFinished = {
                            isScrubbing = false
                            onSeekTo((scrubFraction * durationMs).toLong())
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = VermilionPrimary,
                            activeTrackColor = VermilionPrimary,
                            inactiveTrackColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_seek_slider")
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val shownPos = if (isScrubbing) (scrubFraction * durationMs).toLong() else state.positionMs
                    Text(
                        text = formatDuration(shownPos),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.durationMs > 0L) "-${formatDuration((state.durationMs - shownPos).coerceAtLeast(0L))}" else "--:--",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateSecondary
                    )
                }
            }
        }

        item {
            // Primary Transport Deck
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("player_shuffle_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Toggle shuffle",
                        tint = if (state.shuffleEnabled) VermilionPrimary else SlateSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(onClick = onPrevious) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous track",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }

                IconButton(
                    onClick = onSkipBack,
                    modifier = Modifier.testTag("player_rewind_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = "Seek back $skipSeconds seconds",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = VermilionPrimary,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(72.dp)
                        .testTag("player_play_pause_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (state.isBuffering) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                strokeWidth = 3.dp,
                                color = ObsidianVoid
                            )
                        } else {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onSkipForward,
                    modifier = Modifier.testTag("player_forward_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = "Seek forward $skipSeconds seconds",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }

                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("player_repeat_btn")
                ) {
                    Icon(
                        imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Cycle repeat mode",
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) VermilionPrimary else SlateSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        item {
            // Mechanical Utility Strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(18.dp),
                color = ObsidianSurface,
                border = BorderStroke(0.75.dp, Color(0x18FFFFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Speed Selector
                    Box {
                        Surface(
                            onClick = { showSpeedMenu = true },
                            color = Color.Transparent,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("player_speed_btn")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = "Playback speed",
                                    tint = if (state.playbackSpeed != 1f) VermilionPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = formatSpeed(state.playbackSpeed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateSecondary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSpeedMenu,
                            onDismissRequest = { showSpeedMenu = false },
                            containerColor = ObsidianSurfaceHigh
                        ) {
                            SPEED_OPTIONS.forEach { spd ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = formatSpeed(spd),
                                            color = if (spd == state.playbackSpeed) VermilionPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    onClick = {
                                        onSpeedChange(spd)
                                        showSpeedMenu = false
                                    }
                                )
                            }
                        }
                    }

                    // Like Button
                    Surface(
                        onClick = onToggleLike,
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = if (item.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = if (item.isLiked) "Unlike" else "Like",
                                tint = if (item.isLiked) VermilionPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (item.isLiked) "Liked" else "Like",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateSecondary
                            )
                        }
                    }

                    // Offline Vault Download Button
                    Surface(
                        onClick = onToggleDownload,
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("player_download_btn")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when {
                                item.isOfflineReady -> {
                                    Icon(
                                        imageVector = Icons.Rounded.OfflinePin,
                                        contentDescription = "Offline ready",
                                        tint = EmeraldOffline,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Cached",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldOffline
                                    )
                                }
                                item.dlState == DownloadState.DOWNLOADING -> {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { item.downloadProgress.coerceIn(0.05f, 1f) },
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = VermilionPrimary
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.Pause,
                                            contentDescription = "Pause download",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "${(item.downloadProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VermilionPrimary
                                    )
                                }
                                item.dlState == DownloadState.PAUSED -> {
                                    Box(contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            progress = { item.downloadProgress.coerceIn(0.05f, 1f) },
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = com.example.ui.theme.AmberTelemetry
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = "Resume download",
                                            tint = com.example.ui.theme.AmberTelemetry,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Resume",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = com.example.ui.theme.AmberTelemetry
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = "Save offline",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "Vault",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Add to Deck Button
                    Surface(
                        onClick = { showPlaylistDialog = true },
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlaylistAdd,
                                contentDescription = "Add to deck",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "Deck",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateSecondary
                            )
                        }
                    }
                }
            }
        }

        // Up Next Queue
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Up Next Queue",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${state.queue.size} ITEMS",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary
                )
            }
        }

        items(state.queue, key = { "q_${it.id}" }) { qItem ->
            val isCurrent = qItem.id == item.id
            CompactMediaRow(
                item = qItem,
                isActive = isCurrent,
                onClick = { onPlayQueueItem(qItem) },
                trailing = {
                    if (!isCurrent && state.queue.size > 1) {
                        IconButton(onClick = { onRemoveQueueItem(qItem.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove from queue",
                                tint = SlateSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun VideoPlaybackStage(
    item: MediaItemEntity,
    player: Player?,
    isBuffering: Boolean,
    skipSeconds: Int,
    doubleTapHint: String?,
    onDoubleTapLeft: () -> Unit,
    onDoubleTapRight: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f),
        shape = RoundedCornerShape(22.dp),
        color = Color.Black,
        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
        shadowElevation = 16.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            if (offset.x < size.width / 2f) {
                                onDoubleTapLeft()
                            } else {
                                onDoubleTapRight()
                            }
                        }
                    )
                }
        ) {
            if (player != null) {
                AndroidView(
                    factory = { ctx ->
                        (LayoutInflater.from(ctx)
                            .inflate(R.layout.view_kinetik_player, null, false) as PlayerView).apply {
                            this.player = player
                            keepScreenOn = true
                        }
                    },
                    update = { view ->
                        if (view.player !== player) {
                            view.player = player
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                MediaArtwork(item = item, modifier = Modifier.fillMaxSize())
            }

            if (isBuffering) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0x55000000)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = VermilionPrimary, strokeWidth = 3.dp)
                }
            }

            // Double-tap seek feedback badge
            AnimatedVisibility(
                visible = doubleTapHint != null,
                enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.8f),
                exit = fadeOut(tween(200)),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xCC09090D),
                    border = BorderStroke(1.dp, VermilionPrimary.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = doubleTapHint ?: "+${skipSeconds}s",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AudioDeckVisualizerStage(
    item: MediaItemEntity,
    isPlaying: Boolean,
    isOffline: Boolean
) {
    val infinite = rememberInfiniteTransition(label = "discRotation")
    val spin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discSpin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "discPulse"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(276.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF101018),
        border = BorderStroke(1.dp, Color(0x22FFFFFF)),
        shadowElevation = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            if (isOffline) EmeraldOffline.copy(alpha = 0.14f) else VermilionPrimary.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            Box(contentAlignment = Alignment.Center) {
                // Outer mechanical bezel ring
                Surface(
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.5.dp,
                        if (isOffline) EmeraldOffline.copy(alpha = 0.35f) else VermilionPrimary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .size(164.dp)
                        .graphicsLayer {
                            val s = if (isPlaying) pulse else 1f
                            scaleX = s
                            scaleY = s
                        }
                ) {}

                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .rotate(if (isPlaying) spin else 0f)
                        .clip(CircleShape)
                ) {
                    MediaArtwork(item = item, modifier = Modifier.fillMaxSize())
                }

                // Spindle dot
                Surface(
                    shape = CircleShape,
                    color = ObsidianVoid,
                    border = BorderStroke(2.dp, Color(0x55FFFFFF)),
                    modifier = Modifier.size(24.dp)
                ) {}
            }

            MechanicalWaveform(
                isPlaying = isPlaying,
                barCount = 30,
                accentColor = VermilionPrimary,
                secondaryColor = EmeraldOffline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}
