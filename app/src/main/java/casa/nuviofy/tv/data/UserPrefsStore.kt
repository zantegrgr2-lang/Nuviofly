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
    val settings: AppSettings = AppSettings()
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
        val INTERFACE_MODE = intPreferencesKey("interface_mode")
        val TMDB_KEY = stringPreferencesKey("tmdb_key")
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
                interfacePreference = mode,
                tmdbApiKey = p[Keys.TMDB_KEY].orEmpty()
            )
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
            p[Keys.INTERFACE_MODE] = settings.interfacePreference.code
            p[Keys.TMDB_KEY] = settings.tmdbApiKey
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
