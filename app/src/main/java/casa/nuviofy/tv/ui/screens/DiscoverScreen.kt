package casa.nuviofy.tv.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.MediaItem
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.ScorePill
import casa.nuviofy.tv.ui.components.TechnicalBadge
import casa.nuviofy.tv.ui.theme.DiscoverRose
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.VioletPrimary
import coil.compose.AsyncImage

/**
 * Atlas/Nuviofy Discover screen: one curated suggestion at a time with Save (heart),
 * Skip, and Already Seen actions shaping the next picks.
 */
@Composable
fun DiscoverScreen(
    state: NuviofyUiState,
    onSave: (Int) -> Unit,
    onSkip: (Int) -> Unit,
    onSeen: (Int) -> Unit,
    onReset: () -> Unit,
    onOpenDetail: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    val queue = state.discoverQueue
    val current = queue.firstOrNull()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(top = 14.dp, bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = str.discoverTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = if (queue.isNotEmpty()) str.discoverPicksFormat(queue.size)
                    else str.discoverEmptySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            if (state.skippedIds.isNotEmpty() || queue.isEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.testTag("discover_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Reset queue",
                            tint = IceSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        if (current == null) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                    Text(
                        text = str.discoverAllCaughtUp,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = str.discoverAllCaughtUpBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onReset,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("discover_empty_reset_button")
                    ) {
                        Text(str.discoverRestart)
                    }
                }
            }
        } else {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    (fadeIn() + slideInVertically { it / 8 }) togetherWith
                        (fadeOut() + slideOutHorizontally { it / 3 })
                },
                label = "discover_card",
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
            ) { item ->
                DiscoverCard(
                    item = item,
                    reason = buildRecommendationReason(item, state, str.isGreek),
                    onClick = { onOpenDetail(item.id) }
                )
            }

            Spacer(Modifier.height(20.dp))

            // Action row: Skip / Seen / Save (pink heart)
            Row(
                horizontalArrangement = Arrangement.spacedBy(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DiscoverActionButton(
                    icon = Icons.Filled.Close,
                    label = str.skip,
                    tint = TextSecondary,
                    containerColor = ObsidianSurfaceVariant,
                    size = 58.dp,
                    testTag = "discover_skip_button",
                    onClick = { onSkip(current.id) }
                )
                DiscoverActionButton(
                    icon = Icons.Filled.Visibility,
                    label = str.seen,
                    tint = LiveEmerald,
                    containerColor = LiveEmerald.copy(alpha = 0.16f),
                    size = 58.dp,
                    testTag = "discover_seen_button",
                    onClick = { onSeen(current.id) }
                )
                DiscoverActionButton(
                    icon = Icons.Filled.Favorite,
                    label = str.save,
                    tint = Color.White,
                    containerColor = DiscoverRose,
                    size = 66.dp,
                    testTag = "discover_save_button",
                    onClick = { onSave(current.id) }
                )
            }
        }
    }
}

@Composable
private fun DiscoverCard(
    item: MediaItem,
    reason: String,
    onClick: () -> Unit
) {
    val str = LocalAppStrings.current
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onClick)
            .testTag("discover_card_${item.id}"),
        shape = RoundedCornerShape(26.dp),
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
                            0f to ObsidianBg.copy(alpha = 0.25f),
                            0.42f to ObsidianBg.copy(alpha = 0.18f),
                            0.72f to ObsidianBg.copy(alpha = 0.88f),
                            1f to ObsidianBg.copy(alpha = 0.98f)
                        )
                    )
            )

            // Reason badge
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp),
                shape = CircleShape,
                color = ObsidianSurface.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
            ) {
                Text(
                    text = reason,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = IceSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ScorePill(score = item.compositeScore)
                    item.badges.take(2).forEach { TechnicalBadge(it) }
                }
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${if (item.isSeries) str.series else str.film} • ${item.genres.joinToString(" · ")} • ${item.year}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = item.synopsis,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = str.discoverTapHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        }
    }
}

@Composable
private fun DiscoverActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    size: androidx.compose.ui.unit.Dp,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier
                .size(size)
                .clickable(onClick = onClick)
                .testTag(testTag),
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(1.dp, ObsidianOutlineSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

private fun buildRecommendationReason(item: MediaItem, state: NuviofyUiState, isGreek: Boolean): String = when {
    item.compositeScore >= 82 -> if (isGreek) "Κορυφαία Επιλογή • ${item.compositeScore}/100" else "Top Rated Pick • ${item.compositeScore}/100"
    item.year == "2026" || item.year == "2025" -> if (isGreek) "Νέα Κυκλοφορία" else "New Release Spotlight"
    state.ratings.isNotEmpty() -> if (isGreek) "Ταιριάζει με το γούστο σας (${item.genres.firstOrNull().orEmpty()})" else "Matched to your ${item.genres.firstOrNull().orEmpty()} taste"
    else -> if (isGreek) "Επιλογή κριτικών • ${item.genres.firstOrNull().orEmpty()}" else "Critically acclaimed ${item.genres.firstOrNull().orEmpty()}"
}
