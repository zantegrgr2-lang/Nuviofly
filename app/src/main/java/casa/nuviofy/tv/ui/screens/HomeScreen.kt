package casa.nuviofy.tv.ui.screens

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
import casa.nuviofy.tv.data.MediaCollection
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.data.MediaType
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.EditorialCollectionCard
import casa.nuviofy.tv.ui.components.MediaWideCard
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.components.ScorePill
import casa.nuviofy.tv.ui.components.SectionHeader
import casa.nuviofy.tv.ui.components.TechnicalBadge
import casa.nuviofy.tv.ui.components.TopTenRankCard
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.VioletPrimary
import coil.compose.AsyncImage

@Composable
fun HomeScreen(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    modifier: Modifier = Modifier
) {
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
                    text = "Loading Nuviofy…",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary
                )
            }
        }
        return
    }

    val heroItems = state.heroItems
    val pagerState = rememberPagerState(pageCount = { heroItems.size })

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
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

                // Floating top brand bar + search icon
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurface.copy(alpha = 0.68f),
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(VioletPrimary, IceSecondary))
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

                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurface.copy(alpha = 0.68f),
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search catalog",
                                tint = TextPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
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
                                    if (active) VioletPrimary else Color.White.copy(alpha = 0.35f)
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
                        title = "Continue watching",
                        subtitle = "Pick up right where you left off"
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
                    title = "Top 10 today",
                    subtitle = "Highest-rated films and series in your hub"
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

        // Curated Collections (Cinematic Hero Banners from repo)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Curated collections",
                    subtitle = "Directors, awards, and editorial spotlights"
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
                    title = "Films",
                    subtitle = "${movies.size} movies ready to explore"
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
                    title = "Series",
                    subtitle = "${series.size} shows with episode guides"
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
                        containerColor = VioletPrimary,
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
                    Text("Watch", style = MaterialTheme.typography.labelLarge)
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
                    Text(if (isSaved) "Saved" else "My List", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
