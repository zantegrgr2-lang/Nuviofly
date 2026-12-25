package casa.nuviofy.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import casa.nuviofy.tv.data.MediaCollection
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.data.MediaType
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.EditorialCollectionCard
import casa.nuviofy.tv.ui.components.ScorePill
import casa.nuviofy.tv.ui.components.SectionHeader
import casa.nuviofy.tv.ui.components.TechnicalBadge
import casa.nuviofy.tv.ui.theme.CinemaGold
import casa.nuviofy.tv.ui.theme.DiscoverRose
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianCardHigh
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.VioletPrimary
import coil.compose.AsyncImage

/**
 * LAYOUT 2: EDITORIAL MAGAZINE
 * Asymmetric editorial lead, pull-quotes/notes, split-column picks, and curated dossiers.
 */
@Composable
fun EditorialHomeLayout(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    topBarSpacer: @Composable () -> Unit
) {
    val str = LocalAppStrings.current
    val lead = state.heroItems.firstOrNull() ?: return
    val secondaryPair = state.heroItems.drop(1).take(2)
    val spotlightItems = state.catalog.sortedByDescending { it.compositeScore }.drop(3).take(12)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("layout_editorial_root"),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item { topBarSpacer() }

        // Magazine Masthead
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (str.isGreek) "ΕΠΙΜΕΛΗΜΕΝΗ ΕΚΔΟΣΗ" else "THE CURATED ISSUE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CinemaGold
                )
                Text(
                    text = if (str.isGreek) "Σινεμά & Σειρές" else "Cinema & Series Dispatch",
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )
            }
        }

        // Asymmetric Lead Feature Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onOpenDetail(lead.id) },
                shape = RoundedCornerShape(24.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(1.dp, CinemaGold.copy(alpha = 0.35f))
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    ) {
                        AsyncImage(
                            model = lead.artAsset,
                            contentDescription = lead.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.35f to Color.Transparent,
                                        1f to ObsidianSurfaceVariant
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScorePill(score = lead.compositeScore)
                            Surface(
                                shape = CircleShape,
                                color = CinemaGold
                            ) {
                                Text(
                                    text = "EDITOR'S PICK",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ObsidianBg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = lead.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = listOfNotNull(
                                lead.director?.let { "Dir. $it" },
                                lead.genres.joinToString(" / "),
                                lead.year
                            ).joinToString("  •  "),
                            style = MaterialTheme.typography.labelMedium,
                            color = CinemaGold
                        )
                        Text(
                            text = lead.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onOpenDetail(lead.id) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CinemaGold,
                                    contentColor = ObsidianBg
                                )
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(str.watch, style = MaterialTheme.typography.labelLarge)
                            }
                            IconButton(onClick = { onToggleSave(lead.id) }) {
                                Icon(
                                    imageVector = if (lead.id in state.savedIds) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                    contentDescription = "Save ${lead.title}",
                                    tint = CinemaGold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Split Pair
        if (secondaryPair.size == 2) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    secondaryPair.forEach { item ->
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onOpenDetail(item.id) },
                            shape = RoundedCornerShape(18.dp),
                            color = ObsidianSurfaceVariant,
                            border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                        ) {
                            Column {
                                AsyncImage(
                                    model = item.artAsset,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(112.dp)
                                )
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "${item.compositeScore} pts • ${item.year}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IceSecondary
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.synopsis,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editorial Collections
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = str.curatedCollections, subtitle = str.curatedCollectionsSubtitle)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.collections, key = { "ed_col_${it.id}" }) { col ->
                        EditorialCollectionCard(collection = col, onClick = { onOpenCollection(col) })
                    }
                }
            }
        }

        // Numbered Index Notes
        item {
            SectionHeader(
                title = if (str.isGreek) "Κριτική Επιλογή" else "Critical Index",
                subtitle = if (str.isGreek) "Επιλεγμένοι τίτλοι από τον κατάλογο" else "Annotated selections from the catalog"
            )
        }

        itemsIndexed(spotlightItems, key = { _, item -> "ed_${item.id}" }) { idx, item ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenDetail(item.id) },
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "%02d".format(idx + 1),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = CinemaGold
                    )
                    AsyncImage(
                        model = item.artAsset,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 88.dp, height = 60.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.genres.joinToString(" · ")} • ${item.runtime}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceSecondary,
                            maxLines = 1
                        )
                        Text(
                            text = item.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * LAYOUT 3: POSTER GRID
 * Dense multi-column adaptive wall with genre filter chips and quick-save bookmarks.
 */
@Composable
fun PosterGridHomeLayout(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    topBarSpacer: @Composable () -> Unit
) {
    val str = LocalAppStrings.current
    val genres = remember(state.catalog) {
        listOf("All", "Films", "Series") +
            state.catalog.flatMap { it.genres }.distinct().sorted().take(6)
    }
    var selectedFilter by remember { mutableStateOf("All") }

    val filtered = remember(state.catalog, selectedFilter) {
        when (selectedFilter) {
            "All" -> state.catalog
            "Films" -> state.catalog.filter { it.type == MediaType.MOVIE }
            "Series" -> state.catalog.filter { it.type == MediaType.SERIES }
            else -> state.catalog.filter { it.genres.contains(selectedFilter) }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("layout_poster_grid_root")
    ) {
        val columns = if (maxWidth >= 680.dp) 4 else 2
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 112.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(columns) }) { topBarSpacer() }

            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = if (str.isGreek) "Τοίχος Καταλόγου" else "Catalog Wall",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = if (str.isGreek) "${filtered.size} τίτλοι" else "${filtered.size} titles matching $selectedFilter",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(genres) { filter ->
                            val filterLabel = when (filter) {
                                "All" -> str.all
                                "Films" -> str.films
                                "Series" -> str.series
                                else -> filter
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text(filterLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = IceSecondary,
                                    selectedLabelColor = ObsidianBg
                                )
                            )
                        }
                    }
                }
            }

            items(filtered, key = { "pg_${it.id}" }) { item ->
                val isSaved = item.id in state.savedIds
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenDetail(item.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.76f)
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
                                            0.4f to Color.Transparent,
                                            1f to ObsidianBg.copy(alpha = 0.92f)
                                        )
                                    )
                            )
                            Box(modifier = Modifier.padding(8.dp)) {
                                ScorePill(score = item.compositeScore)
                            }
                            IconButton(
                                onClick = { onToggleSave(item.id) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = ObsidianSurface.copy(alpha = 0.78f)
                                ) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Save ${item.title}",
                                        tint = if (isSaved) IceSecondary else TextPrimary,
                                        modifier = Modifier
                                            .padding(6.dp)
                                            .size(16.dp)
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${if (item.isSeries) str.series else str.film} • ${item.year}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * LAYOUT 4: COMPACT FEED
 * High-density streaming feed with Continue Watching pill strip & rich rows with instant Play/Save.
 */
@Composable
fun CompactFeedHomeLayout(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    topBarSpacer: @Composable () -> Unit
) {
    val str = LocalAppStrings.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("layout_compact_feed_root"),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { topBarSpacer() }

        // Continue Watching compact pills
        if (state.continueWatchingItems.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = str.continueWatching,
                        style = MaterialTheme.typography.titleMedium,
                        color = DiscoverRose,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.continueWatchingItems, key = { "cf_cw_${it.first.id}" }) { (item, prog) ->
                            Surface(
                                modifier = Modifier
                                    .width(210.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenDetail(item.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianSurfaceVariant,
                                border = BorderStroke(0.75.dp, DiscoverRose.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AsyncImage(
                                        model = item.artAsset,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${(prog.fraction * 100).toInt()}% • ${prog.episodeLabel ?: item.runtime}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = DiscoverRose,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Inline Collection chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.collections, key = { "cf_col_${it.id}" }) { col ->
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onOpenCollection(col) },
                        shape = CircleShape,
                        color = ObsidianCardHigh,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        Text(
                            text = "${col.title} (${col.mediaIds.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(
                title = if (str.isGreek) "Όλες οι Κυκλοφορίες" else "All Releases Feed",
                subtitle = if (str.isGreek) "${state.catalog.size} ταινίες & σειρές" else "Rapid scan across ${state.catalog.size} films & series"
            )
        }

        items(state.catalog, key = { "cf_${it.id}" }) { item ->
            val isSaved = item.id in state.savedIds
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenDetail(item.id) },
                shape = RoundedCornerShape(16.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 104.dp, height = 74.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = item.artAsset,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(5.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = ObsidianBg.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = "${item.compositeScore}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = CinemaGold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${if (item.isSeries) "TV" else "Film"} • ${item.year} • ${item.genres.firstOrNull().orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceSecondary
                        )
                        Text(
                            text = item.synopsis,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(onClick = { onToggleSave(item.id) }) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Save ${item.title}",
                            tint = if (isSaved) DiscoverRose else TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * LAYOUT 5: TV SHOWCASE
 * Living-room widescreen stage with focus-framed preview switcher & oversized focus tiles.
 */
@Composable
fun TvShowcaseHomeLayout(
    state: NuviofyUiState,
    onOpenDetail: (Int) -> Unit,
    onToggleSave: (Int) -> Unit,
    onOpenCollection: (MediaCollection) -> Unit,
    topBarSpacer: @Composable () -> Unit
) {
    val str = LocalAppStrings.current
    val spotlightList = state.heroItems
    var focusedIdx by remember { mutableIntStateOf(0) }
    val focusedItem = spotlightList.getOrElse(focusedIdx) { spotlightList.firstOrNull() } ?: return

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("layout_tv_showcase_root"),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item { topBarSpacer() }

        // Widescreen Living-Room Focus Stage
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(272.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onOpenDetail(focusedItem.id) },
                    shape = RoundedCornerShape(24.dp),
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AsyncImage(
                            model = focusedItem.artAsset,
                            contentDescription = focusedItem.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        0f to ObsidianBg.copy(alpha = 0.96f),
                                        0.58f to ObsidianBg.copy(alpha = 0.72f),
                                        1f to Color.Transparent
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(0.76f)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ScorePill(score = focusedItem.compositeScore)
                                focusedItem.badges.take(2).forEach { TechnicalBadge(it) }
                            }
                            Text(
                                text = focusedItem.title,
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = focusedItem.synopsis,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = { onOpenDetail(focusedItem.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = ObsidianBg
                                    )
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(str.play)
                                }
                                IconButton(onClick = { onToggleSave(focusedItem.id) }) {
                                    Icon(
                                        imageVector = if (focusedItem.id in state.savedIds) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                        contentDescription = "Save",
                                        tint = IceSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // Focus Rail Selector
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    itemsIndexed(spotlightList, key = { _, it -> "tv_spot_${it.id}" }) { index, item ->
                        val isFocused = index == focusedIdx
                        Surface(
                            modifier = Modifier
                                .size(width = 128.dp, height = 74.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { focusedIdx = index },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isFocused) 2.dp else 0.75.dp,
                                color = if (isFocused) IceSecondary else ObsidianOutlineSubtle
                            )
                        ) {
                            Box {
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
                                            if (isFocused) Color.Transparent else ObsidianBg.copy(alpha = 0.45f)
                                        )
                                )
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .background(ObsidianBg.copy(alpha = 0.72f))
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Oversized Genre Rails
        val movieSpotlight = state.catalog.filter { it.type == MediaType.MOVIE }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = str.films, subtitle = "${movieSpotlight.size} ${str.filmsSubtitle}")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(movieSpotlight, key = { "tv_mv_${it.id}" }) { item ->
                        OversizedShowcaseCard(item = item, onClick = { onOpenDetail(item.id) })
                    }
                }
            }
        }

        val seriesSpotlight = state.catalog.filter { it.type == MediaType.SERIES }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = str.series, subtitle = "${seriesSpotlight.size} ${str.seriesSubtitle}")
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(seriesSpotlight, key = { "tv_sr_${it.id}" }) { item ->
                        OversizedShowcaseCard(item = item, onClick = { onOpenDetail(item.id) })
                    }
                }
            }
        }

        // Collections
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = str.curatedCollections, subtitle = str.curatedCollectionsSubtitle)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.collections, key = { "tv_col_${it.id}" }) { col ->
                        EditorialCollectionCard(collection = col, onClick = { onOpenCollection(col) })
                    }
                }
            }
        }
    }
}

@Composable
private fun OversizedShowcaseCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(width = 276.dp, height = 164.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianOutlineSubtle)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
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
                            0.2f to Color.Transparent,
                            1f to ObsidianBg.copy(alpha = 0.94f)
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                ScorePill(score = item.compositeScore)
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.year} • ${item.genres.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = IceSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
