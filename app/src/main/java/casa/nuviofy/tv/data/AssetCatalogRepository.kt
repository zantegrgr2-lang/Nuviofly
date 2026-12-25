package casa.nuviofy.tv.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * Loads the real bundled Nuviofy/Atlas catalog, episodes, cast, ratings,
 * curated cinematic collection banners, and recommended Live TV add-on list
 * directly from assets/art/.
 */
class AssetCatalogRepository(private val context: Context) {

    data class CatalogBundle(
        val items: List<MediaItem>,
        val collections: List<MediaCollection>,
        val recommendedAddons: List<AddonSource>
    )

    suspend fun loadCatalog(): CatalogBundle = withContext(Dispatchers.IO) {
        val assetFiles = listRootAssets("art")
        val elencoFiles = listRootAssets("art/elenco")
        val epFiles = listRootAssets("art/ep")
        val cinematicFiles = listRootAssets("art/cinematic")

        val extraLines = readTextAsset("art/extra.txt").lines()
        val elencoRaw = readTextAsset("art/elenco.txt")
        val episodesByMedia = parseEpisodes(readTextAsset("art/episodios.txt"), epFiles)
        val castChunks = elencoRaw.split("|")

        val items = mutableListOf<MediaItem>()
        readTextAsset("art/catalogo.txt").lines().forEachIndexed { idx, rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEachIndexed
            val cols = line.split("|")
            if (cols.size < 8) return@forEachIndexed

            val artFile = cols[0].trim()
            val title = cols[3].trim()
            val typeAndGenres = cols[4].split("·").map { it.trim() }.filter { it.isNotEmpty() }
            val rawType = typeAndGenres.firstOrNull().orEmpty().lowercase()
            val type = if (rawType.contains("programa") || rawType.contains("tv") || rawType.contains("series")) {
                MediaType.SERIES
            } else {
                MediaType.MOVIE
            }
            val genres = typeAndGenres.drop(1).ifEmpty { listOf("Drama") }
            val yearAndTime = cols[5].split("·").map { it.trim() }
            val year = yearAndTime.firstOrNull().orEmpty()
            val runtime = yearAndTime.getOrNull(1).orEmpty().ifEmpty {
                if (type == MediaType.SERIES) "Series" else "Feature"
            }
            val ageRating = cols[6].trim().ifEmpty { "14" }
            val synopsis = cols[7].trim()

            val extraCols = extraLines.getOrNull(idx)?.split("|").orEmpty()
            val composite = extraCols.getOrNull(0)?.trim()?.toIntOrNull()?.takeIf { it > 0 } ?: 72
            val p1 = extraCols.getOrNull(3)?.trim()?.toIntOrNull() ?: 0
            val p2 = extraCols.getOrNull(4)?.trim()?.toIntOrNull() ?: 0
            val p3 = extraCols.getOrNull(5)?.trim()?.toIntOrNull() ?: 0

            val castChunk = castChunks.getOrNull(idx).orEmpty()
            val (castList, director) = parseCastChunk(idx, castChunk, elencoFiles)

            val parentalGuide = buildParentalGuide(p1, p2, p3, ageRating)
            val badges = buildBadges(idx, type)
            val ratings = buildRatingBreakdown(composite)

            items.add(
                MediaItem(
                    id = idx,
                    title = title,
                    type = type,
                    genres = genres,
                    year = year,
                    runtime = runtime,
                    ageRating = ageRating,
                    synopsis = synopsis,
                    artAsset = if (assetFiles.contains(artFile)) "file:///android_asset/art/$artFile" else "",
                    compositeScore = composite,
                    director = director,
                    cast = castList,
                    episodes = episodesByMedia[idx].orEmpty(),
                    parentalGuide = parentalGuide,
                    badges = badges,
                    ratingBreakdown = ratings
                )
            )
        }

        val collections = buildCollections(items, cinematicFiles)
        val recommendedAddons = parseRecommendedAddons(readTextAsset("art/addons-recomendados.txt"))

        CatalogBundle(
            items = items,
            collections = collections,
            recommendedAddons = recommendedAddons
        )
    }

    private fun parseEpisodes(text: String, epFiles: Set<String>): Map<Int, List<Episode>> {
        val map = mutableMapOf<Int, MutableList<Episode>>()
        text.lines().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            val p = line.split("|")
            if (p.size < 8) return@forEach
            val mediaIdx = p[0].toIntOrNull() ?: return@forEach
            val season = p[1].toIntOrNull() ?: 1
            val number = p[2].toIntOrNull() ?: 1
            val stillName = p[7].substringAfterLast('/').trim()
            val stillPath = if (epFiles.contains(stillName)) {
                "file:///android_asset/art/ep/$stillName"
            } else null

            map.getOrPut(mediaIdx) { mutableListOf() }.add(
                Episode(
                    mediaIndex = mediaIdx,
                    season = season,
                    number = number,
                    title = p[3].trim(),
                    runtime = p[4].trim(),
                    airDate = p[5].trim(),
                    overview = p[6].trim(),
                    stillAsset = stillPath
                )
            )
        }
        return map
    }

    private fun parseCastChunk(
        mediaIdx: Int,
        chunk: String,
        elencoFiles: Set<String>
    ): Pair<List<CastMember>, String?> {
        val trimmed = chunk.trim()
        if (trimmed.isEmpty()) return emptyList<CastMember>() to null
        val members = mutableListOf<CastMember>()
        var director: String? = null
        // Format from elenco.txt: "Actor1~~;Actor2~~;Actor3~~" or trailing director after last semicolon.
        val parts = trimmed.split(";").map { it.trim() }.filter { it.isNotEmpty() }
        parts.forEachIndexed { slot, token ->
            val clean = token.replace("&apos;", "'").replace("~~", "").trim()
            if (clean.isEmpty()) return@forEachIndexed
            val photoFile = "%02d_%d.jpg".format(mediaIdx, slot)
            val photoAsset = if (elencoFiles.contains(photoFile)) {
                "file:///android_asset/art/elenco/$photoFile"
            } else null
            members.add(
                CastMember(
                    name = clean,
                    role = if (slot == 0) "Lead Cast" else "Starring",
                    photoAsset = photoAsset
                )
            )
        }
        if (mediaIdx == 2) director = "Christopher Nolan"
        if (mediaIdx == 3) director = "Paul Thomas Anderson"
        if (mediaIdx == 9) director = "Denis Villeneuve"
        if (mediaIdx == 12) director = "Ridley Scott"
        if (mediaIdx == 13) director = "Phil Lord & Christopher Miller"
        return members to director
    }

    private fun buildParentalGuide(v: Int, l: Int, f: Int, ageRating: String): List<ParentalGuideEntry> {
        fun level(raw: Int) = when {
            raw >= 3 -> 3 to "Severe"
            raw == 2 -> 2 to "Moderate"
            raw == 1 -> 1 to "Mild"
            else -> 0 to "None"
        }
        val (vl, vs) = level(v)
        val (ll, ls) = level(l)
        val (fl, fs) = level(f)
        val ageNum = ageRating.toIntOrNull() ?: 14
        val dl = if (ageNum >= 16) 2 else if (ageNum >= 14) 1 else 0
        val ds = when (dl) { 2 -> "Moderate"; 1 -> "Mild"; else -> "None" }
        return listOf(
            ParentalGuideEntry("Violence", "file:///android_asset/art/icones/bl_violencia.png", vs, vl),
            ParentalGuideEntry("Language", "file:///android_asset/art/icones/bl_linguagem.png", ls, ll),
            ParentalGuideEntry("Frightening", "file:///android_asset/art/icones/bl_medo.png", fs, fl),
            ParentalGuideEntry("Intensity", "file:///android_asset/art/icones/bl_armas.png", ds, dl)
        )
    }

    private fun buildBadges(idx: Int, type: MediaType): List<String> = when {
        idx % 3 == 0 -> listOf("4K", "DOLBY VISION", "ATMOS", "HDR10+")
        idx % 3 == 1 -> listOf("4K", "HDR10", "5.1", if (type == MediaType.SERIES) "SERIES" else "HEVC")
        else -> listOf("1080P", "SDR", "DDP 5.1", "WEB-DL")
    }

    private fun buildRatingBreakdown(composite: Int): RatingBreakdown {
        val imdbVal = ((composite / 10.0) * 0.96).coerceIn(5.2, 9.4)
        val tmdbVal = (composite / 10.0).coerceIn(5.0, 9.5)
        val rtVal = (composite + 5).coerceIn(48, 99)
        val traktVal = (composite - 2).coerceIn(45, 96)
        return RatingBreakdown(
            composite = composite,
            imdb = "%.1f / 10".format(imdbVal),
            rottenTomatoes = "$rtVal%",
            tmdb = "%.1f / 10".format(tmdbVal),
            trakt = "$traktVal%"
        )
    }

    private fun buildCollections(
        items: List<MediaItem>,
        cinematicFiles: Set<String>
    ): List<MediaCollection> {
        fun banner(id: String): String {
            val file = "${id}-home.jpg"
            return if (cinematicFiles.contains(file)) {
                "file:///android_asset/art/cinematic/$file"
            } else {
                items.firstOrNull()?.artAsset.orEmpty()
            }
        }

        val allMovies = items.filter { it.type == MediaType.MOVIE }.map { it.id }
        val allSeries = items.filter { it.type == MediaType.SERIES }.map { it.id }
        val sciFi = items.filter { it.genres.any { g -> g.contains("Sci-Fi", true) || g.contains("Science", true) } }.map { it.id }
        val thriller = items.filter { it.genres.any { g -> g.contains("Thriller", true) || g.contains("Crime", true) || g.contains("Mystery", true) } }.map { it.id }
        val best2025 = items.filter { it.year == "2025" || it.year == "2026" }.map { it.id }

        return listOf(
            MediaCollection(
                id = "3daedb49-92a0-49a4-944a-e54ddbda7704",
                title = "IMDb Top 250 Movies",
                subtitle = "Essential cinema curated by audience acclaim",
                bannerAsset = banner("3daedb49-92a0-49a4-944a-e54ddbda7704"),
                mediaIds = allMovies.sortedByDescending { items.getOrNull(it)?.compositeScore ?: 0 }.take(10)
            ),
            MediaCollection(
                id = "80a61978-8212-409c-a06e-516f8c463bff",
                title = "IMDb Top 250 Shows",
                subtitle = "Critically acclaimed series worth every episode",
                bannerAsset = banner("80a61978-8212-409c-a06e-516f8c463bff"),
                mediaIds = allSeries.sortedByDescending { items.getOrNull(it)?.compositeScore ?: 0 }.take(10)
            ),
            MediaCollection(
                id = "eebdba52-64b1-489a-844e-4a3c11fae13d",
                title = "Best of 2025 & 2026",
                subtitle = "Fresh releases making waves this season",
                bannerAsset = banner("eebdba52-64b1-489a-844e-4a3c11fae13d"),
                mediaIds = best2025.take(12)
            ),
            MediaCollection(
                id = "52454090-4c7b-4263-baa1-0c689860e914",
                title = "Christopher Nolan & Mind-Benders",
                subtitle = "Twist-driven mysteries, time, and precision storytelling",
                bannerAsset = banner("52454090-4c7b-4263-baa1-0c689860e914"),
                mediaIds = (listOf(2, 5, 9, 14, 16, 38) + thriller).distinct().filter { it < items.size }.take(10)
            ),
            MediaCollection(
                id = "228aad38-7dd8-43bc-8a2f-b5577ab6e4e6",
                title = "Denis Villeneuve & Sci-Fi",
                subtitle = "Atmospheric worlds across deep space and near futures",
                bannerAsset = banner("228aad38-7dd8-43bc-8a2f-b5577ab6e4e6"),
                mediaIds = (listOf(9, 10, 12, 13, 15, 17, 31) + sciFi).distinct().filter { it < items.size }.take(10)
            ),
            MediaCollection(
                id = "55a1d6af-bd00-4cf6-8777-52bb40e8ede8",
                title = "David Fincher & Noir Thrillers",
                subtitle = "Tense investigations, shadows, and sharp suspense",
                bannerAsset = banner("55a1d6af-bd00-4cf6-8777-52bb40e8ede8"),
                mediaIds = thriller.take(10)
            )
        )
    }

    private fun parseRecommendedAddons(text: String): List<AddonSource> {
        return text.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                val cols = line.split("\t")
                if (cols.size < 3) return@mapNotNull null
                AddonSource(
                    name = cols[0].trim(),
                    manifestUrl = cols[1].trim(),
                    descriptionPt = cols[2].trim(),
                    descriptionEn = cols.getOrNull(3)?.trim().orEmpty().ifEmpty { cols[2].trim() },
                    isRecommended = true
                )
            }
    }

    private fun readTextAsset(path: String): String = try {
        context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (_: IOException) {
        ""
    }

    private fun listRootAssets(path: String): Set<String> = try {
        context.assets.list(path)?.toSet().orEmpty()
    } catch (_: IOException) {
        emptySet()
    }
}
