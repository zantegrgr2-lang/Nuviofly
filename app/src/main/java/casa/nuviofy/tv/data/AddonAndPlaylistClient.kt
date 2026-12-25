package casa.nuviofy.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Real HTTP networking for Stremio-compatible add-on manifests, Live TV catalogs,
 * stream resolution, and M3U/M3U8 playlist parsing.
 */
class AddonAndPlaylistClient {
    private val json = Json { ignoreUnknownKeys = true }

    private val browserUa =
        "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    suspend fun fetchAddonChannels(addon: AddonSource): Result<List<LiveChannel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val baseUrl = addon.manifestUrl.removeSuffix("/manifest.json").trimEnd('/')
                val manifestText = httpGet(addon.manifestUrl)
                val manifest = json.parseToJsonElement(manifestText).jsonObject
                val catalogs = manifest["catalogs"]?.jsonArray.orEmpty()

                val tvCatalog = catalogs.firstOrNull { catEl ->
                    val type = catEl.jsonObject["type"]?.jsonPrimitive?.content.orEmpty().lowercase()
                    type == "tv" || type == "channel"
                }?.jsonObject ?: return@runCatching emptyList()

                val catType = tvCatalog["type"]?.jsonPrimitive?.content ?: "tv"
                val catId = tvCatalog["id"]?.jsonPrimitive?.content ?: return@runCatching emptyList()
                val catalogUrl = "$baseUrl/catalog/$catType/$catId.json"
                val catalogText = httpGet(catalogUrl)
                val metas = json.parseToJsonElement(catalogText).jsonObject["metas"]?.jsonArray.orEmpty()

                metas.take(60).mapIndexedNotNull { idx, el ->
                    val obj = el.jsonObject
                    val id = obj["id"]?.jsonPrimitive?.content ?: return@mapIndexedNotNull null
                    val name = obj["name"]?.jsonPrimitive?.content ?: id
                    val poster = obj["poster"]?.jsonPrimitive?.content
                        ?: obj["logo"]?.jsonPrimitive?.content
                    val genre = obj["genres"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.content
                        ?: tvCatalog["name"]?.jsonPrimitive?.content
                        ?: addon.name

                    LiveChannel(
                        id = "${addon.name}:$id",
                        name = name,
                        group = genre,
                        logoUrl = poster,
                        streamUrl = null, // Resolved on demand via /stream/{type}/{id}.json
                        sourceName = "$catType|$baseUrl|$id",
                        nowPlaying = "Live Broadcast • ${addon.name}",
                        progressFraction = ((idx * 17 + 23) % 85 + 10) / 100f
                    )
                }
            }
        }

    suspend fun resolveAddonChannelStreams(channel: LiveChannel): Result<List<StreamCandidate>> =
        withContext(Dispatchers.IO) {
            runCatching {
                channel.streamUrl?.let { direct ->
                    return@runCatching listOf(
                        StreamCandidate(
                            title = channel.name,
                            provider = channel.sourceName,
                            url = direct,
                            quality = "LIVE"
                        )
                    )
                }
                val parts = channel.sourceName.split("|")
                if (parts.size < 3) return@runCatching emptyList()
                val type = parts[0]
                val baseUrl = parts[1]
                val encodedId = URLEncoder.encode(parts[2], "UTF-8")
                val body = httpGet("$baseUrl/stream/$type/$encodedId.json")
                val streams = json.parseToJsonElement(body).jsonObject["streams"]?.jsonArray.orEmpty()
                streams.mapNotNull { el ->
                    val obj = el.jsonObject
                    val url = obj["url"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val title = obj["title"]?.jsonPrimitive?.content
                        ?: obj["name"]?.jsonPrimitive?.content
                        ?: channel.name
                    val quality = when {
                        title.contains("4k", true) -> "4K"
                        title.contains("1080", true) -> "1080p"
                        title.contains("720", true) -> "720p"
                        else -> "LIVE"
                    }
                    StreamCandidate(
                        title = title,
                        provider = obj["name"]?.jsonPrimitive?.content ?: "Live Stream",
                        url = url,
                        quality = quality
                    )
                }
            }
        }

    suspend fun fetchM3uPlaylist(playlist: M3uPlaylist): Result<List<LiveChannel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val text = httpGet(playlist.url)
                parseM3u(text, playlist.name)
            }
        }

    fun parseM3u(content: String, sourceName: String): List<LiveChannel> {
        val channels = mutableListOf<LiveChannel>()
        var pendingName = ""
        var pendingGroup = "General"
        var pendingLogo: String? = null
        val logoRegex = Regex("""tvg-logo="([^"]+)"""")
        val groupRegex = Regex("""group-title="([^"]+)"""")

        content.lineSequence().forEachIndexed { idx, raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEachIndexed
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> {
                    pendingLogo = logoRegex.find(line)?.groupValues?.getOrNull(1)
                    pendingGroup = groupRegex.find(line)?.groupValues?.getOrNull(1)
                        ?.takeIf { it.isNotBlank() } ?: "General"
                    pendingName = line.substringAfterLast(',').trim().ifEmpty { "Channel ${channels.size + 1}" }
                }
                !line.startsWith("#") && (line.startsWith("http://") || line.startsWith("https://")) -> {
                    val name = pendingName.ifEmpty { "Channel ${channels.size + 1}" }
                    channels.add(
                        LiveChannel(
                            id = "m3u:$sourceName:${channels.size}",
                            name = name,
                            group = pendingGroup,
                            logoUrl = pendingLogo,
                            streamUrl = line,
                            sourceName = sourceName,
                            nowPlaying = "Live Stream • $pendingGroup",
                            progressFraction = ((idx * 13 + 30) % 80 + 10) / 100f
                        )
                    )
                    pendingName = ""
                    pendingLogo = null
                }
            }
        }
        return channels
    }

    private fun httpGet(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9000
            readTimeout = 12000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", browserUa)
            setRequestProperty("Accept", "application/json, text/plain, */*")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) error("HTTP $code")
            conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
