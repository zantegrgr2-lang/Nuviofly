package casa.nuviofy.tv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.AccentColor
import casa.nuviofy.tv.data.HomeLayout
import casa.nuviofy.tv.ui.theme.CinemaGold
import casa.nuviofy.tv.ui.theme.DiscoverRose
import casa.nuviofy.tv.ui.theme.IceSecondary
import casa.nuviofy.tv.ui.theme.ObsidianBg
import casa.nuviofy.tv.ui.theme.ObsidianCardHigh
import casa.nuviofy.tv.ui.theme.ObsidianOutlineSubtle
import casa.nuviofy.tv.ui.theme.ObsidianSurface
import casa.nuviofy.tv.ui.theme.ObsidianSurfaceVariant
import casa.nuviofy.tv.ui.theme.TextMuted
import casa.nuviofy.tv.ui.theme.TextPrimary
import casa.nuviofy.tv.ui.theme.TextSecondary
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
    onSelectLayout: (HomeLayout) -> Unit,
    onSelectAccent: (AccentColor) -> Unit,
    onDismiss: () -> Unit
) {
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
                text = "Appearance & Layout",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Pick from 7 accent colors and 5 distinct home layouts.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )

            Text(
                text = "Accent Color (${currentAccent.title})",
                style = MaterialTheme.typography.titleMedium,
                color = activeAccent
            )
            AccentColorPickerRow(
                currentAccent = currentAccent,
                onSelect = onSelectAccent
            )

            Spacer(Modifier.height(2.dp))
            Text(
                text = "Home Layout",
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
