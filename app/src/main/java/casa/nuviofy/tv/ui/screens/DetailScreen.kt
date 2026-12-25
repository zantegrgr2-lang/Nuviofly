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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import casa.nuviofy.tv.data.CastMember
import casa.nuviofy.tv.data.Episode
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.data.ParentalGuideEntry
import casa.nuviofy.tv.data.UserRating
import casa.nuviofy.tv.data.WatchProgress
import casa.nuviofy.tv.ui.components.ScorePill
import casa.nuviofy.tv.ui.components.TechnicalBadge
import casa.nuviofy.tv.ui.theme.CinemaGold
import casa.nuviofy.tv.ui.theme.DiscoverRose
import casa.nuviofy.tv.ui.theme.ErrorCoral
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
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

private const val DEMO_HLS_STREAM = "https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    item: MediaItem,
    isSaved: Boolean,
    isSeen: Boolean,
    userRating: UserRating,
    progress: WatchProgress?,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleSeen: () -> Unit,
    onRate: (UserRating) -> Unit,
    onPlayUrl: (String, String?) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRatingsSheet by remember { mutableStateOf(false) }
    var showPlayDialog by remember { mutableStateOf(false) }
    var pendingEpisodeLabel by remember { mutableStateOf<String?>(null) }
    var customStreamUrl by remember { mutableStateOf(DEMO_HLS_STREAM) }

    val seasons = remember(item.episodes) {
        item.episodes.map { it.season }.distinct().sorted()
    }
    var selectedSeason by remember(seasons) { mutableIntStateOf(seasons.firstOrNull() ?: 1) }
    val visibleEpisodes = remember(item.episodes, selectedSeason) {
        item.episodes.filter { it.season == selectedSeason }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(bottom = 48.dp)
    ) {
        // Backdrop Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(330.dp)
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
                                0.5f to ObsidianBg.copy(alpha = 0.25f),
                                1f to ObsidianBg
                            )
                        )
                )
                Surface(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(16.dp),
                    shape = CircleShape,
                    color = ObsidianSurface.copy(alpha = 0.72f),
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                }
            }
        }

        // Metadata + Primary Actions
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScorePill(
                        score = item.compositeScore,
                        onClick = { showRatingsSheet = true },
                        modifier = Modifier.testTag("detail_score_pill")
                    )
                    Text(
                        text = "Tap score for sources",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )

                Text(
                    text = listOfNotNull(
                        if (item.isSeries) "Series" else "Film",
                        item.year.takeIf { it.isNotBlank() },
                        item.runtime.takeIf { it.isNotBlank() },
                        "${item.ageRating}+"
                    ).joinToString("  •  "),
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.badges.forEach { TechnicalBadge(it) }
                }

                if (progress != null && progress.fraction > 0.02f) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ObsidianSurfaceVariant)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress.fraction)
                                    .height(4.dp)
                                    .background(Brush.horizontalGradient(listOf(VioletPrimary, IceSecondary)))
                            )
                        }
                        Text(
                            text = "${(progress.fraction * 100).toInt()}% watched${progress.episodeLabel?.let { " • $it" }.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceSecondary
                        )
                    }
                }

                // Play + Save + Seen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            pendingEpisodeLabel = progress?.episodeLabel
                            showPlayDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_play_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VioletPrimary,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (progress != null) "Resume" else "Play", style = MaterialTheme.typography.labelLarge)
                    }

                    RoundActionIcon(
                        icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        description = if (isSaved) "Remove from list" else "Save to list",
                        tint = if (isSaved) VioletPrimary else TextPrimary,
                        onClick = onToggleSave,
                        testTag = "detail_save_button"
                    )
                    RoundActionIcon(
                        icon = if (isSeen) Icons.Filled.Visibility else Icons.Outlined.Visibility,
                        description = if (isSeen) "Marked seen" else "Mark seen",
                        tint = if (isSeen) LiveEmerald else TextPrimary,
                        onClick = onToggleSeen,
                        testTag = "detail_seen_button"
                    )
                }

                // Rating Row (Thumbs / Love)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Your rating",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    RatingChip(
                        label = "Skip",
                        icon = Icons.Filled.ThumbDown,
                        selected = userRating == UserRating.DISLIKE,
                        selectedTint = ErrorCoral,
                        onClick = { onRate(UserRating.DISLIKE) }
                    )
                    RatingChip(
                        label = "Liked",
                        icon = Icons.Filled.ThumbUp,
                        selected = userRating == UserRating.LIKE,
                        selectedTint = IceSecondary,
                        onClick = { onRate(UserRating.LIKE) }
                    )
                    RatingChip(
                        label = "Loved",
                        icon = Icons.Filled.Favorite,
                        selected = userRating == UserRating.LOVE,
                        selectedTint = DiscoverRose,
                        onClick = { onRate(UserRating.LOVE) }
                    )
                }

                Text(
                    text = item.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary
                )

                if (item.director != null) {
                    Text(
                        text = "Directed by ${item.director}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }
            }
        }

        // Parental Guide with real bundled Atlas icons
        item {
            Spacer(Modifier.height(22.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Parental guide",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item.parentalGuide.forEach { entry ->
                        ParentalGuideTile(entry = entry, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Cast row with real bundled portraits
        if (item.cast.isNotEmpty()) {
            item {
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "Cast",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(item.cast) { member ->
                        CastCard(member)
                    }
                }
            }
        }

        // Episodes (for TV series)
        if (item.episodes.isNotEmpty()) {
            item {
                Spacer(Modifier.height(24.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Episodes",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (seasons.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(seasons) { s ->
                                FilterChip(
                                    selected = selectedSeason == s,
                                    onClick = { selectedSeason = s },
                                    label = { Text("Season $s") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = VioletPrimary,
                                        selectedLabelColor = ObsidianBg
                                    )
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            items(visibleEpisodes, key = { "ep_${it.season}_${it.number}" }) { ep ->
                EpisodeRow(
                    episode = ep,
                    fallbackArt = item.artAsset,
                    onClick = {
                        pendingEpisodeLabel = "S${ep.season} · E${ep.number} ${ep.title}"
                        showPlayDialog = true
                    }
                )
            }
        }
    }

    if (showRatingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRatingsSheet = false },
            containerColor = ObsidianSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ratings breakdown",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Composite score calculated across sources",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                RatingSourceRow("Nuviofy Composite", "${item.ratingBreakdown.composite} / 100", VioletPrimary)
                RatingSourceRow("IMDb", item.ratingBreakdown.imdb, CinemaGold)
                RatingSourceRow("Rotten Tomatoes", item.ratingBreakdown.rottenTomatoes, DiscoverRose)
                RatingSourceRow("TMDB", item.ratingBreakdown.tmdb, IceSecondary)
                RatingSourceRow("Trakt", item.ratingBreakdown.trakt, LiveEmerald)
            }
        }
    }

    if (showPlayDialog) {
        AlertDialog(
            onDismissRequest = { showPlayDialog = false },
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = pendingEpisodeLabel ?: "Play ${item.title}",
                    color = TextPrimary,
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter an HLS (.m3u8), DASH (.mpd), or MP4 stream URL to play with Nuviofy's Media3 engine (supports 200% audio boost & stereo downmix).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = customStreamUrl,
                        onValueChange = { customStreamUrl = it },
                        label = { Text("Stream URL") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stream_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPlayDialog = false
                        onPlayUrl(customStreamUrl.ifBlank { DEMO_HLS_STREAM }, pendingEpisodeLabel)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VioletPrimary,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("confirm_play_button")
                ) {
                    Text("Play Stream")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPlayDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RoundActionIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, ObsidianOutlineSubtle)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag(testTag)
        ) {
            Icon(imageVector = icon, contentDescription = description, tint = tint)
        }
    }
}

@Composable
private fun RatingChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    selectedTint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) selectedTint.copy(alpha = 0.2f) else ObsidianSurfaceVariant,
        border = BorderStroke(1.dp, if (selected) selectedTint else ObsidianOutlineSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) selectedTint else TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) selectedTint else TextSecondary
            )
        }
    }
}

@Composable
private fun ParentalGuideTile(entry: ParentalGuideEntry, modifier: Modifier = Modifier) {
    val accent = when (entry.level) {
        3 -> ErrorCoral
        2 -> CinemaGold
        1 -> IceSecondary
        else -> LiveEmerald
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AsyncImage(
                model = entry.iconAsset,
                contentDescription = entry.category,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = entry.category,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.severity,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun CastCard(member: CastMember) {
    Column(
        modifier = Modifier.width(86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = ObsidianCardHigh,
            border = BorderStroke(1.dp, ObsidianOutlineSubtle)
        ) {
            if (member.photoAsset != null) {
                AsyncImage(
                    model = member.photoAsset,
                    contentDescription = member.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = member.name.take(1).uppercase(),
                        style = MaterialTheme.typography.titleLarge,
                        color = VioletPrimary
                    )
                }
            }
        }
        Text(
            text = member.name,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EpisodeRow(
    episode: Episode,
    fallbackArt: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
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
                    .width(120.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ObsidianSurface)
            ) {
                AsyncImage(
                    model = episode.stillAsset ?: fallbackArt,
                    contentDescription = episode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(ObsidianBg.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Play episode",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "E${episode.number} · ${episode.title}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(episode.runtime, episode.airDate).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = IceSecondary
                )
                Text(
                    text = episode.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RatingSourceRow(source: String, value: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = source, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}
