package casa.nuviofy.tv.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Language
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
import casa.nuviofy.tv.data.AppLanguage
import casa.nuviofy.tv.data.AppSettings
import casa.nuviofy.tv.data.HomeLayout
import casa.nuviofy.tv.data.InterfacePreference
import casa.nuviofy.tv.data.SubtitleLanguages
import casa.nuviofy.tv.player.GanhoMath
import casa.nuviofy.tv.ui.NuviofyUiState
import casa.nuviofy.tv.ui.components.AccentColorPickerRow
import casa.nuviofy.tv.ui.components.ClockFormatPickerRow
import casa.nuviofy.tv.ui.components.LayoutPreviewThumbnail
import casa.nuviofy.tv.ui.components.OnScreenClockPill
import casa.nuviofy.tv.ui.components.PlasmaLoader
import casa.nuviofy.tv.ui.components.TextAndComponentScaleSection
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
import casa.nuviofy.tv.ui.theme.interfaceModeTitle
import casa.nuviofy.tv.ui.theme.localizedLanguageName
import java.util.Locale

private enum class LanguagePickerTarget {
    PRIMARY_SUB,
    SECONDARY_SUB,
    AUDIO
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    val str = LocalAppStrings.current
    val s = state.settings
    val dbGain = GanhoMath.decibeis(s.volumeBoostPct)
    var pickerTarget by remember { mutableStateOf<LanguagePickerTarget?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = str.settingsTitle,
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = str.settingsSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                if (s.showOnScreenClock) {
                    OnScreenClockPill()
                }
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

        // Subtitles & Languages (App Locale + Audio + Subtitles with Greek Ελληνικά first-class support)
        item {
            SettingsGroup(title = str.subtitlesLanguagesTitle) {
                // App UI Language
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = str.appLanguageLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = str.appLanguageSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = s.appLanguage == lang
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateSettings { it.copy(appLanguage = lang) } },
                                label = { Text(lang.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("settings_app_lang_${lang.tag}")
                            )
                        }
                    }
                }

                // Preferred Audio Language
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { pickerTarget = LanguagePickerTarget.AUDIO }
                        .testTag("settings_audio_lang_button"),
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
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = IceSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = str.preferredAudioLang,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = str.preferredAudioDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = str.localizedLanguageName(s.preferredAudioLang),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Preferred Subtitle Language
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
                                text = str.preferredSubtitleLang,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = str.preferredSubtitleDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                    TextButton(
                        onClick = { pickerTarget = LanguagePickerTarget.PRIMARY_SUB },
                        modifier = Modifier.testTag("settings_sub_lang_all_button")
                    ) {
                        Text(str.allLanguagesCount(SubtitleLanguages.options.size))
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
                            label = { Text(str.localizedLanguageName(langName)) },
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
                                onClick = { pickerTarget = LanguagePickerTarget.PRIMARY_SUB },
                                label = { Text(str.localizedLanguageName(s.preferredSubtitleLang)) },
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
                        .clickable { pickerTarget = LanguagePickerTarget.SECONDARY_SUB }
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
                                text = str.fallbackSubtitleLang,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = str.fallbackSubtitleDesc(str.localizedLanguageName(s.preferredSubtitleLang)),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = str.localizedLanguageName(s.secondarySubtitleLang),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Playback & Audio (GanhoMath + Downmix)
        item {
            SettingsGroup(title = str.playbackAudioTitle) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(str.defaultVolumeBoost, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${s.volumeBoostPct}% (${String.format(Locale.US, "%+.1f dB", dbGain)})",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceSecondary
                        )
                    }
                    Text(
                        text = str.volumeBoostHint,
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
                    title = str.downmixTitle,
                    subtitle = str.downmixSubtitle,
                    checked = s.downmixToStereo,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(downmixToStereo = checked) } }
                )
            }
        }

        // Appearance with live Plasma preview
        item {
            SettingsGroup(title = str.appearanceTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(str.loadingPreview, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (s.reduceMotion) {
                                if (str.isGreek) "Στατικός δακτύλιος Plasma" else "Static low-motion Plasma ring"
                            } else {
                                if (str.isGreek) "Κινούμενοι δακτύλιοι φόρτωσης Plasma" else "Animated Plasma loading rings"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    PlasmaLoader(size = 48.dp, reducedMotion = s.reduceMotion)
                }

                SettingsToggleRow(
                    title = str.reduceMotion,
                    subtitle = str.reduceMotionDesc,
                    checked = s.reduceMotion,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(reduceMotion = checked) } }
                )

                SettingsToggleRow(
                    title = str.onScreenClockTitle,
                    subtitle = str.onScreenClockDesc,
                    checked = s.showOnScreenClock,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(showOnScreenClock = checked) } },
                    switchModifier = Modifier.testTag("settings_clock_toggle")
                )

                AnimatedVisibility(visible = s.showOnScreenClock) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(str.clockFormatLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = str.clockFormatDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                        ClockFormatPickerRow(
                            currentFormat = s.clockFormat,
                            onSelect = { fmt -> onUpdateSettings { it.copy(clockFormat = fmt) } },
                            testTagPrefix = "settings_clock_format"
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${str.accentColorLabel} (${s.accentColor.title})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = str.accentColorDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    AccentColorPickerRow(
                        currentAccent = s.accentColor,
                        onSelect = { accent -> onUpdateSettings { it.copy(accentColor = accent) } }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(str.homeLayoutLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        text = str.homeLayoutDesc,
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(str.interfaceSizeLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = "${s.textScalePct}% / ${s.componentScalePct}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = IceSecondary
                        )
                    }
                    Text(
                        text = str.interfaceSizeDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                    TextAndComponentScaleSection(
                        matchingPreset = s.matchingInterfaceSizePreset(),
                        textScalePct = s.textScalePct,
                        componentScalePct = s.componentScalePct,
                        onSelectPreset = { size ->
                            onUpdateSettings {
                                it.copy(
                                    interfaceSize = size,
                                    textScalePct = size.scalePct,
                                    componentScalePct = size.scalePct
                                )
                            }
                        },
                        onUpdateScale = { nextText, nextComp ->
                            onUpdateSettings { current ->
                                val matched = casa.nuviofy.tv.data.InterfaceSize.entries.firstOrNull {
                                    it.scalePct == nextText && it.scalePct == nextComp
                                } ?: current.interfaceSize
                                current.copy(
                                    interfaceSize = matched,
                                    textScalePct = nextText,
                                    componentScalePct = nextComp
                                )
                            }
                        },
                        showPreview = true,
                        testTagPrefix = "settings"
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(str.interfaceModeLabel, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InterfacePreference.entries.forEach { pref ->
                            FilterChip(
                                selected = s.interfacePreference == pref,
                                onClick = { onUpdateSettings { it.copy(interfacePreference = pref) } },
                                label = { Text(str.interfaceModeTitle(pref)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = ObsidianBg
                                ),
                                modifier = Modifier.testTag("settings_interface_mode_${pref.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Sources & Add-ons
        item {
            SettingsGroup(title = str.addonsSourcesTitle) {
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
                        text = str.manageAddonsCount(state.installedAddons.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary
                    )
                }

                if (state.installedAddons.isEmpty() && state.m3uPlaylists.isEmpty()) {
                    Text(
                        text = str.noExternalAddonsYet,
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
            SettingsGroup(title = str.metadataAboutTitle) {
                OutlinedTextField(
                    value = s.tmdbApiKey,
                    onValueChange = { key -> onUpdateSettings { it.copy(tmdbApiKey = key) } },
                    label = { Text(str.tmdbKeyLabel) },
                    placeholder = { Text(str.tmdbKeyPlaceholder) },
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
                    text = if (str.isGreek) {
                        "Περιλαμβάνει 40 τίτλους, οδηγούς επεισοδίων, ηθοποιούς, ελληνικά μενού & υπότιτλους και κατάλογο Live TV. Άδεια GPL-3.0."
                    } else {
                        "Includes the bundled 40-title catalog, episode guides, cast portraits, cinematic collection banners, and curated public Live TV add-on directory. Licensed GPL-3.0."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }
    }

    val activeTarget = pickerTarget
    if (activeTarget != null) {
        val sheetTitle = when (activeTarget) {
            LanguagePickerTarget.PRIMARY_SUB -> str.preferredSubtitleLang
            LanguagePickerTarget.SECONDARY_SUB -> str.fallbackSubtitleLang
            LanguagePickerTarget.AUDIO -> str.preferredAudioLang
        }
        val currentSelection = when (activeTarget) {
            LanguagePickerTarget.PRIMARY_SUB -> s.preferredSubtitleLang
            LanguagePickerTarget.SECONDARY_SUB -> s.secondarySubtitleLang
            LanguagePickerTarget.AUDIO -> s.preferredAudioLang
        }
        SubtitleLanguagePickerSheet(
            title = sheetTitle,
            selectedLanguage = currentSelection,
            includeOff = activeTarget != LanguagePickerTarget.AUDIO,
            onSelect = { chosen ->
                onUpdateSettings { current ->
                    when (activeTarget) {
                        LanguagePickerTarget.PRIMARY_SUB -> current.copy(preferredSubtitleLang = chosen)
                        LanguagePickerTarget.SECONDARY_SUB -> current.copy(secondarySubtitleLang = chosen)
                        LanguagePickerTarget.AUDIO -> current.copy(preferredAudioLang = chosen)
                    }
                }
                pickerTarget = null
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubtitleLanguagePickerSheet(
    title: String,
    selectedLanguage: String,
    includeOff: Boolean,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val str = LocalAppStrings.current
    var query by remember { mutableStateOf("") }
    val baseOptions = remember(includeOff) {
        if (includeOff) SubtitleLanguages.options
        else SubtitleLanguages.options.filter { !SubtitleLanguages.isOff(it.name) }
    }
    val filtered = remember(query, baseOptions, str.isGreek) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) baseOptions
        else baseOptions.filter {
            it.name.lowercase().contains(q) ||
                it.nativeName.lowercase().contains(q) ||
                str.localizedLanguageName(it.name).lowercase().contains(q) ||
                it.primaryCode.lowercase().contains(q) ||
                it.aliases.any { alias -> alias.contains(q) }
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
                placeholder = { Text(str.searchLanguagePlaceholder, color = TextMuted) },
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
                    val displayPrimary = str.localizedLanguageName(opt.name)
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
                                    text = displayPrimary,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isSelected) accent else TextPrimary
                                )
                                Text(
                                    text = if (displayPrimary.equals(opt.nativeName, ignoreCase = true)) {
                                        opt.name
                                    } else {
                                        opt.nativeName
                                    },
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
    onCheckedChange: (Boolean) -> Unit,
    switchModifier: Modifier = Modifier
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
            modifier = switchModifier,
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
    val str = LocalAppStrings.current
    val session = state.nuvioSession?.takeIf { it.isSignedIn }

    SettingsGroup(title = str.nuvioAccountTitle) {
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
                    Text(str.nuvioAccountManage, color = TextPrimary)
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
                    Text(str.signOut)
                }
            }
        } else {
            Text(
                text = str.nuvioAccountOptional,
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
                Text(str.nuvioSignInButton, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
