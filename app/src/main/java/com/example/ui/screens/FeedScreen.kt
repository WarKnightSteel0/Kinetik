package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.MediaItemEntity
import com.example.ui.FEED_FILTERS
import com.example.ui.components.CinemaMediaCard
import com.example.ui.components.MediaArtwork
import com.example.ui.components.TechPill
import com.example.ui.components.formatDuration
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.VermilionPrimary

@Composable
fun FeedScreen(
    items: List<MediaItemEntity>,
    selectedFilter: String,
    searchQuery: String,
    isSearchActive: Boolean,
    activeMediaId: String?,
    bottomInsetPadding: Dp,
    onSelectFilter: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onPlayItem: (MediaItemEntity, Boolean?) -> Unit,
    onToggleLike: (MediaItemEntity) -> Unit,
    onToggleDownload: (MediaItemEntity) -> Unit,
    onQueueItem: (MediaItemEntity) -> Unit,
    onOpenAddDialog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showHero = selectedFilter == "All" && searchQuery.isBlank() && items.isNotEmpty()
    val heroItem = if (showHero) items.firstOrNull { it.isFeatured } ?: items.first() else null
    val listItems = if (heroItem != null) items.filterNot { it.id == heroItem.id } else items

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
                top = 8.dp,
                bottom = bottomInsetPadding
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                // Sleek Editorial Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VermilionPrimary,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ObsidianVoid,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kinetik",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "ZERO ADS • OPEN CINEMA & OFFLINE DECK",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateSecondary
                        )
                    }

                    IconButton(
                        onClick = onOpenAddDialog,
                        modifier = Modifier.testTag("feed_add_stream_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add stream or import media",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    IconButton(
                        onClick = { onToggleSearch(!isSearchActive) },
                        modifier = Modifier.testTag("feed_search_toggle_btn")
                    ) {
                        Icon(
                            imageVector = if (isSearchActive) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search media",
                            tint = if (isSearchActive) VermilionPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(
                    visible = isSearchActive,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = {
                            Text(
                                "Search films, audio decks, codecs…",
                                color = SlateSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = VermilionPrimary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = SlateSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = VermilionPrimary,
                            unfocusedBorderColor = Color(0x24FFFFFF),
                            focusedContainerColor = ObsidianSurface,
                            unfocusedContainerColor = ObsidianSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .testTag("feed_search_input")
                    )
                }
            }

            item {
                // Smooth horizontal filter carousel
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(FEED_FILTERS) { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            label = {
                                Text(
                                    text = filter,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VermilionPrimary,
                                selectedLabelColor = ObsidianVoid,
                                containerColor = ObsidianSurface,
                                labelColor = SlateSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0x1FFFFFFF),
                                selectedBorderColor = VermilionPrimary
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.lowercase().replace(' ', '_')}")
                        )
                    }
                }
            }

            // Hero Featured Film Banner
            if (heroItem != null) {
                item(key = "hero_${heroItem.id}") {
                    HeroCinemaBanner(
                        item = heroItem,
                        onPlayVideo = { onPlayItem(heroItem, false) },
                        onPlayAudio = { onPlayItem(heroItem, true) },
                        onToggleDownload = { onToggleDownload(heroItem) }
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedFilter == "All") "Stream & Cache" else selectedFilter,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${listItems.size} TITLES",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateSecondary
                    )
                }
            }

            if (listItems.isEmpty() && heroItem == null) {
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
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = SlateSecondary,
                                modifier = Modifier.size(38.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No matching media",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Switch filter chips, import a local file, or add a direct HTTPS stream.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateSecondary
                            )
                        }
                    }
                }
            } else {
                items(listItems, key = { it.id }) { media ->
                    CinemaMediaCard(
                        item = media,
                        isActive = media.id == activeMediaId,
                        onClick = { onPlayItem(media, null) },
                        onToggleLike = { onToggleLike(media) },
                        onToggleDownload = { onToggleDownload(media) },
                        onQueue = { onQueueItem(media) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroCinemaBanner(
    item: MediaItemEntity,
    onPlayVideo: () -> Unit,
    onPlayAudio: () -> Unit,
    onToggleDownload: () -> Unit
) {
    Surface(
        onClick = onPlayVideo,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_banner_card"),
        shape = RoundedCornerShape(24.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
        shadowElevation = 12.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10.5f)
                .clip(RoundedCornerShape(24.dp))
        ) {
            MediaArtwork(item = item, modifier = Modifier.fillMaxSize())

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0x22000000),
                            0.35f to Color(0x4009090D),
                            1f to Color(0xF509090D)
                        )
                    )
            )

            // Top badges
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TechPill(
                    text = "FEATURED • ZERO ADS",
                    containerColor = Color(0xDD1A1110),
                    contentColor = VermilionPrimary
                )
                if (item.isOfflineReady) {
                    TechPill(
                        text = "OFFLINE READY",
                        containerColor = EmeraldContainer.copy(alpha = 0.92f),
                        contentColor = EmeraldOffline
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${item.creator} • ${item.resolutionLabel} • ${formatDuration(item.durationMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFD0D0E0)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPlayVideo,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VermilionPrimary,
                            contentColor = ObsidianVoid
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("hero_play_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Watch",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onPlayAudio,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color(0x6609090D),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("hero_audio_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Audio",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Surface(
                        onClick = onToggleDownload,
                        shape = CircleShape,
                        color = if (item.isOfflineReady) EmeraldContainer else ObsidianSurfaceHigh.copy(alpha = 0.85f),
                        border = BorderStroke(
                            1.dp,
                            if (item.isOfflineReady) EmeraldOffline.copy(alpha = 0.6f) else Color(0x33FFFFFF)
                        ),
                        modifier = Modifier.testTag("hero_download_btn")
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (item.isOfflineReady) Icons.Rounded.OfflinePin else Icons.Rounded.Download,
                                contentDescription = if (item.isOfflineReady) "Offline ready" else "Save offline",
                                tint = if (item.isOfflineReady) EmeraldOffline else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
