package com.nuvio.tv.ui.screens.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

internal enum class SettingsRailGroup {
    YOU,
    LOOK,
    WATCH,
    SERVICES,
    SYSTEM
}

internal enum class SettingsCategory(val group: SettingsRailGroup) {
    ACCOUNT(SettingsRailGroup.YOU),
    PROFILES(SettingsRailGroup.YOU),
    WATCH_PARTY(SettingsRailGroup.YOU),
    APPEARANCE(SettingsRailGroup.LOOK),
    LAYOUT(SettingsRailGroup.LOOK),
    SIDE_MENU(SettingsRailGroup.LOOK), // Live TV fork
    CONTENT_DISCOVERY(SettingsRailGroup.WATCH),
    PLAYBACK(SettingsRailGroup.WATCH),
    REMOTE_BUTTONS(SettingsRailGroup.WATCH), // Live TV fork
    /** Saved and downloaded titles: the library itself, and what a download keeps with it. */
    LIBRARY(SettingsRailGroup.WATCH),
    LIVE_TV(SettingsRailGroup.WATCH), // Live TV fork
    ON_DEMAND(SettingsRailGroup.WATCH), // Live TV fork
    PLAYLISTS(SettingsRailGroup.WATCH), // Mosaic: playlists and TV guide sources
    CHANNELS(SettingsRailGroup.WATCH), // Mosaic: channel names, hidden channels, groups
    TMDB(SettingsRailGroup.WATCH), // Mosaic: a tab of Filme und Serien
    LISTS(SettingsRailGroup.WATCH), // Mosaic: Listen verwalten (TV, Filme, Serien)
    SPORTS(SettingsRailGroup.WATCH), // Live TV fork
    YOUTUBE(SettingsRailGroup.WATCH), // YouTube fork
    CALENDAR(SettingsRailGroup.WATCH), // Live TV fork
    CURIO(SettingsRailGroup.WATCH),
    BACKUP(SettingsRailGroup.SYSTEM), // Mosaic 0.28.0
    PARENTAL(SettingsRailGroup.SYSTEM), // Mosaic 0.28.0
    VPN(SettingsRailGroup.WATCH),
    INTEGRATION(SettingsRailGroup.SERVICES),
    TRACKING(SettingsRailGroup.SERVICES),
    ADVANCED(SettingsRailGroup.SYSTEM),
    ABOUT(SettingsRailGroup.SYSTEM),
    DEBUG(SettingsRailGroup.SYSTEM),
    EXPERIENCE(SettingsRailGroup.SYSTEM)
}

/** Mosaic: the rail is one short list in this order. */
private val MOSAIC_RAIL = listOf(
    SettingsCategory.PLAYLISTS,
    SettingsCategory.LISTS,
    SettingsCategory.LIVE_TV,
    SettingsCategory.ON_DEMAND,
    SettingsCategory.SPORTS,
    SettingsCategory.YOUTUBE,
    SettingsCategory.PLAYBACK,
    SettingsCategory.APPEARANCE,
    SettingsCategory.BACKUP,
    SettingsCategory.PARENTAL,
    SettingsCategory.ADVANCED,
    SettingsCategory.ABOUT
)

/**
 * Mosaic: pages that hold several of the older pages as tabs. Darstellung = Aussehen, Layout, Menü;
 * Filme und Serien = Anbieter, TMDB; Erweitert = Inhalte und Entdecken, Integrationen, Kalender, System.
 */
internal fun settingsTabChildren(category: SettingsCategory): List<SettingsCategory> = when (category) {
    SettingsCategory.APPEARANCE -> listOf(SettingsCategory.APPEARANCE, SettingsCategory.LAYOUT, SettingsCategory.SIDE_MENU)
    SettingsCategory.ON_DEMAND -> listOf(SettingsCategory.ON_DEMAND, SettingsCategory.TMDB, SettingsCategory.LIBRARY)
    SettingsCategory.ADVANCED -> listOf(
        SettingsCategory.CONTENT_DISCOVERY,
        SettingsCategory.INTEGRATION,
        SettingsCategory.CALENDAR,
        SettingsCategory.ADVANCED
    )
    else -> emptyList()
}

/** The rail page a (possibly tab-only) category lives on. */
internal fun settingsContainerOf(category: SettingsCategory): SettingsCategory =
    MOSAIC_RAIL.firstOrNull { it != category && category in settingsTabChildren(it) } ?: category

/** Opens a tab of a tabbed page once (for search and shortcuts); the page takes it when it shows. */
internal object SettingsTabLaunch {
    var nonce by mutableIntStateOf(0)
        private set
    private var pending: SettingsCategory? = null

    fun request(child: SettingsCategory) {
        pending = child
        nonce++
    }

    /** The tab to show on [container], if one was asked for. */
    fun take(container: SettingsCategory): Int? {
        val child = pending ?: return null
        val index = settingsTabChildren(container).indexOf(child)
        if (index < 0) return null
        pending = null
        return index
    }
}

internal fun visibleSettingsCategories(
    isPrimaryProfile: Boolean,
    isEssentialMode: Boolean,
    isDebugBuild: Boolean,
    isWatchPartyAvailable: Boolean = false
): List<SettingsCategory> = orderedForMosaic(SettingsCategory.entries.filter { category ->
    when (category) {
        // Mosaic: no Nuvio account, no extra profiles, no Watch Party, no Trakt/Simkl (see LiveTvBranding).
        SettingsCategory.ACCOUNT,
        SettingsCategory.PROFILES,
        SettingsCategory.WATCH_PARTY,
        SettingsCategory.TRACKING -> com.nuvio.tv.livetv.branding.LiveTvBranding.ACCOUNT_FEATURES && when (category) {
            SettingsCategory.WATCH_PARTY -> isWatchPartyAvailable
            SettingsCategory.TRACKING -> true
            else -> isPrimaryProfile
        }
        SettingsCategory.DEBUG -> isDebugBuild && !isEssentialMode
        SettingsCategory.EXPERIENCE -> false
        // Mosaic: the former "Sender" page now sits in Live TV.
        SettingsCategory.CHANNELS -> false
        // Mosaic: no remote-button page (its Android helper service is not shipped).
        SettingsCategory.REMOTE_BUTTONS -> false
        // Mosaic 0.28.0: Curio and the built-in VPN are removed.
        SettingsCategory.CURIO, SettingsCategory.VPN -> false
        else -> true
    }
})

private fun orderedForMosaic(shown: List<SettingsCategory>): List<SettingsCategory> {
    val children = SettingsCategory.entries.filter { settingsContainerOf(it) != it }.toSet()
    return MOSAIC_RAIL.filter { it in shown } + shown.filter { it !in MOSAIC_RAIL && it !in children }
}

// Mosaic: one flat list, no gaps between groups.
@Suppress("UNUSED_PARAMETER")
internal fun List<SettingsCategory>.startsNewGroup(index: Int): Boolean = false

/** Mosaic 0.29: the headings of the settings rail, on the first page of each group (0.29.3: all five languages). */
internal val MOSAIC_RAIL_HEADINGS: Map<SettingsCategory, List<String>> = mapOf(
    // English, German, Slovenian, Bosnian, Croatian
    SettingsCategory.PLAYLISTS to listOf("SET UP", "EINRICHTEN", "NASTAVITEV", "POSTAVLJANJE", "POSTAVLJANJE"),
    SettingsCategory.LIVE_TV to listOf("AREAS", "BEREICHE", "PODROČJA", "OBLASTI", "PODRUČJA"),
    SettingsCategory.PLAYBACK to listOf("GENERAL", "ALLGEMEIN", "SPLOŠNO", "OPĆENITO", "OPĆENITO"),
    SettingsCategory.BACKUP to listOf("MAINTENANCE", "WARTUNG", "VZDRŽEVANJE", "ODRŽAVANJE", "ODRŽAVANJE")
)

internal fun mosaicRailHeading(category: SettingsCategory): String? =
    MOSAIC_RAIL_HEADINGS[category]?.let { t -> com.nuvio.tv.core.ui.tr(t[0], t[1], t[2], t[3], t[4]) }
