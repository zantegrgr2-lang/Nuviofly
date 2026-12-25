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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.AddonSource
import casa.nuviofy.tv.data.LiveChannel
import casa.nuviofy.tv.data.StreamCandidate
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.theme.ErrorCoral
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

@Composable
fun LiveTvScreen(
    state: NuviofyUiState,
    onInstallAddon: (AddonSource) -> Unit,
    onAddPlaylist: (String, String) -> Unit,
    onRefresh: () -> Unit,
    onSelectGroup: (String) -> Unit,
    onOpenChannel: (LiveChannel) -> Unit,
    onPickStream: (StreamCandidate) -> Unit,
    onDismissStreamPicker: () -> Unit,
    onOpenAddons: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    var showAddDialog by remember { mutableStateOf(false) }
    var playlistName by remember { mutableStateOf("") }
    var playlistUrl by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(LiveEmerald)
                        )
                        Text(
                            text = str.liveTvTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = if (state.liveChannels.isNotEmpty()) {
                            str.channelsLoadedFormat(state.liveChannels.size)
                        } else {
                            str.connectAddonOrM3u
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        IconButton(
                            onClick = onOpenAddons,
                            modifier = Modifier.testTag("livetv_addons_button")
                        ) {
                            Icon(
                                Icons.Filled.Extension,
                                contentDescription = "Stremio Add-ons",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("livetv_refresh_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Refresh guide", tint = IceSecondary)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        IconButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.testTag("livetv_add_m3u_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add M3U playlist", tint = ObsidianBg)
                        }
                    }
                }
            }
        }

        // Error banner
        if (state.liveError != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = ErrorCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = state.liveError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorCoral,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        // Recommended live TV add-ons from Atlas repo (addons-recomendados.txt)
        if (state.recommendedAddons.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = str.recommendedChannelAddons,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.recommendedAddons, key = { it.manifestUrl }) { addon ->
                            val isInstalled = state.installedAddons.any {
                                it.manifestUrl.equals(addon.manifestUrl, ignoreCase = true)
                            }
                            RecommendedAddonCard(
                                addon = addon,
                                isInstalled = isInstalled,
                                onInstall = { onInstallAddon(addon) }
                            )
                        }
                    }
                }
            }
        }

        // Loading indicator
        if (state.isLoadingLive) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PlasmaLoader(size = 56.dp, reducedMotion = state.settings.reduceMotion)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = str.fetchingLiveChannels,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // Group filter chips & channels
        if (state.liveChannels.isNotEmpty()) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.channelGroups) { group ->
                        FilterChip(
                            selected = state.selectedChannelGroup == group,
                            onClick = { onSelectGroup(group) },
                            label = { Text(group) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = ObsidianBg
                            )
                        )
                    }
                }
            }

            items(state.filteredChannels, key = { it.id }) { channel ->
                LiveChannelRow(
                    channel = channel,
                    onClick = { onOpenChannel(channel) }
                )
            }
        } else if (!state.isLoadingLive) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LiveTv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = str.noChannelsYet,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = str.noChannelsBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("livetv_empty_add_button")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(str.importM3uPlaylist, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = ObsidianSurface,
            title = { Text(str.importM3uPlaylist, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = playlistName,
                        onValueChange = { playlistName = it },
                        label = { Text(if (str.isGreek) "Όνομα λίστας" else "Playlist Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("m3u_name_input")
                    )
                    OutlinedTextField(
                        value = playlistUrl,
                        onValueChange = { playlistUrl = it },
                        label = { Text("M3U / M3U8 URL") },
                        placeholder = { Text("https://example.com/playlist.m3u") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("m3u_url_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddPlaylist(playlistName, playlistUrl)
                        playlistName = ""
                        playlistUrl = ""
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = ObsidianBg
                    ),
                    modifier = Modifier.testTag("confirm_add_m3u_button")
                ) {
                    Text(if (str.isGreek) "Εισαγωγή" else "Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(str.cancel, color = TextSecondary)
                }
            }
        )
    }

    if (state.pendingStreamChoices.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onDismissStreamPicker,
            containerColor = ObsidianSurface,
            title = {
                Text(
                    text = if (str.isGreek) "Επιλογή ροής" else "Select stream",
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.pendingStreamChoices.forEach { candidate ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val ext = candidate.externalUrl
                                    if (candidate.url.isBlank() && !ext.isNullOrBlank()) {
                                        onDismissStreamPicker()
                                        uriHandler.openUri(ext)
                                    } else {
                                        onPickStream(candidate)
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurfaceVariant,
                            border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = candidate.provider,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                Text(
                                    text = candidate.quality,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = IceSecondary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissStreamPicker) {
                    Text(str.close, color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun RecommendedAddonCard(
    addon: AddonSource,
    isInstalled: Boolean,
    onInstall: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(250.dp)
            .clickable(onClick = onInstall)
            .testTag("addon_card_${addon.name}"),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (isInstalled) LiveEmerald.copy(alpha = 0.5f) else ObsidianOutlineSubtle
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = addon.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = CircleShape,
                    color = if (isInstalled) LiveEmerald.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = if (isInstalled) "LOADED" else "LOAD",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isInstalled) LiveEmerald else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = addon.descriptionEn,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LiveChannelRow(
    channel: LiveChannel,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onClick)
            .testTag("channel_row_${channel.id}"),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
    ) {
        Column {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface
                ) {
                    if (!channel.logoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = channel.logoUrl,
                            contentDescription = channel.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.LiveTv, contentDescription = null, tint = IceSecondary)
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = channel.nowPlaying,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Watch ${channel.name}",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(channel.progressFraction.coerceIn(0.08f, 0.95f))
                        .height(3.dp)
                        .background(Brush.horizontalGradient(listOf(LiveEmerald, IceSecondary)))
                )
            }
        }
    }
}
