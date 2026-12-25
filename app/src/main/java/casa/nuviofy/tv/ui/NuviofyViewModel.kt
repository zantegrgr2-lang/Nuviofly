package casa.nuviofy.tv.ui

import androidx.lifecycle.ViewModel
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
import casa.nuviofy.tv.data.NuvioAuthClient
import casa.nuviofy.tv.data.NuvioAuthStatus
import casa.nuviofy.tv.data.NuvioSession
import casa.nuviofy.tv.data.NuvioTvPairingSession
import casa.nuviofy.tv.data.PersistedUserData
import casa.nuviofy.tv.data.PlaybackTarget
import casa.nuviofy.tv.data.StreamCandidate
import casa.nuviofy.tv.data.StremioCatalogSection
import casa.nuviofy.tv.data.StremioManifest
import casa.nuviofy.tv.data.StremioMetaDetail
import casa.nuviofy.tv.data.StremioMetaPreview
import casa.nuviofy.tv.data.StremioSubtitle
import casa.nuviofy.tv.data.SubtitleLanguages
import casa.nuviofy.tv.data.UserPrefsStore
import casa.nuviofy.tv.data.UserRating
import casa.nuviofy.tv.data.WatchProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NuviofyUiState(
    val isLoading: Boolean = true,
    val catalog: List<MediaItem> = emptyList(),
    val collections: List<MediaCollection> = emptyList(),
    val recommendedAddons: List<AddonSource> = emptyList(),
    val installedAddons: List<AddonSource> = emptyList(),
    val installedManifests: Map<String, StremioManifest> = emptyMap(),
    val stremioCatalogs: List<StremioCatalogSection> = emptyList(),
    val stremioSearchResults: List<StremioMetaPreview> = emptyList(),
    val isLoadingStremioAddons: Boolean = false,
    val stremioAddonError: String? = null,
    val activeStremioMeta: StremioMetaDetail? = null,
    val isLoadingStremioMeta: Boolean = false,
    val resolvedStreams: List<StreamCandidate> = emptyList(),
    val resolvedSubtitles: List<StremioSubtitle> = emptyList(),
    val isResolvingStreams: Boolean = false,
    val streamLookupMessage: String? = null,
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
    val statusBanner: String? = null,
    val nuvioSession: NuvioSession? = null,
    val nuvioAuthStatus: NuvioAuthStatus = NuvioAuthStatus.SignedOut,
    val tvPairingSession: NuvioTvPairingSession? = null,
    val isPollingTvPairing: Boolean = false
) {
    val recommendedStremioDirectory: List<AddonSource>
        get() = listOf(
            AddonSource(
                name = "Cinemeta",
                manifestUrl = AddonAndPlaylistClient.CINEMETA_MANIFEST_URL,
                descriptionEn = "Official Stremio movie & series catalogs, metadata, and episode guides",
                isRecommended = true
            ),
            AddonSource(
                name = "OpenSubtitles v3",
                manifestUrl = AddonAndPlaylistClient.OPENSUBTITLES_V3_MANIFEST_URL,
                descriptionEn = "Multi-language external subtitles for films and series via Stremio protocol",
                isRecommended = true
            )
        ) + recommendedAddons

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

class NuviofyViewModel(
    private val catalogRepo: AssetCatalogRepository,
    private val prefsStore: UserPrefsStore,
    private val networkClient: AddonAndPlaylistClient,
    private val nuvioAuthClient: NuvioAuthClient = NuvioAuthClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(NuviofyUiState())
    val uiState: StateFlow<NuviofyUiState> = _uiState.asStateFlow()

    private var hydratedAddonUrls: Set<String> = emptySet()
    private var tvPairingJob: Job? = null

    init {
        viewModelScope.launch {
            val bundle = catalogRepo.loadCatalog()
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    catalog = bundle.items,
                    collections = bundle.collections,
                    recommendedAddons = bundle.recommendedAddons
                )
            }
        }
        loadLocalUserData()
    }

    private fun loadLocalUserData() {
        viewModelScope.launch {
            val localData = runCatching { prefsStore.userData.first() }.getOrDefault(PersistedUserData())
            val seededProgress = if (localData.watchProgress.isEmpty()) {
                mapOf(
                    0 to WatchProgress(0, 19 * 60_000L, 56 * 60_000L, "S1 · E1 The End"),
                    12 to WatchProgress(12, 62 * 60_000L, 141 * 60_000L, null),
                    21 to WatchProgress(21, 14 * 60_000L, 42 * 60_000L, "S1 · E1 Pilot")
                )
            } else {
                localData.watchProgress
            }
            val restoredSession = localData.nuvioSession?.takeIf { it.isSignedIn }

            _uiState.update { current ->
                current.copy(
                    savedIds = localData.savedIds,
                    seenIds = localData.seenIds,
                    skippedIds = localData.skippedIds,
                    ratings = localData.ratings,
                    watchProgress = seededProgress,
                    installedAddons = localData.installedAddons,
                    m3uPlaylists = localData.m3uPlaylists,
                    settings = localData.settings,
                    nuvioSession = restoredSession,
                    nuvioAuthStatus = restoredSession?.let { NuvioAuthStatus.SignedIn(it) }
                        ?: NuvioAuthStatus.SignedOut
                )
            }
            if (localData.installedAddons.isNotEmpty()) {
                hydrateInstalledStremioAddons(localData.installedAddons)
            }
            if (restoredSession != null && restoredSession.refreshToken.isNotBlank() &&
                restoredSession.expiresAtMs > 0L &&
                restoredSession.expiresAtMs - System.currentTimeMillis() < 300_000L
            ) {
                nuvioAuthClient.refreshSession(restoredSession).onSuccess { refreshed ->
                    prefsStore.saveNuvioSession(refreshed)
                    _uiState.update {
                        it.copy(
                            nuvioSession = refreshed,
                            nuvioAuthStatus = NuvioAuthStatus.SignedIn(refreshed)
                        )
                    }
                }
            }
        }
    }

    fun signInNuvioEmail(serverUrl: String, apiKey: String, email: String, password: String) {
        cancelTvPairing()
        _uiState.update { it.copy(nuvioAuthStatus = NuvioAuthStatus.Loading) }
        viewModelScope.launch {
            nuvioAuthClient.signInWithPassword(serverUrl, apiKey, email, password)
                .onSuccess { session ->
                    prefsStore.saveNuvioSession(session)
                    _uiState.update {
                        it.copy(
                            nuvioSession = session,
                            nuvioAuthStatus = NuvioAuthStatus.SignedIn(session),
                            statusBanner = "Signed in as ${session.displayName}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(nuvioAuthStatus = NuvioAuthStatus.Error(err.message ?: "Nuvio login failed"))
                    }
                }
        }
    }

    fun signUpNuvioEmail(
        serverUrl: String,
        apiKey: String,
        email: String,
        password: String,
        displayName: String
    ) {
        cancelTvPairing()
        _uiState.update { it.copy(nuvioAuthStatus = NuvioAuthStatus.Loading) }
        viewModelScope.launch {
            nuvioAuthClient.signUpWithPassword(serverUrl, apiKey, email, password, displayName)
                .onSuccess { session ->
                    prefsStore.saveNuvioSession(session)
                    _uiState.update {
                        it.copy(
                            nuvioSession = session,
                            nuvioAuthStatus = NuvioAuthStatus.SignedIn(session),
                            statusBanner = "Welcome to Nuvio TV, ${session.displayName}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(nuvioAuthStatus = NuvioAuthStatus.Error(err.message ?: "Could not create account"))
                    }
                }
        }
    }

    fun signInNuvioToken(serverUrl: String, apiKey: String, accessToken: String) {
        cancelTvPairing()
        _uiState.update { it.copy(nuvioAuthStatus = NuvioAuthStatus.Loading) }
        viewModelScope.launch {
            nuvioAuthClient.signInWithToken(serverUrl, apiKey, accessToken)
                .onSuccess { session ->
                    prefsStore.saveNuvioSession(session)
                    _uiState.update {
                        it.copy(
                            nuvioSession = session,
                            nuvioAuthStatus = NuvioAuthStatus.SignedIn(session),
                            statusBanner = "Nuvio TV token verified for ${session.displayName}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(nuvioAuthStatus = NuvioAuthStatus.Error(err.message ?: "Invalid Nuvio TV token"))
                    }
                }
        }
    }

    fun startTvPairing(serverUrl: String, apiKey: String) {
        cancelTvPairing()
        _uiState.update { it.copy(nuvioAuthStatus = NuvioAuthStatus.Loading) }
        tvPairingJob = viewModelScope.launch {
            val startRes = nuvioAuthClient.startTvPairing(serverUrl, apiKey)
            startRes.onFailure { err ->
                _uiState.update {
                    it.copy(
                        nuvioAuthStatus = NuvioAuthStatus.Error(err.message ?: "Could not start TV pairing"),
                        tvPairingSession = null,
                        isPollingTvPairing = false
                    )
                }
                return@launch
            }
            val pairing = startRes.getOrThrow()
            _uiState.update {
                it.copy(
                    nuvioAuthStatus = NuvioAuthStatus.SignedOut,
                    tvPairingSession = pairing,
                    isPollingTvPairing = true
                )
            }
            val deadlineMs = System.currentTimeMillis() + (pairing.expiresInSec * 1000L)
            var consecutiveErrors = 0
            while (isActive && System.currentTimeMillis() < deadlineMs) {
                delay(3000L)
                val pollRes = nuvioAuthClient.pollTvPairing(serverUrl, apiKey, pairing.deviceCode)
                val paired = pollRes.getOrNull()
                if (paired != null) {
                    prefsStore.saveNuvioSession(paired)
                    _uiState.update {
                        it.copy(
                            nuvioSession = paired,
                            nuvioAuthStatus = NuvioAuthStatus.SignedIn(paired),
                            tvPairingSession = null,
                            isPollingTvPairing = false,
                            statusBanner = "TV paired with ${paired.displayName}"
                        )
                    }
                    return@launch
                }
                val err = pollRes.exceptionOrNull()
                if (err != null) {
                    consecutiveErrors += 1
                    val msg = err.message.orEmpty()
                    val isTerminal = msg.contains("HTTP 400") || msg.contains("HTTP 401") ||
                        msg.contains("HTTP 403") || msg.contains("HTTP 404") ||
                        msg.contains("expired", ignoreCase = true) ||
                        msg.contains("unauthorized", ignoreCase = true)
                    if (isTerminal || consecutiveErrors >= 3) {
                        _uiState.update {
                            it.copy(
                                nuvioAuthStatus = NuvioAuthStatus.Error(msg.ifBlank { "Pairing stopped" }),
                                tvPairingSession = null,
                                isPollingTvPairing = false
                            )
                        }
                        return@launch
                    }
                } else {
                    consecutiveErrors = 0
                }
            }
            _uiState.update {
                it.copy(
                    tvPairingSession = null,
                    isPollingTvPairing = false,
                    nuvioAuthStatus = NuvioAuthStatus.Error("TV pairing code expired — generate a new code.")
                )
            }
        }
    }

    fun cancelTvPairing() {
        tvPairingJob?.cancel()
        tvPairingJob = null
        _uiState.update { it.copy(tvPairingSession = null, isPollingTvPairing = false) }
    }

    fun refreshNuvioSession() {
        val current = _uiState.value.nuvioSession ?: return
        _uiState.update { it.copy(nuvioAuthStatus = NuvioAuthStatus.Loading) }
        viewModelScope.launch {
            nuvioAuthClient.refreshSession(current)
                .onSuccess { refreshed ->
                    prefsStore.saveNuvioSession(refreshed)
                    _uiState.update {
                        it.copy(
                            nuvioSession = refreshed,
                            nuvioAuthStatus = NuvioAuthStatus.SignedIn(refreshed),
                            statusBanner = "Nuvio TV session refreshed"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            nuvioAuthStatus = NuvioAuthStatus.Error(err.message ?: "Session refresh failed")
                        )
                    }
                }
        }
    }

    fun signOutNuvio() {
        cancelTvPairing()
        val current = _uiState.value.nuvioSession
        viewModelScope.launch {
            if (current != null) {
                nuvioAuthClient.signOut(current)
            }
            prefsStore.saveNuvioSession(null)
            _uiState.update {
                it.copy(
                    nuvioSession = null,
                    nuvioAuthStatus = NuvioAuthStatus.SignedOut,
                    statusBanner = "Signed out of Nuvio TV"
                )
            }
        }
    }

    fun clearNuvioAuthError() {
        val cur = _uiState.value.nuvioSession
        _uiState.update {
            it.copy(
                nuvioAuthStatus = if (cur != null && cur.isSignedIn) {
                    NuvioAuthStatus.SignedIn(cur)
                } else {
                    NuvioAuthStatus.SignedOut
                }
            )
        }
    }

    override fun onCleared() {
        tvPairingJob?.cancel()
        super.onCleared()
    }

    private fun hydrateInstalledStremioAddons(addons: List<AddonSource>) {
        val urls = addons.map { networkClient.normalizeManifestUrl(it.manifestUrl) }.toSet()
        if (urls == hydratedAddonUrls) return
        hydratedAddonUrls = urls

        viewModelScope.launch {
            if (addons.isEmpty()) {
                _uiState.update { it.copy(installedManifests = emptyMap(), stremioCatalogs = emptyList()) }
                return@launch
            }
            val fetchedManifests = coroutineScope {
                addons.map { addon ->
                    async {
                        val normUrl = networkClient.normalizeManifestUrl(addon.manifestUrl)
                        val existing = _uiState.value.installedManifests[normUrl]
                        val manifest = existing ?: networkClient.fetchManifest(normUrl).getOrNull()
                        manifest?.let { normUrl to it }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            _uiState.update { it.copy(installedManifests = fetchedManifests) }
            loadVodCatalogsFromManifests(fetchedManifests.values.toList())
        }
    }

    private suspend fun loadVodCatalogsFromManifests(manifests: List<StremioManifest>) {
        val vodCatalogPairs = manifests.flatMap { manifest ->
            manifest.catalogs
                .filter { !it.type.equals("tv", true) && !it.type.equals("channel", true) }
                .take(2)
                .map { cat -> manifest to cat }
        }
        if (vodCatalogPairs.isEmpty()) {
            _uiState.update { it.copy(stremioCatalogs = emptyList(), isLoadingStremioAddons = false) }
            return
        }
        _uiState.update { it.copy(isLoadingStremioAddons = true) }
        val sections = coroutineScope {
            vodCatalogPairs.map { (manifest, cat) ->
                async {
                    val items = networkClient.fetchVodCatalog(manifest, cat).getOrDefault(emptyList())
                    if (items.isEmpty()) null
                    else StremioCatalogSection(
                        key = "${manifest.id}_${cat.type}_${cat.id}",
                        title = "${cat.name} • ${manifest.name}",
                        type = cat.type,
                        addonName = manifest.name,
                        manifestUrl = manifest.manifestUrl,
                        items = items
                    )
                }
            }.awaitAll().filterNotNull()
        }
        _uiState.update { it.copy(stremioCatalogs = sections, isLoadingStremioAddons = false) }
    }

    fun installStremioAddonByUrl(rawUrl: String) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(stremioAddonError = "Paste a Stremio manifest.json or stremio:// URL") }
            return
        }
        _uiState.update {
            it.copy(
                isLoadingStremioAddons = true,
                stremioAddonError = null,
                statusBanner = "Validating Stremio add-on manifest…"
            )
        }
        viewModelScope.launch {
            val manifestResult = networkClient.fetchManifest(trimmed)
            manifestResult.onSuccess { manifest ->
                val addonSource = AddonSource(
                    name = manifest.name,
                    manifestUrl = manifest.manifestUrl,
                    descriptionEn = manifest.description.ifBlank {
                        "Stremio v${manifest.version} • ${manifest.capabilityLabels.joinToString(", ")}"
                    },
                    isRecommended = false
                )
                val st = _uiState.value
                val nextAddons = if (st.installedAddons.any {
                        networkClient.normalizeManifestUrl(it.manifestUrl) == manifest.manifestUrl
                    }
                ) {
                    st.installedAddons
                } else {
                    st.installedAddons + addonSource
                }
                val nextManifests = st.installedManifests + (manifest.manifestUrl to manifest)
                hydratedAddonUrls = nextAddons.map { networkClient.normalizeManifestUrl(it.manifestUrl) }.toSet()

                _uiState.update {
                    it.copy(
                        installedAddons = nextAddons,
                        installedManifests = nextManifests,
                        isLoadingStremioAddons = false,
                        stremioAddonError = null,
                        statusBanner = "Installed ${manifest.name} (${manifest.capabilityLabels.joinToString(" · ")})"
                    )
                }
                prefsStore.saveAddons(nextAddons)

                // Load Live TV channels if the manifest includes tv/channel catalogs
                if (manifest.catalogs.any { it.type.equals("tv", true) || it.type.equals("channel", true) }) {
                    networkClient.fetchAddonChannels(addonSource).onSuccess { channels ->
                        if (channels.isNotEmpty()) {
                            _uiState.update { current ->
                                val merged = current.liveChannels.filterNot { ch ->
                                    ch.id.startsWith("${addonSource.name}:")
                                } + channels
                                current.copy(liveChannels = merged)
                            }
                        }
                    }
                }
                loadVodCatalogsFromManifests(nextManifests.values.toList())
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingStremioAddons = false,
                        stremioAddonError = "Could not load manifest: ${err.message ?: "Invalid Stremio add-on URL"}",
                        statusBanner = "Invalid Stremio add-on manifest"
                    )
                }
            }
        }
    }

    fun refreshStremioCatalogs() {
        viewModelScope.launch {
            val addons = _uiState.value.installedAddons
            if (addons.isEmpty()) {
                _uiState.update { it.copy(statusBanner = "Install a Stremio add-on first") }
                return@launch
            }
            _uiState.update { it.copy(isLoadingStremioAddons = true, stremioAddonError = null) }
            val refreshedManifests = coroutineScope {
                addons.map { addon ->
                    async {
                        val normUrl = networkClient.normalizeManifestUrl(addon.manifestUrl)
                        networkClient.fetchManifest(normUrl).getOrNull()?.let { normUrl to it }
                    }
                }.awaitAll().filterNotNull().toMap()
            }
            _uiState.update { it.copy(installedManifests = refreshedManifests) }
            loadVodCatalogsFromManifests(refreshedManifests.values.toList())
            _uiState.update { it.copy(statusBanner = "Stremio catalogs refreshed") }
        }
    }

    fun openStremioMeta(preview: StremioMetaPreview) {
        _uiState.update {
            it.copy(
                isLoadingStremioMeta = true,
                activeStremioMeta = StremioMetaDetail(
                    id = preview.id,
                    type = preview.type,
                    name = preview.name,
                    poster = preview.poster,
                    background = preview.background,
                    year = preview.year,
                    runtime = "",
                    imdbRating = preview.imdbRating,
                    genres = preview.genres,
                    cast = emptyList(),
                    director = null,
                    description = preview.description,
                    videos = emptyList(),
                    addonName = preview.addonName
                ),
                resolvedStreams = emptyList(),
                resolvedSubtitles = emptyList(),
                streamLookupMessage = null
            )
        }
        viewModelScope.launch {
            val manifests = _uiState.value.installedManifests.values.toList()
            networkClient.fetchMeta(manifests, preview.type, preview.id).onSuccess { detail ->
                _uiState.update { it.copy(activeStremioMeta = detail, isLoadingStremioMeta = false) }
            }.onFailure {
                _uiState.update { it.copy(isLoadingStremioMeta = false) }
            }
            if (!preview.type.equals("series", true)) {
                resolveStreamsForStremioId(preview.type, preview.id)
            }
        }
    }

    fun dismissStremioMeta() {
        _uiState.update {
            it.copy(
                activeStremioMeta = null,
                isLoadingStremioMeta = false,
                resolvedStreams = emptyList(),
                resolvedSubtitles = emptyList(),
                isResolvingStreams = false,
                streamLookupMessage = null
            )
        }
    }

    fun resolveStreamsForCatalogItem(item: MediaItem, season: Int? = null, episode: Int? = null) {
        val manifests = _uiState.value.installedManifests.values.toList()
        _uiState.update {
            it.copy(
                isResolvingStreams = true,
                resolvedStreams = emptyList(),
                resolvedSubtitles = emptyList(),
                streamLookupMessage = null
            )
        }
        viewModelScope.launch {
            val streamCapableCount = manifests.count { it.supportsResource("stream") }
            val subCapableCount = manifests.count { it.supportsResource("subtitles") }
            val stremioType = if (item.type == MediaType.SERIES) "series" else "movie"
            val baseId = networkClient.lookupStremioIdByTitle(manifests, item.title, item.type, item.year)
            if (baseId == null) {
                _uiState.update {
                    it.copy(
                        isResolvingStreams = false,
                        streamLookupMessage = if (streamCapableCount == 0) {
                            "No Stremio stream add-ons installed yet. Install one in Add-ons or paste a direct URL."
                        } else {
                            "Could not match \"${item.title}\" to an IMDb/Stremio ID."
                        }
                    )
                }
                return@launch
            }
            val queryId = if (item.type == MediaType.SERIES && season != null && episode != null) {
                "$baseId:$season:$episode"
            } else {
                baseId
            }
            val streamsDeferred = async { networkClient.resolveStreamsForItem(manifests, stremioType, queryId) }
            val subsDeferred = async { networkClient.resolveSubtitlesForItem(manifests, stremioType, queryId) }
            val streams = streamsDeferred.await()
            val rawSubs = subsDeferred.await()
            val prefs = _uiState.value.settings
            val subs = SubtitleLanguages.sortByPreference(
                subtitles = rawSubs,
                primaryName = prefs.preferredSubtitleLang,
                secondaryName = prefs.secondarySubtitleLang
            )
            _uiState.update {
                it.copy(
                    isResolvingStreams = false,
                    resolvedStreams = streams,
                    resolvedSubtitles = subs,
                    streamLookupMessage = when {
                        streamCapableCount == 0 ->
                            "No Stremio stream add-ons installed yet. Install one in Add-ons or enter a direct URL below."
                        streams.isEmpty() ->
                            "Matched $queryId, but $streamCapableCount installed stream add-on(s) returned 0 streams."
                        else ->
                            "Resolved ${streams.size} stream(s)" + if (subs.isNotEmpty()) " & ${subs.size} subtitle(s)" else if (subCapableCount > 0) "" else ""
                    }
                )
            }
        }
    }

    fun resolveStreamsForStremioId(type: String, stremioId: String) {
        val manifests = _uiState.value.installedManifests.values.toList()
        _uiState.update {
            it.copy(
                isResolvingStreams = true,
                resolvedStreams = emptyList(),
                resolvedSubtitles = emptyList(),
                streamLookupMessage = null
            )
        }
        viewModelScope.launch {
            val streamCapableCount = manifests.count { it.supportsResource("stream", type = type, mediaId = stremioId) }
            val streamsDeferred = async { networkClient.resolveStreamsForItem(manifests, type, stremioId) }
            val subsDeferred = async { networkClient.resolveSubtitlesForItem(manifests, type, stremioId) }
            val streams = streamsDeferred.await()
            val rawSubs = subsDeferred.await()
            val prefs = _uiState.value.settings
            val subs = SubtitleLanguages.sortByPreference(
                subtitles = rawSubs,
                primaryName = prefs.preferredSubtitleLang,
                secondaryName = prefs.secondarySubtitleLang
            )
            _uiState.update {
                it.copy(
                    isResolvingStreams = false,
                    resolvedStreams = streams,
                    resolvedSubtitles = subs,
                    streamLookupMessage = when {
                        streamCapableCount == 0 ->
                            "Install a Stremio stream add-on matching $type to resolve playable streams."
                        streams.isEmpty() ->
                            "No streams returned by installed Stremio add-ons for $stremioId."
                        else ->
                            "Resolved ${streams.size} stream(s)" + if (subs.isNotEmpty()) " & ${subs.size} subtitle(s)" else ""
                    }
                )
            }
        }
    }

    fun clearResolvedStreams() {
        _uiState.update {
            it.copy(
                resolvedStreams = emptyList(),
                resolvedSubtitles = emptyList(),
                isResolvingStreams = false,
                streamLookupMessage = null
            )
        }
    }

    fun playStremioStream(
        candidate: StreamCandidate,
        title: String,
        subtitleText: String,
        artworkUrl: String? = null,
        mediaId: Int? = null,
        selectedSubtitle: StremioSubtitle? = null
    ) {
        if (candidate.url.isBlank()) {
            _uiState.update { it.copy(statusBanner = "This Stremio stream requires an external browser link") }
            return
        }
        val st = _uiState.value
        val resumeMs = mediaId?.let { st.watchProgress[it]?.positionMs } ?: 0L
        _uiState.update {
            it.copy(
                activePlayback = PlaybackTarget(
                    title = title,
                    subtitle = subtitleText,
                    url = candidate.url.trim(),
                    isLive = false,
                    mediaId = mediaId,
                    artworkAsset = artworkUrl,
                    resumePositionMs = resumeMs,
                    subtitleUrl = selectedSubtitle?.url,
                    subtitleLang = selectedSubtitle?.lang,
                    subtitles = st.resolvedSubtitles,
                    preferredSubtitleLang = st.settings.preferredSubtitleLang,
                    secondarySubtitleLang = st.settings.secondarySubtitleLang,
                    preferredAudioLang = st.settings.preferredAudioLang
                )
            )
        }
    }

    fun searchStremioCatalogs(query: String) {
        val q = query.trim()
        if (q.length < 2) {
            _uiState.update { it.copy(stremioSearchResults = emptyList()) }
            return
        }
        viewModelScope.launch {
            val manifests = _uiState.value.installedManifests.values.toList()
            val searchable = manifests.flatMap { m ->
                m.catalogs.filter { it.supportsSearch && !it.type.equals("tv", true) && !it.type.equals("channel", true) }
                    .take(2)
                    .map { cat -> m to cat }
            }
            if (searchable.isEmpty()) {
                _uiState.update { it.copy(stremioSearchResults = emptyList()) }
                return@launch
            }
            val results = coroutineScope {
                searchable.map { (m, c) ->
                    async { networkClient.fetchVodCatalog(m, c, q).getOrDefault(emptyList()) }
                }.awaitAll().flatten().distinctBy { "${it.type}:${it.id}" }.take(24)
            }
            _uiState.update { it.copy(stremioSearchResults = results) }
        }
    }

    fun getItem(id: Int): MediaItem? = _uiState.value.catalog.firstOrNull { it.id == id }

    fun getCollection(id: String): MediaCollection? = _uiState.value.collections.firstOrNull { it.id == id }

    fun toggleSaved(mediaId: Int) {
        val st = _uiState.value
        val nextSaved = if (mediaId in st.savedIds) st.savedIds - mediaId else st.savedIds + mediaId
        val nextSkipped = st.skippedIds - mediaId
        _uiState.update { it.copy(savedIds = nextSaved, skippedIds = nextSkipped) }
        viewModelScope.launch {
            prefsStore.saveSet(nextSaved, st.seenIds, nextSkipped)
        }
    }

    fun markSeen(mediaId: Int) {
        val st = _uiState.value
        val nextSeen = if (mediaId in st.seenIds) st.seenIds - mediaId else st.seenIds + mediaId
        val nextSkipped = st.skippedIds - mediaId
        _uiState.update { it.copy(seenIds = nextSeen, skippedIds = nextSkipped) }
        viewModelScope.launch {
            prefsStore.saveSet(st.savedIds, nextSeen, nextSkipped)
        }
    }

    fun skipInDiscover(mediaId: Int) {
        val st = _uiState.value
        val nextSkipped = st.skippedIds + mediaId
        _uiState.update { it.copy(skippedIds = nextSkipped) }
        viewModelScope.launch {
            prefsStore.saveSet(st.savedIds, st.seenIds, nextSkipped)
        }
    }

    fun resetDiscoverQueue() {
        val st = _uiState.value
        _uiState.update { it.copy(skippedIds = emptySet(), statusBanner = "Discover queue reset") }
        viewModelScope.launch {
            prefsStore.saveSet(st.savedIds, st.seenIds, emptySet())
        }
    }

    fun setRating(mediaId: Int, rating: UserRating) {
        val st = _uiState.value
        val current = st.ratings[mediaId]
        val nextRating = if (current == rating) UserRating.NONE else rating
        val nextMap = st.ratings.toMutableMap().apply {
            if (nextRating == UserRating.NONE) remove(mediaId) else put(mediaId, nextRating)
        }
        _uiState.update { it.copy(ratings = nextMap) }
        viewModelScope.launch {
            prefsStore.saveRatings(nextMap)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchStremioCatalogs(query)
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
        val normUrl = networkClient.normalizeManifestUrl(addon.manifestUrl)
        val normalizedAddon = addon.copy(manifestUrl = normUrl)
        val st = _uiState.value
        val already = st.installedAddons.any {
            networkClient.normalizeManifestUrl(it.manifestUrl).equals(normUrl, ignoreCase = true)
        }
        val nextAddons = if (already) st.installedAddons else st.installedAddons + normalizedAddon
        _uiState.update {
            it.copy(
                installedAddons = nextAddons,
                isLoadingLive = true,
                liveError = null,
                statusBanner = "Loading ${normalizedAddon.name}…"
            )
        }
        viewModelScope.launch {
            prefsStore.saveAddons(nextAddons)
            hydrateInstalledStremioAddons(nextAddons)

            val result = networkClient.fetchAddonChannels(normalizedAddon)
            result.onSuccess { channels ->
                _uiState.update { current ->
                    val merged = (current.liveChannels.filterNot { ch ->
                        ch.id.startsWith("${normalizedAddon.name}:")
                    } + channels)
                    current.copy(
                        liveChannels = merged,
                        isLoadingLive = false,
                        liveError = null,
                        statusBanner = if (channels.isNotEmpty()) {
                            "Loaded ${channels.size} channels from ${normalizedAddon.name}"
                        } else {
                            "Installed Stremio add-on ${normalizedAddon.name}"
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingLive = false,
                        liveError = "Could not reach ${normalizedAddon.name}: ${err.message ?: "Network error"}",
                        statusBanner = "Failed to connect to ${normalizedAddon.name}"
                    )
                }
            }
        }
    }

    fun removeAddon(manifestUrl: String) {
        val normTarget = networkClient.normalizeManifestUrl(manifestUrl)
        val st = _uiState.value
        val removed = st.installedAddons.firstOrNull {
            it.manifestUrl == manifestUrl || networkClient.normalizeManifestUrl(it.manifestUrl) == normTarget
        }
        val nextAddons = st.installedAddons.filterNot {
            it.manifestUrl == manifestUrl || networkClient.normalizeManifestUrl(it.manifestUrl) == normTarget
        }
        val nextChannels = if (removed != null) {
            st.liveChannels.filterNot { it.id.startsWith("${removed.name}:") }
        } else st.liveChannels
        val nextManifests = st.installedManifests - normTarget
        val nextCatalogs = st.stremioCatalogs.filterNot { it.manifestUrl == normTarget }
        hydratedAddonUrls = nextAddons.map { networkClient.normalizeManifestUrl(it.manifestUrl) }.toSet()

        _uiState.update {
            it.copy(
                installedAddons = nextAddons,
                installedManifests = nextManifests,
                stremioCatalogs = nextCatalogs,
                liveChannels = nextChannels,
                statusBanner = removed?.let { r -> "Removed ${r.name}" }
            )
        }
        viewModelScope.launch {
            prefsStore.saveAddons(nextAddons)
        }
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
        viewModelScope.launch {
            prefsStore.savePlaylists(next)
        }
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
                        _uiState.update { current ->
                            current.copy(
                                isLoadingLive = false,
                                resolvingStreamForChannel = null,
                                activePlayback = PlaybackTarget(
                                    title = channel.name,
                                    subtitle = channel.group,
                                    url = streams.first().url,
                                    isLive = true,
                                    preferredSubtitleLang = current.settings.preferredSubtitleLang,
                                    secondarySubtitleLang = current.settings.secondarySubtitleLang,
                                    preferredAudioLang = current.settings.preferredAudioLang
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
        val st = _uiState.value
        val ch = st.resolvingStreamForChannel
        _uiState.update {
            it.copy(
                pendingStreamChoices = emptyList(),
                resolvingStreamForChannel = null,
                activePlayback = PlaybackTarget(
                    title = ch?.name ?: candidate.title,
                    subtitle = "${candidate.quality} • ${candidate.provider}",
                    url = candidate.url,
                    isLive = true,
                    preferredSubtitleLang = st.settings.preferredSubtitleLang,
                    secondarySubtitleLang = st.settings.secondarySubtitleLang,
                    preferredAudioLang = st.settings.preferredAudioLang
                )
            )
        }
    }

    fun playMediaWithUrl(
        item: MediaItem,
        url: String,
        episodeLabel: String? = null,
        subtitle: StremioSubtitle? = null
    ) {
        val st = _uiState.value
        val resumeMs = st.watchProgress[item.id]?.positionMs ?: 0L
        _uiState.update {
            it.copy(
                activePlayback = PlaybackTarget(
                    title = item.title,
                    subtitle = episodeLabel ?: "${item.year} • ${item.runtime}",
                    url = url.trim(),
                    isLive = false,
                    mediaId = item.id,
                    artworkAsset = item.artAsset,
                    resumePositionMs = resumeMs,
                    subtitleUrl = subtitle?.url,
                    subtitleLang = subtitle?.lang,
                    subtitles = st.resolvedSubtitles,
                    preferredSubtitleLang = st.settings.preferredSubtitleLang,
                    secondarySubtitleLang = st.settings.secondarySubtitleLang,
                    preferredAudioLang = st.settings.preferredAudioLang
                )
            )
        }
    }

    fun closePlayer(savedPositionMs: Long, durationMs: Long) {
        val target = _uiState.value.activePlayback
        _uiState.update { it.copy(activePlayback = null) }
        if (target != null && target.mediaId != null && durationMs > 0L) {
            val st = _uiState.value
            val updatedProg = WatchProgress(
                mediaId = target.mediaId,
                positionMs = savedPositionMs.coerceAtLeast(0L),
                durationMs = durationMs,
                episodeLabel = target.subtitle.takeIf { it.startsWith("S") }
            )
            val nextProgress = st.watchProgress.toMutableMap().apply {
                put(target.mediaId, updatedProg)
            }
            _uiState.update { it.copy(watchProgress = nextProgress) }
            viewModelScope.launch {
                prefsStore.saveProgress(nextProgress)
            }
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val st = _uiState.value
        val next = transform(st.settings)
        val reSortedSubs = if (
            st.resolvedSubtitles.isNotEmpty() &&
            (next.preferredSubtitleLang != st.settings.preferredSubtitleLang ||
                next.secondarySubtitleLang != st.settings.secondarySubtitleLang)
        ) {
            SubtitleLanguages.sortByPreference(
                st.resolvedSubtitles,
                next.preferredSubtitleLang,
                next.secondarySubtitleLang
            )
        } else {
            st.resolvedSubtitles
        }
        _uiState.update { it.copy(settings = next, resolvedSubtitles = reSortedSubs) }
        viewModelScope.launch {
            prefsStore.saveSettings(next)
        }
    }

    fun setHomeLayout(layout: casa.nuviofy.tv.data.HomeLayout) {
        updateSettings { it.copy(homeLayout = layout) }
        _uiState.update { it.copy(statusBanner = "Layout: ${layout.title}") }
    }

    fun setAccentColor(accent: casa.nuviofy.tv.data.AccentColor) {
        updateSettings { it.copy(accentColor = accent) }
        _uiState.update { it.copy(statusBanner = "Accent: ${accent.title}") }
    }

    fun setInterfaceSize(size: casa.nuviofy.tv.data.InterfaceSize) {
        updateSettings {
            it.copy(
                interfaceSize = size,
                textScalePct = size.scalePct,
                componentScalePct = size.scalePct
            )
        }
        _uiState.update { it.copy(statusBanner = "Interface size: ${size.percentLabel}") }
    }

    fun setTextAndComponentScale(textScalePct: Int, componentScalePct: Int) {
        val textClamped = textScalePct.coerceIn(85, 150)
        val compClamped = componentScalePct.coerceIn(85, 135)
        updateSettings { current ->
            val matched = casa.nuviofy.tv.data.InterfaceSize.entries.firstOrNull {
                it.scalePct == textClamped && it.scalePct == compClamped
            } ?: current.interfaceSize
            current.copy(
                interfaceSize = matched,
                textScalePct = textClamped,
                componentScalePct = compClamped
            )
        }
    }

    fun setShowOnScreenClock(enabled: Boolean) {
        updateSettings { it.copy(showOnScreenClock = enabled) }
    }

    fun setClockFormat(format: casa.nuviofy.tv.data.ClockFormat) {
        updateSettings { it.copy(clockFormat = format) }
    }
}
