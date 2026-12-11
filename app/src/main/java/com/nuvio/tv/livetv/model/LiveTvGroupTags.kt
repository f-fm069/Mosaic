package com.nuvio.tv.livetv.model

/**
 * Tags taken from channel group titles ("US | Entertainment", "AR | Arabic", "Sky Sports AR").
 *
 * A tag is a whole segment or a whole word, never a substring: selecting "AR" matches
 * "AR | Arabic" and "Sky Sports AR", but not "Arena". The scan is manual; the settings screen
 * asks the user to scan, then they pick the tags they want to hide.
 */
internal object LiveTvGroupTags {
    data class Tag(
        val label: String,
        val channelCount: Int,
        val groupCount: Int,
        val vodGroupCount: Int = 0
    )

    /** Matches group titles against the selected tags, with a per-title cache. */
    class Matcher(tags: Set<String>) {
        private val wanted = tags.mapTo(HashSet()) { normalize(it) }
        private val cache = HashMap<String, Boolean>()

        fun matches(groupTitle: String): Boolean {
            if (wanted.isEmpty()) return false
            return cache.getOrPut(groupTitle) {
                rawTokens(groupTitle).any { normalize(it) in wanted }
            }
        }
    }

    /** Every distinct tag in [channels], with how many channels and groups use it. */
    fun scan(channels: List<LiveChannel>): List<Tag> {
        val labels = HashMap<String, String>()
        val channelKeys = HashMap<String, MutableSet<String>>()
        val groupIds = HashMap<String, MutableSet<String>>()
        channels.forEach { channel ->
            rawTokens(channel.group).forEach { raw ->
                val key = normalize(raw)
                if (!isUseful(key)) return@forEach
                labels.putIfAbsent(key, raw)
                channelKeys.getOrPut(key) { HashSet() } += channel.key
                groupIds.getOrPut(key) { HashSet() } += channel.groupId
            }
        }
        return labels.map { (key, label) ->
            Tag(
                label = label,
                channelCount = channelKeys[key]?.size ?: 0,
                groupCount = groupIds[key]?.size ?: 0
            )
        }.sortedBy { it.label.lowercase() }
    }

    /** Entry for groups without a recognizable country. */
    const val OTHER_KEY = LiveTvCountries.OTHER_KEY

    /** Marker stored in the visible-countries set: the country filter is switched on. */
    const val FILTER_ON = "#ON"

    /** The name shown for a country key ("DE" gives "Deutschland" in German). */
    fun displayName(key: String): String = LiveTvCountries.displayName(key)

    /**
     * Every country with the live groups and On Demand groups it covers, once each. Live titles
     * count by channel and group; On Demand names count by group.
     */
    fun scanCountries(channels: List<LiveChannel>, vodNames: List<String> = emptyList()): List<Tag> {
        val channelKeys = HashMap<String, MutableSet<String>>()
        val groupIds = HashMap<String, MutableSet<String>>()
        val vodCounts = HashMap<String, Int>()
        val byTitle = HashMap<String, Set<String>>()
        channels.forEach { channel ->
            val keys = byTitle.getOrPut(channel.group) { LiveTvCountries.countriesOf(channel.group, vod = false) }
            keys.forEach { key ->
                channelKeys.getOrPut(key) { HashSet() } += channel.key
                groupIds.getOrPut(key) { HashSet() } += channel.groupId
            }
        }
        vodNames.forEach { name ->
            LiveTvCountries.countriesOf(name, vod = true).forEach { key ->
                vodCounts[key] = (vodCounts[key] ?: 0) + 1
            }
        }
        val all = channelKeys.keys + vodCounts.keys
        val collator = java.text.Collator.getInstance()
        return all.map { key ->
            Tag(
                label = key,
                channelCount = channelKeys[key]?.size ?: 0,
                groupCount = groupIds[key]?.size ?: 0,
                vodGroupCount = vodCounts[key] ?: 0
            )
        }.sortedWith { x, y ->
            val ox = x.label == OTHER_KEY
            val oy = y.label == OTHER_KEY
            when {
                ox != oy -> if (ox) 1 else -1
                else -> collator.compare(displayName(x.label), displayName(y.label))
            }
        }
    }

    /**
     * Hides groups none of whose countries is switched on; only meaningful while [FILTER_ON] is
     * set. [vod] reads On Demand names, which may also use "-" after the country code.
     */
    class CountryMatcher(private val visible: Set<String>, private val vod: Boolean = false) {
        private val on = FILTER_ON in visible
        private val cache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()

        fun hides(groupTitle: String): Boolean {
            if (!on) return false
            return cache.getOrPut(groupTitle) {
                LiveTvCountries.countriesOf(groupTitle, vod).none { it in visible }
            }
        }
    }

    fun matches(groupTitle: String, tags: Set<String>): Boolean =
        Matcher(tags).matches(groupTitle)

    /**
     * The group title's whole segments and whole words. "US | Entertainment" gives
     * US and Entertainment; "United States | Sports" also gives United and States;
     * "Sky Sports AR" gives Sky, Sports and AR.
     */
    fun rawTokens(groupTitle: String): Set<String> {
        val out = LinkedHashSet<String>()
        val title = groupTitle.trim()
        if (title.isEmpty()) return out
        for (segment in separators.split(title)) {
            val clean = segment.trim()
            if (clean.isEmpty()) continue
            out += clean
            for (word in words.split(clean)) {
                val token = word.trim()
                if (token.isNotEmpty()) out += token
            }
        }
        return out
    }

    fun normalize(value: String): String =
        value.trim().lowercase().replace(whitespace, " ")

    private fun isUseful(key: String): Boolean =
        key.length in 2..40 && key.any { it.isLetter() } && key !in ignored

    private val separators = Regex("[|:•/\\\\\\-–—()\\[\\]{},;]+")
    private val words = Regex("[^\\p{L}\\p{N}]+")
    private val whitespace = Regex("\\s+")

    /** Quality/status words that are never useful as a language or country filter. */
    private val ignored = setOf(
        "hd", "fhd", "uhd", "sd", "4k", "8k", "vip", "backup", "test", "ppv"
    )
}
