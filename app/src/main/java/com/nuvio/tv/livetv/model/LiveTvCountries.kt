package com.nuvio.tv.livetv.model

import java.text.Normalizer
import java.util.Locale

/**
 * Finds the country (or countries) a group title belongs to, and the name to show for it.
 *
 * 1. A code in front: "US| Sports", "ES - Netflix", "PT/BR - Movies". Your own provider codes
 *    ([overrides]) win over the ISO 3166 list ("CG" is Montenegro, not Congo).
 * 2. Otherwise a country name or language in the title, in any of a few languages
 *    ("Germany", "Espana", "Persian", Arabic script).
 * 3. Otherwise [OTHER_KEY] ("Other").
 */
internal object LiveTvCountries {
    const val OTHER_KEY = "*"

    private val liveSeparator = Regex("^\\s*([^|:]{1,12}?)\\s*[|:]")
    private val vodSeparator = Regex("^\\s*([^|:\\-–—]{1,12}?)\\s*[|:\\-–—]")
    private val partSplit = Regex("\\s*[/,&+]\\s*")
    private val spaces = Regex("\\s+")
    private val notWord = Regex("[^\\p{L}\\p{N}]+")
    private val marks = Regex("\\p{Mn}+")

    /** Provider codes that differ from ISO 3166 (and codes ISO does not have). */
    private val overrides: Map<String, String> = mapOf(
        "UK" to "UK", "GB" to "UK", "GBR" to "UK",
        "BH" to "BA", "BIH" to "BA",
        "CG" to "ME", "MNE" to "ME",
        "SR" to "RS", "SRB" to "RS",
        "AR" to "ARAB",
        "LA" to "LATAM",
        "EXYU" to "EXYU", "EX-YU" to "EXYU", "EX YU" to "EXYU", "YU" to "EXYU",
        "BALKAN" to "BALKAN", "BALKANS" to "BALKAN",
        "KS" to "XK", "XK" to "XK",
        "NORDIC" to "NORDIC", "KURD" to "KURD",
        "EX" to "EXYU", "KU" to "KURD", "EN" to "EN"
    )

    /** Names for keys that are not an ISO country: German, then English. */
    private val customNames: Map<String, Pair<String, String>> = mapOf(
        "UK" to ("England" to "England"),
        "ARAB" to ("Arabien" to "Arabia"),
        "LATAM" to ("Lateinamerika" to "Latin America"),
        "EXYU" to ("Ex-Jugoslawien" to "Ex-Yugoslavia"),
        "BALKAN" to ("Balkan" to "Balkans"),
        "NORDIC" to ("Nordeuropa" to "Nordic countries"),
        "KURD" to ("Kurdistan" to "Kurdistan"),
        "XK" to ("Kosovo" to "Kosovo"),
        "EN" to ("Englisch" to "English")
    )

    /** Words that name a language or region instead of a country (already without accents). */
    private val aliases: Map<String, String> = mapOf(
        "persian" to "IR", "farsi" to "IR", "iranian" to "IR",
        "hebrew" to "IL", "israeli" to "IL",
        "arabic" to "ARAB", "arab" to "ARAB", "arabia" to "ARAB", "arabe" to "ARAB", "arabien" to "ARAB",
        "latino" to "LATAM", "latina" to "LATAM", "latinoamerica" to "LATAM", "lateinamerika" to "LATAM",
        "latin america" to "LATAM",
        "kurdish" to "KURD", "kurd" to "KURD", "kurdi" to "KURD", "kurdistan" to "KURD", "kurdisch" to "KURD",
        "nordic" to "NORDIC", "nordics" to "NORDIC", "scandinavia" to "NORDIC", "scandinavian" to "NORDIC",
        "skandinavien" to "NORDIC", "nordeuropa" to "NORDIC",
        "balkan" to "BALKAN", "balkans" to "BALKAN", "exyu" to "EXYU", "ex yu" to "EXYU", "ex-yu" to "EXYU",
        "kosovo" to "XK", "kosova" to "XK",
        "turkish" to "TR", "greek" to "GR", "polish" to "PL", "russian" to "RU",
        "hindi" to "IN", "indian" to "IN", "urdu" to "PK", "pakistani" to "PK",
        "bangla" to "BD", "bengali" to "BD", "afghan" to "AF", "pashto" to "AF", "albanian" to "AL",
        "italian" to "IT", "french" to "FR", "german" to "DE", "spanish" to "ES", "portuguese" to "PT",
        "brazilian" to "BR", "dutch" to "NL", "swedish" to "SE", "norwegian" to "NO", "danish" to "DK",
        "finnish" to "FI", "romanian" to "RO", "bulgarian" to "BG", "croatian" to "HR", "serbian" to "RS",
        "bosnian" to "BA", "slovenian" to "SI", "macedonian" to "MK", "montenegrin" to "ME",
        "ukrainian" to "UA", "chinese" to "CN", "japanese" to "JP", "korean" to "KR", "thai" to "TH",
        "vietnamese" to "VN", "filipino" to "PH", "tagalog" to "PH", "indonesian" to "ID", "malay" to "MY",
        "philippines" to "PH", "filipinas" to "PH", "philippinen" to "PH"
    )

    private val isoCodes: Set<String> by lazy { Locale.getISOCountries().toHashSet() }

    private val alpha3: Map<String, String> by lazy {
        val out = HashMap<String, String>()
        isoCodes.forEach { code ->
            runCatching { Locale("", code).isO3Country }.getOrNull()?.takeIf { it.isNotBlank() }
                ?.let { out[it.uppercase()] = code }
        }
        out
    }

    /** Country names (and language words) in several languages, to find "Germany" or "Espana". */
    private val words: Map<String, String> by lazy {
        val out = HashMap<String, String>()
        val locales = listOf("de", "en", "es", "pt", "fr", "it", "tr", "ar", "fa").map { Locale(it) }
        isoCodes.forEach { code ->
            val key = if (code == "GB") "UK" else code
            locales.forEach { locale ->
                val name = runCatching { Locale("", code).getDisplayCountry(locale) }.getOrNull().orEmpty()
                val n = norm(name)
                if (n.length >= 4 && n.count { it == ' ' } < 4 && n != code.lowercase()) out.putIfAbsent(n, key)
            }
        }
        aliases.forEach { (word, key) -> out[word] = key }
        out
    }

    private fun norm(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(marks, "")
            .replace(notWord, " ")
            .trim()
            .replace(spaces, " ")

    /**
     * The key for one code or word from a group title ("BH" gives "BA", "Germany" gives "DE"), or
     * null when it is no country at all ("DISNEY", "DOCU"): those groups go to "Other".
     */
    private fun resolvePart(part: String): String? {
        val up = part.trim().uppercase()
        overrides[up]?.let { return it }
        if (up in isoCodes) return up
        alpha3[up]?.let { return it }
        words[norm(part)]?.let { return it }
        return null
    }

    /** Words in [title] that name a country or language, longest names first. */
    private fun wordSearch(title: String): Set<String> {
        val tokens = norm(title).split(' ').filter { it.isNotEmpty() }
        val out = LinkedHashSet<String>()
        var i = 0
        while (i < tokens.size) {
            var matched = 0
            for (len in minOf(4, tokens.size - i) downTo 1) {
                val key = words[tokens.subList(i, i + len).joinToString(" ")]
                if (key != null) { out += key; matched = len; break }
            }
            i += if (matched > 0) matched else 1
        }
        return out
    }

    /** The keys of the countries a group title belongs to (never empty). */
    fun countriesOf(title: String, vod: Boolean): Set<String> {
        val prefix = (if (vod) vodSeparator else liveSeparator).find(title)?.groupValues?.get(1)?.trim().orEmpty()
        if (prefix.isNotEmpty()) {
            val keys = prefix.split(partSplit).map { it.trim() }.filter { it.isNotEmpty() }
                .mapNotNullTo(LinkedHashSet()) { resolvePart(it) }
            if (keys.isNotEmpty()) return keys
        }
        val found = wordSearch(title)
        return if (found.isEmpty()) setOf(OTHER_KEY) else found
    }

    /** What to show for [key]: the country name in the app's language, or the key itself. */
    fun displayName(key: String): String {
        customNames[key]?.let { (de, en) -> return if (Locale.getDefault().language == "de") de else en }
        if (key in isoCodes) {
            val name = runCatching { Locale("", key).getDisplayCountry(Locale.getDefault()) }.getOrNull().orEmpty()
            if (name.isNotBlank() && !name.equals(key, ignoreCase = true)) return name
        }
        return key
    }
}
