package casa.nuviofy.tv.ui.theme

import androidx.compose.ui.graphics.Color
import casa.nuviofy.tv.data.AccentColor

val ObsidianBg = Color(0xFF080B12)
val ObsidianSurface = Color(0xFF101522)
val ObsidianSurfaceVariant = Color(0xFF171F31)
val ObsidianCardHigh = Color(0xFF1E2840)
val ObsidianOutline = Color(0xFF283450)
val ObsidianOutlineSubtle = Color(0x28FFFFFF)

val VioletPrimary = Color(0xFF8B6CFF)
val VioletPrimaryDark = Color(0xFF6B4AE6)
val VioletContainer = Color(0xFF231C46)
val VioletOnContainer = Color(0xFFE5DDFF)

val IceSecondary = Color(0xFF38BDF8)
val IceContainer = Color(0xFF102A3C)
val IceOnContainer = Color(0xFFCFF0FF)

val CinemaGold = Color(0xFFF5B942)
val DiscoverRose = Color(0xFFFF5C8A)
val LiveEmerald = Color(0xFF34D399)
val AmberSunset = Color(0xFFFF7A45)
val PlatinumSilver = Color(0xFFD4DCF0)
val ErrorCoral = Color(0xFFFF6B6B)

val TextPrimary = Color(0xFFF4F6FB)
val TextSecondary = Color(0xFFA7B1C8)
val TextMuted = Color(0xFF6F7B97)

data class AccentPalette(
    val primary: Color,
    val secondary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color
)

fun paletteFor(accent: AccentColor): AccentPalette = when (accent) {
    AccentColor.VIOLET -> AccentPalette(
        primary = VioletPrimary,
        secondary = IceSecondary,
        primaryContainer = VioletContainer,
        onPrimaryContainer = VioletOnContainer,
        secondaryContainer = IceContainer,
        onSecondaryContainer = IceOnContainer
    )
    AccentColor.ICE_BLUE -> AccentPalette(
        primary = IceSecondary,
        secondary = Color(0xFFA78BFA),
        primaryContainer = IceContainer,
        onPrimaryContainer = IceOnContainer,
        secondaryContainer = Color(0xFF241D44),
        onSecondaryContainer = Color(0xFFE6DDFF)
    )
    AccentColor.CRIMSON -> AccentPalette(
        primary = DiscoverRose,
        secondary = CinemaGold,
        primaryContainer = Color(0xFF3B1527),
        onPrimaryContainer = Color(0xFFFFD8E4),
        secondaryContainer = Color(0xFF362811),
        onSecondaryContainer = Color(0xFFFFECC2)
    )
    AccentColor.GOLD -> AccentPalette(
        primary = CinemaGold,
        secondary = AmberSunset,
        primaryContainer = Color(0xFF382A0E),
        onPrimaryContainer = Color(0xFFFFEFC7),
        secondaryContainer = Color(0xFF3B1E12),
        onSecondaryContainer = Color(0xFFFFDDD0)
    )
    AccentColor.EMERALD -> AccentPalette(
        primary = LiveEmerald,
        secondary = IceSecondary,
        primaryContainer = Color(0xFF10342A),
        onPrimaryContainer = Color(0xFFCAFFEE),
        secondaryContainer = IceContainer,
        onSecondaryContainer = IceOnContainer
    )
    AccentColor.SUNSET -> AccentPalette(
        primary = AmberSunset,
        secondary = DiscoverRose,
        primaryContainer = Color(0xFF3D1D11),
        onPrimaryContainer = Color(0xFFFFDFD3),
        secondaryContainer = Color(0xFF3B1527),
        onSecondaryContainer = Color(0xFFFFD8E4)
    )
    AccentColor.SILVER -> AccentPalette(
        primary = PlatinumSilver,
        secondary = Color(0xFF7DD3FC),
        primaryContainer = Color(0xFF232B3D),
        onPrimaryContainer = Color(0xFFF4F6FB),
        secondaryContainer = Color(0xFF122C3D),
        onSecondaryContainer = Color(0xFFD9F3FF)
    )
}
