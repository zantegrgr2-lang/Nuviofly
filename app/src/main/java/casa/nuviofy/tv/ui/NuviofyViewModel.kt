package casa.nuviofy.tv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import casa.nuviofy.tv.data.AddonAndPlaylistClient
import casa.nuviofy.tv.data.AddonSource
import casa.nuviofy.tv.data.AppSettings
import casa.nuviofy.tv.data.AssetCatalogRepository
import casa.nuviofy.tv.data.LiveChannel
import casa.nuviofy.tv.data.M3uPlaylist
import casa.nuviofy.tv.data.MediaCollection
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.data.MediaType
import casa.nuviofy.tv.data.PlaybackTarget
import casa.nuviofy.tv.data.StreamCandidate
import casa.nuviofy.tv.data.UserPrefsStore
import casa.nuviofy.tv.data.UserRating
import casa.nuviofy.tv.data.WatchProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NuviofyUiState(
    val isLoading: Boolean = true,
    val catalog: List<MediaItem> = emptyList(),
    val collections: List<MediaCollection> = emptyList(),
    val recommendedAddons: List<AddonSource> = emptyList(),
    val installedAddons: List<AddonSource> = emptyList(),
    val m3uPlaylists: List<M3uPlaylist> = emptyList(),
    val liveChannels: List<LiveChannel> = emptyList(),
    val isLoadingLive: Boolean = false,
    val liveError: String? = null,
    val selectedChannelGroup: String = "All",
    val savedIds: Set<Int> = emptySet(),
    val seenIds: Set<Int> = emptySet(),
    val skippedIds: Set<Int> = emptySet(),
    val ratings: Map<Int, UserRating> = emptyMap(),
    val watchProgress: Map<Int, WatchProgress> = emptyMap(),
    val searchQuery: String = "",
    val searchTypeFilter: MediaType? = null,
    val activeCollectionId: String? = null,
    val settings: AppSettings = AppSettings(),
    val activePlayback: PlaybackTarget? = null,
    val pendingStreamChoices: List<StreamCandidate> = emptyList(),
    val resolvingStreamForChannel: LiveChannel? = null,
    val statusBanner: String? = null
) {
    val heroItems: List<MediaItem>
        get() = catalog.sortedByDescending { it.compositeScore }.take(6)

    val topTenItems: List<MediaItem>
        get() = catalog.sortedByDescending { it.compositeScore }.take(10)

    val continueWatchingItems: List<Pair<MediaItem, WatchProgress>>
        get() = watchProgress.values
            .sortedByDescending { it.updatedAt }
            .mapNotNull { prog -> catalog.firstOrNull { it.id == prog.mediaId }?.let { it to prog } }

    val discoverQueue: List<MediaItem>
        get() {
            val excluded = seenIds + skippedIds + savedIds
            val likedGenres = ratings.filter { it.value == UserRating.LOVE || it.value == UserRating.LIKE }
                .keys
                .flatMap { id -> catalog.firstOrNull { it.id == id }?.genres.orEmpty() }
                .groupingBy { it }
                .eachCount()
            return catalog
                .filterNot { it.id in excluded }
                .sortedByDescending { item ->
                    val genreBoost = item.genres.sumOf { (likedGenres[it] ?: 0) * 6 }
                    item.compositeScore + genreBoost
                }
        }

    val savedItems: List<MediaItem>
        get() = catalog.filter { it.id in savedIds }

    val seenItems: List<MediaItem>
        get() = catalog.filter { it.id in seenIds }

    val filteredSearchResults: List<MediaItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return catalog.filter { item ->
                val matchesType = searchTypeFilter == null || item.type == searchTypeFilter
                val matchesQuery = q.isEmpty() ||
                    item.title.lowercase().contains(q) ||
                    item.genres.any { it.lowercase().contains(q) } ||
                    item.cast.any { it.name.lowercase().contains(q) } ||
                    item.year.contains(q) ||
                    item.synopsis.lowercase().contains(q)
                matchesType && matchesQuery
            }
        }

    val channelGroups: List<String>
        get() = listOf("All") + liveChannels.map { it.group }.distinct().sorted()

    val filteredChannels: List<LiveChannel>
        get() = if (selectedChannelGroup == "All") liveChannels
        else liveChannels.filter { it.group == selectedChannelGroup }
}

class NuviofyViewModel(application: Application) : AndroidViewModel(application) {
    private val catalogRepo = AssetCatalogRepository(application)
    private val prefsStore = UserPrefsStore(application)
    private val networkClient = AddonAndPlaylistClient()

    private val _uiState = MutableStateFlow(NuviofyUiState())
    val uiState: StateFlow<NuviofyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val bundle = catalogRepo.loadCatalog()
            // Seed realistic initial Continue Watching if empty on first launch so the shelf feels alive.
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    catalog = bundle.items,
                    collections = bundle.collections,
                    recommendedAddons = bundle.recommendedAddons
                )
            }
        }
        viewModelScope.launch {
            prefsStore.userData.collect { data ->
                val seededProgress = if (data.watchProgress.isEmpty()) {
                    mapOf(
                        0 to WatchProgress(0, 19 * 60_000L, 56 * 60_000L, "S1 · E1 The End"),
                        12 to WatchProgress(12, 62 * 60_000L, 141 * 60_000L, null),
                        21 to WatchProgress(21, 14 * 60_000L, 42 * 60_000L, "S1 · E1 Pilot")
                    )
                } else {
                    data.watchProgress
                }
                _uiState.update { current ->
                    current.copy(
                        savedIds = data.savedIds,
                        seenIds = data.seenIds,
                        skippedIds = data.skippedIds,
                        ratings = data.ratings,
                        watchProgress = seededProgress,
                        installedAddons = data.installedAddons,
                        m3uPlaylists = data.m3uPlaylists,
                        settings = data.settings
                    )
                }
            }
        }
    }

    fun getItem(id: Int): MediaItem? = _uiState.value.catalog.firstOrNull { it.id == id }

    fun getCollection(id: String): MediaCollection? = _uiState.value.collections.firstOrNull { it.id == id }

    fun toggleSaved(mediaId: Int) {
        val st = _uiState.value
        val nextSaved = if (mediaId in st.savedIds) st.savedIds - mediaId else st.savedIds + mediaId
        val nextSkipped = st.skippedIds - mediaId
        _uiState.update { it.copy(savedIds = nextSaved, skippedIds = nextSkipped) }
        viewModelScope.launch { prefsStore.saveSet(nextSaved, st.seenIds, nextSkipped) }
    }

    fun markSeen(mediaId: Int) {
        val st = _uiState.value
        val nextSeen = if (mediaId in st.seenIds) st.seenIds - mediaId else st.seenIds + mediaId
        val nextSkipped = st.skippedIds - mediaId
        _uiState.update { it.copy(seenIds = nextSeen, skippedIds = nextSkipped) }
        viewModelScope.launch { prefsStore.saveSet(st.savedIds, nextSeen, nextSkipped) }
    }

    fun skipInDiscover(mediaId: Int) {
        val st = _uiState.value
        val nextSkipped = st.skippedIds + mediaId
        _uiState.update { it.copy(skippedIds = nextSkipped) }
        viewModelScope.launch { prefsStore.saveSet(st.savedIds, st.seenIds, nextSkipped) }
    }

    fun resetDiscoverQueue() {
        val st = _uiState.value
        _uiState.update { it.copy(skippedIds = emptySet(), statusBanner = "Discover queue reset") }
        viewModelScope.launch { prefsStore.saveSet(st.savedIds, st.seenIds, emptySet()) }
    }

    fun setRating(mediaId: Int, rating: UserRating) {
        val st = _uiState.value
        val current = st.ratings[mediaId]
        val nextRating = if (current == rating) UserRating.NONE else rating
        val nextMap = st.ratings.toMutableMap().apply {
            if (nextRating == UserRating.NONE) remove(mediaId) else put(mediaId, nextRating)
        }
        _uiState.update { it.copy(ratings = nextMap) }
        viewModelScope.launch { prefsStore.saveRatings(nextMap) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSearchTypeFilter(type: MediaType?) {
        _uiState.update { it.copy(searchTypeFilter = type) }
    }

    fun selectChannelGroup(group: String) {
        _uiState.update { it.copy(selectedChannelGroup = group) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    fun dismissStreamPicker() {
        _uiState.update { it.copy(pendingStreamChoices = emptyList(), resolvingStreamForChannel = null) }
    }

    fun installRecommendedOrCustomAddon(addon: AddonSource) {
        val st = _uiState.value
        val already = st.installedAddons.any { it.manifestUrl.equals(addon.manifestUrl, ignoreCase = true) }
        val nextAddons = if (already) st.installedAddons else st.installedAddons + addon
        _uiState.update {
            it.copy(
                installedAddons = nextAddons,
                isLoadingLive = true,
                liveError = null,
                statusBanner = "Loading channels from ${addon.name}…"
            )
        }
        viewModelScope.launch {
            prefsStore.saveAddons(nextAddons)
            val result = networkClient.fetchAddonChannels(addon)
            result.onSuccess { channels ->
                _uiState.update { current ->
                    val merged = (current.liveChannels.filterNot { ch ->
                        ch.id.startsWith("${addon.name}:")
                    } + channels)
                    current.copy(
                        liveChannels = merged,
                        isLoadingLive = false,
                        liveError = if (channels.isEmpty()) "No TV channels returned by ${addon.name}" else null,
                        statusBanner = if (channels.isNotEmpty()) {
                            "Loaded ${channels.size} channels from ${addon.name}"
                        } else {
                            "${addon.name} returned 0 channels"
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingLive = false,
                        liveError = "Could not reach ${addon.name}: ${err.message ?: "Network error"}",
                        statusBanner = "Failed to connect to ${addon.name}"
                    )
                }
            }
        }
    }

    fun removeAddon(manifestUrl: String) {
        val st = _uiState.value
        val removed = st.installedAddons.firstOrNull { it.manifestUrl == manifestUrl }
        val nextAddons = st.installedAddons.filterNot { it.manifestUrl == manifestUrl }
        val nextChannels = if (removed != null) {
            st.liveChannels.filterNot { it.id.startsWith("${removed.name}:") }
        } else st.liveChannels
        _uiState.update { it.copy(installedAddons = nextAddons, liveChannels = nextChannels) }
        viewModelScope.launch { prefsStore.saveAddons(nextAddons) }
    }

    fun addM3uPlaylist(name: String, url: String) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            _uiState.update { it.copy(liveError = "Enter a valid http:// or https:// M3U playlist URL") }
            return
        }
        val cleanName = name.trim().ifEmpty { "M3U Playlist" }
        val playlist = M3uPlaylist(cleanName, cleanUrl)
        val next = _uiState.value.m3uPlaylists + playlist
        _uiState.update { it.copy(m3uPlaylists = next, isLoadingLive = true, liveError = null) }
        viewModelScope.launch {
            prefsStore.savePlaylists(next)
            networkClient.fetchM3uPlaylist(playlist).onSuccess { channels ->
                _uiState.update { current ->
                    current.copy(
                        liveChannels = current.liveChannels + channels,
                        isLoadingLive = false,
                        statusBanner = "Imported ${channels.size} channels from $cleanName"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingLive = false,
                        liveError = "Playlist error: ${err.message ?: "Could not load M3U"}"
                    )
                }
            }
        }
    }

    fun removePlaylist(url: String) {
        val st = _uiState.value
        val removed = st.m3uPlaylists.firstOrNull { it.url == url }
        val next = st.m3uPlaylists.filterNot { it.url == url }
        val nextChannels = if (removed != null) {
            st.liveChannels.filterNot { it.sourceName == removed.name }
        } else st.liveChannels
        _uiState.update { it.copy(m3uPlaylists = next, liveChannels = nextChannels) }
        viewModelScope.launch { prefsStore.savePlaylists(next) }
    }

    fun refreshAllLiveSources() {
        val st = _uiState.value
        if (st.installedAddons.isEmpty() && st.m3uPlaylists.isEmpty()) {
            _uiState.update { it.copy(statusBanner = "Install a Live TV add-on or M3U playlist first") }
            return
        }
        _uiState.update { it.copy(isLoadingLive = true, liveError = null) }
        viewModelScope.launch {
            val collected = mutableListOf<LiveChannel>()
            st.installedAddons.forEach { addon ->
                networkClient.fetchAddonChannels(addon).getOrNull()?.let { collected.addAll(it) }
            }
            st.m3uPlaylists.forEach { pl ->
                networkClient.fetchM3uPlaylist(pl).getOrNull()?.let { collected.addAll(it) }
            }
            _uiState.update {
                it.copy(
                    liveChannels = collected,
                    isLoadingLive = false,
                    liveError = if (collected.isEmpty()) "No channels responded right now." else null,
                    statusBanner = "Guide updated (${collected.size} channels)"
                )
            }
        }
    }

    fun openLiveChannel(channel: LiveChannel) {
        _uiState.update { it.copy(resolvingStreamForChannel = channel, isLoadingLive = true) }
        viewModelScope.launch {
            val res = networkClient.resolveAddonChannelStreams(channel)
            res.onSuccess { streams ->
                when {
                    streams.isEmpty() -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLive = false,
                                resolvingStreamForChannel = null,
                                statusBanner = "No playable streams found for ${channel.name}"
                            )
                        }
                    }
                    streams.size == 1 -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLive = false,
                                resolvingStreamForChannel = null,
                                activePlayback = PlaybackTarget(
                                    title = channel.name,
                                    subtitle = channel.group,
                                    url = streams.first().url,
                                    isLive = true
                                )
                            )
                        }
                    }
                    else -> {
                        _uiState.update {
                            it.copy(
                                isLoadingLive = false,
                                pendingStreamChoices = streams
                            )
                        }
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingLive = false,
                        resolvingStreamForChannel = null,
                        statusBanner = "Stream lookup failed: ${err.message ?: "error"}"
                    )
                }
            }
        }
    }

    fun playStreamCandidate(candidate: StreamCandidate) {
        val ch = _uiState.value.resolvingStreamForChannel
        _uiState.update {
            it.copy(
                pendingStreamChoices = emptyList(),
                resolvingStreamForChannel = null,
                activePlayback = PlaybackTarget(
                    title = ch?.name ?: candidate.title,
                    subtitle = "${candidate.quality} • ${candidate.provider}",
                    url = candidate.url,
                    isLive = true
                )
            )
        }
    }

    fun playMediaWithUrl(item: MediaItem, url: String, episodeLabel: String? = null) {
        val resumeMs = _uiState.value.watchProgress[item.id]?.positionMs ?: 0L
        _uiState.update {
            it.copy(
                activePlayback = PlaybackTarget(
                    title = item.title,
                    subtitle = episodeLabel ?: "${item.year} • ${item.runtime}",
                    url = url.trim(),
                    isLive = false,
                    mediaId = item.id,
                    artworkAsset = item.artAsset,
                    resumePositionMs = resumeMs
                )
            )
        }
    }

    fun closePlayer(savedPositionMs: Long, durationMs: Long) {
        val target = _uiState.value.activePlayback
        _uiState.update { it.copy(activePlayback = null) }
        if (target != null && target.mediaId != null && durationMs > 0L) {
            val nextProgress = _uiState.value.watchProgress.toMutableMap().apply {
                put(
                    target.mediaId,
                    WatchProgress(
                        mediaId = target.mediaId,
                        positionMs = savedPositionMs.coerceAtLeast(0L),
                        durationMs = durationMs,
                        episodeLabel = target.subtitle.takeIf { it.startsWith("S") }
                    )
                )
            }
            _uiState.update { it.copy(watchProgress = nextProgress) }
            viewModelScope.launch { prefsStore.saveProgress(nextProgress) }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch { prefsStore.saveSettings(next) }
    }
}
