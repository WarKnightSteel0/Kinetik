package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.KinetikTab
import com.example.ui.KinetikViewModel
import com.example.ui.player.ExpandablePlayerOverlay
import com.example.ui.screens.DecksScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.LabScreen
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.EmeraldOffline
import com.example.ui.theme.KinetikTheme
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateSecondary
import com.example.ui.theme.VermilionPrimary

private data class NavDestination(
    val tab: KinetikTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(KinetikTab.FEED, "Feed", Icons.Rounded.Home, Icons.Outlined.Home, "nav_feed"),
    NavDestination(KinetikTab.VAULT, "Vault", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy, "nav_vault"),
    NavDestination(KinetikTab.DECKS, "Decks", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_decks"),
    NavDestination(KinetikTab.LAB, "Lab", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_lab")
)

class MainActivity : ComponentActivity() {

    private val viewModel: KinetikViewModel by viewModels {
        val container = (application as KinetikApplication).container
        KinetikViewModel.Factory(container.repository, container.playerController)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        (application as KinetikApplication).container.playerController.connect()

        setContent {
            KinetikTheme {
                KinetikApp(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as KinetikApplication).container.playerController.onAppForegroundChanged(true)
    }

    override fun onStop() {
        super.onStop()
        (application as KinetikApplication).container.playerController.onAppForegroundChanged(false)
    }
}

@Composable
private fun KinetikApp(viewModel: KinetikViewModel) {
    val context = LocalContext.current
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedFilter by viewModel.selectedFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val isSearchActive by viewModel.isSearchActive.collectAsStateWithLifecycle()
    val isPlayerExpanded by viewModel.isPlayerExpanded.collectAsStateWithLifecycle()
    val feedMedia by viewModel.filteredFeedMedia.collectAsStateWithLifecycle()
    val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val likedItems by viewModel.likedItems.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val vaultDiskBytes by viewModel.vaultDiskBytes.collectAsStateWithLifecycle()
    val storageBreakdown by viewModel.storageBreakdown.collectAsStateWithLifecycle()
    val transferMetrics by viewModel.transferMetrics.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val playerRef by viewModel.playerController.playerRef.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddStreamDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )

    LaunchedEffect(playbackState.activeItem?.id) {
        if (playbackState.activeItem != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Zero-permission SAF Document Picker for local videos and audio files
    val localMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri ->
            uri?.let { viewModel.importLocalUri(it) }
        }
    )

    BackHandler(enabled = !isPlayerExpanded && selectedTab != KinetikTab.FEED) {
        viewModel.selectTab(KinetikTab.FEED)
    }

    if (showAddStreamDialog) {
        AddStreamDialog(
            onDismiss = { showAddStreamDialog = false },
            onImportLocal = {
                showAddStreamDialog = false
                localMediaPicker.launch(arrayOf("video/*", "audio/*"))
            },
            onAddStream = { title, creator, url, isAudio ->
                showAddStreamDialog = false
                viewModel.addDirectStream(title, creator, url, isAudio)
            }
        )
    }

    val hasMiniPlayer = playbackState.activeItem != null
    val bottomBarHeight = 80.dp
    val contentBottomPadding = if (hasMiniPlayer) bottomBarHeight + 92.dp else 28.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useRail = maxWidth >= 600.dp

        Box(modifier = Modifier.fillMaxSize()) {
            Scaffold(
                containerColor = ObsidianVoid,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (hasMiniPlayer) 78.dp else 8.dp)
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = Color(0xF50F0F16),
                            tonalElevation = 0.dp
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = dest.label,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = VermilionPrimary,
                                        selectedTextColor = VermilionPrimary,
                                        indicatorColor = VermilionPrimary.copy(alpha = 0.14f),
                                        unselectedIconColor = SlateSecondary,
                                        unselectedTextColor = SlateSecondary
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = ObsidianSurface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = VermilionPrimary,
                                        selectedTextColor = VermilionPrimary,
                                        indicatorColor = VermilionPrimary.copy(alpha = 0.14f),
                                        unselectedIconColor = SlateSecondary,
                                        unselectedTextColor = SlateSecondary
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                        },
                        modifier = Modifier.weight(1f),
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            KinetikTab.FEED -> FeedScreen(
                                items = feedMedia,
                                selectedFilter = selectedFilter,
                                searchQuery = searchQuery,
                                isSearchActive = isSearchActive,
                                activeMediaId = playbackState.activeItem?.id,
                                bottomInsetPadding = if (hasMiniPlayer) 96.dp else 24.dp,
                                onSelectFilter = viewModel::selectFilter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onToggleSearch = viewModel::setSearchActive,
                                onPlayItem = { item, audioOnly ->
                                    viewModel.playItem(item, feedMedia, audioOnly)
                                },
                                onToggleLike = viewModel::toggleLike,
                                onToggleDownload = viewModel::toggleOfflineDownload,
                                onQueueItem = viewModel::queueNext,
                                onOpenAddDialog = { showAddStreamDialog = true }
                            )

                            KinetikTab.VAULT -> VaultScreen(
                                vaultItems = vaultItems,
                                storageBreakdown = storageBreakdown,
                                transferMetrics = transferMetrics,
                                limitMb = settings.vaultLimitMb,
                                activeMediaId = playbackState.activeItem?.id,
                                bottomInsetPadding = if (hasMiniPlayer) 96.dp else 24.dp,
                                onPlayItem = { item -> viewModel.playItem(item, vaultItems) },
                                onToggleDownload = viewModel::toggleOfflineDownload,
                                onCancelDownload = viewModel::cancelOfflineDownload,
                                onDeleteCustomItem = viewModel::deleteCustomItem,
                                onImportLocalClick = {
                                    localMediaPicker.launch(arrayOf("video/*", "audio/*"))
                                },
                                onAddStreamClick = { showAddStreamDialog = true },
                                onTrimToBudget = viewModel::trimVaultToBudget,
                                onClearStreamCache = viewModel::clearStreamCacheOnly,
                                onPurgeVault = viewModel::purgeVault
                            )

                            KinetikTab.DECKS -> DecksScreen(
                                playlists = playlists,
                                historyItems = historyItems,
                                likedItems = likedItems,
                                activeMediaId = playbackState.activeItem?.id,
                                bottomInsetPadding = if (hasMiniPlayer) 96.dp else 24.dp,
                                onPlayItem = { item, list -> viewModel.playItem(item, list) },
                                onPlayPlaylist = viewModel::playPlaylist,
                                onCreatePlaylist = viewModel::createPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist
                            )

                            KinetikTab.LAB -> LabScreen(
                                settings = settings,
                                playbackState = playbackState,
                                vaultBytes = vaultDiskBytes,
                                streamCacheBytes = storageBreakdown.streamCacheBytes,
                                bottomInsetPadding = if (hasMiniPlayer) 96.dp else 24.dp,
                                onBackgroundAudioChange = viewModel::setBackgroundAudio,
                                onAutoPlayNextChange = viewModel::setAutoPlayNext,
                                onPreferAudioDeckChange = viewModel::setPreferAudioDeck,
                                onSkipSilenceChange = viewModel::setSkipSilence,
                                onAutoPruneChange = viewModel::setAutoPruneCache,
                                onDefaultSpeedChange = viewModel::setDefaultSpeed,
                                onSkipIntervalChange = viewModel::setSkipInterval,
                                onVaultLimitChange = viewModel::setVaultLimitMb,
                                onPurgeVault = viewModel::purgeVault
                            )
                        }
                    }
                }
            }

            // Signature spring-physics Expandable Player Overlay
            ExpandablePlayerOverlay(
                state = playbackState,
                player = playerRef,
                isExpanded = isPlayerExpanded,
                skipSeconds = settings.skipIntervalSeconds,
                playlists = playlists,
                bottomBarHeight = if (useRail) 12.dp else bottomBarHeight,
                onExpandedChange = viewModel::setPlayerExpanded,
                onTogglePlayPause = viewModel.playerController::togglePlayPause,
                onSeekTo = viewModel.playerController::seekTo,
                onSkipBack = viewModel.playerController::skipBack,
                onSkipForward = viewModel.playerController::skipForward,
                onPrevious = viewModel.playerController::skipPrevious,
                onNext = viewModel.playerController::skipNext,
                onSpeedChange = viewModel.playerController::setPlaybackSpeed,
                onCycleRepeat = viewModel.playerController::cycleRepeatMode,
                onToggleShuffle = viewModel.playerController::toggleShuffle,
                onToggleAudioMode = viewModel.playerController::toggleAudioOnlyMode,
                onToggleLike = viewModel::toggleLike,
                onToggleDownload = viewModel::toggleOfflineDownload,
                onAddToPlaylist = viewModel::addItemToPlaylist,
                onPlayQueueItem = viewModel.playerController::playFromQueue,
                onRemoveQueueItem = viewModel.playerController::removeFromQueue,
                onDismissPlayer = {
                    viewModel.setPlayerExpanded(false)
                    viewModel.playerController.stopAndDismiss()
                },
                onDismissError = viewModel.playerController::dismissError
            )
        }
    }
}

@Composable
private fun AddStreamDialog(
    onDismiss: () -> Unit,
    onImportLocal: () -> Unit,
    onAddStream: (title: String, creator: String, url: String, isAudio: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var creator by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var isAudio by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = { Text("Add Media Source", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onImportLocal,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldOffline.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = EmeraldOffline
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Local Video / Audio", color = EmeraldOffline)
                }

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Or paste a direct HTTPS stream URL (MP4 / MP3 / HLS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateSecondary
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = creator,
                    onValueChange = { creator = it },
                    label = { Text("Creator / Source") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("https://…") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Audio-only stream", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isAudio, onCheckedChange = { isAudio = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onAddStream(title, creator, url, isAudio) },
                enabled = url.trim().startsWith("https://"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VermilionPrimary,
                    contentColor = ObsidianVoid
                )
            ) {
                Text("Add & Play", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SlateSecondary)
            }
        }
    )
}
