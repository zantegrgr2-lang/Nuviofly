package casa.nuviofy.tv.data

import java.util.Locale

data class SubtitleLanguageOption(
    val name: String,
    val nativeName: String,
    val primaryCode: String,
    val aliases: Set<String>
)

object SubtitleLanguages {

    const val OFF = "Off"

    val options: List<SubtitleLanguageOption> = listOf(
        SubtitleLanguageOption(
            name = OFF,
            nativeName = "Disabled",
            primaryCode = "",
            aliases = setOf("off", "none", "disabled")
        ),
        SubtitleLanguageOption(
            name = "English",
            nativeName = "English",
            primaryCode = "en",
            aliases = setOf("en", "eng", "en-us", "en-gb", "en-au", "english")
        ),
        SubtitleLanguageOption(
            name = "Portuguese (Brazil)",
            nativeName = "Português (Brasil)",
            primaryCode = "pt-BR",
            aliases = setOf("pt-br", "pt_br", "pob", "pb", "portuguese-brazil", "portuguese (brazil)", "br")
        ),
        SubtitleLanguageOption(
            name = "Portuguese",
            nativeName = "Português",
            primaryCode = "pt",
            aliases = setOf("pt", "por", "pt-pt", "portuguese")
        ),
        SubtitleLanguageOption(
            name = "Spanish",
            nativeName = "Español",
            primaryCode = "es",
            aliases = setOf("es", "spa", "es-es", "es-419", "es-la", "es-mx", "spanish")
        ),
        SubtitleLanguageOption(
            name = "French",
            nativeName = "Français",
            primaryCode = "fr",
            aliases = setOf("fr", "fre", "fra", "fr-fr", "fr-ca", "french")
        ),
        SubtitleLanguageOption(
            name = "German",
            nativeName = "Deutsch",
            primaryCode = "de",
            aliases = setOf("de", "ger", "deu", "de-de", "german")
        ),
        SubtitleLanguageOption(
            name = "Italian",
            nativeName = "Italiano",
            primaryCode = "it",
            aliases = setOf("it", "ita", "it-it", "italian")
        ),
        SubtitleLanguageOption(
            name = "Japanese",
            nativeName = "日本語",
            primaryCode = "ja",
            aliases = setOf("ja", "jpn", "jp", "japanese")
        ),
        SubtitleLanguageOption(
            name = "Korean",
            nativeName = "한국어",
            primaryCode = "ko",
            aliases = setOf("ko", "kor", "kr", "korean")
        ),
        SubtitleLanguageOption(
            name = "Chinese",
            nativeName = "中文",
            primaryCode = "zh",
            aliases = setOf("zh", "chi", "zho", "zh-cn", "zh-tw", "zh-hk", "chs", "cht", "chinese")
        ),
        SubtitleLanguageOption(
            name = "Arabic",
            nativeName = "العربية",
            primaryCode = "ar",
            aliases = setOf("ar", "ara", "arabic")
        ),
        SubtitleLanguageOption(
            name = "Russian",
            nativeName = "Русский",
            primaryCode = "ru",
            aliases = setOf("ru", "rus", "russian")
        ),
        SubtitleLanguageOption(
            name = "Hindi",
            nativeName = "हिन्दी",
            primaryCode = "hi",
            aliases = setOf("hi", "hin", "hindi")
        ),
        SubtitleLanguageOption(
            name = "Turkish",
            nativeName = "Türkçe",
            primaryCode = "tr",
            aliases = setOf("tr", "tur", "turkish")
        ),
        SubtitleLanguageOption(
            name = "Dutch",
            nativeName = "Nederlands",
            primaryCode = "nl",
            aliases = setOf("nl", "dut", "nld", "dutch")
        ),
        SubtitleLanguageOption(
            name = "Polish",
            nativeName = "Polski",
            primaryCode = "pl",
            aliases = setOf("pl", "pol", "polish")
        ),
        SubtitleLanguageOption(
            name = "Swedish",
            nativeName = "Svenska",
            primaryCode = "sv",
            aliases = setOf("sv", "swe", "swedish")
        ),
        SubtitleLanguageOption(
            name = "Ukrainian",
            nativeName = "Українська",
            primaryCode = "uk",
            aliases = setOf("uk", "ukr", "ukrainian")
        ),
        SubtitleLanguageOption(
            name = "Greek",
            nativeName = "Ελληνικά",
            primaryCode = "el",
            aliases = setOf("el", "ell", "gre", "el-gr", "el-cy", "gr", "grc", "greek", "ελληνικά", "ελληνικα")
        ),
        SubtitleLanguageOption(
            name = "Romanian",
            nativeName = "Română",
            primaryCode = "ro",
            aliases = setOf("ro", "rum", "ron", "romanian")
        )
    )

    val quickChips: List<String> = listOf(
        OFF,
        "English",
        "Greek",
        "Portuguese (Brazil)",
        "Portuguese",
        "Spanish",
        "French",
        "German",
        "Italian",
        "Japanese",
        "Korean",
        "Arabic"
    )

    fun isOff(preferredName: String?): Boolean {
        val norm = normalizeToken(preferredName)
        return norm.isEmpty() || norm == "off" || norm == "none" || norm == "disabled"
    }

    fun findOption(langOrName: String?): SubtitleLanguageOption? {
        val norm = normalizeToken(langOrName)
        if (norm.isEmpty()) return null
        options.firstOrNull { opt ->
            opt.name.equals(langOrName?.trim(), ignoreCase = true) ||
                opt.primaryCode.equals(norm, ignoreCase = true) ||
                norm in opt.aliases
        }?.let { return it }

        val prefix = norm.substringBefore('-').substringBefore('_')
        if (prefix != norm && prefix.isNotEmpty()) {
            return options.firstOrNull { opt ->
                opt.primaryCode.equals(prefix, ignoreCase = true) || prefix in opt.aliases
            }
        }
        return null
    }

    fun displayName(rawCodeOrName: String?): String {
        val raw = rawCodeOrName?.trim().orEmpty()
        if (raw.isEmpty() || raw.equals("und", ignoreCase = true) || raw.equals("unknown", ignoreCase = true)) {
            return "Unknown"
        }
        findOption(raw)?.let { return it.name }

        val locale = runCatching { Locale.forLanguageTag(raw.replace('_', '-')) }.getOrNull()
        val display = locale?.getDisplayLanguage(Locale.ENGLISH).orEmpty()
        return if (display.isNotBlank() && !display.equals(raw, ignoreCase = true)) {
            display.replaceFirstChar { it.uppercase() }
        } else {
            raw.uppercase()
        }
    }

    fun bcp47Code(preferredName: String?): String? {
        if (isOff(preferredName)) return null
        val opt = findOption(preferredName)
        return opt?.primaryCode?.takeIf { it.isNotBlank() } ?: preferredName?.trim()?.takeIf { it.isNotBlank() }
    }

    /**
     * Ordered list of language tags for Media3 TrackSelectionParameters.setPreferredTextLanguages().
     */
    fun media3PreferredLanguages(primaryName: String, secondaryName: String = OFF): List<String> {
        val tags = linkedSetOf<String>()
        fun addFor(name: String) {
            if (isOff(name)) return
            val opt = findOption(name)
            if (opt != null) {
                if (opt.primaryCode.isNotBlank()) tags.add(opt.primaryCode)
                opt.aliases
                    .filter { it.length in 2..6 && !it.contains(' ') }
                    .forEach { tags.add(it) }
                if (opt.name == "Portuguese (Brazil)") {
                    tags.add("pt")
                    tags.add("por")
                } else if (opt.name == "Greek") {
                    tags.add("el-GR")
                    tags.add("el-CY")
                    tags.add("ell")
                    tags.add("gre")
                }
            } else {
                tags.add(name.trim().lowercase(Locale.US))
            }
        }
        addFor(primaryName)
        addFor(secondaryName)
        return tags.toList()
    }

    fun matches(rawSubtitleLang: String?, preferredName: String): Boolean {
        if (isOff(preferredName)) return false
        val normRaw = normalizeToken(rawSubtitleLang)
        if (normRaw.isEmpty()) return false

        val opt = findOption(preferredName)
        if (opt != null) {
            if (normRaw in opt.aliases || normRaw == opt.primaryCode.lowercase(Locale.US)) return true
            // Allow base language fallback (e.g. "pt" matches "Portuguese" or "pt-br" when exact match checked first in scoring)
            val baseRaw = normRaw.substringBefore('-').substringBefore('_')
            val basePref = opt.primaryCode.lowercase(Locale.US).substringBefore('-')
            return baseRaw.isNotEmpty() && baseRaw == basePref
        }
        return normRaw == normalizeToken(preferredName)
    }

    fun matchScore(rawSubtitleLang: String?, primaryName: String, secondaryName: String = OFF): Int {
        val normRaw = normalizeToken(rawSubtitleLang)
        if (normRaw.isEmpty()) return 0

        fun scoreAgainst(prefName: String, baseScore: Int): Int {
            if (isOff(prefName)) return 0
            val opt = findOption(prefName) ?: return if (normRaw == normalizeToken(prefName)) baseScore else 0
            return when {
                normRaw == opt.primaryCode.lowercase(Locale.US) -> baseScore + 20
                normRaw in opt.aliases -> baseScore + 15
                normRaw.substringBefore('-') == opt.primaryCode.lowercase(Locale.US).substringBefore('-') -> baseScore
                else -> 0
            }
        }

        val primaryScore = scoreAgainst(primaryName, 100)
        if (primaryScore > 0) return primaryScore
        return scoreAgainst(secondaryName, 50)
    }

    fun sortByPreference(
        subtitles: List<StremioSubtitle>,
        primaryName: String,
        secondaryName: String = OFF
    ): List<StremioSubtitle> {
        if (subtitles.isEmpty()) return emptyList()
        return subtitles
            .distinctBy { it.url.trim() }
            .sortedWith(
                compareByDescending<StremioSubtitle> { matchScore(it.lang, primaryName, secondaryName) }
                    .thenBy { displayName(it.lang) }
                    .thenBy { it.addonName }
            )
    }

    fun pickBestSubtitle(
        subtitles: List<StremioSubtitle>,
        primaryName: String,
        secondaryName: String = OFF
    ): StremioSubtitle? {
        if (isOff(primaryName) || subtitles.isEmpty()) return null
        val sorted = sortByPreference(subtitles, primaryName, secondaryName)
        val best = sorted.firstOrNull() ?: return null
        return if (matchScore(best.lang, primaryName, secondaryName) > 0) best else sorted.firstOrNull()
    }

    private fun normalizeToken(raw: String?): String =
        raw?.trim()?.lowercase(Locale.US)?.replace('_', '-').orEmpty()
}
