package casa.nuviofy.tv.data

import kotlinx.serialization.Serializable

enum class MediaType { MOVIE, SERIES }

enum class UserRating { NONE, DISLIKE, LIKE, LOVE }

enum class InterfacePreference(val code: Int, val label: String) {
    AUTO(2, "Auto"),
    TV(0, "TV / Landscape"),
    MOBILE(1, "Mobile")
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
    val quality: String
)

data class PlaybackTarget(
    val title: String,
    val subtitle: String,
    val url: String,
    val isLive: Boolean,
    val mediaId: Int? = null,
    val artworkAsset: String? = null,
    val resumePositionMs: Long = 0L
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
    val interfacePreference: InterfacePreference = InterfacePreference.AUTO,
    val tmdbApiKey: String = ""
)
