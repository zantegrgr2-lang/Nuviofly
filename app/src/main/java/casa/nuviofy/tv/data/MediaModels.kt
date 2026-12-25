package casa.nuviofy.tv.data

import kotlinx.serialization.Serializable

enum class MediaType { MOVIE, SERIES }

enum class UserRating { NONE, DISLIKE, LIKE, LOVE }

enum class InterfacePreference(val code: Int, val label: String) {
    AUTO(2, "Auto"),
    TV(0, "TV / Landscape"),
    MOBILE(1, "Mobile")
}

enum class InterfaceSize(val code: Int, val scale: Float, val percentLabel: String) {
    COMPACT(0, 0.90f, "90%"),
    STANDARD(1, 1.00f, "100%"),
    LARGE(2, 1.12f, "112%"),
    EXTRA_LARGE(3, 1.25f, "125%");

    val scalePct: Int get() = kotlin.math.round(scale * 100f).toInt()
}

enum class ClockFormat(val code: Int, val includeSeconds: Boolean) {
    AUTO(0, false),
    HOUR_24(1, false),
    HOUR_12(2, false),
    HOUR_24_SECONDS(3, true),
    HOUR_12_SECONDS(4, true)
}

enum class AppLanguage(val code: Int, val tag: String, val label: String) {
    AUTO(0, "auto", "Auto"),
    ENGLISH(1, "en", "English"),
    GREEK(2, "el", "Ελληνικά")
}

enum class HomeLayout(val code: Int, val title: String, val subtitle: String) {
    CINEMATIC(0, "Cinematic", "Full-bleed hero carousel & horizontal shelves"),
    EDITORIAL(1, "Editorial", "Magazine lead, synopsis cards & director notes"),
    POSTER_GRID(2, "Poster Grid", "Dense multi-column wall with genre filters"),
    COMPACT_FEED(3, "Compact Feed", "Rich list rows with instant play & save"),
    TV_SHOWCASE(4, "TV Showcase", "Widescreen stage & oversized focus cards")
}

enum class AccentColor(val code: Int, val title: String) {
    VIOLET(0, "Electric Violet"),
    ICE_BLUE(1, "Arctic Cyan"),
    CRIMSON(2, "Cinema Rose"),
    GOLD(3, "Solar Gold"),
    EMERALD(4, "Neon Mint"),
    SUNSET(5, "Amber Sunset"),
    SILVER(6, "Platinum")
}

data class CastMember(
    val name: String,
    val role: String,
    val photoAsset: String?
)

data class Episode(
    val mediaIndex: Int,
    val season: Int,
    val number: Int,
    val title: String,
    val runtime: String,
    val airDate: String,
    val overview: String,
    val stillAsset: String?
)

data class ParentalGuideEntry(
    val category: String,
    val iconAsset: String,
    val severity: String,
    val level: Int // 0 = None, 1 = Mild, 2 = Moderate, 3 = Severe
)

data class RatingBreakdown(
    val composite: Int,
    val imdb: String,
    val rottenTomatoes: String,
    val tmdb: String,
    val trakt: String
)

data class MediaItem(
    val id: Int,
    val title: String,
    val type: MediaType,
    val genres: List<String>,
    val year: String,
    val runtime: String,
    val ageRating: String,
    val synopsis: String,
    val artAsset: String,
    val compositeScore: Int,
    val director: String?,
    val cast: List<CastMember>,
    val episodes: List<Episode>,
    val parentalGuide: List<ParentalGuideEntry>,
    val badges: List<String>,
    val ratingBreakdown: RatingBreakdown,
    val streamUrl: String? = null
) {
    val isSeries: Boolean get() = type == MediaType.SERIES
}

data class MediaCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val bannerAsset: String,
    val mediaIds: List<Int>
)

@Serializable
data class AddonSource(
    val name: String,
    val manifestUrl: String,
    val descriptionEn: String,
    val descriptionPt: String = "",
    val isRecommended: Boolean = false
)

@Serializable
data class M3uPlaylist(
    val name: String,
    val url: String,
    val maxConnections: Int = 2
)

data class LiveChannel(
    val id: String,
    val name: String,
    val group: String,
    val logoUrl: String?,
    val streamUrl: String?,
    val sourceName: String,
    val nowPlaying: String,
    val progressFraction: Float
)

data class StreamCandidate(
    val title: String,
    val provider: String,
    val url: String,
    val quality: String,
    val externalUrl: String? = null,
    val addonName: String = "",
    val isNotWebReady: Boolean = false
)

data class PlaybackTarget(
    val title: String,
    val subtitle: String,
    val url: String,
    val isLive: Boolean,
    val mediaId: Int? = null,
    val artworkAsset: String? = null,
    val resumePositionMs: Long = 0L,
    val subtitleUrl: String? = null,
    val subtitleLang: String? = null,
    val subtitles: List<StremioSubtitle> = emptyList(),
    val preferredSubtitleLang: String = "English",
    val secondarySubtitleLang: String = SubtitleLanguages.OFF,
    val preferredAudioLang: String = "English"
)

data class StremioResourceSpec(
    val name: String,
    val types: List<String> = emptyList(),
    val idPrefixes: List<String> = emptyList()
)

data class StremioCatalogSpec(
    val type: String,
    val id: String,
    val name: String,
    val supportsSearch: Boolean = false,
    val genres: List<String> = emptyList()
)

data class StremioManifest(
    val id: String,
    val name: String,
    val version: String,
    val description: String,
    val logo: String?,
    val background: String?,
    val manifestUrl: String,
    val baseUrl: String,
    val types: List<String>,
    val resources: List<StremioResourceSpec>,
    val catalogs: List<StremioCatalogSpec>,
    val idPrefixes: List<String>
) {
    fun supportsResource(resourceName: String, type: String? = null, mediaId: String? = null): Boolean {
        val matching = resources.filter { it.name.equals(resourceName, ignoreCase = true) }
        if (matching.isEmpty()) return false
        return matching.any { res ->
            val typeOk = type == null ||
                (res.types.isEmpty() && (types.isEmpty() || types.any { it.equals(type, true) })) ||
                res.types.any { it.equals(type, true) }
            val prefixes = res.idPrefixes.ifEmpty { idPrefixes }
            val prefixOk = mediaId == null || prefixes.isEmpty() || prefixes.any { mediaId.startsWith(it) }
            typeOk && prefixOk
        }
    }

    val capabilityLabels: List<String>
        get() = buildList {
            if (catalogs.any { it.type.equals("tv", true) || it.type.equals("channel", true) }) add("Live TV")
            if (catalogs.any { !it.type.equals("tv", true) && !it.type.equals("channel", true) }) add("Catalog")
            if (supportsResource("meta")) add("Meta")
            if (supportsResource("stream")) add("Streams")
            if (supportsResource("subtitles")) add("Subtitles")
        }.ifEmpty { listOf("Add-on") }
}

data class StremioMetaPreview(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val background: String?,
    val year: String,
    val imdbRating: String?,
    val genres: List<String>,
    val description: String,
    val addonName: String,
    val addonBaseUrl: String,
    val catalogName: String
)

data class StremioVideoEpisode(
    val id: String,
    val title: String,
    val season: Int,
    val episode: Int,
    val overview: String,
    val thumbnail: String?,
    val released: String
)

data class StremioMetaDetail(
    val id: String,
    val type: String,
    val name: String,
    val poster: String?,
    val background: String?,
    val year: String,
    val runtime: String,
    val imdbRating: String?,
    val genres: List<String>,
    val cast: List<String>,
    val director: String?,
    val description: String,
    val videos: List<StremioVideoEpisode>,
    val addonName: String
)

data class StremioSubtitle(
    val id: String,
    val url: String,
    val lang: String,
    val addonName: String,
    val label: String = ""
)

data class StremioCatalogSection(
    val key: String,
    val title: String,
    val type: String,
    val addonName: String,
    val manifestUrl: String,
    val items: List<StremioMetaPreview>
)

data class WatchProgress(
    val mediaId: Int,
    val positionMs: Long,
    val durationMs: Long,
    val episodeLabel: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val fraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

data class AppSettings(
    val volumeBoostPct: Int = 100,
    val downmixToStereo: Boolean = true,
    val reduceMotion: Boolean = false,
    val autoplayTrailers: Boolean = true,
    val preferredAudioLang: String = "English",
    val preferredSubtitleLang: String = "English",
    val secondarySubtitleLang: String = SubtitleLanguages.OFF,
    val appLanguage: AppLanguage = AppLanguage.AUTO,
    val interfacePreference: InterfacePreference = InterfacePreference.AUTO,
    val interfaceSize: InterfaceSize = InterfaceSize.STANDARD,
    val textScalePct: Int = 100,
    val componentScalePct: Int = 100,
    val showOnScreenClock: Boolean = true,
    val clockFormat: ClockFormat = ClockFormat.AUTO,
    val homeLayout: HomeLayout = HomeLayout.CINEMATIC,
    val accentColor: AccentColor = AccentColor.VIOLET,
    val tmdbApiKey: String = ""
) {
    fun matchingInterfaceSizePreset(): InterfaceSize? =
        InterfaceSize.entries.firstOrNull {
            it.scalePct == textScalePct && it.scalePct == componentScalePct
        }
}

const val NUVIO_DEFAULT_SERVER_URL = "https://api.nuvio.tv"
const val NUVIO_TV_LINK_WEB_URL = "https://nuvio.tv/tv-login"

@Serializable
data class NuvioSession(
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val accessToken: String = "",
    val refreshToken: String = "",
    val serverUrl: String = NUVIO_DEFAULT_SERVER_URL,
    val apiKey: String = "",
    val expiresAtMs: Long = 0L,
    val signedInAtMs: Long = 0L
) {
    val isSignedIn: Boolean
        get() = accessToken.isNotBlank() && (userId.isNotBlank() || email.isNotBlank())
}

data class NuvioTvPairingSession(
    val code: String,
    val verifyUrl: String,
    val deviceCode: String,
    val expiresInSec: Int = 300
)

sealed interface NuvioAuthStatus {
    data object SignedOut : NuvioAuthStatus
    data object Loading : NuvioAuthStatus
    data class SignedIn(val session: NuvioSession) : NuvioAuthStatus
    data class Error(val message: String) : NuvioAuthStatus
}

