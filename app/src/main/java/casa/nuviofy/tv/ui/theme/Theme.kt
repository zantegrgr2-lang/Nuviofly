package casa.nuviofy.tv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import casa.nuviofy.tv.data.AccentColor

private object ColorDefaults {
    val surfaceHighest = Color(0xFF25324E)
}

val NuviofyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun NuviofyTheme(
    accentColor: AccentColor = AccentColor.VIOLET,
    content: @Composable () -> Unit
) {
    val palette = paletteFor(accentColor)
    val colorScheme = darkColorScheme(
        primary = palette.primary,
        onPrimary = ObsidianBg,
        primaryContainer = palette.primaryContainer,
        onPrimaryContainer = palette.onPrimaryContainer,
        secondary = palette.secondary,
        onSecondary = ObsidianBg,
        secondaryContainer = palette.secondaryContainer,
        onSecondaryContainer = palette.onSecondaryContainer,
        tertiary = DiscoverRose,
        onTertiary = ObsidianBg,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianSurfaceVariant,
        onSurfaceVariant = TextSecondary,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianSurfaceVariant,
        surfaceContainerHigh = ObsidianCardHigh,
        surfaceContainerHighest = ColorDefaults.surfaceHighest,
        outline = ObsidianOutline,
        outlineVariant = ObsidianOutlineSubtle,
        error = ErrorCoral,
        onError = ObsidianBg
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = NuviofyTypography,
        shapes = NuviofyShapes,
        content = content
    )
}
