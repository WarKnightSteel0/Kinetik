package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CacheStorageBreakdown
import com.example.data.model.DownloadState
import com.example.data.model.MediaItemEntity
import com.example.data.model.TransferMetrics
import com.example.ui.components.CompactMediaRow
import com.example.ui.components.TechPill
import com.example.ui.components.formatBytes
import com.example.ui.components.formatEta
import com.example.ui.components.formatTransferSpeed
import com.example.ui.theme.AmberTelemetry
import com.example.ui.theme.CobaltAccent
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.VermilionPrimary

@Composable
fun VaultScreen(
    vaultItems: List<MediaItemEntity>,
    storageBreakdown: CacheStorageBreakdown,
    transferMetrics: Map<String, TransferMetrics>,
    limitMb: Int,
    activeMediaId: String?,
    bottomInsetPadding: Dp,
    onPlayItem: (MediaItemEntity) -> Unit,
    onToggleDownload: (MediaItemEntity) -> Unit,
    onCancelDownload: (String) -> Unit,
    onDeleteCustomItem: (MediaItemEntity) -> Unit,
    onImportLocalClick: () -> Unit,
    onAddStreamClick: () -> Unit,
    onTrimToBudget: () -> Unit,
    onClearStreamCache: () -> Unit,
    onPurgeVault: () -> Unit,
    modifier: Modifier = Modifier
) {
    val limitBytes = limitMb.toLong() * 1024L * 1024L
    val usedBytes = storageBreakdown.totalAppCacheBytes
    val usedFraction = if (limitBytes > 0L) (usedBytes.toFloat() / limitBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val vaultSeg = if (limitBytes > 0L) (storageBreakdown.vaultDownloadsBytes.toFloat() / limitBytes).coerceIn(0f, 1f) else 0f
    val streamSeg = if (limitBytes > 0L) (storageBreakdown.streamCacheBytes.toFloat() / limitBytes).coerceIn(0f, 1f) else 0f
    val partialSeg = if (limitBytes > 0L) (storageBreakdown.tempPartialBytes.toFloat() / limitBytes).coerceIn(0f, 1f) else 0f

    val activeTransfers = vaultItems.filter {
        it.dlState == DownloadState.DOWNLOADING ||
            it.dlState == DownloadState.QUEUED ||
            it.dlState == DownloadState.PAUSED
    }
    val readyItems = vaultItems.filter { it.isOfflineReady }
    val failedItems = vaultItems.filter { it.dlState == DownloadState.FAILED }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = bottomInsetPadding
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Offline Vault",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "HTTP Range resumable downloads & LRU stream chunk cache",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
            }

            item {
                // Storage Telemetry & Breakdown Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.75.dp, Color(0x1CFFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(84.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val strokeWidth = 8.dp.toPx()
                                    drawArc(
                                        color = Color(0x22FFFFFF),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    val sweep = (usedFraction * 360f).coerceAtLeast(if (usedBytes > 0L) 10f else 0f)
                                    drawArc(
                                        color = if (usedFraction > 0.85f) VermilionPrimary else EmeraldOffline,
                                        startAngle = -90f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    text = "${(usedFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Spacer(modifier = Modifier.width(18.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = formatBytes(usedBytes),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "of $limitMb MB budget • ${formatBytes(storageBreakdown.deviceFreeBytes)} free",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateSecondary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onImportLocalClick,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldOffline,
                                            contentColor = ObsidianVoid
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("vault_import_local_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.FolderOpen,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Import",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = onAddStreamClick,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0x30FFFFFF)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("vault_add_stream_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddLink,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "URL",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Stacked Cache Allocation Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color(0x1EFFFFFF))
                        ) {
                            if (vaultSeg > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(vaultSeg.coerceAtLeast(0.02f))
                                        .height(6.dp)
                                        .background(EmeraldOffline)
                                )
                            }
                            if (streamSeg > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(streamSeg.coerceAtLeast(0.02f))
                                        .height(6.dp)
                                        .background(CobaltAccent)
                                )
                            }
                            if (partialSeg > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(partialSeg.coerceAtLeast(0.02f))
                                        .height(6.dp)
                                        .background(AmberTelemetry)
                                )
                            }
                            val remainder = (1f - vaultSeg - streamSeg - partialSeg).coerceAtLeast(0.01f)
                            Box(modifier = Modifier.weight(remainder).height(6.dp))
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CacheLegendDot("Vault", formatBytes(storageBreakdown.vaultDownloadsBytes), EmeraldOffline)
                            CacheLegendDot("Stream", formatBytes(storageBreakdown.streamCacheBytes), CobaltAccent)
                            CacheLegendDot("Partial", formatBytes(storageBreakdown.tempPartialBytes), AmberTelemetry)
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearStreamCache,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.75.dp, Color(0x2AFFFFFF)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_clear_stream_cache_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CleaningServices,
                                    contentDescription = null,
                                    tint = CobaltAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Clear Stream", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                            OutlinedButton(
                                onClick = onTrimToBudget,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.75.dp, Color(0x2AFFFFFF)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_trim_budget_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = null,
                                    tint = AmberTelemetry,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Trim LRU", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            if (activeTransfers.isNotEmpty()) {
                item {
                    Text(
                        text = "Transfers (${activeTransfers.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = VermilionPrimary
                    )
                }

                items(activeTransfers, key = { "dl_${it.id}" }) { item ->
                    val metrics = transferMetrics[item.id]
                    val isPaused = item.dlState == DownloadState.PAUSED
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(
                            1.dp,
                            if (isPaused) AmberTelemetry.copy(alpha = 0.4f) else VermilionPrimary.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isPaused) {
                                            TechPill(text = "PAUSED", contentColor = AmberTelemetry)
                                        } else if (metrics?.supportsRangeResume == true) {
                                            TechPill(text = "RANGE", contentColor = EmeraldOffline)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val detailText = if (isPaused) {
                                        "${formatBytes(item.downloadedBytes)} / ${formatBytes(item.totalBytes)} • Tap play to resume"
                                    } else {
                                        val speedStr = metrics?.let { formatTransferSpeed(it.bytesPerSecond) } ?: "Starting…"
                                        val etaStr = metrics?.let { formatEta(it.etaSeconds) } ?: "--"
                                        "${formatBytes(item.downloadedBytes)} / ${formatBytes(item.totalBytes)} • $speedStr • $etaStr"
                                    }
                                    Text(
                                        text = detailText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SlateSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                IconButton(
                                    onClick = { onToggleDownload(item) },
                                    modifier = Modifier.testTag("transfer_pause_resume_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = if (isPaused) "Resume download" else "Pause download",
                                        tint = if (isPaused) EmeraldOffline else VermilionPrimary
                                    )
                                }

                                IconButton(
                                    onClick = { onCancelDownload(item.id) },
                                    modifier = Modifier.testTag("transfer_cancel_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Cancel download",
                                        tint = SlateSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { item.downloadProgress.coerceIn(0.03f, 1f) },
                                color = if (isPaused) AmberTelemetry else VermilionPrimary,
                                trackColor = Color(0x24FFFFFF),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            if (failedItems.isNotEmpty()) {
                item {
                    Text(
                        text = "Retry Needed",
                        style = MaterialTheme.typography.titleMedium,
                        color = AmberTelemetry
                    )
                }
                items(failedItems, key = { "fail_${it.id}" }) { item ->
                    CompactMediaRow(
                        item = item,
                        isActive = false,
                        onClick = { onToggleDownload(item) },
                        trailing = {
                            IconButton(onClick = { onToggleDownload(item) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Retry download",
                                    tint = AmberTelemetry
                                )
                            }
                        }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ready Offline (${readyItems.size})",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (readyItems.any { !it.isLocalImport }) {
                        IconButton(
                            onClick = onPurgeVault,
                            modifier = Modifier.testTag("vault_purge_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Purge all cached downloads",
                                tint = SlateSecondary
                            )
                        }
                    }
                }
            }

            if (readyItems.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(0.75.dp, Color(0x18FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OfflinePin,
                                contentDescription = null,
                                tint = EmeraldOffline.copy(alpha = 0.7f),
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Your offline vault is clear",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Download any stream in Feed with resumable HTTP Range transfers, or import a local video/audio file.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                    }
                }
            } else {
                items(readyItems, key = { "ready_${it.id}" }) { item ->
                    CompactMediaRow(
                        item = item,
                        isActive = item.id == activeMediaId,
                        onClick = { onPlayItem(item) },
                        trailing = {
                            IconButton(
                                onClick = {
                                    if (item.isLocalImport) onDeleteCustomItem(item) else onToggleDownload(item)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove offline item",
                                    tint = SlateSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CacheLegendDot(label: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall,
            color = SlateSecondary
        )
    }
}
