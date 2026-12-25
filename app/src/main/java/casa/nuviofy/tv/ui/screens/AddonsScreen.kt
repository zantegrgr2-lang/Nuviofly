package casa.nuviofy.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.AddonSource
import casa.nuviofy.tv.data.StreamCandidate
import casa.nuviofy.tv.data.StremioCatalogSection
import casa.nuviofy.tv.data.StremioManifest
import casa.nuviofy.tv.data.StremioMetaDetail
import casa.nuviofy.tv.data.StremioMetaPreview
import casa.nuviofy.tv.data.StremioSubtitle
import casa.nuviofy.tv.data.SubtitleLanguages
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.theme.CinemaGold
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
import casa.nuviofy.tv.ui.theme.localizedLanguageName
import coil.compose.AsyncImage

@Composable
fun AddonsScreen(
    state: NuviofyUiState,
    onBack: () -> Unit,
    onInstallByUrl: (String) -> Unit,
    onInstallRecommended: (AddonSource) -> Unit,
    onRemoveAddon: (String) -> Unit,
    onRefreshCatalogs: () -> Unit,
    onOpenMeta: (StremioMetaPreview) -> Unit,
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    var manifestUrlInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("addons_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = str.stremioAddonsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = if (str.isGreek) {
                            "${state.installedAddons.size} εγκατεστημένα • πρωτόκολλο v3"
                        } else {
                            "${state.installedAddons.size} installed • v3 protocol"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = ObsidianSurfaceVariant,
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    IconButton(
                        onClick = onRefreshCatalogs,
                        modifier = Modifier.testTag("addons_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = "Refresh add-on catalogs",
                            tint = IceSecondary
                        )
                    }
                }
            }
        }

        // Install by Manifest URL
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Extension,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (str.isGreek) "Εγκατάσταση προσθέτου Stremio" else "Install Stremio Add-on",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = if (str.isGreek) {
                            "Επικολλήστε οποιοδήποτε URL manifest v3 (https://…/manifest.json ή stremio://…)."
                        } else {
                            "Paste any Stremio v3 manifest URL (https://…/manifest.json or stremio://…). Installed add-ons are saved locally on this device."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = manifestUrlInput,
                        onValueChange = { manifestUrlInput = it },
                        label = { Text("Manifest URL") },
                        placeholder = { Text("https://v3-cinemeta.strem.io/manifest.json", color = TextMuted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (manifestUrlInput.isNotBlank()) {
                                    onInstallByUrl(manifestUrlInput)
                                    manifestUrlInput = ""
                                }
                            }
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ObsidianOutlineSubtle,
                            focusedContainerColor = ObsidianBg.copy(alpha = 0.5f),
                            unfocusedContainerColor = ObsidianBg.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stremio_manifest_url_input")
                    )

                    if (state.stremioAddonError != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ErrorCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = state.stremioAddonError,
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorCoral,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onInstallByUrl(manifestUrlInput)
                            if (manifestUrlInput.isNotBlank()) manifestUrlInput = ""
                        },
                        enabled = !state.isLoadingStremioAddons,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("install_stremio_addon_button")
                    ) {
                        if (state.isLoadingStremioAddons) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianBg
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (str.isGreek) "Εγκατάσταση…" else "Installing…", style = MaterialTheme.typography.labelLarge)
                        } else {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (str.isGreek) "Εγκατάσταση προσθέτου" else "Install Add-on", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Directory of Recommended Stremio Add-ons
        if (state.recommendedStremioDirectory.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (str.isGreek) "Κατάλογος προσθέτων Stremio" else "Stremio add-on directory",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.recommendedStremioDirectory, key = { it.manifestUrl }) { addon ->
                            val isInstalled = state.installedAddons.any {
                                it.manifestUrl.equals(addon.manifestUrl, ignoreCase = true) ||
                                    it.manifestUrl.removePrefix("stremio://").equals(
                                        addon.manifestUrl.removePrefix("https://"),
                                        ignoreCase = true
                                    )
                            }
                            StremioDirectoryCard(
                                addon = addon,
                                isInstalled = isInstalled,
                                onInstall = { onInstallRecommended(addon) }
                            )
                        }
                    }
                }
            }
        }

        // Installed Add-ons with Capability Tags
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (str.isGreek) {
                        "Εγκατεστημένα πρόσθετα (${state.installedAddons.size})"
                    } else {
                        "Installed add-ons (${state.installedAddons.size})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                if (state.installedAddons.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        Text(
                            text = "No Stremio add-ons installed yet. Tap Cinemeta or OpenSubtitles v3 above, or paste a manifest URL to unlock catalogs, stream resolvers, and external subtitles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        items(state.installedAddons, key = { "inst_${it.manifestUrl}" }) { addon ->
            val manifest = state.installedManifests[addon.manifestUrl]
                ?: state.installedManifests.values.firstOrNull {
                    it.manifestUrl.equals(addon.manifestUrl, ignoreCase = true) ||
                        it.name.equals(addon.name, ignoreCase = true)
                }
            InstalledStremioAddonCard(
                addon = addon,
                manifest = manifest,
                onRemove = { onRemoveAddon(addon.manifestUrl) },
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Live Stremio VOD Catalog Shelves
        if (state.isLoadingStremioAddons && state.stremioCatalogs.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PlasmaLoader(size = 48.dp, reducedMotion = state.settings.reduceMotion)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Loading Stremio catalogs…",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        items(state.stremioCatalogs, key = { it.key }) { section ->
            StremioCatalogShelf(
                section = section,
                onOpenMeta = onOpenMeta
            )
        }
    }
}

@Composable
private fun StremioDirectoryCard(
    addon: AddonSource,
    isInstalled: Boolean,
    onInstall: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(264.dp)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onInstall)
            .testTag("directory_addon_${addon.name}"),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(
            width = 1.dp,
            color = if (isInstalled) LiveEmerald.copy(alpha = 0.55f) else ObsidianOutlineSubtle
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
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (isInstalled) LiveEmerald.copy(alpha = 0.18f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = if (isInstalled) "INSTALLED" else "INSTALL",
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstalledStremioAddonCard(
    addon: AddonSource,
    manifest: StremioManifest?,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface
                ) {
                    if (!manifest?.logo.isNullOrBlank()) {
                        AsyncImage(
                            model = manifest?.logo,
                            contentDescription = manifest?.name ?: addon.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Extension,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = manifest?.name ?: addon.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (manifest != null) {
                            Text(
                                text = "v${manifest.version}",
                                style = MaterialTheme.typography.labelSmall,
                                color = IceSecondary
                            )
                        }
                    }
                    Text(
                        text = manifest?.description?.ifBlank { addon.descriptionEn } ?: addon.descriptionEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("remove_addon_${addon.name}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Remove ${addon.name}",
                        tint = ErrorCoral
                    )
                }
            }

            if (manifest != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    manifest.capabilityLabels.forEach { cap ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = cap,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = addon.manifestUrl,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StremioCatalogShelf(
    section: StremioCatalogSection,
    onOpenMeta: (StremioMetaPreview) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${section.type.replaceFirstChar { it.uppercase() }} • ${section.items.size} titles",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(section.items, key = { "${section.key}_${it.id}" }) { preview ->
                StremioPosterCard(
                    preview = preview,
                    onClick = { onOpenMeta(preview) }
                )
            }
        }
    }
}

@Composable
fun StremioPosterCard(
    preview: StremioMetaPreview,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("stremio_poster_${preview.id}"),
        shape = RoundedCornerShape(16.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(ObsidianSurface)
            ) {
                if (!preview.poster.isNullOrBlank()) {
                    AsyncImage(
                        model = preview.poster,
                        contentDescription = preview.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Extension,
                            contentDescription = null,
                            tint = TextMuted
                        )
                    }
                }
                if (!preview.imdbRating.isNullOrBlank()) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                        shape = CircleShape,
                        color = ObsidianBg.copy(alpha = 0.85f),
                        border = BorderStroke(0.75.dp, CinemaGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = "★ ${preview.imdbRating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CinemaGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = preview.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(
                        preview.year.takeIf { it.isNotBlank() },
                        preview.type.replaceFirstChar { it.uppercase() }
                    ).filterNotNull().joinToString(" • ").ifBlank { preview.addonName },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StremioMetaSheet(
    meta: StremioMetaDetail,
    resolvedStreams: List<StreamCandidate>,
    resolvedSubtitles: List<StremioSubtitle>,
    isLoadingMeta: Boolean,
    isResolvingStreams: Boolean,
    streamLookupMessage: String?,
    preferredSubtitleLang: String = "English",
    secondarySubtitleLang: String = SubtitleLanguages.OFF,
    onDismiss: () -> Unit,
    onResolveStreams: (String, String) -> Unit,
    onPlayStream: (StreamCandidate, String, String, StremioSubtitle?) -> Unit
) {
    val str = LocalAppStrings.current
    val uriHandler = LocalUriHandler.current
    val seasons = remember(meta.videos) {
        meta.videos.map { it.season }.distinct().sorted()
    }
    var selectedSeason by remember(meta.id, seasons) {
        mutableIntStateOf(seasons.firstOrNull { it > 0 } ?: seasons.firstOrNull() ?: 1)
    }
    var selectedEpisodeLabel by remember(meta.id) { mutableStateOf<String?>(null) }
    var subtitleLangFilter by remember(meta.id, resolvedSubtitles) { mutableStateOf("All") }
    var selectedSubtitle by remember(meta.id, resolvedSubtitles, preferredSubtitleLang, secondarySubtitleLang) {
        mutableStateOf(
            SubtitleLanguages.pickBestSubtitle(
                subtitles = resolvedSubtitles,
                primaryName = preferredSubtitleLang,
                secondaryName = secondarySubtitleLang
            )
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianSurfaceVariant)
                ) {
                    val heroImg = meta.background ?: meta.poster
                    if (!heroImg.isNullOrBlank()) {
                        AsyncImage(
                            model = heroImg,
                            contentDescription = meta.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    1f to ObsidianSurface.copy(alpha = 0.92f)
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${meta.addonName} • ${meta.type.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = IceSecondary
                        )
                        Text(
                            text = meta.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary
                        )
                        val infoLine = listOfNotNull(
                            meta.year.takeIf { it.isNotBlank() },
                            meta.runtime.takeIf { it.isNotBlank() },
                            meta.imdbRating?.let { "IMDb ★ $it" }
                        ).joinToString(" • ")
                        if (infoLine.isNotBlank()) {
                            Text(
                                text = infoLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = CinemaGold
                            )
                        }
                    }
                }
            }

            if (isLoadingMeta) {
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
                            text = "Fetching full Stremio metadata…",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            if (meta.description.isNotBlank()) {
                item {
                    Text(
                        text = meta.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            if (!meta.director.isNullOrBlank() || meta.cast.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!meta.director.isNullOrBlank()) {
                            Text(
                                text = "Director: ${meta.director}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        if (meta.cast.isNotEmpty()) {
                            Text(
                                text = "Cast: ${meta.cast.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Movie/direct resolve action
            if (meta.videos.isEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { onResolveStreams(meta.type, meta.id) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Query Installed Stream Add-ons", color = TextPrimary)
                    }
                }
            } else {
                // Series seasons & episode selector
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Episodes (${meta.videos.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (seasons.size > 1) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(seasons) { s ->
                                    FilterChip(
                                        selected = selectedSeason == s,
                                        onClick = { selectedSeason = s },
                                        label = { Text(if (s == 0) "Specials" else "Season $s") },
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

                val seasonEpisodes = meta.videos.filter { it.season == selectedSeason }.take(30)
                items(seasonEpisodes, key = { it.id }) { ep ->
                    val label = "S${ep.season} · E${ep.episode} ${ep.title}"
                    val selected = selectedEpisodeLabel == label
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                selectedEpisodeLabel = label
                                onResolveStreams(meta.type, ep.id)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else ObsidianSurfaceVariant,
                        border = BorderStroke(
                            0.75.dp,
                            if (selected) MaterialTheme.colorScheme.primary else ObsidianOutlineSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "E${ep.episode} • ${ep.title}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ep.overview.isNotBlank()) {
                                    Text(
                                        text = ep.overview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Find streams for $label",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Subtitle Selector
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
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = str.subtitlesHeaderFormat(resolvedSubtitles.size, availableLangs.size),
                                    style = MaterialTheme.typography.titleSmall,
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
                                items(availableLangs, key = { "meta_sub_filter_$it" }) { langLabel ->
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

            // Stream Resolution Results
            if (isResolvingStreams || streamLookupMessage != null || resolvedStreams.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = selectedEpisodeLabel?.let { "Streams for $it" } ?: "Available Stremio Streams",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (isResolvingStreams) {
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
                                    text = "Querying installed stream & subtitle add-ons…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        } else if (streamLookupMessage != null) {
                            Text(
                                text = streamLookupMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (resolvedStreams.isNotEmpty()) LiveEmerald else TextMuted
                            )
                        }
                    }
                }

                items(resolvedStreams.take(20), key = { "${it.addonName}_${it.url}_${it.externalUrl}_${it.title}" }) { candidate ->
                    val hasExternalOnly = candidate.url.isBlank() && !candidate.externalUrl.isNullOrBlank()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                val ext = candidate.externalUrl
                                if (hasExternalOnly && !ext.isNullOrBlank()) {
                                    uriHandler.openUri(ext)
                                } else {
                                    onPlayStream(
                                        candidate,
                                        meta.name,
                                        selectedEpisodeLabel ?: listOf(meta.year, candidate.addonName).filter { it.isNotBlank() }.joinToString(" • "),
                                        selectedSubtitle
                                    )
                                }
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = ObsidianSurfaceVariant,
                        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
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
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                                imageVector = if (hasExternalOnly) Icons.AutoMirrored.Filled.OpenInNew else Icons.Filled.PlayArrow,
                                contentDescription = if (hasExternalOnly) "Open external stream" else "Play stream",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
