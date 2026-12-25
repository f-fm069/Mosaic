package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nuvio.tv.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.livetv.calendar.CalendarEntryPoint
import com.nuvio.tv.livetv.calendar.SideMenuPages
import com.nuvio.tv.domain.model.DiscoverLocation
import com.nuvio.tv.livetv.model.LiveTvSettings
import com.nuvio.tv.livetv.record.LiveTvNotice
import com.nuvio.tv.livetv.ui.focusedTextColor
import com.nuvio.tv.livetv.ui.liveCellColors
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

/** One page's row in Menu & Features: a switch, or a choice when [value] is set. */
private data class PageRow(val title: String, val subtitle: String, val on: Boolean, val value: String? = null, val onClick: () -> Unit)

/**
 * Settings → Menu & Features: the one place that decides which pages are in the app (each
 * switch turns its whole feature on or off, not just its menu entry), their order in the side
 * menu, and the page the app opens on. Settings is always there, at the bottom.
 */
@Composable
fun SideMenuSettingsContent(initialFocusRequester: FocusRequester? = null) {
    val context = LocalContext.current
    val musicLabel = stringResource(R.string.music_nav_label)
    val entry = remember { EntryPointAccessors.fromApplication(context.applicationContext, CalendarEntryPoint::class.java) }
    val prefs = remember { entry.liveTvPreferences() }
    val sports = remember { entry.sportsRepository() }
    val calendar = remember { entry.calendarRepository() }
    val layout = remember { entry.layoutPreferences() }
    val onDemand = remember { entry.onDemandRepository() }
    val s by prefs.settings.collectAsStateWithLifecycle(initialValue = LiveTvSettings())
    val sportsSettings by sports.settings.collectAsStateWithLifecycle()
    val follows by calendar.follows.collectAsStateWithLifecycle()
    val discover by layout.discoverLocation.collectAsStateWithLifecycle(initialValue = DiscoverLocation.IN_SEARCH)
    val onDemandHas by onDemand.hasContent.collectAsStateWithLifecycle()
    val onDemandHasMovies by onDemand.hasMovies.collectAsStateWithLifecycle()
    val onDemandHasSeries by onDemand.hasSeries.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    fun update(t: (LiveTvSettings) -> LiveTvSettings) = scope.launch { prefs.updateSettings(t) }
    var dialog by remember { mutableStateOf<String?>(null) }

    val order = SideMenuPages.order(s.sideMenuOrder)
    val hidden = SideMenuPages.hidden(s.sideMenuHidden)
    val startRoute = com.nuvio.tv.livetv.startup.StartPage.routeFor(s, sportsSettings.showInSidebar)
    fun move(id: String, by: Int) {
        val list = order.toMutableList()
        val i = list.indexOf(id)
        val j = i + by
        if (i < 0 || j !in list.indices) return
        list.removeAt(i)
        list.add(j, id)
        update { it.copy(sideMenuOrder = list.joinToString(",")) }
    }
    fun setHidden(id: String, off: Boolean) = update {
        val now = SideMenuPages.hidden(it.sideMenuHidden)
        it.copy(sideMenuHidden = (if (off) now + id else now - id).joinToString(","))
    }

    // What each page's row says and does.
    fun rowFor(id: String): PageRow = when (id) {
        SideMenuPages.HOME -> {
            val off = id in hidden && startRoute != null
            PageRow("Home", if (startRoute == null) "Continue Watching, new-episode cards and your rows. To take Home off the menu, open the app on another page first (above)."
                else com.nuvio.tv.core.ui.trDe("Weiterschauen, Karten für neue Folgen und deine Reihen. Aus: Die Startseite verlässt das Menü, und alles, was zur Startseite zurückführen würde, geht zur Startseite der App."),
                !off) {
                if (!off && startRoute == null) {
                    LiveTvNotice.show(com.nuvio.tv.core.ui.trDe("Wähle zuerst unter „App öffnen auf“ eine andere Seite"))
                    dialog = "start"
                } else setHidden(id, !off)
            }
        }
        SideMenuPages.CURIO -> PageRow(
            "Curio", "Picks and moods ranked by what you watch and rate. Off: the Curio page leaves the menu",
            id !in hidden
        ) { setHidden(id, id !in hidden) }
        SideMenuPages.SEARCH -> PageRow("Search", "Search movies, shows, channels and On Demand", id !in hidden) { setHidden(id, id !in hidden) }
        SideMenuPages.LIBRARY -> PageRow("Library", "Your saved movies and shows", id !in hidden) { setHidden(id, id !in hidden) }
        SideMenuPages.DISCOVER -> PageRow(
            "Discover", "Browse by genre, network and more", discover != DiscoverLocation.OFF,
            value = when (discover) { DiscoverLocation.IN_SIDEBAR -> com.nuvio.tv.core.ui.trDe("Im Menü"); DiscoverLocation.IN_SEARCH -> com.nuvio.tv.core.ui.trDe("In der Suche"); DiscoverLocation.OFF -> com.nuvio.tv.core.ui.trDe("Aus") }
        ) { dialog = "discover" }
        SideMenuPages.CALENDAR -> {
            val mode = when { id in hidden -> "OFF"; s.calendarInMenu -> "ALWAYS"; else -> "BELL" }
            PageRow(
                com.nuvio.tv.core.ui.trDe("Kalender"),
                when (mode) {
                    "OFF" -> com.nuvio.tv.core.ui.trDe("Aus: keine Glocken auf Serienseiten, keine Karten für neue Folgen auf der Startseite")
                    "ALWAYS" -> com.nuvio.tv.core.ui.trDe("Erscheinungstermine deiner Serien und Filme, Glocken auf Serienseiten und Karten für neue Folgen auf der Startseite")
                    else -> com.nuvio.tv.core.ui.trDe("Erscheint von selbst im Menü, sobald deine Serien (Verlauf, Bibliothek oder Glocke) kommende Folgen haben")
                },
                mode != "OFF",
                value = when (mode) { "OFF" -> com.nuvio.tv.core.ui.trDe("Aus"); "ALWAYS" -> com.nuvio.tv.core.ui.trDe("Immer im Menü"); else -> com.nuvio.tv.core.ui.trDe("Automatisch") }
            ) { dialog = "calendar" }
        }
        SideMenuPages.LIVE_TV -> PageRow("Live TV", com.nuvio.tv.core.ui.trDe("Der Programmführer, Aufnahmen, die Live-TV-Reihe auf der Startseite und Kanäle in der Suche"), s.showInSidebar) {
            update { it.copy(showInSidebar = !it.showInSidebar) }
        }
        SideMenuPages.SPORTS -> PageRow("Sports", com.nuvio.tv.core.ui.trDe("Die Sportseite, Spiel-Erinnerungen und Spielstände in der Infoleiste"), sportsSettings.showInSidebar) {
            sports.updateSettings { it.copy(showInSidebar = !it.showInSidebar) }
        }
        SideMenuPages.MOVIES, SideMenuPages.SERIES -> {
            val movies = id == SideMenuPages.MOVIES
            val has = if (movies) onDemandHasMovies else onDemandHasSeries
            val master = s.onDemandEnabled && s.onDemandInSidebar
            PageRow(
                if (movies) com.nuvio.tv.core.ui.trDe("Filme") else com.nuvio.tv.core.ui.trDe("Serien"),
                when {
                    !master -> com.nuvio.tv.core.ui.trDe("On Demand ist ausgeschaltet oder nicht im Menü (Einstellungen → Filme)")
                    has -> if (movies) com.nuvio.tv.core.ui.trDe("Die Filme deines Anbieters als eigene Seite im Menü") else com.nuvio.tv.core.ui.trDe("Die Serien deines Anbieters als eigene Seite im Menü")
                    else -> if (movies) com.nuvio.tv.core.ui.tr("Appears as soon as your provider has movies (Settings → Movies)", "Erscheint, sobald dein Anbieter Filme hat (Einstellungen → Filme)", "Prikaže se, ko ima vaš ponudnik filme (Nastavitve → Filmi)", "Pojavljuje se čim tvoj pružalac ima filmove (Postavke → Filmovi)", "Pojavljuje se čim tvoj pružatelj ima filmove (Postavke → Filmovi)")
                        else com.nuvio.tv.core.ui.tr("Appears as soon as your provider has series (Settings → Movies)", "Erscheint, sobald dein Anbieter Serien hat (Einstellungen → Filme)", "Prikaže se, ko ima vaš ponudnik serije (Nastavitve → Filmi)", "Pojavljuje se čim tvoj pružalac ima serije (Postavke → Filmovi)", "Pojavljuje se čim tvoj pružatelj ima serije (Postavke → Filmovi)")
                },
                id !in hidden
            ) { setHidden(id, id !in hidden) }
        }
        SideMenuPages.RECORDINGS -> PageRow(
            com.nuvio.tv.core.ui.trDe("Aufnahmen"),
            if (s.recordingsInSidebar) com.nuvio.tv.core.ui.trDe("Im Menü, sobald etwas aufgenommen oder zur Aufnahme vorgemerkt ist. Immer auch in Live TV (● beim ⚙ des Programmführers)")
            else com.nuvio.tv.core.ui.trDe("Nur aus dem Menü: Aufnehmen funktioniert weiter, und Aufnahmen sind immer in Live TV (● beim ⚙ des Programmführers)"),
            s.recordingsInSidebar
        ) { update { it.copy(recordingsInSidebar = !it.recordingsInSidebar) } }
        SideMenuPages.YOUTUBE -> PageRow(
            "OneTube",
            com.nuvio.tv.core.ui.trDe("Der OneTube-YouTube-Bereich: Startseite, Abos, Suche, Playlists und Wiedergabe"),
            id !in hidden
        ) { setHidden(id, id !in hidden) }
        SideMenuPages.MUSIC -> PageRow(
            musicLabel,
            com.nuvio.tv.core.ui.trDe("YouTube-Music-Durchsuchen, Wiedergabe, Songtexte, Downloads, Bibliothek und Party"),
            id !in hidden
        ) { setHidden(id, id !in hidden) }
        else -> PageRow(id, "", true) {}
    }

    val startChoices = buildList {
        add("HOME" to com.nuvio.tv.core.ui.trDe("Startseite"))
        if (s.showInSidebar) add("LIVE_TV" to "Live TV")
        // Mosaic 0.28.0: Live TV, playing the last channel full screen ("Im Vollbild starten").
        if (s.showInSidebar) add("LAST_CHANNEL" to com.nuvio.tv.core.ui.trDe("Letzter Sender im Vollbild"))
        if (SideMenuPages.YOUTUBE !in hidden) add("YOUTUBE" to "OneTube")
        if (sportsSettings.showInSidebar) add("SPORTS" to "Sports")
        if (s.onDemandEnabled && s.onDemandInSidebar && onDemandHasMovies && SideMenuPages.MOVIES !in hidden) add("MOVIES" to com.nuvio.tv.core.ui.trDe("Filme"))
        if (s.onDemandEnabled && s.onDemandInSidebar && onDemandHasSeries && SideMenuPages.SERIES !in hidden) add("SERIES" to com.nuvio.tv.core.ui.trDe("Serien"))
        if (SideMenuPages.CALENDAR !in hidden) add("CALENDAR" to "Calendar")
        if (SideMenuPages.LIBRARY !in hidden) add("LIBRARY" to "Library")
        if (SideMenuPages.SEARCH !in hidden) add("SEARCH" to "Search")
    }
    val startValue = when {
        startRoute == null -> "HOME"
        s.openOn == "LIVE_TV" && s.autoPlayLastChannel -> "LAST_CHANNEL"
        else -> s.openOn
    }
    val startLabel = startChoices.firstOrNull { it.first == startValue }?.second ?: com.nuvio.tv.core.ui.trDe("Startseite")

    val first = initialFocusRequester ?: remember { FocusRequester() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        SettingsDetailHeader(
            title = com.nuvio.tv.core.ui.trDe("Menü & Funktionen"),
            subtitle = com.nuvio.tv.core.ui.trDe("Was in der App ist, die Reihenfolge im Seitenmenü und die Seite, auf der sie öffnet. Eine ausgeschaltete Seite ist überall aus.")
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            item(key = "start") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Beim Start der App")) {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("App öffnen auf"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Die App öffnet direkt auf dieser Seite; Zurück öffnet wie gewohnt das Menü. Wirkt beim nächsten Start der App."),
                        value = startLabel,
                        onClick = { dialog = "start" },
                        modifier = Modifier.focusRequester(first)
                    )
                }
            }
            item(key = "pages") {
                SettingsGroupCard(title = "Seiten", subtitle = "OK turns a page on or off. The arrows move it up or down the menu. Settings always stays at the bottom.") {
                    order.forEachIndexed { index, id ->
                        val r = rowFor(id)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (r.value != null) {
                                SettingsActionRow(
                                    title = r.title,
                                    subtitle = r.subtitle,
                                    value = r.value,
                                    onClick = r.onClick,
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                SettingsToggleRow(
                                    title = r.title,
                                    subtitle = r.subtitle,
                                    checked = r.on,
                                    onToggle = r.onClick,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            ArrowButton(up = true, enabled = index > 0) { move(id, -1) }
                            ArrowButton(up = false, enabled = index < order.lastIndex) { move(id, 1) }
                        }
                    }
                }
            }
            item(key = "look") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Wie das Menü aussieht")) {
                    SettingsToggleRow(
                        title = com.nuvio.tv.core.ui.trDe("Linie über Live TV"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Die dünne Linie zwischen den Nuvio-Seiten und den Live-TV-Seiten. Aus: die Seiten rücken etwas näher zusammen."),
                        checked = s.sideMenuLine,
                        onToggle = { update { it.copy(sideMenuLine = !it.sideMenuLine) } }
                    )
                    SettingsToggleRow(
                        title = com.nuvio.tv.core.ui.trDe("Menü zum Einpassen verkleinern"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Wenn mehr Seiten da sind, als auf den Bildschirm passen, wird das Menü etwas kleiner, damit alles ohne Scrollen sichtbar ist. Aus: das Menü scrollt."),
                        checked = s.sideMenuFit,
                        onToggle = { update { it.copy(sideMenuFit = !it.sideMenuFit) } }
                    )
                }
            }
            item(key = "reset") {
                SettingsGroupCard {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Übliche Reihenfolge wiederherstellen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Startseite, Entdecken, Suche, Bibliothek, Kalender, Live TV, Sports, On Demand, Aufnahmen"),
                        onClick = {
                            update { it.copy(sideMenuOrder = "") }
                            LiveTvNotice.show(com.nuvio.tv.core.ui.trDe("Menü-Reihenfolge zurückgesetzt"))
                        }
                    )
                }
            }
        }
    }

    when (dialog) {
        "start" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("App öffnen auf"),
            options = startChoices.map { SettingsPickerOption(it.first, it.second) },
            selectedValue = startValue,
            onOptionSelected = { v ->
                update {
                    // Back to Home: Home goes back in the menu too.
                    if (v == "HOME") it.copy(openOn = v, autoPlayLastChannel = false, sideMenuHidden = (SideMenuPages.hidden(it.sideMenuHidden) - SideMenuPages.HOME).joinToString(","))
                    else if (v == "LAST_CHANNEL") it.copy(openOn = "LIVE_TV", autoPlayLastChannel = true)
                    else if (v == "LIVE_TV") it.copy(openOn = v, autoPlayLastChannel = false)
                    else it.copy(openOn = v)
                }
                dialog = null
            },
            onDismiss = { dialog = null }
        )
        "discover" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("Entdecken"),
            options = listOf(
                SettingsPickerOption(DiscoverLocation.IN_SIDEBAR, com.nuvio.tv.core.ui.trDe("Im Menü"), com.nuvio.tv.core.ui.trDe("Eigene Seite im Seitenmenü")),
                SettingsPickerOption(DiscoverLocation.IN_SEARCH, com.nuvio.tv.core.ui.trDe("In der Suche"), "A tab on the Search page"),
                SettingsPickerOption(DiscoverLocation.OFF, com.nuvio.tv.core.ui.trDe("Aus"), null)
            ),
            selectedValue = discover,
            onOptionSelected = { v -> scope.launch { layout.setDiscoverLocation(v) }; dialog = null },
            onDismiss = { dialog = null }
        )
        "on_demand" -> SettingsSingleChoiceDialog(
            title = "On Demand",
            options = listOf(
                SettingsPickerOption("ON", "An", com.nuvio.tv.core.ui.trDe("Im Menü, in der Suche und in der Streamliste")),
                SettingsPickerOption("NO_MENU", com.nuvio.tv.core.ui.trDe("Nur aus dem Menü"), com.nuvio.tv.core.ui.trDe("Keine Seite im Menü; weiterhin in der Suche und in der Streamliste")),
                SettingsPickerOption("OFF", com.nuvio.tv.core.ui.trDe("Aus"), com.nuvio.tv.core.ui.trDe("Nirgends: keine Seite, keine Suchergebnisse, nicht in der Streamliste"))
            ),
            selectedValue = when { !s.onDemandEnabled -> "OFF"; s.onDemandInSidebar -> "ON"; else -> "NO_MENU" },
            onOptionSelected = { v ->
                update { it.copy(onDemandEnabled = v != "OFF", onDemandInSidebar = v == "ON") }
                dialog = null
            },
            onDismiss = { dialog = null }
        )
        "calendar" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("Kalender"),
            options = listOf(
                SettingsPickerOption("BELL", com.nuvio.tv.core.ui.trDe("Automatisch"), com.nuvio.tv.core.ui.trDe("Im Menü, sobald deine Serien kommende Folgen haben")),
                SettingsPickerOption("ALWAYS", com.nuvio.tv.core.ui.trDe("Immer im Menü"), com.nuvio.tv.core.ui.trDe("Einschließlich „Heute im Programm“, bevor du etwas verfolgst")),
                SettingsPickerOption("OFF", com.nuvio.tv.core.ui.trDe("Aus"), com.nuvio.tv.core.ui.trDe("Kein Kalender, keine Glocken, keine Karten für neue Folgen auf der Startseite"))
            ),
            selectedValue = when { SideMenuPages.CALENDAR in hidden -> "OFF"; s.calendarInMenu -> "ALWAYS"; else -> "BELL" },
            onOptionSelected = { v ->
                update {
                    val h = SideMenuPages.hidden(it.sideMenuHidden)
                    it.copy(
                        calendarInMenu = v == "ALWAYS",
                        sideMenuHidden = (if (v == "OFF") h + SideMenuPages.CALENDAR else h - SideMenuPages.CALENDAR).joinToString(",")
                    )
                }
                dialog = null
            },
            onDismiss = { dialog = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ArrowButton(up: Boolean, enabled: Boolean, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val colors = liveCellColors(focused, Color.White.copy(alpha = 0.08f))
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .size(46.dp)
            .clip(shape)
            .background(colors.background)
            .border(if (focused) 2.dp else 0.dp, colors.border, shape)
            .onFocusChanged { focused = it.isFocused }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.tv.material3.Icon(
            if (up) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
            contentDescription = androidx.compose.ui.res.stringResource(if (up) com.nuvio.tv.R.string.iptv_settings_move_up else com.nuvio.tv.R.string.iptv_settings_move_down),
            tint = focusedTextColor(focused).copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(22.dp)
        )
    }
}

/** Settings → Calendar. */
@Composable
fun CalendarSettingsContent(initialFocusRequester: FocusRequester? = null) {
    val context = LocalContext.current
    val entry = remember { EntryPointAccessors.fromApplication(context.applicationContext, CalendarEntryPoint::class.java) }
    val prefs = remember { entry.liveTvPreferences() }
    val calendar = remember { entry.calendarRepository() }
    val s by prefs.settings.collectAsStateWithLifecycle(initialValue = LiveTvSettings())
    val follows by calendar.follows.collectAsStateWithLifecycle()
    val hiddenShows by calendar.hiddenShows.collectAsStateWithLifecycle()
    val state by calendar.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    fun update(t: (LiveTvSettings) -> LiveTvSettings) = scope.launch { prefs.updateSettings(t) }
    val countries = listOf(
        "US" to "United States", "CA" to "Canada", "GB" to "United Kingdom", "IE" to "Ireland", "AU" to "Australia",
        "NZ" to "New Zealand", "DE" to "Germany", "FR" to "France", "ES" to "Spain", "IT" to "Italy", "NL" to "Netherlands",
        "BE" to "Belgium", "SE" to "Sweden", "NO" to "Norway", "DK" to "Denmark", "FI" to "Finland", "BR" to "Brazil",
        "MX" to "Mexico", "AR" to "Argentina", "IN" to "India", "JP" to "Japan", "KR" to "South Korea", "ZA" to "South Africa"
    )
    val first = initialFocusRequester ?: remember { FocusRequester() }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)) {
        SettingsDetailHeader(
            title = com.nuvio.tv.core.ui.trDe("Kalender"),
            subtitle = com.nuvio.tv.core.ui.trDe("Wann neue Folgen deiner Serien und deine Filme erscheinen (Serien mit Glocke, deine Bibliothek und was du gerade schaust)")
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            item(key = "home") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Auf der Startseite")) {
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Karten für neue Folgen"),
                        "A card in Continue Watching when a new episode of a show whose bell you rang is out. OK finds its sources.",
                        s.calendarNewEpisodeCards,
                        { update { it.copy(calendarNewEpisodeCards = !it.calendarNewEpisodeCards) } },
                        modifier = Modifier.focusRequester(first)
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Deine Serien in der Reihe „Demnächst“"),
                        com.nuvio.tv.core.ui.trDe("Die nächsten Folgen deiner Serien in der kommenden Woche, in der Reihe „Demnächst“ der Startseite"),
                        s.calendarUpcomingRow,
                        { update { it.copy(calendarUpcomingRow = !it.calendarUpcomingRow) } }
                    )
                    SettingsToggleRow(
                        "New Upcoming Row",
                        "Wide schedule cards and every show with an episode in the next 7 days. Off: the previous cards and filtering.",
                        s.calendarUpcomingNewRow,
                        { update { it.copy(calendarUpcomingNewRow = !it.calendarUpcomingNewRow) } }
                    )
                }
            }
            item(key = "detail_pages") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Serien- und Filmseiten")) {
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Live-TV-Optionen-Knopf"),
                        com.nuvio.tv.core.ui.trDe("Der Live-TV-Knopf unter den Knöpfen auf einer Serien- oder Filmseite (aufnehmen, erinnern, Kanal). Aus blendet ihn aus; bereits gesetzte Aufnahmen und Erinnerungen bleiben."),
                        s.pageLiveTvOptions,
                        { update { it.copy(pageLiveTvOptions = !it.pageLiveTvOptions) } }
                    )
                }
            }
            item(key = "page") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Der Kalender")) {
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Spiele der Teams, denen du folgst"),
                        com.nuvio.tv.core.ui.trDe("Spiele deiner Sport-Teams mit dem Kanal, der sie zeigt (nicht ganze Ligen). Spielstände folgen „Ergebnisse ausblenden“ in den Sports-Einstellungen"),
                        s.calendarSports,
                        { update { it.copy(calendarSports = !it.calendarSports) } }
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Spoiler ausblenden"),
                        com.nuvio.tv.core.ui.trDe("Folgen nach der nächsten, die du schauen würdest, zeigen keine Titel oder Bilder"),
                        s.calendarHideSpoilers,
                        { update { it.copy(calendarHideSpoilers = !it.calendarHideSpoilers) } }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Öffnet in"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Die Liste nach Tag, Woche oder Monat"),
                        value = when (s.calendarView) { "MONTH" -> com.nuvio.tv.core.ui.trDe("Monat"); "WEEK" -> com.nuvio.tv.core.ui.trDe("Woche"); else -> com.nuvio.tv.core.ui.trDe("Liste") },
                        onClick = {
                            update {
                                it.copy(calendarView = when (it.calendarView) { "MONTH" -> "LIST"; "WEEK" -> "MONTH"; else -> "WEEK" })
                            }
                        }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Folge im Programmführer wählen"),
                        subtitle = "OK on an episode that's in your Live TV guide opens its Live TV options (watch, record, remind) or the show's page",
                        value = if (s.calendarOkAction == "PAGE") "Show page" else "Live TV options",
                        onClick = { update { it.copy(calendarOkAction = if (it.calendarOkAction == "PAGE") "LIVE" else "PAGE") } }
                    )
                    var savedOpen by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Gespeicherte Kanäle"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Kanäle, die du dem Kalender für einen Sender oder eine Serie genannt hast: ändern oder vergessen"),
                        value = com.nuvio.tv.core.ui.trDe("Öffnen"),
                        onClick = { savedOpen = true }
                    )
                    if (savedOpen) com.nuvio.tv.livetv.calendar.CalendarSavedChannelsDialog(onDismiss = { savedOpen = false })
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Dein Land"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Für „Heute im Programm“ und Kinostarts"),
                        value = countries.firstOrNull { it.first == s.calendarCountry }?.second ?: s.calendarCountry,
                        onClick = {
                            val i = countries.indexOfFirst { it.first == s.calendarCountry }
                            update { it.copy(calendarCountry = countries[(i + 1) % countries.size].first) }
                        }
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Heute im Programm: Nachrichten und Talkshows auslassen"),
                        com.nuvio.tv.core.ui.trDe("Auch Sport- und Panel-Sendungen"),
                        s.calendarSkipNewsTalk,
                        { update { it.copy(calendarSkipNewsTalk = !it.calendarSkipNewsTalk) } }
                    )
                    SettingsToggleRow(
                        "Airing Today: Include Japanese Anime",
                        "Anime that airs first in Japan is in neither the country list nor the " +
                            "streaming list, so it never appears without this",
                        s.calendarJapanAnime,
                        { update { it.copy(calendarJapanAnime = !it.calendarJapanAnime) } }
                    )
                }
            }
            item(key = "data") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Deine Serien")) {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Alle Serien erneut abfragen"),
                        subtitle = if (state.loading) com.nuvio.tv.core.ui.trDe("Wird abgefragt…") else
                            "${state.showCount} shows and movies on your Calendar · ${follows.size} bell${if (follows.size == 1) "" else "s"} rung" +
                                if (hiddenShows.isNotEmpty()) " · ${hiddenShows.size} hidden" else "",
                        onClick = {
                            calendar.refresh(force = true)
                            LiveTvNotice.show(com.nuvio.tv.core.ui.trDe("Deine Serien werden erneut abgefragt"))
                        }
                    )
                }
            }
        }
    }
}
