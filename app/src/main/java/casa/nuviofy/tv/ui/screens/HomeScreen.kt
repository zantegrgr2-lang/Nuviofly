package casa.nuviofy.tv.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.AccentColor
import casa.nuviofy.tv.data.ClockFormat
import casa.nuviofy.tv.data.HomeLayout
import casa.nuviofy.tv.data.InterfaceSize
import casa.nuviofy.tv.data.MediaCollection
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.data.MediaType
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.EditorialCollectionCard
import casa.nuviofy.tv.ui.components.LayoutSwitcherSheet
import casa.nuviofy.tv.ui.components.MediaWideCard
import casa.nuviofy.tv.ui.components.OnScreenClockPill
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.components.ScorePill
import casa.nuviofy.tv.ui.components.SectionHeader
import casa.nuviofy.tv.ui.components.TechnicalBadge
import casa.nuviofy.tv.ui.components.TopTenRankCard
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import coil.compose.AsyncImage

@Composable
fun HomeScreen(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    onSelectLayout: (HomeLayout) -> Unit,
    onSelectAccent: (AccentColor) -> Unit,
    onSelectInterfaceSize: (InterfaceSize) -> Unit = {},
    onUpdateScale: (Int, Int) -> Unit = { _, _ -> },
    onToggleClock: (Boolean) -> Unit = {},
    onSelectClockFormat: (ClockFormat) -> Unit = {},
    onOpenSettings: () -> Unit,
    onOpenAddons: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    if (state.isLoading || state.catalog.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PlasmaLoader(reducedMotion = state.settings.reduceMotion)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = str.loadingApp,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
            }
        }
        return
    }

    var showLayoutSheet by remember { mutableStateOf(false) }
    val activeLayout = state.settings.homeLayout

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        val topSpacer: @Composable () -> Unit = {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(66.dp)
            )
        }

        AnimatedContent(
            targetState = activeLayout,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "home_layout_switch"
        ) { layout ->
            when (layout) {
                HomeLayout.CINEMATIC -> CinematicHomeLayout(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onToggleSave = onToggleSave,
                    onOpenCollection = onOpenCollection
                )
                HomeLayout.EDITORIAL -> EditorialHomeLayout(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onToggleSave = onToggleSave,
                    onOpenCollection = onOpenCollection,
                    topBarSpacer = topSpacer
                )
                HomeLayout.POSTER_GRID -> PosterGridHomeLayout(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onToggleSave = onToggleSave,
                    topBarSpacer = topSpacer
                )
                HomeLayout.COMPACT_FEED -> CompactFeedHomeLayout(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onToggleSave = onToggleSave,
                    onOpenCollection = onOpenCollection,
                    topBarSpacer = topSpacer
                )
                HomeLayout.TV_SHOWCASE -> TvShowcaseHomeLayout(
                    state = state,
                    onOpenDetail = onOpenDetail,
                    onToggleSave = onToggleSave,
                    onOpenCollection = onOpenCollection,
                    topBarSpacer = topSpacer
                )
            }
        }

        // Persistent floating top bar with Brand + Layout Switcher + Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onOpenSettings)
                        .testTag("home_brand_badge"),
                    shape = CircleShape,
                    color = ObsidianSurface.copy(alpha = 0.78f),
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (state.nuvioSession?.isSignedIn == true) {
                                        LiveEmerald
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                        )
                        Text(
                            text = "NUVIOFY",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = TextPrimary
                        )
                    }
                }
                if (state.settings.showOnScreenClock) {
                    OnScreenClockPill()
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(CircleShape)
                        .clickable { showLayoutSheet = true }
                        .testTag("home_layout_switcher_button"),
                    shape = CircleShape,
                    color = ObsidianSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DashboardCustomize,
                            contentDescription = "Change layout or accent",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeLayout.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = ObsidianSurface.copy(alpha = 0.78f),
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    IconButton(
                        onClick = onOpenAddons,
                        modifier = Modifier.testTag("home_addons_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Extension,
                            contentDescription = str.stremioAddonsTitle,
                            tint = if (state.installedAddons.isNotEmpty()) MaterialTheme.colorScheme.primary else TextPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = ObsidianSurface.copy(alpha = 0.78f),
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = str.searchCatalogDesc,
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }

    if (showLayoutSheet) {
        LayoutSwitcherSheet(
            currentLayout = activeLayout,
            currentAccent = state.settings.accentColor,
            currentInterfaceSize = state.settings.matchingInterfaceSizePreset(),
            textScalePct = state.settings.textScalePct,
            componentScalePct = state.settings.componentScalePct,
            showOnScreenClock = state.settings.showOnScreenClock,
            clockFormat = state.settings.clockFormat,
            onSelectLayout = onSelectLayout,
            onSelectAccent = onSelectAccent,
            onSelectInterfaceSize = onSelectInterfaceSize,
            onUpdateScale = onUpdateScale,
            onToggleClock = onToggleClock,
            onSelectClockFormat = onSelectClockFormat,
            onDismiss = { showLayoutSheet = false }
        )
    }
}

/**
 * LAYOUT 1: CINEMATIC (Default)
 */
@Composable
private fun CinematicHomeLayout(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    onOpenCollection: (MediaCollection) -> Unit
) {
    val str = LocalAppStrings.current
    val heroItems = state.heroItems
    val pagerState = rememberPagerState(pageCount = { heroItems.size })

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("layout_cinematic_root"),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        // Hero Carousel
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp)
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val item = heroItems[page]
                    HeroSlide(
                        item = item,
                        isSaved = item.id in state.savedIds,
                        onOpenDetail = { onOpenDetail(item.id) },
                        onToggleSave = { onToggleSave(item.id) }
                    )
                }

                // Pager dots
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(heroItems.size) { index ->
                        val active = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
            }
        }

        // Continue Watching
        if (state.continueWatchingItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = str.continueWatching,
                        subtitle = str.continueWatchingSubtitle
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.continueWatchingItems, key = { "cw_${it.first.id}" }) { (item, prog) ->
                            MediaWideCard(
                                item = item,
                                isSaved = item.id in state.savedIds,
                                progress = prog,
                                onClick = { onOpenDetail(item.id) }
                            )
                        }
                    }
                }
            }
        }

        // Top 10
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = str.topTenToday,
                    subtitle = str.topTenSubtitle
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(state.topTenItems, key = { _, item -> "top_${item.id}" }) { idx, item ->
                        TopTenRankCard(
                            rank = idx + 1,
                            item = item,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }
        }

        // Curated Collections
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = str.curatedCollections,
                    subtitle = str.curatedCollectionsSubtitle
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.collections, key = { it.id }) { collection ->
                        EditorialCollectionCard(
                            collection = collection,
                            onClick = { onOpenCollection(collection) }
                        )
                    }
                }
            }
        }

        // Films Shelf
        item {
            val movies = state.catalog.filter { it.type == MediaType.MOVIE }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = str.films,
                    subtitle = "${movies.size} ${str.filmsSubtitle}"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(movies, key = { "mv_${it.id}" }) { item ->
                        MediaWideCard(
                            item = item,
                            isSaved = item.id in state.savedIds,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }
        }

        // Series Shelf
        item {
            val series = state.catalog.filter { it.type == MediaType.SERIES }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = str.series,
                    subtitle = "${series.size} ${str.seriesSubtitle}"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(series, key = { "tv_${it.id}" }) { item ->
                        MediaWideCard(
                            item = item,
                            isSaved = item.id in state.savedIds,
                            onClick = { onOpenDetail(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSlide(
    item: MediaItem,
    isSaved: Boolean,
    onOpenDetail: () -> Unit,
    onToggleSave: () -> Unit
) {
    val str = LocalAppStrings.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onOpenDetail)
    ) {
        AsyncImage(
            model = item.artAsset,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianBg.copy(alpha = 0.45f),
                        0.38f to ObsidianBg.copy(alpha = 0.15f),
                        0.75f to ObsidianBg.copy(alpha = 0.84f),
                        1f to ObsidianBg
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 34.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScorePill(score = item.compositeScore)
                item.badges.take(2).forEach { TechnicalBadge(it) }
                Text(
                    text = item.year,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.displayMedium,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.synopsis,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onOpenDetail,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("hero_play_button_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(str.watch, style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onToggleSave,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ObsidianSurface.copy(alpha = 0.55f),
                        contentColor = TextPrimary
                    ),
                    modifier = Modifier.testTag("hero_save_button_${item.id}")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSaved) str.saved else str.libraryTabList, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
