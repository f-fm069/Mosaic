package com.nuvio.tv.ui.screens.settings

import androidx.compose.ui.graphics.vector.ImageVector
import com.nuvio.tv.core.build.AppFeaturePolicy

internal enum class SettingsSearchRoute {
    None,
    CloudStream,
    Addons,
    LiveTv
}

internal data class SettingsSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SettingsCategory,
    val icon: ImageVector? = null,
    val route: SettingsSearchRoute = SettingsSearchRoute.None,
    val playbackSection: PlaybackSection? = null,
    val keywords: String = ""
)

/**
 * What the settings search can find. Categories are taken from the rail that is actually
 * visible (essential mode, profile and build flags already applied); the extra rows name the
 * settings people usually look for, and carry the Playback section to open.
 */
internal fun settingsSearchIndex(
    sections: List<SettingsSectionSpec>,
    isEssentialMode: Boolean
): List<SettingsSearchResult> {
    // Mosaic: pages that are now tabs of another page count as shown when that page is.
    val visible = sections.associateBy { it.category }.toMutableMap().also { map ->
        sections.forEach { section ->
            settingsTabChildren(section.category).forEach { child -> if (child !in map) map[child] = section }
        }
    }
    val results = mutableListOf<SettingsSearchResult>()

    sections.forEach { section ->
        val route = when (section.category) {
            SettingsCategory.LIVE_TV -> SettingsSearchRoute.LiveTv
            else -> SettingsSearchRoute.None
        }
        results += SettingsSearchResult(
            id = "category:${section.category.name}",
            title = section.title,
            subtitle = when (section.category) {
                SettingsCategory.LIVE_TV -> com.nuvio.tv.core.ui.trDe("Live TV: Playlists, Programmführer und Aufnahmen")
                else -> "Einstellungsseite"
            },
            category = section.category,
            icon = section.icon,
            route = route,
            keywords = categoryKeywords(section.category)
        )
    }

    if (SettingsCategory.PLAYBACK in visible && !isEssentialMode) {
        playbackEntries.forEach { entry ->
            results += SettingsSearchResult(
                id = "playback:${entry.section.name}",
                title = entry.title,
                subtitle = com.nuvio.tv.core.ui.tr("Playback · ${entry.description}", "Wiedergabe · ${entry.description}", "Predvajanje · ${entry.description}", "Reprodukcija · ${entry.description}", "Reprodukcija · ${entry.description}"),
                category = SettingsCategory.PLAYBACK,
                icon = visible[SettingsCategory.PLAYBACK]?.icon,
                playbackSection = entry.section,
                keywords = entry.keywords
            )
        }
    }

    if (SettingsCategory.CONTENT_DISCOVERY in visible) {
        results += SettingsSearchResult(
            id = "content:addons",
            title = "Addons",
            subtitle = com.nuvio.tv.core.ui.trDe("Inhalte & Entdecken · Add-ons, Kataloge und Sammlungen"),
            category = SettingsCategory.CONTENT_DISCOVERY,
            icon = visible[SettingsCategory.CONTENT_DISCOVERY]?.icon,
            route = SettingsSearchRoute.Addons,
            keywords = "addon addons extension catalog collection"
        )
        if (AppFeaturePolicy.pluginsEnabled) {
            results += SettingsSearchResult(
                id = "content:cloudstream",
                title = "Plugins",
                subtitle = com.nuvio.tv.core.ui.trDe("Inhalte & Entdecken · CloudStream-Erweiterungen und Repositories"),
                category = SettingsCategory.CONTENT_DISCOVERY,
                icon = visible[SettingsCategory.CONTENT_DISCOVERY]?.icon,
                route = SettingsSearchRoute.CloudStream,
                keywords = "plugin plugins cloudstream extension repository repo provider"
            )
        }
    }

    if (SettingsCategory.INTEGRATION in visible) {
        results += integrationEntries
    }
    if (SettingsCategory.TRACKING in visible) {
        results += trackingEntries
    }
    if (SettingsCategory.YOUTUBE in visible) {
        results += youTubeEntries
    }
    if (SettingsCategory.LIVE_TV in visible) {
        results += liveTvEntries
    }
    if (SettingsCategory.SIDE_MENU in visible) {
        results += menuEntries
    }
    if (SettingsCategory.ACCOUNT in visible) {
        results += accountEntries
    }
    if (SettingsCategory.PROFILES in visible) {
        results += profileEntries
    }
    if (SettingsCategory.ADVANCED in visible) {
        results += advancedEntries
    }

    return results
}

internal fun searchSettings(
    index: List<SettingsSearchResult>,
    query: String
): List<SettingsSearchResult> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return emptyList()
    return index
        .filter { result ->
            result.title.lowercase().contains(q) ||
                result.subtitle.lowercase().contains(q) ||
                result.keywords.lowercase().contains(q)
        }
        .sortedWith(
            compareByDescending<SettingsSearchResult> { it.title.lowercase().startsWith(q) }
                .thenByDescending { it.title.lowercase().contains(" $q") }
                .thenBy { it.title }
        )
        .take(30)
}

private data class PlaybackSearchEntry(
    val section: PlaybackSection,
    val title: String,
    val description: String,
    val keywords: String
)

private val playbackEntries = listOf(
    PlaybackSearchEntry(
        PlaybackSection.PLAYER, "Player",
        com.nuvio.tv.core.ui.trDe("Standard-Player, interne Engine und Ausweichlösung"), "player exo exoplayer mpv engine"
    ),
    PlaybackSearchEntry(
        PlaybackSection.STREAM_SELECTION, "Stream Selection",
        com.nuvio.tv.core.ui.trDe("Wie ein Stream gewählt wird, wenn du auf Abspielen drückst"), "stream auto play source selection"
    ),
    PlaybackSearchEntry(
        PlaybackSection.UP_NEXT, com.nuvio.tv.core.ui.trDe("Als Nächstes"),
        com.nuvio.tv.core.ui.trDe("Nächste Folge automatisch abspielen und Nachspann"), "next episode autoplay"
    ),
    PlaybackSearchEntry(
        PlaybackSection.SKIP_SEGMENTS, com.nuvio.tv.core.ui.trDe("Segmente überspringen"),
        com.nuvio.tv.core.ui.trDe("Intros, Rückblicke und Abspänne überspringen"), "skip intro recap credits"
    ),
    PlaybackSearchEntry(
        PlaybackSection.PLAYER_INTERFACE, com.nuvio.tv.core.ui.trDe("Player-Oberfläche"),
        com.nuvio.tv.core.ui.trDe("Einblendungen, Uhr, Wiedergabeinfos und Player-Knöpfe"), "overlay osd clock controls buttons playback info resolution codec speed hide clean minimal"
    ),
    PlaybackSearchEntry(
        PlaybackSection.AUDIO, "Audio",
        com.nuvio.tv.core.ui.trDe("Sprachen, Dekodierung und Audioausgabe"), "audio sound passthrough downmix language"
    ),
    PlaybackSearchEntry(
        PlaybackSection.SUBTITLES, com.nuvio.tv.core.ui.trDe("Untertitel"),
        com.nuvio.tv.core.ui.trDe("Sprache, Stil und Darstellungsmodus"), "subtitle subtitles cc captions closed captions"
    ),
    PlaybackSearchEntry(
        PlaybackSection.VIDEO, "Video",
        com.nuvio.tv.core.ui.trDe("Bildrate anpassen, Dolby Vision und HDR"), "video hdr dolby vision frame rate afr resolution"
    ),
    PlaybackSearchEntry(
        PlaybackSection.CAPABILITIES, com.nuvio.tv.core.ui.trDe("Gerätefähigkeiten"),
        com.nuvio.tv.core.ui.trDe("Was dieses Gerät dekodieren und weitergeben kann"), "format check codec capabilities hdr dts passthrough"
    ),
    PlaybackSearchEntry(
        PlaybackSection.BUFFER_NETWORK, com.nuvio.tv.core.ui.trDe("Puffer & Netzwerk"),
        com.nuvio.tv.core.ui.trDe("Speicher und wie Streams abgerufen werden"), "buffer cache network memory"
    )
)

private val integrationEntries = listOf(
    SettingsSearchResult(
        "integration:tmdb", "TMDB", com.nuvio.tv.core.ui.trDe("Filme und Serien · eigener Key, Metadaten und Poster"),
        SettingsCategory.TMDB, keywords = "tmdb metadata posters artwork key"
    ),
    SettingsSearchResult(
        "integration:mdblist", "MDBList", com.nuvio.tv.core.ui.trDe("Integration · Bewertungen und Listen"),
        SettingsCategory.INTEGRATION, keywords = "mdblist ratings list"
    ),
    SettingsSearchResult(
        "integration:animeskip", "AnimeSkip", com.nuvio.tv.core.ui.trDe("Integration · Anime-Intros und Abspänne überspringen"),
        SettingsCategory.INTEGRATION, keywords = "anime skip intro outro"
    )
)

private val trackingEntries = listOf(
    SettingsSearchResult(
        "tracking:trakt", "Trakt", com.nuvio.tv.core.ui.trDe("Tracking · Fortschritt und Scrobbling"),
        SettingsCategory.TRACKING, keywords = "trakt scrobble progress"
    ),
    SettingsSearchResult(
        "tracking:simkl", "Simkl", com.nuvio.tv.core.ui.trDe("Tracking · Fortschritt und Listen"),
        SettingsCategory.TRACKING, keywords = "simkl scrobble progress"
    ),
    SettingsSearchResult(
        "tracking:mdblist", "MDBList", com.nuvio.tv.core.ui.trDe("Tracking · Bewertungen und Listen"),
        SettingsCategory.TRACKING, keywords = "mdblist ratings list"
    )
)

private val youTubeEntries = listOf(
    SettingsSearchResult(
        "youtube:account", com.nuvio.tv.core.ui.trDe("OneTube-Konto"), com.nuvio.tv.core.ui.trDe("OneTube · Anmeldung und Profile"),
        SettingsCategory.YOUTUBE, keywords = "youtube onetube account login sign in"
    ),
    SettingsSearchResult(
        "youtube:playback", com.nuvio.tv.core.ui.trDe("OneTube-Wiedergabe"), com.nuvio.tv.core.ui.trDe("OneTube · Videoqualität und Player"),
        SettingsCategory.YOUTUBE, keywords = "youtube onetube playback quality"
    ),
    SettingsSearchResult(
        "youtube:history", com.nuvio.tv.core.ui.trDe("OneTube-Verlauf"), com.nuvio.tv.core.ui.trDe("OneTube · Wiedergabeverlauf und Abos"),
        SettingsCategory.YOUTUBE, keywords = "youtube onetube history subscriptions"
    ),
    SettingsSearchResult(
        "youtube:continue-watching-home", com.nuvio.tv.core.ui.trDe("OneTube Weiterschauen"),
        com.nuvio.tv.core.ui.trDe("OneTube · Angefangene Videos, in einer Reihe auf der Startseite"),
        SettingsCategory.YOUTUBE, keywords = "youtube onetube continue watching home row resume"
    )
)

private val liveTvEntries = listOf(
    SettingsSearchResult(
        "livetv:playlists", "Live-TV-Playlists", com.nuvio.tv.core.ui.trDe("Live TV · M3U- und Xtream-Quellen"),
        SettingsCategory.LIVE_TV, route = SettingsSearchRoute.LiveTv,
        keywords = "live tv playlist m3u xtream stalker provider"
    ),
    SettingsSearchResult(
        "livetv:guides", "TV Guide", com.nuvio.tv.core.ui.trDe("Live TV · XMLTV-Programmführer und EPG"),
        SettingsCategory.LIVE_TV, route = SettingsSearchRoute.LiveTv,
        keywords = "live tv guide epg xmltv"
    ),
    SettingsSearchResult(
        "livetv:sync", com.nuvio.tv.core.ui.trDe("Live-TV-Einrichtung synchronisieren"), com.nuvio.tv.core.ui.trDe("Live TV · Einrichtung auf jedem Fernseher gleich halten"),
        SettingsCategory.LIVE_TV, route = SettingsSearchRoute.LiveTv,
        keywords = "live tv sync setup backup nuvio account"
    ),
    SettingsSearchResult(
        "livetv:recordings", com.nuvio.tv.core.ui.trDe("Aufnahmen"), com.nuvio.tv.core.ui.trDe("Live TV · Geplante und fertige Aufnahmen"),
        SettingsCategory.LIVE_TV, route = SettingsSearchRoute.LiveTv,
        keywords = "live tv recordings dvr"
    )
)

private val menuEntries = listOf(
    SettingsSearchResult(
        "menu:order", com.nuvio.tv.core.ui.trDe("Menü-Reihenfolge"), com.nuvio.tv.core.ui.trDe("Menü & Funktionen · Reihenfolge des Seitenmenüs"),
        SettingsCategory.SIDE_MENU, keywords = "menu order sidebar pages"
    ),
    SettingsSearchResult(
        "menu:hidden", com.nuvio.tv.core.ui.trDe("Ausgeblendete Seiten"), com.nuvio.tv.core.ui.trDe("Menü & Funktionen · Seiten ausschalten"),
        SettingsCategory.SIDE_MENU, keywords = "menu hide pages features"
    )
)

private val accountEntries = listOf(
    SettingsSearchResult(
        "account:signin", com.nuvio.tv.core.ui.trDe("Nuvio-Konto"), com.nuvio.tv.core.ui.trDe("Konto · Anmeldung und Synchronisierungsstatus"),
        SettingsCategory.ACCOUNT, keywords = "account sign in login qr nuvio sync"
    ),
    SettingsSearchResult(
        "account:profiles", "Profile", com.nuvio.tv.core.ui.trDe("Konto · Profile, PIN und Kinder"),
        SettingsCategory.PROFILES, keywords = "profile profiles pin kids avatar"
    )
)

private val profileEntries = listOf(
    SettingsSearchResult(
        "profiles:manage", com.nuvio.tv.core.ui.trDe("Profile verwalten"), com.nuvio.tv.core.ui.trDe("Profile · Profile hinzufügen, bearbeiten und sperren"),
        SettingsCategory.PROFILES, keywords = "profile profiles pin kids avatar manage"
    )
)

private val advancedEntries = listOf(
    SettingsSearchResult(
        "advanced:mode", com.nuvio.tv.core.ui.trDe("Zu Erweitert wechseln"), com.nuvio.tv.core.ui.trDe("Erweitert · Alle Einstellungen anzeigen"),
        SettingsCategory.ADVANCED, keywords = "advanced essential mode experience"
    )
)

private fun categoryKeywords(category: SettingsCategory): String = when (category) {
    SettingsCategory.ACCOUNT -> "account sign in login qr nuvio sync"
    SettingsCategory.PROFILES -> "profile profiles pin kids avatar"
    SettingsCategory.WATCH_PARTY -> "watch party together"
    SettingsCategory.APPEARANCE -> "appearance theme colors"
    SettingsCategory.LAYOUT -> "layout home posters rows"
    SettingsCategory.SIDE_MENU -> "menu features sidebar pages order hidden"
    SettingsCategory.CONTENT_DISCOVERY -> "content discovery addons plugins media servers"
    SettingsCategory.PLAYBACK -> "playback player video audio subtitles buffer network"
    SettingsCategory.REMOTE_BUTTONS -> "remote buttons control remap change bindings keys shortcuts"
    SettingsCategory.LIBRARY -> "library downloads downloaded offline posters saved"
    SettingsCategory.LIVE_TV -> "live tv playlists m3u xtream guide epg recordings"
    SettingsCategory.ON_DEMAND -> "on demand vod movies series filme serien"
    SettingsCategory.PLAYLISTS -> "playlist playlists m3u xtream stalker epg guide tv programm quellen"
    SettingsCategory.LISTS -> "listen verwalten lists groups gruppen kategorien categories ausblenden hide filme serien tv"
    SettingsCategory.CHANNELS -> "sender channels groups gruppen names favoriten favorites"
    SettingsCategory.TMDB -> "tmdb key api posters poster infos metadata"
    SettingsCategory.SPORTS -> "sports teams leagues games"
    SettingsCategory.YOUTUBE -> "onetube youtube account playback history"
    SettingsCategory.CALENDAR -> "calendar schedule"
    SettingsCategory.CURIO -> "curio moods picks home rows mood"
    SettingsCategory.INTEGRATION -> "integration debrid tmdb mdblist anime skip"
    SettingsCategory.TRACKING -> "tracking trakt simkl mdblist scrobble"
    SettingsCategory.VPN -> "vpn wireguard nordvpn profile tunnel"
    SettingsCategory.ADVANCED -> "advanced developer logs"
    SettingsCategory.ABOUT -> "about version updates"
    SettingsCategory.DEBUG -> "debug logs"
    SettingsCategory.EXPERIENCE -> "experience essential advanced"
    SettingsCategory.BACKUP -> "backup sicherung qr phone handy cloud sync restore wiederherstellen drive"
    SettingsCategory.PARENTAL -> "parental jugendschutz pin lock sperre kinder"
}
