package casa.nuviofy.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tv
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.draw.clip
import casa.nuviofy.tv.data.AppSettings
import casa.nuviofy.tv.data.HomeLayout
import casa.nuviofy.tv.data.InterfacePreference
import casa.nuviofy.tv.data.SubtitleLanguages
import casa.nuviofy.tv.player.GanhoMath
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.AccentColorPickerRow
import casa.nuviofy.tv.ui.components.LayoutPreviewThumbnail
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.theme.ErrorCoral
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LiveEmerald
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: NuviofyUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRemoveAddon: (String) -> Unit,
    onRemovePlaylist: (String) -> Unit,
    onOpenAddons: () -> Unit = {},
    onOpenNuvioLogin: () -> Unit = {},
    onSignOutNuvio: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val dbGain = GanhoMath.decibeis(s.volumeBoostPct)
    // null = closed, true = primary picker, false = secondary fallback picker
    var subtitlePickerIsPrimary by remember { mutableStateOf<Boolean?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Nuvio TV account, audio, appearance, sources, and metadata",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        // Optional Nuvio TV Account Login
        item {
            NuvioAccountCard(
                state = state,
                onOpenNuvioLogin = onOpenNuvioLogin,
                onSignOutNuvio = onSignOutNuvio
            )
        }

        // Playback & Audio (GanhoMath + Downmix)
        item {
            SettingsGroup(title = "Playback & Audio") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Default volume boost", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${s.volumeBoostPct}% (${String.format(Locale.US, "%+.1f dB", dbGain)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceSecondary
                        )
                    }
                    Text(
                        text = "Above 100% applies soft-limited PCM boost up to +6.0 dB.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    Slider(
                        value = s.volumeBoostPct.toFloat(),
                        onValueChange = { valPct ->
                            onUpdateSettings { it.copy(volumeBoostPct = valPct.toInt()) }
                        },
                        valueRange = 0f..200f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("settings_volume_slider")
                    )
                }

                SettingsToggleRow(
                    title = "Downmix surround to stereo",
                    subtitle = "Converts 5.1 and 7.1 tracks cleanly for TV and phone speakers",
                    checked = s.downmixToStereo,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(downmixToStereo = checked) } }
                )
            }
        }

        // Subtitles & Languages
        item {
            SettingsGroup(title = "Subtitles & Languages") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Subtitles,
                            contentDescription = null,
                            tint = IceSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Preferred subtitle language",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Auto-selects embedded & Stremio subtitle tracks",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    TextButton(
                        onClick = { subtitlePickerIsPrimary = true },
                        modifier = Modifier.testTag("settings_sub_lang_all_button")
                    ) {
                        Text("All (${SubtitleLanguages.options.size})")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SubtitleLanguages.quickChips, key = { it }) { langName ->
                        val active = s.preferredSubtitleLang.equals(langName, ignoreCase = true)
                        FilterChip(
                            selected = active,
                            onClick = {
                                onUpdateSettings { it.copy(preferredSubtitleLang = langName) }
                            },
                            label = { Text(langName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = ObsidianBg
                            ),
                            modifier = Modifier.testTag("settings_sub_chip_${langName.lowercase()}")
                        )
                    }
                    if (SubtitleLanguages.quickChips.none { it.equals(s.preferredSubtitleLang, ignoreCase = true) }) {
                        item {
                            FilterChip(
                                selected = true,
                                onClick = { subtitlePickerIsPrimary = true },
                                label = { Text(s.preferredSubtitleLang) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = ObsidianBg
                                )
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { subtitlePickerIsPrimary = false }
                        .testTag("settings_secondary_sub_button"),
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianBg.copy(alpha = 0.55f),
                    border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Fallback subtitle language",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Used when ${s.preferredSubtitleLang} isn't available",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = s.secondarySubtitleLang,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Appearance with live Plasma preview
        item {
            SettingsGroup(title = "Appearance & Interface") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Loading preview", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (s.reduceMotion) "Static low-motion Plasma ring" else "Animated Plasma loading rings",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    PlasmaLoader(size = 48.dp, reducedMotion = s.reduceMotion)
                }

                SettingsToggleRow(
                    title = "Reduce motion",
                    subtitle = "Minimizes animations across carousels and loaders",
                    checked = s.reduceMotion,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(reduceMotion = checked) } }
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Accent color (${s.accentColor.title})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Choose from 7 cinema accent palettes across the entire app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    AccentColorPickerRow(
                        currentAccent = s.accentColor,
                        onSelect = { accent -> onUpdateSettings { it.copy(accentColor = accent) } }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Home layout (5 styles)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = "Preview and pick how your home catalog is arranged.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(HomeLayout.entries) { layout ->
                            val active = s.homeLayout == layout
                            val activeAccent = MaterialTheme.colorScheme.primary
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onUpdateSettings { it.copy(homeLayout = layout) } }
                                    .testTag("settings_layout_${layout.name.lowercase()}"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) activeAccent.copy(alpha = 0.16f) else ObsidianBg,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 0.75.dp,
                                    color = if (active) activeAccent else ObsidianOutlineSubtle
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    LayoutPreviewThumbnail(layout = layout, active = active)
                                    Text(
                                        text = layout.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (active) activeAccent else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Interface mode", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InterfacePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = s.interfacePreference == pref,
                                onClick = { onUpdateSettings { it.copy(interfacePreference = pref) } },
                                label = { Text(pref.label) },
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

        // Sources & Add-ons
        item {
            SettingsGroup(title = "Stremio Add-ons & Sources") {
                OutlinedButton(
                    onClick = onOpenAddons,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_open_addons_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = "Manage Stremio Add-ons (${state.installedAddons.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                if (state.installedAddons.isEmpty() && state.m3uPlaylists.isEmpty()) {
                    Text(
                        text = "No external Stremio add-ons or M3U playlists added yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                state.installedAddons.forEach { addon ->
                    val manifest = state.installedManifests[addon.manifestUrl]
                        ?: state.installedManifests.values.firstOrNull {
                            it.manifestUrl.equals(addon.manifestUrl, ignoreCase = true) ||
                                it.name.equals(addon.name, ignoreCase = true)
                        }
                    val capSummary = manifest?.capabilityLabels?.joinToString(" · ")
                    val subtitle = if (!capSummary.isNullOrBlank()) {
                        "$capSummary • ${addon.manifestUrl}"
                    } else {
                        addon.manifestUrl
                    }
                    SourceRow(
                        title = manifest?.name ?: addon.name,
                        subtitle = subtitle,
                        onRemove = { onRemoveAddon(addon.manifestUrl) }
                    )
                }
                state.m3uPlaylists.forEach { pl ->
                    SourceRow(
                        title = pl.name,
                        subtitle = pl.url,
                        onRemove = { onRemovePlaylist(pl.url) }
                    )
                }
            }
        }

        // Optional TMDB API key
        item {
            SettingsGroup(title = "Metadata & About") {
                OutlinedTextField(
                    value = s.tmdbApiKey,
                    onValueChange = { key -> onUpdateSettings { it.copy(tmdbApiKey = key) } },
                    label = { Text("TMDB API Key (optional)") },
                    placeholder = { Text("Paste your personal key") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Nuviofy v2.1.5 • Rewritten in Kotlin & Jetpack Compose with Media3",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = TextSecondary
                )
                Text(
                    text = "Includes the bundled 40-title catalog, episode guides, cast portraits, cinematic collection banners, and curated public Live TV add-on directory. Licensed GPL-3.0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }

    val pickerTargetIsPrimary = subtitlePickerIsPrimary
    if (pickerTargetIsPrimary != null) {
        SubtitleLanguagePickerSheet(
            title = if (pickerTargetIsPrimary) "Preferred subtitle language" else "Fallback subtitle language",
            selectedLanguage = if (pickerTargetIsPrimary) s.preferredSubtitleLang else s.secondarySubtitleLang,
            onSelect = { chosen ->
                onUpdateSettings { current ->
                    if (pickerTargetIsPrimary) current.copy(preferredSubtitleLang = chosen)
                    else current.copy(secondarySubtitleLang = chosen)
                }
                subtitlePickerIsPrimary = null
            },
            onDismiss = { subtitlePickerIsPrimary = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubtitleLanguagePickerSheet(
    title: String,
    selectedLanguage: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) SubtitleLanguages.options
        else SubtitleLanguages.options.filter {
            it.name.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                it.primaryCode.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search language or ISO code (e.g. pt, es, ja)", color = TextMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("subtitle_language_search_input")
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.name }) { opt ->
                    val isSelected = selectedLanguage.equals(opt.name, ignoreCase = true)
                    val accent = MaterialTheme.colorScheme.primary
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelect(opt.name) }
                            .testTag("subtitle_lang_option_${opt.name.lowercase()}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) accent.copy(alpha = 0.16f) else ObsidianSurfaceVariant,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.75.dp,
                            color = if (isSelected) accent else ObsidianOutlineSubtle
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = opt.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) accent else TextPrimary
                                )
                                Text(
                                    text = opt.nativeName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (opt.primaryCode.isNotBlank()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = ObsidianBg
                                    ) {
                                        Text(
                                            text = opt.primaryCode.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = IceSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurfaceVariant,
        border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun SourceRow(title: String, subtitle: String, onRemove: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Filled.Delete, contentDescription = "Remove $title", tint = ErrorCoral)
        }
    }
}

@Composable
private fun NuvioAccountCard(
    state: NuviofyUiState,
    onOpenNuvioLogin: () -> Unit,
    onSignOutNuvio: () -> Unit
) {
    val session = state.nuvioSession?.takeIf { it.isSignedIn }

    SettingsGroup(title = "Nuvio TV Account") {
        if (session != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_nuvio_account_card"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = session.displayName.firstOrNull()?.uppercase() ?: "N",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = session.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Signed in",
                            tint = LiveEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = session.email.ifBlank { session.serverUrl },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenNuvioLogin,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_nuvio_login_button")
                ) {
                    Icon(Icons.Filled.Tv, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Account", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onSignOutNuvio,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorCoral),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_nuvio_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Sign Out")
                }
            }
        } else {
            Text(
                text = "Optional: sign in with your Nuvio account, pair using nuvio.tv/tv-login, or verify a session token.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
            Button(
                onClick = onOpenNuvioLogin,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_nuvio_login_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Login,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Sign in to Nuvio TV", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
