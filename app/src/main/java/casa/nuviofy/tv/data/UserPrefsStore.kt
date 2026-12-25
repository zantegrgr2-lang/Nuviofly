package casa.nuviofy.tv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.nuviofyDataStore: DataStore<Preferences> by preferencesDataStore(name = "nuviofy_prefs")

data class PersistedUserData(
    val savedIds: Set<Int> = setOf(0, 2, 12, 21),
    val seenIds: Set<Int> = emptySet(),
    val skippedIds: Set<Int> = emptySet(),
    val ratings: Map<Int, UserRating> = emptyMap(),
    val watchProgress: Map<Int, WatchProgress> = emptyMap(),
    val installedAddons: List<AddonSource> = emptyList(),
    val m3uPlaylists: List<M3uPlaylist> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val nuvioSession: NuvioSession? = null
)

class UserPrefsStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SAVED_IDS = stringSetPreferencesKey("saved_ids")
        val SEEN_IDS = stringSetPreferencesKey("seen_ids")
        val SKIPPED_IDS = stringSetPreferencesKey("skipped_ids")
        val RATINGS_JSON = stringPreferencesKey("ratings_json")
        val PROGRESS_JSON = stringPreferencesKey("progress_json")
        val ADDONS_JSON = stringPreferencesKey("addons_json")
        val M3U_JSON = stringPreferencesKey("m3u_json")
        val VOLUME_BOOST = intPreferencesKey("volume_boost")
        val DOWNMIX_STEREO = booleanPreferencesKey("downmix_stereo")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val AUTOPLAY_TRAILERS = booleanPreferencesKey("autoplay_trailers")
        val AUDIO_LANG = stringPreferencesKey("audio_lang")
        val SUB_LANG = stringPreferencesKey("sub_lang")
        val SUB_SECONDARY_LANG = stringPreferencesKey("sub_secondary_lang")
        val APP_LANGUAGE = intPreferencesKey("app_language")
        val INTERFACE_MODE = intPreferencesKey("interface_mode")
        val INTERFACE_SIZE = intPreferencesKey("interface_size")
        val TEXT_SCALE_PCT = intPreferencesKey("text_scale_pct")
        val COMPONENT_SCALE_PCT = intPreferencesKey("component_scale_pct")
        val SHOW_ON_SCREEN_CLOCK = booleanPreferencesKey("show_on_screen_clock")
        val CLOCK_FORMAT = intPreferencesKey("clock_format")
        val HOME_LAYOUT = intPreferencesKey("home_layout")
        val ACCENT_COLOR = intPreferencesKey("accent_color")
        val TMDB_KEY = stringPreferencesKey("tmdb_key")
        val NUVIO_SESSION_JSON = stringPreferencesKey("nuvio_session_json")
    }

    val userData: Flow<PersistedUserData> = context.nuviofyDataStore.data.map { p ->
        val saved = p[Keys.SAVED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet()
            ?: setOf(0, 2, 12, 21)
        val seen = p[Keys.SEEN_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty()
        val skipped = p[Keys.SKIPPED_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty()

        val ratings = decodeMap(p[Keys.RATINGS_JSON]).mapValues {
            runCatching { UserRating.valueOf(it.value) }.getOrDefault(UserRating.NONE)
        }
        val progress = decodeProgress(p[Keys.PROGRESS_JSON])
        val addons = p[Keys.ADDONS_JSON]?.let {
            runCatching { json.decodeFromString<List<AddonSource>>(it) }.getOrNull()
        }.orEmpty()
        val playlists = p[Keys.M3U_JSON]?.let {
            runCatching { json.decodeFromString<List<M3uPlaylist>>(it) }.getOrNull()
        }.orEmpty()

        val modeCode = p[Keys.INTERFACE_MODE] ?: InterfacePreference.AUTO.code
        val mode = InterfacePreference.entries.firstOrNull { it.code == modeCode } ?: InterfacePreference.AUTO
        val sizeCode = p[Keys.INTERFACE_SIZE] ?: InterfaceSize.STANDARD.code
        val interfaceSize = InterfaceSize.entries.firstOrNull { it.code == sizeCode } ?: InterfaceSize.STANDARD
        val textScalePct = (p[Keys.TEXT_SCALE_PCT] ?: interfaceSize.scalePct).coerceIn(85, 150)
        val componentScalePct = (p[Keys.COMPONENT_SCALE_PCT] ?: interfaceSize.scalePct).coerceIn(85, 135)
        val clockFormatCode = p[Keys.CLOCK_FORMAT] ?: ClockFormat.AUTO.code
        val clockFormat = ClockFormat.entries.firstOrNull { it.code == clockFormatCode } ?: ClockFormat.AUTO
        val layoutCode = p[Keys.HOME_LAYOUT] ?: HomeLayout.CINEMATIC.code
        val layout = HomeLayout.entries.firstOrNull { it.code == layoutCode } ?: HomeLayout.CINEMATIC
        val accentCode = p[Keys.ACCENT_COLOR] ?: AccentColor.VIOLET.code
        val accent = AccentColor.entries.firstOrNull { it.code == accentCode } ?: AccentColor.VIOLET
        val appLangCode = p[Keys.APP_LANGUAGE] ?: AppLanguage.AUTO.code
        val appLang = AppLanguage.entries.firstOrNull { it.code == appLangCode } ?: AppLanguage.AUTO

        val nuvioSession = p[Keys.NUVIO_SESSION_JSON]?.let {
            runCatching { json.decodeFromString<NuvioSession>(it) }.getOrNull()
        }

        PersistedUserData(
            savedIds = saved,
            seenIds = seen,
            skippedIds = skipped,
            ratings = ratings,
            watchProgress = progress,
            installedAddons = addons,
            m3uPlaylists = playlists,
            settings = AppSettings(
                volumeBoostPct = (p[Keys.VOLUME_BOOST] ?: 100).coerceIn(0, 200),
                downmixToStereo = p[Keys.DOWNMIX_STEREO] ?: true,
                reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
                autoplayTrailers = p[Keys.AUTOPLAY_TRAILERS] ?: true,
                preferredAudioLang = p[Keys.AUDIO_LANG] ?: "English",
                preferredSubtitleLang = p[Keys.SUB_LANG] ?: "English",
                secondarySubtitleLang = p[Keys.SUB_SECONDARY_LANG] ?: SubtitleLanguages.OFF,
                appLanguage = appLang,
                interfacePreference = mode,
                interfaceSize = interfaceSize,
                textScalePct = textScalePct,
                componentScalePct = componentScalePct,
                showOnScreenClock = p[Keys.SHOW_ON_SCREEN_CLOCK] ?: true,
                clockFormat = clockFormat,
                homeLayout = layout,
                accentColor = accent,
                tmdbApiKey = p[Keys.TMDB_KEY].orEmpty()
            ),
            nuvioSession = nuvioSession
        )
    }

    suspend fun saveSet(saved: Set<Int>, seen: Set<Int>, skipped: Set<Int>) {
        context.nuviofyDataStore.edit { p ->
            p[Keys.SAVED_IDS] = saved.map { it.toString() }.toSet()
            p[Keys.SEEN_IDS] = seen.map { it.toString() }.toSet()
            p[Keys.SKIPPED_IDS] = skipped.map { it.toString() }.toSet()
        }
    }

    suspend fun saveRatings(ratings: Map<Int, UserRating>) {
        val raw = ratings.entries.associate { it.key.toString() to it.value.name }
        context.nuviofyDataStore.edit { it[Keys.RATINGS_JSON] = json.encodeToString(raw) }
    }

    suspend fun saveProgress(progress: Map<Int, WatchProgress>) {
        val packed = progress.entries.associate { (k, v) ->
            k.toString() to "${v.positionMs}|${v.durationMs}|${v.episodeLabel.orEmpty()}|${v.updatedAt}"
        }
        context.nuviofyDataStore.edit { it[Keys.PROGRESS_JSON] = json.encodeToString(packed) }
    }

    suspend fun saveAddons(addons: List<AddonSource>) {
        context.nuviofyDataStore.edit { it[Keys.ADDONS_JSON] = json.encodeToString(addons) }
    }

    suspend fun savePlaylists(playlists: List<M3uPlaylist>) {
        context.nuviofyDataStore.edit { it[Keys.M3U_JSON] = json.encodeToString(playlists) }
    }

    suspend fun saveSettings(settings: AppSettings) {
        context.nuviofyDataStore.edit { p ->
            p[Keys.VOLUME_BOOST] = settings.volumeBoostPct.coerceIn(0, 200)
            p[Keys.DOWNMIX_STEREO] = settings.downmixToStereo
            p[Keys.REDUCE_MOTION] = settings.reduceMotion
            p[Keys.AUTOPLAY_TRAILERS] = settings.autoplayTrailers
            p[Keys.AUDIO_LANG] = settings.preferredAudioLang
            p[Keys.SUB_LANG] = settings.preferredSubtitleLang
            p[Keys.SUB_SECONDARY_LANG] = settings.secondarySubtitleLang
            p[Keys.APP_LANGUAGE] = settings.appLanguage.code
            p[Keys.INTERFACE_MODE] = settings.interfacePreference.code
            p[Keys.INTERFACE_SIZE] = settings.interfaceSize.code
            p[Keys.TEXT_SCALE_PCT] = settings.textScalePct.coerceIn(85, 150)
            p[Keys.COMPONENT_SCALE_PCT] = settings.componentScalePct.coerceIn(85, 135)
            p[Keys.SHOW_ON_SCREEN_CLOCK] = settings.showOnScreenClock
            p[Keys.CLOCK_FORMAT] = settings.clockFormat.code
            p[Keys.HOME_LAYOUT] = settings.homeLayout.code
            p[Keys.ACCENT_COLOR] = settings.accentColor.code
            p[Keys.TMDB_KEY] = settings.tmdbApiKey
        }
    }

    suspend fun saveNuvioSession(session: NuvioSession?) {
        context.nuviofyDataStore.edit { p ->
            if (session == null) {
                p.remove(Keys.NUVIO_SESSION_JSON)
            } else {
                p[Keys.NUVIO_SESSION_JSON] = json.encodeToString(session)
            }
        }
    }

    private fun decodeMap(raw: String?): Map<Int, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(raw)
                .mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }
                .toMap()
        }.getOrDefault(emptyMap())
    }

    private fun decodeProgress(raw: String?): Map<Int, WatchProgress> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, String>>(raw).mapNotNull { (k, v) ->
                val id = k.toIntOrNull() ?: return@mapNotNull null
                val parts = v.split("|")
                val pos = parts.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
                val dur = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
                val ep = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
                val ts = parts.getOrNull(3)?.toLongOrNull() ?: System.currentTimeMillis()
                id to WatchProgress(id, pos, dur, ep, ts)
            }.toMap()
        }.getOrDefault(emptyMap())
    }
}
