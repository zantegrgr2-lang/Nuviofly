package casa.nuviofy.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Full Stremio v3 Add-on protocol client (manifest, catalogs, search, meta, streams, subtitles)
 * plus M3U/M3U8 Live TV playlist parsing.
 */
class AddonAndPlaylistClient {
    private val json = Json { ignoreUnknownKeys = true }

    private val browserUa =
        "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    fun normalizeManifestUrl(rawUrl: String): String {
        var clean = rawUrl.trim()
        if (clean.startsWith("stremio://", ignoreCase = true)) {
            clean = "https://" + clean.removePrefix("stremio://").removePrefix("STREMIO://")
        }
        if (!clean.startsWith("http://", ignoreCase = true) &&
            !clean.startsWith("https://", ignoreCase = true)
        ) {
            clean = "https://$clean"
        }
        clean = clean.trimEnd('/')
        if (!clean.endsWith("/manifest.json", ignoreCase = true)) {
            clean = "$clean/manifest.json"
        }
        return clean
    }

    suspend fun fetchManifest(rawManifestUrl: String): Result<StremioManifest> =
        withContext(Dispatchers.IO) {
            runCatching {
                val manifestUrl = normalizeManifestUrl(rawManifestUrl)
                val baseUrl = manifestUrl.removeSuffix("/manifest.json").trimEnd('/')
                val body = httpGet(manifestUrl)
                val obj = json.parseToJsonElement(body).jsonObject

                val id = obj["id"]?.jsonPrimitive?.content ?: baseUrl
                val name = obj["name"]?.jsonPrimitive?.content ?: "Stremio Add-on"
                val version = obj["version"]?.jsonPrimitive?.content ?: "1.0.0"
                val description = obj["description"]?.jsonPrimitive?.content.orEmpty()
                val logo = obj["logo"]?.jsonPrimitive?.content
                val background = obj["background"]?.jsonPrimitive?.content
                val types = obj["types"]?.jsonArray?.mapNotNull {
                    (it as? JsonPrimitive)?.content
                }.orEmpty()
                val idPrefixes = obj["idPrefixes"]?.jsonArray?.mapNotNull {
                    (it as? JsonPrimitive)?.content
                }.orEmpty()

                val resources = obj["resources"]?.jsonArray?.mapNotNull { el ->
                    when (el) {
                        is JsonPrimitive -> StremioResourceSpec(name = el.content)
                        is JsonObject -> {
                            val rName = el["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                            val rTypes = el["types"]?.jsonArray?.mapNotNull {
                                (it as? JsonPrimitive)?.content
                            }.orEmpty()
                            val rPrefixes = el["idPrefixes"]?.jsonArray?.mapNotNull {
                                (it as? JsonPrimitive)?.content
                            }.orEmpty()
                            StremioResourceSpec(rName, rTypes, rPrefixes)
                        }
                        else -> null
                    }
                }.orEmpty()

                val catalogs = obj["catalogs"]?.jsonArray?.mapNotNull { el ->
                    val c = el as? JsonObject ?: return@mapNotNull null
                    val cType = c["type"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val cId = c["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                    val cName = c["name"]?.jsonPrimitive?.content ?: "$cType · $cId"
                    val extraArr = c["extra"]?.jsonArray.orEmpty()
                    val supportsSearch = extraArr.any { ex ->
                        (ex as? JsonObject)?.get("name")?.jsonPrimitive?.content.equals("search", true)
                    }
                    val genres = extraArr.firstOrNull { ex ->
                        (ex as? JsonObject)?.get("name")?.jsonPrimitive?.content.equals("genre", true)
                    }?.let { ex ->
                        (ex as? JsonObject)?.get("options")?.jsonArray?.mapNotNull {
                            (it as? JsonPrimitive)?.content
                        }
                    }.orEmpty()

                    StremioCatalogSpec(
                        type = cType,
                        id = cId,
                        name = cName,
                        supportsSearch = supportsSearch,
                        genres = genres
                    )
                }.orEmpty()

                StremioManifest(
                    id = id,
                    name = name,
                    version = version,
                    description = description,
                    logo = logo,
                    background = background,
                    manifestUrl = manifestUrl,
                    baseUrl = baseUrl,
                    types = types,
                    resources = resources,
                    catalogs = catalogs,
                    idPrefixes = idPrefixes
                )
            }
        }

    suspend fun fetchVodCatalog(
        manifest: StremioManifest,
        catalog: StremioCatalogSpec,
        searchQuery: String? = null
    ): Result<List<StremioMetaPreview>> = withContext(Dispatchers.IO) {
        runCatching {
            val encodedId = URLEncoder.encode(catalog.id, "UTF-8").replace("+", "%20")
            val url = if (!searchQuery.isNullOrBlank()) {
                val q = URLEncoder.encode(searchQuery.trim(), "UTF-8").replace("+", "%20")
                "${manifest.baseUrl}/catalog/${catalog.type}/$encodedId/search=$q.json"
            } else {
                "${manifest.baseUrl}/catalog/${catalog.type}/$encodedId.json"
            }
            val text = httpGet(url)
            val metas = json.parseToJsonElement(text).jsonObject["metas"]?.jsonArray.orEmpty()
            metas.take(40).mapNotNull { el ->
                val obj = el as? JsonObject ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val title = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val poster = obj["poster"]?.jsonPrimitive?.content
                val background = obj["background"]?.jsonPrimitive?.content
                val year = obj["releaseInfo"]?.jsonPrimitive?.content
                    ?: obj["year"]?.jsonPrimitive?.content
                    ?: ""
                val imdbRating = obj["imdbRating"]?.jsonPrimitive?.content
                val genres = obj["genres"]?.jsonArray?.mapNotNull {
                    (it as? JsonPrimitive)?.content
                }.orEmpty()
                val desc = obj["description"]?.jsonPrimitive?.content.orEmpty()
                StremioMetaPreview(
                    id = id,
                    type = obj["type"]?.jsonPrimitive?.content ?: catalog.type,
                    name = title,
                    poster = poster,
                    background = background,
                    year = year,
                    imdbRating = imdbRating,
                    genres = genres,
                    description = desc,
                    addonName = manifest.name,
                    addonBaseUrl = manifest.baseUrl,
                    catalogName = catalog.name
                )
            }
        }
    }

    suspend fun fetchMeta(
        installedManifests: List<StremioManifest>,
        type: String,
        stremioId: String
    ): Result<StremioMetaDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = installedManifests.filter {
                it.supportsResource("meta", type = type, mediaId = stremioId)
            }
            val baseUrls = (candidates.map { it.baseUrl to it.name } +
                listOf(CINEMETA_BASE_URL to "Cinemeta")).distinctBy { it.first }

            val encodedId = URLEncoder.encode(stremioId, "UTF-8").replace("+", "%20")
            var lastError: Throwable? = null

            for ((baseUrl, addonName) in baseUrls) {
                try {
                    val body = httpGet("$baseUrl/meta/$type/$encodedId.json")
                    val meta = json.parseToJsonElement(body).jsonObject["meta"]?.jsonObject
                        ?: continue
                    val id = meta["id"]?.jsonPrimitive?.content ?: stremioId
                    val name = meta["name"]?.jsonPrimitive?.content ?: continue
                    val poster = meta["poster"]?.jsonPrimitive?.content
                    val background = meta["background"]?.jsonPrimitive?.content
                    val year = meta["releaseInfo"]?.jsonPrimitive?.content
                        ?: meta["year"]?.jsonPrimitive?.content
                        ?: ""
                    val runtime = meta["runtime"]?.jsonPrimitive?.content.orEmpty()
                    val imdbRating = meta["imdbRating"]?.jsonPrimitive?.content
                    val genres = meta["genres"]?.jsonArray?.mapNotNull {
                        (it as? JsonPrimitive)?.content
                    }.orEmpty()
                    val cast = meta["cast"]?.jsonArray?.mapNotNull {
                        (it as? JsonPrimitive)?.content
                    }.orEmpty()
                    val director = meta["director"]?.jsonArray?.firstOrNull()?.let {
                        (it as? JsonPrimitive)?.content
                    }
                    val description = meta["description"]?.jsonPrimitive?.content.orEmpty()
                    val videos = meta["videos"]?.jsonArray?.mapNotNull { vEl ->
                        val v = vEl as? JsonObject ?: return@mapNotNull null
                        val vId = v["id"]?.jsonPrimitive?.content ?: return@mapNotNull null
                        val season = v["season"]?.jsonPrimitive?.intOrNull ?: 1
                        val ep = v["episode"]?.jsonPrimitive?.intOrNull ?: v["number"]?.jsonPrimitive?.intOrNull ?: 1
                        val vTitle = v["title"]?.jsonPrimitive?.content
                            ?: v["name"]?.jsonPrimitive?.content
                            ?: "Episode $ep"
                        StremioVideoEpisode(
                            id = vId,
                            title = vTitle,
                            season = season,
                            episode = ep,
                            overview = v["overview"]?.jsonPrimitive?.content.orEmpty(),
                            thumbnail = v["thumbnail"]?.jsonPrimitive?.content,
                            released = v["released"]?.jsonPrimitive?.content?.take(10).orEmpty()
                        )
                    }.orEmpty().sortedWith(compareBy({ it.season }, { it.episode }))

                    return@runCatching StremioMetaDetail(
                        id = id,
                        type = meta["type"]?.jsonPrimitive?.content ?: type,
                        name = name,
                        poster = poster,
                        background = background,
                        year = year,
                        runtime = runtime,
                        imdbRating = imdbRating,
                        genres = genres,
                        cast = cast,
                        director = director,
                        description = description,
                        videos = videos,
                        addonName = addonName
                    )
                } catch (t: Throwable) {
                    lastError = t
                }
            }
            throw (lastError ?: IllegalStateException("No meta add-on returned details for $stremioId"))
        }
    }

    suspend fun lookupStremioIdByTitle(
        installedManifests: List<StremioManifest>,
        title: String,
        mediaType: MediaType,
        year: String
    ): String? = withContext(Dispatchers.IO) {
        val stremioType = if (mediaType == MediaType.SERIES) "series" else "movie"
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return@withContext null

        val searchableBases = installedManifests
            .filter { m -> m.catalogs.any { it.type.equals(stremioType, true) && it.supportsSearch } }
            .mapNotNull { m ->
                val cat = m.catalogs.firstOrNull { it.type.equals(stremioType, true) && it.supportsSearch }
                    ?: return@mapNotNull null
                "${m.baseUrl}/catalog/$stremioType/${cat.id}"
            } + listOf("$CINEMETA_BASE_URL/catalog/$stremioType/top")

        val q = URLEncoder.encode(cleanTitle, "UTF-8").replace("+", "%20")
        for (catalogBase in searchableBases.distinct()) {
            val hit = runCatching {
                val body = httpGet("$catalogBase/search=$q.json")
                val metas = json.parseToJsonElement(body).jsonObject["metas"]?.jsonArray.orEmpty()
                val items = metas.mapNotNull { it as? JsonObject }
                val exactYear = items.firstOrNull { obj ->
                    val nameMatch = obj["name"]?.jsonPrimitive?.content.equals(cleanTitle, ignoreCase = true)
                    val release = obj["releaseInfo"]?.jsonPrimitive?.content.orEmpty()
                    nameMatch && (year.isBlank() || release.startsWith(year))
                }
                val match = exactYear
                    ?: items.firstOrNull { obj ->
                        obj["name"]?.jsonPrimitive?.content.equals(cleanTitle, ignoreCase = true)
                    }
                    ?: items.firstOrNull()
                match?.get("id")?.jsonPrimitive?.content
            }.getOrNull()
            if (!hit.isNullOrBlank()) return@withContext hit
        }
        null
    }

    suspend fun resolveStreamsForItem(
        installedManifests: List<StremioManifest>,
        type: String,
        stremioId: String
    ): List<StreamCandidate> = withContext(Dispatchers.IO) {
        val streamAddons = installedManifests.filter { m ->
            m.supportsResource("stream", type = type, mediaId = stremioId)
        }
        if (streamAddons.isEmpty()) return@withContext emptyList()

        val encodedId = URLEncoder.encode(stremioId, "UTF-8").replace("+", "%20")
        coroutineScope {
            streamAddons.map { manifest ->
                async {
                    runCatching {
                        val body = httpGet("${manifest.baseUrl}/stream/$type/$encodedId.json")
                        val streams = json.parseToJsonElement(body).jsonObject["streams"]?.jsonArray.orEmpty()
                        streams.mapNotNull { el ->
                            val obj = el as? JsonObject ?: return@mapNotNull null
                            val directUrl = obj["url"]?.jsonPrimitive?.content
                            val externalUrl = obj["externalUrl"]?.jsonPrimitive?.content
                            if (directUrl.isNullOrBlank() && externalUrl.isNullOrBlank()) {
                                return@mapNotNull null
                            }
                            val title = obj["title"]?.jsonPrimitive?.content
                                ?: obj["description"]?.jsonPrimitive?.content
                                ?: obj["name"]?.jsonPrimitive?.content
                                ?: "Stream"
                            val providerName = obj["name"]?.jsonPrimitive?.content ?: manifest.name
                            val hints = obj["behaviorHints"] as? JsonObject
                            val notWebReady = hints?.get("notWebReady")?.jsonPrimitive?.booleanOrNull == true
                            val combined = "$providerName $title"
                            val quality = when {
                                combined.contains("2160", true) || combined.contains("4k", true) -> "4K"
                                combined.contains("1080", true) -> "1080p"
                                combined.contains("720", true) -> "720p"
                                combined.contains("480", true) -> "480p"
                                directUrl == null && externalUrl != null -> "WEB"
                                else -> "HD"
                            }
                            StreamCandidate(
                                title = title.replace("\n", " • ").trim(),
                                provider = providerName,
                                url = directUrl.orEmpty(),
                                quality = quality,
                                externalUrl = externalUrl,
                                addonName = manifest.name,
                                isNotWebReady = notWebReady
                            )
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()
        }
    }

    suspend fun resolveSubtitlesForItem(
        installedManifests: List<StremioManifest>,
        type: String,
        stremioId: String
    ): List<StremioSubtitle> = withContext(Dispatchers.IO) {
        val subAddons = installedManifests.filter { m ->
            m.supportsResource("subtitles", type = type, mediaId = stremioId)
        }
        if (subAddons.isEmpty()) return@withContext emptyList()

        val encodedId = URLEncoder.encode(stremioId, "UTF-8").replace("+", "%20")
        coroutineScope {
            subAddons.map { manifest ->
                async {
                    runCatching {
                        val body = httpGet("${manifest.baseUrl}/subtitles/$type/$encodedId.json")
                        val subs = json.parseToJsonElement(body).jsonObject["subtitles"]?.jsonArray.orEmpty()
                        subs.take(60).mapNotNull { el ->
                            val obj = el as? JsonObject ?: return@mapNotNull null
                            val url = obj["url"]?.jsonPrimitive?.content ?: return@mapNotNull null
                            val lang = obj["lang"]?.jsonPrimitive?.content ?: "und"
                            val id = obj["id"]?.jsonPrimitive?.content ?: url
                            val label = obj["label"]?.jsonPrimitive?.content
                                ?: obj["name"]?.jsonPrimitive?.content
                                ?: obj["title"]?.jsonPrimitive?.content
                                ?: ""
                            StremioSubtitle(
                                id = id,
                                url = url,
                                lang = lang,
                                addonName = manifest.name,
                                label = label
                            )
                        }
                    }.getOrDefault(emptyList())
                }
            }.awaitAll().flatten()
        }
    }

    suspend fun fetchAddonChannels(addon: AddonSource): Result<List<LiveChannel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val normalized = normalizeManifestUrl(addon.manifestUrl)
                val baseUrl = normalized.removeSuffix("/manifest.json").trimEnd('/')
                val manifestText = httpGet(normalized)
                val manifest = json.parseToJsonElement(manifestText).jsonObject
                val catalogs = manifest["catalogs"]?.jsonArray.orEmpty()

                val tvCatalog = catalogs.firstOrNull { catEl ->
                    val type = catEl.jsonObject["type"]?.jsonPrimitive?.content.orEmpty().lowercase()
                    type == "tv" || type == "channel"
                }?.jsonObject ?: return@runCatching emptyList()

                val catType = tvCatalog["type"]?.jsonPrimitive?.content ?: "tv"
                val catId = tvCatalog["id"]?.jsonPrimitive?.content ?: return@runCatching emptyList()
                val encodedCatId = URLEncoder.encode(catId, "UTF-8").replace("+", "%20")
                val catalogUrl = "$baseUrl/catalog/$catType/$encodedCatId.json"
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
                val encodedId = URLEncoder.encode(parts[2], "UTF-8").replace("+", "%20")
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

    companion object {
        const val CINEMETA_BASE_URL = "https://v3-cinemeta.strem.io"
        const val CINEMETA_MANIFEST_URL = "https://v3-cinemeta.strem.io/manifest.json"
        const val OPENSUBTITLES_V3_MANIFEST_URL = "https://opensubtitles-v3.strem.io/manifest.json"
    }
}
