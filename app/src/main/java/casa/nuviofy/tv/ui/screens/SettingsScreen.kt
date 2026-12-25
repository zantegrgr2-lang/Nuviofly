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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.AppSettings
import casa.nuviofy.tv.data.InterfacePreference
import casa.nuviofy.tv.player.GanhoMath
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.theme.ErrorCoral
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.VioletPrimary
import java.util.Locale

@Composable
fun SettingsScreen(
    state: NuviofyUiState,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onRemoveAddon: (String) -> Unit,
    onRemovePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = state.settings
    val dbGain = GanhoMath.decibeis(s.volumeBoostPct)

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
                    text = "Audio, appearance, sources, and metadata",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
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
                            thumbColor = VioletPrimary,
                            activeTrackColor = VioletPrimary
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
                    Text("Interface layout", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        InterfacePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = s.interfacePreference == pref,
                                onClick = { onUpdateSettings { it.copy(interfacePreference = pref) } },
                                label = { Text(pref.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VioletPrimary,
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
            SettingsGroup(title = "Installed Sources") {
                if (state.installedAddons.isEmpty() && state.m3uPlaylists.isEmpty()) {
                    Text(
                        text = "No external add-ons or M3U playlists added yet. Add them from the Live TV tab.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                state.installedAddons.forEach { addon ->
                    SourceRow(
                        title = addon.name,
                        subtitle = addon.manifestUrl,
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
                color = VioletPrimary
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
                checkedTrackColor = VioletPrimary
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
