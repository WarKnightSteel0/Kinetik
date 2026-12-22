package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToQueue
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.DownloadState
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.VermilionPrimary
import kotlin.math.sin

fun resolveArtworkRes(key: String): Int {
    return when (key) {
        "brutalist" -> R.drawable.img_thumb_brutalist_1797911332664
        "alpine" -> R.drawable.img_thumb_alpine_1797911333056
        "synth" -> R.drawable.img_thumb_synth_1797911333816
        else -> R.drawable.img_hero_cosmos_1797911332401
    }
}

@Composable
fun MediaArtwork(
    item: MediaItemEntity,
    modifier: Modifier = Modifier,
    contentDescription: String? = item.title
) {
    if (!item.artworkUrl.isNullOrBlank()) {
        AsyncImage(
            model = item.artworkUrl,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    } else {
        Image(
            painter = painterResource(id = resolveArtworkRes(item.artworkKey)),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
    }
}

@Composable
fun TechPill(
    text: String,
    containerColor: Color = Color(0xCC0D0D14),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = containerColor,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(0.5.dp, Color(0x24FFFFFF))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MechanicalWaveform(
    isPlaying: Boolean,
    barCount: Int = 28,
    accentColor: Color = VermilionPrimary,
    secondaryColor: Color = EmeraldOffline,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "waveform")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = modifier) {
        val gap = 4.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(2f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = 1f - kotlin.math.abs(norm - 0.5f) * 1.45f
            val wave = if (isPlaying) {
                (sin(phase * 1.6f + i * 0.55f) * 0.35f + sin(phase * 0.9f - i * 0.33f) * 0.25f + 0.55f)
            } else {
                0.16f + (i % 4) * 0.03f
            }
            val heightRatio = (wave * envelope.coerceAtLeast(0.22f)).coerceIn(0.12f, 0.96f)
            val barHeight = size.height * heightRatio
            val x = i * (barWidth + gap)
            val color = if (norm > 0.72f) secondaryColor.copy(alpha = 0.85f) else accentColor.copy(alpha = 0.7f + 0.3f * heightRatio)
            drawRoundRect(
                color = color,
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun CinemaMediaCard(
    item: MediaItemEntity,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onQueue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor by animateColorAsState(
        targetValue = if (isActive) VermilionPrimary.copy(alpha = 0.65f) else Color(0x18FFFFFF),
        animationSpec = spring(),
        label = "cardBorder"
    )
    val progressFraction = if (item.durationMs > 0L && item.lastPositionMs > 0L) {
        (item.lastPositionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("media_card_${item.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isActive) 1.2.dp else 0.75.dp, borderColor),
        tonalElevation = 1.dp
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            ) {
                MediaArtwork(item = item, modifier = Modifier.fillMaxSize())

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color(0x28000000),
                                0.55f to Color.Transparent,
                                1f to Color(0xCC09090D)
                            )
                        )
                )

                // Top-left codec / kind badges
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.kind == MediaKind.AUDIO) {
                        TechPill(
                            text = "AUDIO DECK",
                            containerColor = Color(0xDD1A1412),
                            contentColor = VermilionPrimary
                        )
                    } else {
                        TechPill(text = item.resolutionLabel)
                    }
                    if (item.isOfflineReady) {
                        TechPill(
                            text = "OFFLINE",
                            containerColor = EmeraldContainer.copy(alpha = 0.92f),
                            contentColor = EmeraldOffline
                        )
                    }
                }

                // Bottom-right duration pill
                if (item.durationMs > 0L) {
                    TechPill(
                        text = formatDuration(item.durationMs),
                        containerColor = Color(0xDD09090D),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 12.dp)
                    )
                }

                // Active / Play badge
                if (isActive) {
                    Surface(
                        color = VermilionPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 12.dp, bottom = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Now playing",
                                tint = ObsidianVoid,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "ACTIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = ObsidianVoid,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xB809090D),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0x36FFFFFF)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                // Watch progress hairline
                if (progressFraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color(0x44FFFFFF))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progressFraction)
                                .height(3.dp)
                                .background(VermilionPrimary)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.creator,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateSecondary.copy(alpha = 0.5f)
                        )
                        Text(
                            text = item.codecLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary.copy(alpha = 0.85f)
                        )
                    }
                }

                IconButton(
                    onClick = onQueue,
                    modifier = Modifier.testTag("queue_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddToQueue,
                        contentDescription = "Add to queue",
                        tint = SlateSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.testTag("like_btn_${item.id}")
                ) {
                    Icon(
                        imageVector = if (item.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = if (item.isLiked) "Unlike" else "Like",
                        tint = if (item.isLiked) VermilionPrimary else SlateSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onToggleDownload,
                    modifier = Modifier.testTag("download_btn_${item.id}")
                ) {
                    when {
                        item.isOfflineReady -> Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = "Offline ready",
                            tint = EmeraldOffline,
                            modifier = Modifier.size(21.dp)
                        )
                        item.dlState == DownloadState.DOWNLOADING || item.dlState == DownloadState.QUEUED -> Box(
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { item.downloadProgress.coerceIn(0.05f, 1f) },
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = VermilionPrimary,
                                trackColor = Color(0x33FFFFFF)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = "Pause download",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        item.dlState == DownloadState.PAUSED -> Box(
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                progress = { item.downloadProgress.coerceIn(0.05f, 1f) },
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                                color = com.example.ui.theme.AmberTelemetry,
                                trackColor = Color(0x33FFFFFF)
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Resume download",
                                tint = com.example.ui.theme.AmberTelemetry,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        else -> Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Download offline",
                            tint = SlateSecondary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactMediaRow(
    item: MediaItemEntity,
    isActive: Boolean,
    onClick: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else ObsidianSurface,
        border = BorderStroke(
            0.75.dp,
            if (isActive) VermilionPrimary.copy(alpha = 0.5f) else Color(0x14FFFFFF)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(86.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                MediaArtwork(item = item, modifier = Modifier.fillMaxSize())
                if (item.isOfflineReady) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Offline ready",
                        tint = EmeraldOffline,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(4.dp)
                            .size(14.dp)
                            .background(ObsidianVoid.copy(alpha = 0.8f), CircleShape)
                    )
                }
                if (item.durationMs > 0L) {
                    Text(
                        text = formatDuration(item.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp)
                            .background(Color(0xCC09090D), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isActive) VermilionPrimary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.creator} • ${item.codecLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            trailing?.invoke()
        }
    }
}
