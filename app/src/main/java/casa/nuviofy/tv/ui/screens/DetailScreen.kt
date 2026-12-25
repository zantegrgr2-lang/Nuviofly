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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import casa.nuviofy.tv.data.CastMember
import casa.nuviofy.tv.data.Episode
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.data.ParentalGuideEntry
import casa.nuviofy.tv.data.StreamCandidate
import casa.nuviofy.tv.data.StremioSubtitle
import casa.nuviofy.tv.data.SubtitleLanguages
import casa.nuviofy.tv.data.UserRating
import casa.nuviofy.tv.data.WatchProgress
import casa.nuviofy.tv.ui.components.ScorePill
import casa.nuviofy.tv.ui.components.TechnicalBadge
import casa.nuviofy.tv.ui.theme.CinemaGold
import casa.nuviofy.tv.ui.theme.DiscoverRose
import casa.nuviofy.tv.ui.theme.ErrorCoral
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
import casa.nuviofy.tv.ui.theme.localizedLanguageName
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
    resolvedStreams: List<StreamCandidate> = emptyList(),
    resolvedSubtitles: List<StremioSubtitle> = emptyList(),
    preferredSubtitleLang: String = "English",
    secondarySubtitleLang: String = SubtitleLanguages.OFF,
    isResolvingStreams: Boolean = false,
    streamLookupMessage: String? = null,
    onBack: () -> Unit,
    onToggleSave: () -> Unit,
    onToggleSeen: () -> Unit,
    onRate: (UserRating) -> Unit,
    onResolveStreams: (Int?, Int?) -> Unit = { _, _ -> },
    onPlayStremioStream: (StreamCandidate, String?, StremioSubtitle?) -> Unit = { _, _, _ -> },
    onPlayUrl: (String, String?, StremioSubtitle?) -> Unit,
    onOpenAddons: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    var showRatingsSheet by remember { mutableStateOf(false) }
    var showPlayDialog by remember { mutableStateOf(false) }
    var pendingEpisodeLabel by remember { mutableStateOf<String?>(null) }
    var subtitleLangFilter by remember(resolvedSubtitles) { mutableStateOf("All") }
    var selectedSubtitle by remember(resolvedSubtitles, preferredSubtitleLang, secondarySubtitleLang) {
        mutableStateOf(
            SubtitleLanguages.pickBestSubtitle(
                subtitles = resolvedSubtitles,
                primaryName = preferredSubtitleLang,
                secondaryName = secondarySubtitleLang
            )
        )
    }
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
                        text = str.tapScoreForSources,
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
                        if (item.isSeries) str.series else str.film,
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
                                    .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, IceSecondary)))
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
                            val label = progress?.episodeLabel
                            pendingEpisodeLabel = label
                            val match = label?.let { Regex("S(\\d+)\\s*·\\s*E(\\d+)").find(it) }
                            val seasonNum = match?.groupValues?.getOrNull(1)?.toIntOrNull()
                                ?: item.episodes.firstOrNull()?.season
                            val epNum = match?.groupValues?.getOrNull(2)?.toIntOrNull()
                                ?: item.episodes.firstOrNull()?.number
                            showPlayDialog = true
                            onResolveStreams(seasonNum, epNum)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_play_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = ObsidianBg
                        )
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (progress != null) str.resume else str.play, style = MaterialTheme.typography.labelLarge)
                    }

                    RoundActionIcon(
                        icon = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        description = if (isSaved) "Remove from list" else "Save to list",
                        tint = if (isSaved) MaterialTheme.colorScheme.primary else TextPrimary,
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
                        text = str.yourRating,
                        style = MaterialTheme.typography.labelLarge,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    RatingChip(
                        label = str.ratingSkip,
                        icon = Icons.Filled.ThumbDown,
                        selected = userRating == UserRating.DISLIKE,
                        selectedTint = ErrorCoral,
                        onClick = { onRate(UserRating.DISLIKE) }
                    )
                    RatingChip(
                        label = str.ratingLiked,
                        icon = Icons.Filled.ThumbUp,
                        selected = userRating == UserRating.LIKE,
                        selectedTint = IceSecondary,
                        onClick = { onRate(UserRating.LIKE) }
                    )
                    RatingChip(
                        label = str.ratingLoved,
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
                        text = "${str.directedByPrefix} ${item.director}",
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
                    text = str.parentalGuide,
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
                    text = str.castTitle,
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
                        text = str.episodesTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    if (seasons.size > 1) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(seasons) { s ->
                                FilterChip(
                                    selected = selectedSeason == s,
                                    onClick = { selectedSeason = s },
                                    label = { Text(str.seasonFormat(s)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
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
                        onResolveStreams(ep.season, ep.number)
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
                RatingSourceRow("Nuviofy Composite", "${item.ratingBreakdown.composite} / 100", MaterialTheme.colorScheme.primary)
                RatingSourceRow("IMDb", item.ratingBreakdown.imdb, CinemaGold)
                RatingSourceRow("Rotten Tomatoes", item.ratingBreakdown.rottenTomatoes, DiscoverRose)
                RatingSourceRow("TMDB", item.ratingBreakdown.tmdb, IceSecondary)
                RatingSourceRow("Trakt", item.ratingBreakdown.trakt, LiveEmerald)
            }
        }
    }

    if (showPlayDialog) {
        ModalBottomSheet(
            onDismissRequest = { showPlayDialog = false },
            containerColor = ObsidianSurface
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = pendingEpisodeLabel ?: "Play ${item.title}",
                        color = TextPrimary,
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                // Stremio Add-on Streams section
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = str.stremioStreams,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        TextButton(
                            onClick = {
                                showPlayDialog = false
                                onOpenAddons()
                            },
                            modifier = Modifier.testTag("detail_manage_addons_button")
                        ) {
                            Icon(Icons.Filled.Extension, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(str.manageAddons)
                        }
                    }
                }

                if (isResolvingStreams) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (str.isGreek) "Αναζήτηση ροών από πρόσθετα Stremio…" else "Querying installed Stremio add-ons…",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else if (streamLookupMessage != null) {
                    item {
                        Text(
                            text = streamLookupMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (resolvedStreams.isNotEmpty()) LiveEmerald else TextMuted
                        )
                    }
                }

                if (resolvedSubtitles.isNotEmpty()) {
                    item {
                        val availableLangs = remember(resolvedSubtitles) {
                            resolvedSubtitles.map { SubtitleLanguages.displayName(it.lang) }.distinct()
                        }
                        val visibleSubs = remember(resolvedSubtitles, subtitleLangFilter) {
                            if (subtitleLangFilter == "All") resolvedSubtitles
                            else resolvedSubtitles.filter {
                                SubtitleLanguages.displayName(it.lang) == subtitleLangFilter
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Subtitles,
                                        contentDescription = null,
                                        tint = IceSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = str.subtitlesHeaderFormat(resolvedSubtitles.size, availableLangs.size),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                }
                                Text(
                                    text = "${str.prefLabel}: ${str.localizedLanguageName(preferredSubtitleLang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IceSecondary
                                )
                            }
                            if (availableLangs.size > 1) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        FilterChip(
                                            selected = subtitleLangFilter == "All",
                                            onClick = { subtitleLangFilter = "All" },
                                            label = { Text(str.all) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IceSecondary,
                                                selectedLabelColor = ObsidianBg
                                            )
                                        )
                                    }
                                    items(availableLangs, key = { "sub_filter_$it" }) { langLabel ->
                                        FilterChip(
                                            selected = subtitleLangFilter == langLabel,
                                            onClick = { subtitleLangFilter = langLabel },
                                            label = { Text(str.localizedLanguageName(langLabel)) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = IceSecondary,
                                                selectedLabelColor = ObsidianBg
                                            )
                                        )
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    FilterChip(
                                        selected = selectedSubtitle == null,
                                        onClick = { selectedSubtitle = null },
                                        label = { Text(str.off) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = ObsidianBg
                                        )
                                    )
                                }
                                items(visibleSubs, key = { "${it.id}_${it.url}" }) { sub ->
                                    val langName = str.localizedLanguageName(SubtitleLanguages.displayName(sub.lang))
                                    val detailSuffix = sub.label.takeIf { it.isNotBlank() } ?: sub.addonName
                                    FilterChip(
                                        selected = selectedSubtitle?.url == sub.url,
                                        onClick = { selectedSubtitle = sub },
                                        label = { Text("$langName • $detailSuffix") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = ObsidianBg
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                items(resolvedStreams.take(15), key = { "${it.addonName}_${it.url}_${it.externalUrl}_${it.title}" }) { candidate ->
                    val extOnly = candidate.url.isBlank() && !candidate.externalUrl.isNullOrBlank()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val ext = candidate.externalUrl
                                showPlayDialog = false
                                if (extOnly && !ext.isNullOrBlank()) {
                                    uriHandler.openUri(ext)
                                } else {
                                    onPlayStremioStream(candidate, pendingEpisodeLabel, selectedSubtitle)
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = candidate.quality,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = candidate.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = candidate.addonName.ifBlank { candidate.provider },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IceSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (extOnly) Icons.AutoMirrored.Filled.OpenInNew else Icons.Filled.PlayArrow,
                                contentDescription = if (extOnly) "Open external link" else "Play stream",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Direct URL fallback
                item {
                    HorizontalDivider(color = ObsidianOutlineSubtle, modifier = Modifier.padding(vertical = 4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Direct Stream URL (HLS / DASH / MP4)",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "Plays with Nuviofy's Media3 engine (200% soft-limited boost & stereo downmix).",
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showPlayDialog = false },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(str.cancel, color = TextSecondary)
                            }
                            Button(
                                onClick = {
                                    showPlayDialog = false
                                    onPlayUrl(
                                        customStreamUrl.ifBlank { DEMO_HLS_STREAM },
                                        pendingEpisodeLabel,
                                        selectedSubtitle
                                    )
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = ObsidianBg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("confirm_play_button")
                            ) {
                                Text(str.play)
                            }
                        }
                    }
                }
            }
        }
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
                        color = MaterialTheme.colorScheme.primary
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
