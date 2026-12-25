package com.nuvio.tv.livetv.ondemand

import java.util.Locale

/**
 * Mosaic 0.29.1: which language a provider copy is in, for the order of your provider's copies in
 * the stream list. Read from the provider's label in front of the title ("PL - Tulsa King"), then
 * from the group's name ("Englisch", "EX-YU Serije", "DE | Serien"), then from the file's sound
 * track when the provider reports it. Copies with no sign of a language are never left out; they
 * come after your languages and before copies in other languages.
 */
internal object CopyLanguage {
    const val EN = "en"
    const val DE = "de"
    const val SL = "sl"
    /** Bosnian, Croatian and Serbian (and "EX-YU"): one group, they understand each other. */
    const val BHS = "bhs"
    /** Some other language (Polish, French, Turkish…). */
    const val OTHER = "other"

    /** Rank for a copy whose language isn't known. */
    const val UNKNOWN = 3

    private val TOKENS: Map<String, String> = buildMap {
        listOf("EN", "ENG", "ENGLISH", "ENGLISCH", "ENGLESKI", "ENGLESKE", "ANGLESKI", "ANGLEŠKI", "UK", "US", "USA", "GB").forEach { put(it, EN) }
        listOf("DE", "GER", "DEU", "GERMAN", "DEUTSCH", "NJEMACKI", "NJEMAČKI", "NEMSKI", "NEMŠKI").forEach { put(it, DE) }
        listOf("SI", "SL", "SLO", "SLV", "SLOVENIAN", "SLOVENSKI", "SLOVENSKE", "SLOWENISCH").forEach { put(it, SL) }
        listOf(
            "BA", "BIH", "BS", "BOS", "HR", "CRO", "HRV", "RS", "SR", "SRB", "SRP", "YU", "EXYU", "BALKAN",
            "BOSNIAN", "CROATIAN", "SERBIAN", "BOSANSKI", "HRVATSKI", "SRPSKI", "BOSNISCH", "KROATISCH", "SERBISCH", "DOMACE", "DOMAĆE"
        ).forEach { put(it, BHS) }
    }

    /** Other languages' labels: a copy with one of these is in [OTHER]. */
    private val OTHER_TOKENS = setOf(
        "PL", "POL", "POLISH", "POLSKI", "FR", "FRA", "FRE", "FRENCH", "VF", "VOSTFR", "IT", "ITA", "ITALIAN", "ES", "ESP", "SPA",
        "SPANISH", "LAT", "LATINO", "PT", "POR", "BR", "PTBR", "NL", "NLD", "DUTCH", "RU", "RUS", "RUSSIAN", "TR", "TUR", "TURKISH",
        "AR", "ARA", "ARABIC", "HI", "HIN", "HINDI", "KR", "KOR", "KOREAN", "JP", "JPN", "JAPANESE", "CN", "CHI", "CHINESE",
        "SE", "SWE", "SWEDISH", "NO", "NOR", "DK", "DAN", "FI", "FIN", "GR", "GRE", "GREEK", "HU", "HUN", "CZ", "CZE", "SK", "SVK",
        "RO", "ROM", "BG", "BUL", "MK", "MKD", "AL", "ALB", "ALBANIAN", "UA", "UKR", "IR", "FA", "PER", "PERSIAN", "TH", "THA", "VN", "VIE"
    )

    private val LEADING = Regex("""^\s*[\[(|]?\s*([\p{L}-]{2,8})\s*(?:[\])|:]|\s[-–—]\s|-\s)""")
    private val SPLIT = Regex("""[^\p{L}]+""")

    /** [EN], [DE], [SL], [BHS], [OTHER] or null when nothing says. */
    fun of(title: String, group: String, audioLanguage: String?): String? {
        LEADING.find(title)?.groupValues?.get(1)?.let { label -> token(label)?.let { return it } }
        val upGroup = group.uppercase()
        if (upGroup.contains("EX-YU") || upGroup.contains("EX YU")) return BHS
        upGroup.split(SPLIT).firstNotNullOfOrNull { token(it) }?.let { return it }
        return audioLanguage?.let { fromAudio(it) }
    }

    private fun token(raw: String): String? {
        val t = raw.uppercase().replace("-", "")
        return TOKENS[t] ?: if (t in OTHER_TOKENS) OTHER else null
    }

    /** The sound track's language, as the file info names it (in the TV's language: "English", "poljščina"). */
    private fun fromAudio(name: String): String? {
        val n = name.trim().lowercase()
        fun named(code: String) = runCatching { Locale(code).displayLanguage.lowercase() }.getOrDefault("") == n ||
            runCatching { Locale(code).getDisplayLanguage(Locale.ENGLISH).lowercase() }.getOrDefault("") == n
        return when {
            n.isBlank() -> null
            named("en") -> EN
            named("de") -> DE
            named("sl") -> SL
            named("bs") || named("hr") || named("sr") -> BHS
            else -> OTHER
        }
    }

    /** Your languages in order, by the app's language (as Fehim set them for Mosaic 0.29.1). */
    fun order(): List<String> = when (com.nuvio.tv.core.ui.mosaicUiLanguage()) {
        "sl" -> listOf(SL, BHS, EN)
        "bs", "hr", "sr" -> listOf(BHS, EN, SL)
        "de" -> listOf(DE, EN, SL)
        else -> listOf(EN, DE, BHS)
    }

    /** 0–2 for your languages, [UNKNOWN] when not known, 4 for any other language. */
    fun rank(language: String?, order: List<String>): Int {
        if (language == null) return UNKNOWN
        val i = order.indexOf(language)
        return if (i >= 0) i else UNKNOWN + 1
    }
}
