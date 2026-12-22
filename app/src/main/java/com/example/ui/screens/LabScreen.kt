package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoDelete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.PlayerSettings
import com.example.player.PlaybackUiState
import com.example.ui.components.TechPill
import com.example.ui.components.formatBytes
import com.example.ui.components.formatSpeed
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.VermilionPrimary

@Composable
fun LabScreen(
    settings: PlayerSettings,
    playbackState: PlaybackUiState,
    vaultBytes: Long,
    streamCacheBytes: Long,
    bottomInsetPadding: Dp,
    onBackgroundAudioChange: (Boolean) -> Unit,
    onAutoPlayNextChange: (Boolean) -> Unit,
    onPreferAudioDeckChange: (Boolean) -> Unit,
    onSkipSilenceChange: (Boolean) -> Unit,
    onAutoPruneChange: (Boolean) -> Unit,
    onDefaultSpeedChange: (Float) -> Unit,
    onSkipIntervalChange: (Int) -> Unit,
    onVaultLimitChange: (Int) -> Unit,
    onPurgeVault: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                        text = "Engine Lab",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Media3 playback tuning & live session telemetry",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateSecondary
                    )
                }
            }

            item {
                // Live Media3 Telemetry Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.75.dp, Color(0x22FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Memory,
                                    contentDescription = null,
                                    tint = EmeraldOffline,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text("MediaSession Telemetry", style = MaterialTheme.typography.titleMedium)
                            }
                            TechPill(
                                text = if (playbackState.isConnected) "ONLINE" else "IDLE",
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldOffline
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TelemetryMetric("BG LOCK", if (playbackState.backgroundAudioLocked) "HOT" else "OFF")
                            TelemetryMetric("STREAM", formatBytes(streamCacheBytes))
                            TelemetryMetric("VAULT", formatBytes(vaultBytes))
                            TelemetryMetric(
                                "BUFFER",
                                "${((playbackState.bufferedPositionMs - playbackState.positionMs).coerceAtLeast(0L) / 1000L)}s"
                            )
                        }
                    }
                }
            }

            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.Headphones,
                    title = "Background Audio Continuity",
                    subtitle = "Detaches video track in background while keeping audio decoder hot with zero drops",
                    checked = settings.backgroundAudioEnabled,
                    onCheckedChange = onBackgroundAudioChange,
                    testTag = "lab_bg_audio_switch"
                )
            }

            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.VoiceOverOff,
                    title = "Skip Silence in Audio",
                    subtitle = "Automatically tightens dead air gaps during lectures, podcasts, and sessions",
                    checked = settings.skipSilenceEnabled,
                    onCheckedChange = onSkipSilenceChange,
                    testTag = "lab_skip_silence_switch"
                )
            }

            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoDelete,
                    title = "Auto-Prune Vault (LRU)",
                    subtitle = "Evicts oldest unplayed cached videos when downloads exceed your budget",
                    checked = settings.autoPruneCache,
                    onCheckedChange = onAutoPruneChange,
                    testTag = "lab_auto_prune_switch"
                )
            }

            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Open Video in Audio Deck",
                    subtitle = "Start streams in low-power audio visualizer mode by default",
                    checked = settings.preferAudioDeck,
                    onCheckedChange = onPreferAudioDeckChange,
                    testTag = "lab_audio_deck_switch"
                )
            }

            item {
                SettingsToggleRow(
                    icon = Icons.Rounded.SkipNext,
                    title = "Auto-Play Next in Queue",
                    subtitle = "Gaplessly transition to the next item when playback ends",
                    checked = settings.autoPlayNext,
                    onCheckedChange = onAutoPlayNextChange,
                    testTag = "lab_autoplay_switch"
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.75.dp, Color(0x18FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Speed, contentDescription = null, tint = VermilionPrimary, modifier = Modifier.size(18.dp))
                            Text("Default Playback Speed", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { speed ->
                                val selected = settings.defaultSpeed == speed
                                FilterChip(
                                    selected = selected,
                                    onClick = { onDefaultSpeedChange(speed) },
                                    label = { Text(formatSpeed(speed), style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VermilionPrimary,
                                        selectedLabelColor = ObsidianVoid
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.75.dp, Color(0x18FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Double-Tap Skip Interval", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(5, 10, 15, 30)) { sec ->
                                val selected = settings.skipIntervalSeconds == sec
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSkipIntervalChange(sec) },
                                    label = { Text("${sec}s", style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VermilionPrimary,
                                        selectedLabelColor = ObsidianVoid
                                    )
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(0.75.dp, Color(0x18FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Storage, contentDescription = null, tint = EmeraldOffline, modifier = Modifier.size(18.dp))
                            Text("Offline Vault Budget", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf(512, 1024, 2048, 4096)) { mb ->
                                val selected = settings.vaultLimitMb == mb
                                FilterChip(
                                    selected = selected,
                                    onClick = { onVaultLimitChange(mb) },
                                    label = {
                                        Text(
                                            if (mb >= 1024) "${mb / 1024} GB" else "$mb MB",
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldOffline,
                                        selectedLabelColor = ObsidianVoid
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = onPurgeVault,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VermilionPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = VermilionPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Purge Cached Offline Files", color = VermilionPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMetric(label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateSecondary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurface,
        border = BorderStroke(0.75.dp, Color(0x18FFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) VermilionPrimary else SlateSecondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateSecondary
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianVoid,
                    checkedTrackColor = VermilionPrimary
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
