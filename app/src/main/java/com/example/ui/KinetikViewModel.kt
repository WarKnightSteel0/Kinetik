package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerSettings
import com.example.data.model.CacheStorageBreakdown
import com.example.data.model.DownloadState
import com.example.data.model.MediaItemEntity
import com.example.data.model.MediaKind
import com.example.data.model.PlaylistSummary
import com.example.data.model.TransferMetrics
import com.example.data.repository.MediaRepository
import com.example.player.KinetikPlayerController
import com.example.player.PlaybackUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class KinetikTab {
    FEED,
    VAULT,
    DECKS,
    LAB
}

val FEED_FILTERS = listOf("All", "Open Cinema", "Audio Decks", "Motion Reels", "Offline", "Local")

class KinetikViewModel(
    private val repository: MediaRepository,
    val playerController: KinetikPlayerController
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(KinetikTab.FEED)
    val selectedTab: StateFlow<KinetikTab> = _selectedTab.asStateFlow()

    private val _selectedFilter = MutableStateFlow("All")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSearchActive = MutableStateFlow(false)
    val isSearchActive: StateFlow<Boolean> = _isSearchActive.asStateFlow()

    private val _isPlayerExpanded = MutableStateFlow(false)
    val isPlayerExpanded: StateFlow<Boolean> = _isPlayerExpanded.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val playbackState: StateFlow<PlaybackUiState> = playerController.uiState

    val allMedia: StateFlow<List<MediaItemEntity>> = repository.allMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredFeedMedia: StateFlow<List<MediaItemEntity>> = combine(
        allMedia,
        _selectedFilter,
        _searchQuery
    ) { items, filter, query ->
        val trimmed = query.trim().lowercase()
        items.filter { item ->
            val matchesFilter = when (filter) {
                "All" -> true
                "Offline" -> item.isOfflineReady
                "Local" -> item.isLocalImport
                "Audio Decks" -> item.kind == MediaKind.AUDIO
                else -> item.category.equals(filter, ignoreCase = true)
            }
            val matchesQuery = trimmed.isEmpty() ||
                item.title.lowercase().contains(trimmed) ||
                item.creator.lowercase().contains(trimmed) ||
                item.category.lowercase().contains(trimmed) ||
                item.description.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val vaultItems: StateFlow<List<MediaItemEntity>> = repository.vaultMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historyItems: StateFlow<List<MediaItemEntity>> = repository.historyMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedItems: StateFlow<List<MediaItemEntity>> = repository.likedMedia
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistSummary>> = repository.playlistSummaries
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val settings: StateFlow<PlayerSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlayerSettings())

    val vaultDiskBytes: StateFlow<Long> = repository.vaultDiskBytes
    val storageBreakdown: StateFlow<CacheStorageBreakdown> = repository.storageBreakdown
    val transferMetrics: StateFlow<Map<String, TransferMetrics>> = repository.transferMetrics

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            repository.settings.collect { s ->
                playerController.applySettings(
                    defaultSpeed = s.defaultSpeed,
                    skipSeconds = s.skipIntervalSeconds,
                    autoPlayNext = s.autoPlayNext,
                    backgroundAudioEnabled = s.backgroundAudioEnabled,
                    skipSilenceEnabled = s.skipSilenceEnabled
                )
            }
        }
        viewModelScope.launch {
            repository.allMedia.collect { list ->
                val activeId = playerController.uiState.value.activeItem?.id
                if (activeId != null) {
                    list.firstOrNull { it.id == activeId }?.let {
                        playerController.syncUpdatedItem(it)
                    }
                }
            }
        }
    }

    fun selectTab(tab: KinetikTab) {
        _selectedTab.value = tab
    }

    fun selectFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSearchActive(active: Boolean) {
        _isSearchActive.value = active
        if (!active) _searchQuery.value = ""
    }

    fun setPlayerExpanded(expanded: Boolean) {
        _isPlayerExpanded.value = expanded
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun playItem(item: MediaItemEntity, queue: List<MediaItemEntity>? = null, audioOnly: Boolean? = null) {
        val effectiveQueue = queue ?: allMedia.value.ifEmpty { listOf(item) }
        val startAudio = audioOnly ?: (item.kind == MediaKind.AUDIO || settings.value.preferAudioDeck)
        playerController.playMedia(item, effectiveQueue, startAudioOnly = startAudio)
        _isPlayerExpanded.value = true
    }

    fun playPlaylist(summary: PlaylistSummary) {
        val first = summary.items.firstOrNull() ?: return
        playerController.playMedia(
            item = first,
            queue = summary.items,
            startAudioOnly = first.kind == MediaKind.AUDIO || settings.value.preferAudioDeck
        )
        _isPlayerExpanded.value = true
    }

    fun queueNext(item: MediaItemEntity) {
        if (playerController.uiState.value.activeItem == null) {
            playItem(item)
        } else {
            playerController.addToQueue(item)
            _snackbarMessage.value = "Queued \"${item.title}\""
        }
    }

    fun toggleLike(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.toggleLike(item)
        }
    }

    fun toggleOfflineDownload(item: MediaItemEntity) {
        when {
            item.isLocalImport -> {
                _snackbarMessage.value = "Already stored on device"
            }
            item.dlState == DownloadState.DOWNLOADING || item.dlState == DownloadState.QUEUED -> {
                repository.pauseDownload(item.id)
                _snackbarMessage.value = "Paused \"${item.title}\" (resumable)"
            }
            item.dlState == DownloadState.PAUSED -> {
                repository.startOfflineDownload(
                    item = item,
                    vaultLimitMb = settings.value.vaultLimitMb,
                    autoPrune = settings.value.autoPruneCache,
                    activeMediaId = playbackState.value.activeItem?.id
                )
                _snackbarMessage.value = "Resuming \"${item.title}\""
            }
            item.dlState == DownloadState.COMPLETED -> {
                viewModelScope.launch {
                    repository.removeOfflineDownload(item)
                    _snackbarMessage.value = "Removed offline copy"
                }
            }
            else -> {
                repository.startOfflineDownload(
                    item = item,
                    vaultLimitMb = settings.value.vaultLimitMb,
                    autoPrune = settings.value.autoPruneCache,
                    activeMediaId = playbackState.value.activeItem?.id
                )
                _snackbarMessage.value = "Caching \"${item.title}\" to Vault"
            }
        }
    }

    fun cancelOfflineDownload(mediaId: String) {
        repository.cancelDownload(mediaId)
        _snackbarMessage.value = "Download cancelled"
    }

    fun trimVaultToBudget() {
        viewModelScope.launch {
            val evicted = repository.trimVaultToBudget(
                limitMb = settings.value.vaultLimitMb,
                protectedMediaId = playbackState.value.activeItem?.id
            )
            _snackbarMessage.value = if (evicted > 0) {
                "Trimmed $evicted older cached item(s)"
            } else {
                "Vault is already within ${settings.value.vaultLimitMb} MB budget"
            }
        }
    }

    fun clearStreamCacheOnly() {
        viewModelScope.launch {
            repository.clearStreamCacheOnly()
            _snackbarMessage.value = "Streaming chunk cache cleared"
        }
    }

    fun purgeVault() {
        viewModelScope.launch {
            repository.purgeVault()
            _snackbarMessage.value = "Offline vault cleared"
        }
    }

    fun importLocalUri(uri: Uri) {
        viewModelScope.launch {
            val imported = repository.importLocalMedia(uri)
            if (imported != null) {
                _snackbarMessage.value = "Imported \"${imported.title}\" for offline playback"
                playItem(imported, listOf(imported))
            } else {
                _snackbarMessage.value = "Could not import selected media"
            }
        }
    }

    fun addDirectStream(title: String, creator: String, url: String, isAudio: Boolean) {
        viewModelScope.launch {
            val res = repository.addDirectStream(title, creator, url, isAudio)
            res.onSuccess { item ->
                _snackbarMessage.value = "Added \"${item.title}\" to Feed"
                playItem(item)
            }.onFailure { err ->
                _snackbarMessage.value = err.message ?: "Invalid stream URL"
            }
        }
    }

    fun deleteCustomItem(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.deleteCustomItem(item)
            _snackbarMessage.value = "Removed \"${item.title}\""
        }
    }

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            _snackbarMessage.value = "Created deck \"$name\""
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            _snackbarMessage.value = "Deck removed"
        }
    }

    fun addItemToPlaylist(playlistId: Long, mediaId: String) {
        viewModelScope.launch {
            repository.addItemToPlaylist(playlistId, mediaId)
            _snackbarMessage.value = "Added to deck"
        }
    }

    fun removeItemFromPlaylist(playlistId: Long, mediaId: String) {
        viewModelScope.launch {
            repository.removeItemFromPlaylist(playlistId, mediaId)
        }
    }

    fun setBackgroundAudio(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setBackgroundAudio(enabled) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setAutoPlayNext(enabled) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch {
            repository.settingsStore.setDefaultSpeed(speed)
            playerController.setPlaybackSpeed(speed)
        }
    }

    fun setSkipInterval(seconds: Int) {
        viewModelScope.launch { repository.settingsStore.setSkipInterval(seconds) }
    }

    fun setPreferAudioDeck(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setPreferAudioDeck(enabled) }
    }

    fun setVaultLimitMb(limitMb: Int) {
        viewModelScope.launch { repository.settingsStore.setVaultLimitMb(limitMb) }
    }

    fun setAutoPruneCache(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setAutoPruneCache(enabled) }
    }

    fun setSkipSilence(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.setSkipSilence(enabled) }
    }

    class Factory(
        private val repository: MediaRepository,
        private val playerController: KinetikPlayerController
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return KinetikViewModel(repository, playerController) as T
        }
    }
}
