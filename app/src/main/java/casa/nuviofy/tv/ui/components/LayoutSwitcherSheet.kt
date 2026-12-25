package casa.nuviofy.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import casa.nuviofy.tv.data.AccentColor
import casa.nuviofy.tv.data.ClockFormat
import casa.nuviofy.tv.data.HomeLayout
import casa.nuviofy.tv.data.InterfaceSize
import casa.nuviofy.tv.ui.theme.CinemaGold
import casa.nuviofy.tv.ui.theme.DiscoverRose
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.LocalAppStrings
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianCardHigh
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
import casa.nuviofy.tv.ui.theme.clockFormatTitle
import casa.nuviofy.tv.ui.theme.interfaceSizeTitle
import casa.nuviofy.tv.ui.theme.paletteFor

@Composable
fun AccentColorPickerRow(
    currentAccent: AccentColor,
    onSelect: (AccentColor) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(AccentColor.entries) { accent ->
            val selected = accent == currentAccent
            val palette = paletteFor(accent)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(accent) }
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .testTag("accent_color_${accent.name.lowercase()}")
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) TextPrimary else ObsidianOutlineSubtle
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(palette.primary, palette.secondary))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "${accent.title} selected",
                                tint = ObsidianBg,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Text(
                    text = accent.title.substringBefore(" "),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                    ),
                    color = if (selected) palette.primary else TextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InterfaceSizePickerRow(
    currentSize: InterfaceSize?,
    onSelect: (InterfaceSize) -> Unit,
    testTagPrefix: String = "interface_size",
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        InterfaceSize.entries.forEach { size ->
            val selected = size == currentSize
            FilterChip(
                selected = selected,
                onClick = { onSelect(size) },
                label = { Text(str.interfaceSizeTitle(size)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = ObsidianBg
                ),
                modifier = Modifier.testTag("${testTagPrefix}_${size.name.lowercase()}")
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClockFormatPickerRow(
    currentFormat: ClockFormat,
    onSelect: (ClockFormat) -> Unit,
    testTagPrefix: String = "clock_format",
    modifier: Modifier = Modifier
) {
    val str = LocalAppStrings.current
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ClockFormat.entries.forEach { format ->
            val selected = format == currentFormat
            FilterChip(
                selected = selected,
                onClick = { onSelect(format) },
                label = { Text(str.clockFormatTitle(format)) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = ObsidianBg
                ),
                modifier = Modifier.testTag("${testTagPrefix}_${format.name.lowercase()}")
            )
        }
    }
}

@Composable
fun TextAndComponentScaleSection(
    matchingPreset: InterfaceSize?,
    textScalePct: Int,
    componentScalePct: Int,
    onSelectPreset: (InterfaceSize) -> Unit,
    onUpdateScale: (textPct: Int, componentPct: Int) -> Unit,
    showPreview: Boolean = true,
    testTagPrefix: String = "settings"
) {
    val str = LocalAppStrings.current
    val accent = MaterialTheme.colorScheme.primary
    var draftTextPct by remember(textScalePct) { mutableFloatStateOf(textScalePct.toFloat()) }
    var draftCompPct by remember(componentScalePct) { mutableFloatStateOf(componentScalePct.toFloat()) }
    val displayTextPct = draftTextPct.roundToInt().coerceIn(85, 150)
    val displayCompPct = draftCompPct.roundToInt().coerceIn(85, 135)
    val isCustomized = displayTextPct != 100 || displayCompPct != 100

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        InterfaceSizePickerRow(
            currentSize = matchingPreset,
            onSelect = onSelectPreset,
            testTagPrefix = "${testTagPrefix}_interface_size"
        )

        ScaleSliderControl(
            title = str.textScaleLabel,
            description = str.textScaleDesc,
            valuePct = displayTextPct,
            valueRange = 85f..150f,
            onValueChange = { next ->
                draftTextPct = next
                onUpdateScale(next.roundToInt().coerceIn(85, 150), componentScalePct)
            },
            onValueChangeFinished = {},
            onStep = { delta ->
                val next = (displayTextPct + delta).coerceIn(85, 150)
                draftTextPct = next.toFloat()
                onUpdateScale(next, componentScalePct)
            },
            testTagPrefix = "${testTagPrefix}_text_scale"
        )

        ScaleSliderControl(
            title = str.componentScaleLabel,
            description = str.componentScaleDesc,
            valuePct = displayCompPct,
            valueRange = 85f..135f,
            onValueChange = { next ->
                draftCompPct = next
            },
            onValueChangeFinished = {
                onUpdateScale(textScalePct, draftCompPct.roundToInt().coerceIn(85, 135))
            },
            onStep = { delta ->
                val next = (displayCompPct + delta).coerceIn(85, 135)
                draftCompPct = next.toFloat()
                onUpdateScale(textScalePct, next)
            },
            testTagPrefix = "${testTagPrefix}_component_scale"
        )

        if (isCustomized) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (matchingPreset == null) {
                        "${str.customLabel}: ${displayTextPct}% / ${displayCompPct}%"
                    } else {
                        "${str.interfaceSizeTitle(matchingPreset)}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = IceSecondary
                )
                TextButton(
                    onClick = {
                        draftTextPct = 100f
                        draftCompPct = 100f
                        onSelectPreset(InterfaceSize.STANDARD)
                    },
                    modifier = Modifier.testTag("${testTagPrefix}_scale_reset_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.RestartAlt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(str.resetScaleLabel)
                }
            }
        }

        if (showPreview) {
            val currentDensity = LocalDensity.current
            val committedTextScale = textScalePct.coerceIn(85, 150) / 100f
            val committedCompScale = componentScalePct.coerceIn(85, 135) / 100f
            val draftTextScale = displayTextPct / 100f
            val draftCompScale = displayCompPct / 100f
            val compRatio = draftCompScale / committedCompScale
            val textRatio = draftTextScale / committedTextScale
            val previewDensity = Density(
                density = currentDensity.density * compRatio,
                fontScale = currentDensity.fontScale * (textRatio / compRatio)
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianBg.copy(alpha = 0.72f),
                border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${str.scalePreviewLabel} • ${displayTextPct}% / ${displayCompPct}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = IceSecondary
                    )
                    CompositionLocalProvider(LocalDensity provides previewDensity) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianCardHigh,
                            border = BorderStroke(0.75.dp, accent.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = str.scalePreviewSampleTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = str.scalePreviewSampleMeta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = accent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = null,
                                            tint = ObsidianBg,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = str.play,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ObsidianBg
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
}

@Composable
private fun ScaleSliderControl(
    title: String,
    description: String,
    valuePct: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onStep: (Int) -> Unit,
    testTagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    text = "$valuePct%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                )
            }
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onStep(-5) },
                enabled = valuePct > valueRange.start.roundToInt(),
                modifier = Modifier.testTag("${testTagPrefix}_decrease")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Decrease $title",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Slider(
                value = valuePct.toFloat().coerceIn(valueRange.start, valueRange.endInclusive),
                onValueChange = onValueChange,
                onValueChangeFinished = onValueChangeFinished,
                valueRange = valueRange,
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_slider")
            )
            IconButton(
                onClick = { onStep(5) },
                enabled = valuePct < valueRange.endInclusive.roundToInt(),
                modifier = Modifier.testTag("${testTagPrefix}_increase")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Increase $title",
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun LayoutPreviewThumbnail(
    layout: HomeLayout,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val accent = when (layout) {
        HomeLayout.CINEMATIC -> primary
        HomeLayout.EDITORIAL -> CinemaGold
        HomeLayout.POSTER_GRID -> IceSecondary
        HomeLayout.COMPACT_FEED -> DiscoverRose
        HomeLayout.TV_SHOWCASE -> primary
    }
    Surface(
        modifier = modifier.size(width = 76.dp, height = 56.dp),
        shape = RoundedCornerShape(10.dp),
        color = ObsidianBg,
        border = BorderStroke(
            width = if (active) 1.5.dp else 0.75.dp,
            color = if (active) accent else ObsidianOutlineSubtle
        )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            val w = size.width
            val h = size.height
            val block = ObsidianCardHigh
            val soft = Color.White.copy(alpha = 0.22f)
            when (layout) {
                HomeLayout.CINEMATIC -> {
                    drawRoundRect(accent.copy(alpha = 0.45f), Offset.Zero, Size(w, h * 0.54f), CornerRadius(6f))
                    val cardW = (w - 8f) / 3f
                    for (i in 0..2) {
                        drawRoundRect(
                            block,
                            Offset(i * (cardW + 4f), h * 0.64f),
                            Size(cardW, h * 0.36f),
                            CornerRadius(4f)
                        )
                    }
                }
                HomeLayout.EDITORIAL -> {
                    drawRoundRect(accent.copy(alpha = 0.5f), Offset.Zero, Size(w * 0.58f, h * 0.62f), CornerRadius(5f))
                    drawRoundRect(block, Offset(w * 0.64f, 0f), Size(w * 0.36f, h * 0.28f), CornerRadius(4f))
                    drawRoundRect(soft, Offset(w * 0.64f, h * 0.34f), Size(w * 0.36f, h * 0.28f), CornerRadius(4f))
                    drawRoundRect(block, Offset(0f, h * 0.7f), Size(w, h * 0.3f), CornerRadius(4f))
                }
                HomeLayout.POSTER_GRID -> {
                    drawRoundRect(accent.copy(alpha = 0.6f), Offset.Zero, Size(w * 0.28f, h * 0.16f), CornerRadius(6f))
                    drawRoundRect(soft, Offset(w * 0.33f, 0f), Size(w * 0.28f, h * 0.16f), CornerRadius(6f))
                    val cw = (w - 8f) / 3f
                    val ch = (h * 0.76f - 4f) / 2f
                    for (r in 0..1) {
                        for (c in 0..2) {
                            drawRoundRect(
                                if (r == 0 && c == 0) accent.copy(alpha = 0.35f) else block,
                                Offset(c * (cw + 4f), h * 0.24f + r * (ch + 4f)),
                                Size(cw, ch),
                                CornerRadius(4f)
                            )
                        }
                    }
                }
                HomeLayout.COMPACT_FEED -> {
                    val rh = (h - 8f) / 3f
                    for (r in 0..2) {
                        val y = r * (rh + 4f)
                        drawRoundRect(
                            if (r == 0) accent.copy(alpha = 0.5f) else block,
                            Offset(0f, y),
                            Size(w * 0.32f, rh),
                            CornerRadius(4f)
                        )
                        drawRoundRect(soft, Offset(w * 0.38f, y + 2f), Size(w * 0.42f, rh * 0.35f), CornerRadius(3f))
                        drawRoundRect(block, Offset(w * 0.38f, y + rh * 0.55f), Size(w * 0.60f, rh * 0.35f), CornerRadius(3f))
                    }
                }
                HomeLayout.TV_SHOWCASE -> {
                    drawRoundRect(accent.copy(alpha = 0.55f), Offset(w * 0.08f, 0f), Size(w * 0.84f, h * 0.5f), CornerRadius(6f))
                    val cw = (w - 6f) / 2f
                    for (c in 0..1) {
                        drawRoundRect(
                            block,
                            Offset(c * (cw + 6f), h * 0.60f),
                            Size(cw, h * 0.40f),
                            CornerRadius(5f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutSwitcherSheet(
    currentLayout: HomeLayout,
    currentAccent: AccentColor,
    currentInterfaceSize: InterfaceSize? = InterfaceSize.STANDARD,
    textScalePct: Int = 100,
    componentScalePct: Int = 100,
    showOnScreenClock: Boolean = true,
    clockFormat: ClockFormat = ClockFormat.AUTO,
    onSelectLayout: (HomeLayout) -> Unit,
    onSelectAccent: (AccentColor) -> Unit,
    onSelectInterfaceSize: (InterfaceSize) -> Unit = {},
    onUpdateScale: (Int, Int) -> Unit = { _, _ -> },
    onToggleClock: (Boolean) -> Unit = {},
    onSelectClockFormat: (ClockFormat) -> Unit = {},
    onDismiss: () -> Unit
) {
    val str = LocalAppStrings.current
    val activeAccent = MaterialTheme.colorScheme.primary
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = str.appearanceTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = if (str.isGreek) {
                    "Επιλέξτε παλέτα χρωμάτων, κλίμακα κειμένου/στοιχείων και διάταξη."
                } else {
                    "Pick accent colors, text & component scale, and home layouts."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Text(
                text = "${str.accentColorLabel} (${currentAccent.title})",
                style = MaterialTheme.typography.titleMedium,
                color = activeAccent
            )
            AccentColorPickerRow(
                currentAccent = currentAccent,
                onSelect = onSelectAccent
            )

            Spacer(Modifier.height(2.dp))
            Text(
                text = "${str.interfaceSizeLabel} (${textScalePct}% / ${componentScalePct}%)",
                style = MaterialTheme.typography.titleMedium,
                color = activeAccent
            )
            TextAndComponentScaleSection(
                matchingPreset = currentInterfaceSize,
                textScalePct = textScalePct,
                componentScalePct = componentScalePct,
                onSelectPreset = onSelectInterfaceSize,
                onUpdateScale = onUpdateScale,
                showPreview = false,
                testTagPrefix = "sheet"
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = ObsidianSurfaceVariant,
                border = BorderStroke(0.75.dp, ObsidianOutlineSubtle)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = str.onScreenClockTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = str.onScreenClockDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = showOnScreenClock,
                            onCheckedChange = onToggleClock,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = activeAccent
                            ),
                            modifier = Modifier.testTag("sheet_clock_toggle")
                        )
                    }
                    if (showOnScreenClock) {
                        ClockFormatPickerRow(
                            currentFormat = clockFormat,
                            onSelect = onSelectClockFormat,
                            testTagPrefix = "sheet_clock_format"
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = str.homeLayoutLabel,
                style = MaterialTheme.typography.titleMedium,
                color = activeAccent
            )

            HomeLayout.entries.forEach { layout ->
                val active = layout == currentLayout
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onSelectLayout(layout)
                            onDismiss()
                        }
                        .testTag("layout_option_${layout.name.lowercase()}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (active) activeAccent.copy(alpha = 0.14f) else ObsidianSurfaceVariant,
                    border = BorderStroke(
                        width = if (active) 1.5.dp else 0.75.dp,
                        color = if (active) activeAccent else ObsidianOutlineSubtle
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        LayoutPreviewThumbnail(layout = layout, active = active)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = layout.title,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) activeAccent else TextPrimary
                                )
                                if (active) {
                                    Surface(
                                        shape = CircleShape,
                                        color = activeAccent.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = activeAccent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = layout.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        if (active) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Selected",
                                tint = activeAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
