package casa.nuviofy.tv.player

import androidx.media3.common.MimeTypes
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Stream format sniffer ported from Atlas/Nuviofy to identify HLS, DASH, or MPEG-TS
 * streams whose URLs omit file extensions.
 */
object TipoMidia {
    const val BROWSER_UA =
        "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    private val REFUSALS = setOf(400, 401, 403, 406, 428)
    private const val MAX_CACHE = 64
    private const val SAMPLE_SIZE = 2048

    data class Detection(val mime: String?, val needsBrowserUa: Boolean)

    private val cache = object : LinkedHashMap<String, Detection>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Detection>?) = size > MAX_CACHE
    }

    @Synchronized
    fun guessMime(url: String): String? {
        cache[url]?.mime?.let { return it }
        val u = url.lowercase()
        return when {
            u.contains(".m3u8") || u.contains("m3u8?") -> MimeTypes.APPLICATION_M3U8
            u.contains(".mpd") -> MimeTypes.APPLICATION_MPD
            else -> null
        }
    }

    @Synchronized
    fun needsBrowserUa(url: String): Boolean = cache[url]?.needsBrowserUa == true

    fun fromContent(contentType: String?, bytes: ByteArray): String? {
        val text = String(bytes, Charsets.UTF_8).trimStart('\uFEFF', ' ', '\t', '\r', '\n').lowercase()
        if (text.startsWith("#extm3u")) return MimeTypes.APPLICATION_M3U8
        if (text.startsWith("<") && Regex("<([a-z0-9]+:)?mpd[\\s>]").containsMatchIn(text)) {
            return MimeTypes.APPLICATION_MPD
        }
        if (bytes.isNotEmpty() && bytes[0] == 0x47.toByte() &&
            (bytes.size <= 188 || bytes[188] == 0x47.toByte())
        ) {
            return MimeTypes.VIDEO_MP2T
        }
        return when (contentType?.substringBefore(';')?.trim()?.lowercase()) {
            "application/vnd.apple.mpegurl", "application/x-mpegurl", "audio/mpegurl", "audio/x-mpegurl" ->
                MimeTypes.APPLICATION_M3U8
            "application/dash+xml" -> MimeTypes.APPLICATION_MPD
            else -> null
        }
    }

    fun probe(url: String): Detection? {
        for (useBrowser in listOf(false, true)) {
            val conn = try {
                (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 4500
                    readTimeout = 4500
                    instanceFollowRedirects = true
                    if (useBrowser) setRequestProperty("User-Agent", BROWSER_UA)
                }
            } catch (_: Exception) {
                return null
            }
            try {
                val code = conn.responseCode
                if (code in REFUSALS) continue
                if (code !in 200..299) return null
                val mime = conn.inputStream.use { fromContent(conn.contentType, readSample(it)) }
                val det = Detection(mime, useBrowser)
                synchronized(this) { cache[url] = det }
                return det
            } catch (_: Exception) {
                return null
            } finally {
                conn.disconnect()
            }
        }
        return null
    }

    private fun readSample(input: InputStream): ByteArray {
        val buf = ByteArray(SAMPLE_SIZE)
        var total = 0
        while (total < buf.size) {
            val n = input.read(buf, total, buf.size - total)
            if (n <= 0) break
            total += n
        }
        return buf.copyOf(total)
    }
}
