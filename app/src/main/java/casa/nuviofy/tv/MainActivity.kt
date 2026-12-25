package casa.nuviofy.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import casa.nuviofy.tv.data.AddonAndPlaylistClient
import casa.nuviofy.tv.data.AssetCatalogRepository
import casa.nuviofy.tv.data.InterfacePreference
import casa.nuviofy.tv.data.UserPrefsStore
import casa.nuviofy.tv.data.UserRating
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.NuviofyViewModel
import casa.nuviofy.tv.ui.components.LocalClockFormat
import casa.nuviofy.tv.ui.components.OnScreenClockPill
import casa.nuviofy.tv.ui.screens.AddonsScreen
import casa.nuviofy.tv.ui.screens.CollectionDetailScreen
import casa.nuviofy.tv.ui.screens.DetailScreen
import casa.nuviofy.tv.ui.screens.DiscoverScreen
import casa.nuviofy.tv.ui.screens.HomeScreen
import casa.nuviofy.tv.ui.screens.LibraryScreen
import casa.nuviofy.tv.ui.screens.LiveTvScreen
import casa.nuviofy.tv.ui.screens.NuvioLoginScreen
import casa.nuviofy.tv.ui.screens.PlayerScreen
import casa.nuviofy.tv.ui.screens.SearchScreen
import casa.nuviofy.tv.ui.screens.SettingsScreen
import casa.nuviofy.tv.ui.screens.StremioMetaSheet
import casa.nuviofy.tv.ui.theme.AppStrings
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.NuviofyTheme
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.stringsFor
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable

@Serializable data object HomeRoute
@Serializable data object DiscoverRoute
@Serializable data object LiveTvRoute
@Serializable data object LibraryRoute
@Serializable data object SettingsRoute
@Serializable data object SearchRoute
@Serializable data object AddonsRoute
@Serializable data object NuvioLoginRoute
@Serializable data class DetailRoute(val mediaId: Int)
@Serializable data class CollectionRoute(val collectionId: String)

private data class TopDestination(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topDestinations = listOf(
    TopDestination(HomeRoute, "Home", Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopDestination(DiscoverRoute, "Discover", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_discover"),
    TopDestination(LiveTvRoute, "Live TV", Icons.Filled.LiveTv, Icons.Outlined.LiveTv, "nav_live_tv"),
    TopDestination(LibraryRoute, "Library", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, "nav_library"),
    TopDestination(SettingsRoute, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

private fun TopDestination.localizedLabel(str: AppStrings): String = when (route) {
    HomeRoute -> str.navHome
    DiscoverRoute -> str.navDiscover
    LiveTvRoute -> str.navLiveTv
    LibraryRoute -> str.navLibrary
    SettingsRoute -> str.navSettings
    else -> label
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            AppContent()
        }
    }
}

@Composable
private fun AppContent() {
    val vm: NuviofyViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                NuviofyViewModel(
                    catalogRepo = AssetCatalogRepository(app),
                    prefsStore = UserPrefsStore(app),
                    networkClient = AddonAndPlaylistClient()
                )
            }
        }
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    NuviofyTheme(
        accentColor = state.settings.accentColor,
        textScalePct = state.settings.textScalePct,
        componentScalePct = state.settings.componentScalePct
    ) {
        CompositionLocalProvider(
            LocalAppStrings provides stringsFor(state.settings.appLanguage),
            LocalClockFormat provides state.settings.clockFormat
        ) {
            NuviofyRoot(
                vm = vm,
                state = state
            )
        }
    }
}

@Composable
private fun NuviofyRoot(
    vm: NuviofyViewModel,
    state: NuviofyUiState
) {
    val str = LocalAppStrings.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val destination = backStack?.destination

    val activePlayback = state.activePlayback
    if (activePlayback != null) {
        PlayerScreen(
            target = activePlayback,
            initialVolumePct = state.settings.volumeBoostPct,
            downmixToStereo = state.settings.downmixToStereo,
            reduceMotion = state.settings.reduceMotion,
            showOnScreenClock = state.settings.showOnScreenClock,
            onClose = { pos, dur -> vm.closePlayer(pos, dur) }
        )
        return
    }

    val showChrome = destination == null ||
        topDestinations.any { destination.hasRoute(it.route::class) }

    LaunchedEffect(state.statusBanner) {
        if (state.statusBanner != null) {
            delay(2800L)
            vm.clearStatusBanner()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val useRail = when (state.settings.interfacePreference) {
            InterfacePreference.TV -> true
            InterfacePreference.MOBILE -> false
            InterfacePreference.AUTO -> maxWidth >= 600.dp
        }

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && showChrome) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary
                ) {
                    topDestinations.forEach { dest ->
                        val selected = destination?.hasRoute(dest.route::class) == true
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                val label = dest.localizedLabel(str)
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(dest.localizedLabel(str)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            ),
                            modifier = Modifier.testTag(dest.testTag)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    val signedIn = state.nuvioSession?.isSignedIn == true
                    val accountLabel = if (signedIn) {
                        str.nuvioAccountManage
                    } else if (str.isGreek) {
                        "Σύνδεση"
                    } else {
                        "Sign In"
                    }
                    NavigationRailItem(
                        selected = false,
                        onClick = { navController.navigate(NuvioLoginRoute) },
                        icon = {
                            Icon(
                                imageVector = if (signedIn) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle,
                                contentDescription = str.nuvioSignInButton,
                                tint = if (signedIn) LiveEmerald else TextMuted
                            )
                        },
                        label = { Text(accountLabel, maxLines = 1) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = if (signedIn) LiveEmerald else TextMuted
                        ),
                        modifier = Modifier.testTag("nav_rail_nuvio_login")
                    )
                    if (state.settings.showOnScreenClock) {
                        OnScreenClockPill(
                            compact = true,
                            modifier = Modifier.padding(top = 6.dp, bottom = 14.dp)
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            state = state,
                            onOpenDetail = { id -> navController.navigate(DetailRoute(id)) },
                            onToggleSave = { id -> vm.toggleSaved(id) },
                            onOpenSearch = { navController.navigate(SearchRoute) },
                            onOpenCollection = { col -> navController.navigate(CollectionRoute(col.id)) },
                            onSelectLayout = { layout -> vm.setHomeLayout(layout) },
                            onSelectAccent = { accent -> vm.setAccentColor(accent) },
                            onSelectInterfaceSize = { size -> vm.setInterfaceSize(size) },
                            onUpdateScale = { textPct, compPct -> vm.setTextAndComponentScale(textPct, compPct) },
                            onToggleClock = { enabled -> vm.setShowOnScreenClock(enabled) },
                            onSelectClockFormat = { fmt -> vm.setClockFormat(fmt) },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            onOpenAddons = { navController.navigate(AddonsRoute) }
                        )
                    }
                    composable<DiscoverRoute> {
                        DiscoverScreen(
                            state = state,
                            onSave = { id -> vm.toggleSaved(id) },
                            onSkip = { id -> vm.skipInDiscover(id) },
                            onSeen = { id -> vm.markSeen(id) },
                            onReset = { vm.resetDiscoverQueue() },
                            onOpenDetail = { id -> navController.navigate(DetailRoute(id)) }
                        )
                    }
                    composable<LiveTvRoute> {
                        LiveTvScreen(
                            state = state,
                            onInstallAddon = { vm.installRecommendedOrCustomAddon(it) },
                            onAddPlaylist = { name, url -> vm.addM3uPlaylist(name, url) },
                            onRefresh = { vm.refreshAllLiveSources() },
                            onSelectGroup = { vm.selectChannelGroup(it) },
                            onOpenChannel = { vm.openLiveChannel(it) },
                            onPickStream = { vm.playStreamCandidate(it) },
                            onDismissStreamPicker = { vm.dismissStreamPicker() },
                            onOpenAddons = { navController.navigate(AddonsRoute) }
                        )
                    }
                    composable<LibraryRoute> {
                        LibraryScreen(
                            state = state,
                            onOpenDetail = { id -> navController.navigate(DetailRoute(id)) }
                        )
                    }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            state = state,
                            onUpdateSettings = { vm.updateSettings(it) },
                            onRemoveAddon = { vm.removeAddon(it) },
                            onRemovePlaylist = { vm.removePlaylist(it) },
                            onOpenAddons = { navController.navigate(AddonsRoute) },
                            onOpenNuvioLogin = { navController.navigate(NuvioLoginRoute) },
                            onSignOutNuvio = { vm.signOutNuvio() }
                        )
                    }
                    composable<NuvioLoginRoute> {
                        NuvioLoginScreen(
                            state = state,
                            onBack = {
                                vm.cancelTvPairing()
                                navController.popBackStack()
                            },
                            onSignInEmail = { url, key, email, pass ->
                                vm.signInNuvioEmail(url, key, email, pass)
                            },
                            onSignUpEmail = { url, key, email, pass, name ->
                                vm.signUpNuvioEmail(url, key, email, pass, name)
                            },
                            onSignInToken = { url, key, token ->
                                vm.signInNuvioToken(url, key, token)
                            },
                            onStartTvPairing = { url, key ->
                                vm.startTvPairing(url, key)
                            },
                            onCancelTvPairing = { vm.cancelTvPairing() },
                            onRefreshSession = { vm.refreshNuvioSession() },
                            onSignOut = { vm.signOutNuvio() },
                            onClearError = { vm.clearNuvioAuthError() }
                        )
                    }
                    composable<SearchRoute> {
                        SearchScreen(
                            state = state,
                            onQueryChange = { vm.updateSearchQuery(it) },
                            onTypeFilterChange = { vm.setSearchTypeFilter(it) },
                            onBack = { navController.popBackStack() },
                            onOpenDetail = { id -> navController.navigate(DetailRoute(id)) },
                            onOpenStremioMeta = { preview -> vm.openStremioMeta(preview) }
                        )
                    }
                    composable<AddonsRoute> {
                        AddonsScreen(
                            state = state,
                            onBack = { navController.popBackStack() },
                            onInstallByUrl = { url -> vm.installStremioAddonByUrl(url) },
                            onInstallRecommended = { addon -> vm.installRecommendedOrCustomAddon(addon) },
                            onRemoveAddon = { manifestUrl -> vm.removeAddon(manifestUrl) },
                            onRefreshCatalogs = { vm.refreshStremioCatalogs() },
                            onOpenMeta = { preview -> vm.openStremioMeta(preview) }
                        )
                    }
                    composable<DetailRoute> { entry ->
                        val route = entry.toRoute<DetailRoute>()
                        val item = vm.getItem(route.mediaId)
                        if (item != null) {
                            DetailScreen(
                                item = item,
                                isSaved = item.id in state.savedIds,
                                isSeen = item.id in state.seenIds,
                                userRating = state.ratings[item.id] ?: UserRating.NONE,
                                progress = state.watchProgress[item.id],
                                resolvedStreams = state.resolvedStreams,
                                resolvedSubtitles = state.resolvedSubtitles,
                                preferredSubtitleLang = state.settings.preferredSubtitleLang,
                                secondarySubtitleLang = state.settings.secondarySubtitleLang,
                                isResolvingStreams = state.isResolvingStreams,
                                streamLookupMessage = state.streamLookupMessage,
                                onBack = {
                                    vm.clearResolvedStreams()
                                    navController.popBackStack()
                                },
                                onToggleSave = { vm.toggleSaved(item.id) },
                                onToggleSeen = { vm.markSeen(item.id) },
                                onRate = { vm.setRating(item.id, it) },
                                onResolveStreams = { season, ep ->
                                    vm.resolveStreamsForCatalogItem(item, season, ep)
                                },
                                onPlayStremioStream = { candidate, epLabel, sub ->
                                    vm.playStremioStream(
                                        candidate = candidate,
                                        title = item.title,
                                        subtitleText = epLabel ?: "${item.year} • ${item.runtime}",
                                        artworkUrl = item.artAsset,
                                        mediaId = item.id,
                                        selectedSubtitle = sub
                                    )
                                },
                                onPlayUrl = { url, ep, sub -> vm.playMediaWithUrl(item, url, ep, sub) },
                                onOpenAddons = { navController.navigate(AddonsRoute) }
                            )
                        }
                    }
                    composable<CollectionRoute> { entry ->
                        val route = entry.toRoute<CollectionRoute>()
                        val col = vm.getCollection(route.collectionId)
                        if (col != null) {
                            CollectionDetailScreen(
                                collection = col,
                                items = col.mediaIds.mapNotNull { vm.getItem(it) },
                                onBack = { navController.popBackStack() },
                                onOpenDetail = { id -> navController.navigate(DetailRoute(id)) }
                            )
                        }
                    }
                }

                // Bottom navigation bar on compact screens
                if (!useRail && showChrome) {
                    NavigationBar(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding(),
                        containerColor = ObsidianSurface.copy(alpha = 0.94f),
                        contentColor = TextPrimary
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = destination?.hasRoute(dest.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(dest.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.localizedLabel(str)
                                    )
                                },
                                label = { Text(dest.localizedLabel(str), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                // Stremio Meta Detail & Stream Picker Sheet
                val activeMeta = state.activeStremioMeta
                if (activeMeta != null) {
                    StremioMetaSheet(
                        meta = activeMeta,
                        resolvedStreams = state.resolvedStreams,
                        resolvedSubtitles = state.resolvedSubtitles,
                        isLoadingMeta = state.isLoadingStremioMeta,
                        isResolvingStreams = state.isResolvingStreams,
                        streamLookupMessage = state.streamLookupMessage,
                        preferredSubtitleLang = state.settings.preferredSubtitleLang,
                        secondarySubtitleLang = state.settings.secondarySubtitleLang,
                        onDismiss = { vm.dismissStremioMeta() },
                        onResolveStreams = { type, id -> vm.resolveStreamsForStremioId(type, id) },
                        onPlayStream = { candidate, title, subLabel, subtitle ->
                            vm.playStremioStream(
                                candidate = candidate,
                                title = title,
                                subtitleText = subLabel,
                                artworkUrl = activeMeta.background ?: activeMeta.poster,
                                mediaId = null,
                                selectedSubtitle = subtitle
                            )
                        }
                    )
                }

                // Floating glass status pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 54.dp, start = 20.dp, end = 20.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurface.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, IceSecondary.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.statusBanner.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
