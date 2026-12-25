package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.livetv.record.LiveTvNotice
import com.nuvio.tv.livetv.sports.ChannelLink
import com.nuvio.tv.livetv.sports.ChannelRegions
import com.nuvio.tv.livetv.sports.League
import com.nuvio.tv.livetv.sports.SportsCatalog
import com.nuvio.tv.livetv.sports.SportsScoreDelay
import com.nuvio.tv.livetv.sports.SportsAutoplay
import com.nuvio.tv.livetv.sports.SportsAutoplayMode
import com.nuvio.tv.livetv.sports.SportsSettings
import com.nuvio.tv.livetv.sports.SportsViewModel
import com.nuvio.tv.livetv.ui.LiveDialog
import com.nuvio.tv.livetv.ui.LiveFocusRow
import com.nuvio.tv.livetv.ui.LiveText
import com.nuvio.tv.livetv.ui.MenuItem
import com.nuvio.tv.livetv.ui.focusedTextColor
import com.nuvio.tv.ui.theme.NuvioTheme
import kotlinx.coroutines.delay

private val REMIND_TIMES = listOf(0, 5, 10, 15, 30, 60)

private fun remindLabel(m: Int): String = if (m <= 0) com.nuvio.tv.core.ui.trDe("Wenn es beginnt") else "$m minutes before"

/** Sports, in Nuvio's settings (next to Live TV). */
@Composable
fun SportsSettingsContent(
    onOpenTeams: () -> Unit = {},
    initialFocusRequester: FocusRequester? = null,
    viewModel: SportsViewModel = hiltViewModel()
) {
    val s by viewModel.settings.collectAsStateWithLifecycle()
    val f by viewModel.follows.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<String?>(null) }
    fun update(t: (SportsSettings) -> SportsSettings) = viewModel.repo.updateSettings(t)
    val region = SportsCatalog.regionOf(s)
    val shownCount = SportsCatalog.all.count { SportsCatalog.shown(it, s) }
    val links = s.networkChannels.size + s.teamChannels.size + s.leagueChannels.size + s.eventChannels.size
    val fixes = links + s.blocked.size

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        SettingsDetailHeader(
            title = "Sports",
            subtitle = com.nuvio.tv.core.ui.trDe("Spielstände und Spielpläne, und welche deiner Kanäle jedes Spiel zeigen")
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            if (!s.showInSidebar) item(key = "off") {
                SettingsGroupCard {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Sports ist ausgeschaltet"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Die Sportseite, Spiel-Erinnerungen und Spielstände in der Infoleiste sind aus. Ein- und ausgeschaltet wird das unter Einstellungen → Menü & Funktionen."),
                        value = com.nuvio.tv.core.ui.trDe("Einschalten"),
                        onClick = { update { it.copy(showInSidebar = true) } }
                    )
                }
            }
            item(key = "teams") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Deine Teams")) {
                    val names = (f.teams.map { it.name } + f.pins.mapNotNull { SportsCatalog.league(it)?.name } + f.words.map { "\"$it\"" })
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Teams und Ligen, denen ich folge"),
                        subtitle = if (names.isEmpty()) com.nuvio.tv.core.ui.trDe("Noch nichts. Folge Teams und Ligen, um sie unter „Mein Sport“ zu sehen.")
                        else names.take(6).joinToString(", ") + if (names.size > 6) " and ${names.size - 6} more" else "",
                        value = if (names.isEmpty()) null else names.size.toString(),
                        leadingIcon = Icons.Default.Star,
                        onClick = onOpenTeams,
                        modifier = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Meinen Sport ordnen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Die Reihenfolge der Reihen deiner Teams und Ligen unter „Mein Sport“"),
                        leadingIcon = Icons.Default.Tune,
                        onClick = { com.nuvio.tv.livetv.sports.SportsLaunch.openArrange(); onOpenTeams() }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Deine Region"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Alle Events zeigt die Ligen deiner Region und alles, was du verfolgst"),
                        value = SportsCatalog.regionName(region) + if (s.region.isBlank()) " (this TV)" else "",
                        leadingIcon = Icons.Default.Public,
                        onClick = { dialog = "region" }
                    )
                }
            }
            item(key = "watching") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Wird geschaut")) {
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Ergebnisse ausblenden"),
                        com.nuvio.tv.core.ui.trDe("Für den Fall, dass du per Catch-up oder später schaust. Spiele zeigen, wer spielt und wann, aber nicht den Spielstand"),
                        s.hideScores,
                        { update { it.copy(hideScores = !it.hideScores) } }
                    )
                    if (!s.hideScores) {
                        SettingsActionRow(
                            title = com.nuvio.tv.core.ui.trDe("Spielstand-Verzögerung"),
                            subtitle = "IPTV runs behind the live game. Scores, game clocks, results and scoring alerts wait this long so they don't show before you see it",
                            value = SportsScoreDelay.label(s.scoreDelaySeconds),
                            leadingIcon = Icons.Default.Timer,
                            onClick = { dialog = "scoreDelay" }
                        )
                    }
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Spielstand in der Infoleiste"),
                        com.nuvio.tv.core.ui.trDe("Zeigt den Live-Spielstand in der Infoleiste von Live TV, während du ein Spiel schaust"),
                        s.scoreOnInfoBar,
                        { update { it.copy(scoreOnInfoBar = !it.scoreOnInfoBar) } }
                    )
                    if (s.scoreOnInfoBar) {
                        SettingsToggleRow(
                            "Game Card on the Info Panel",
                            "Shows the game's card in the top right corner when you press OK while watching. Off: only the small score on the info bar",
                            s.cornerCard,
                            { update { it.copy(cornerCard = !it.cornerCard) } }
                        )
                    }
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Angeheftete Spielstände"),
                        com.nuvio.tv.core.ui.trDe("Hefte bis zu 3 Live-Spiele an (in der Infoleiste oder auf der Seite eines Spiels), und ihr Spielstand bleibt oben links, während du schaust. Aus: der Anheften-Knopf wird ausgeblendet"),
                        s.pinnedScores,
                        { update { it.copy(pinnedScores = !it.pinnedScores) } }
                    )
                    SettingsToggleRow(
                        "Videofenster in Sports",
                        com.nuvio.tv.core.ui.trDe("Spiele laufen in einem Fenster auf der Sportseite, während du stöberst. Aus: Spiele öffnen im Vollbild, und die Seite nutzt die ganze Breite"),
                        s.videoWindow,
                        { update { it.copy(videoWindow = !it.videoWindow) } }
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Nur Spiele auf meinen Kanälen"),
                        com.nuvio.tv.core.ui.trDe("Zeigt nur Spiele, die ein Kanal aus deinen Live-TV-Playlists überträgt (Zuordnung über den Programmführer, nicht über Stream-Quellen). Spiele deiner verfolgten Teams erscheinen immer"),
                        s.onlyOnMyChannels,
                        { update { it.copy(onlyOnMyChannels = !it.onlyOnMyChannels) } }
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Bester Kanal zuerst"),
                        com.nuvio.tv.core.ui.trDe("Setzt 4K- und FHD-Kanäle oben in die Liste jedes Spiels, dann den Rest"),
                        s.bestChannelFirst,
                        { update { it.copy(bestChannelFirst = !it.bestChannelFirst) } }
                    )
                    SettingsActionRow(
                        title = stringResource(R.string.iptv_sports_autoplay),
                        subtitle = stringResource(R.string.iptv_sports_autoplay_hint),
                        value = stringResource(s.gameAutoplay.titleResource()),
                        onClick = { dialog = "gameAutoplay" },
                    )
                    if (s.gameAutoplay == SportsAutoplayMode.CHECK) {
                        SettingsActionRow(
                            title = stringResource(R.string.iptv_sports_autoplay_limit),
                            subtitle = stringResource(R.string.iptv_sports_autoplay_limit_hint),
                            value = s.gameAutoplayChecks.toString(),
                            onClick = { dialog = "gameAutoplayChecks" },
                        )
                    }

                }
            }
            item(key = "reminders") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Erinnerungen")) {
                    if ((f.teams.isNotEmpty() || f.leagues.isNotEmpty()) && !s.scoringAlerts) {
                        SettingsActionRow(
                            title = com.nuvio.tv.core.ui.trDe("Tor-Meldungen sind aus"),
                            subtitle = com.nuvio.tv.core.ui.trDe("Du folgst Teams oder Ligen, bekommst aber keine Karte, wenn sie ein Tor schießen."),
                            value = com.nuvio.tv.core.ui.trDe("Einschalten"),
                            leadingIcon = Icons.Default.Notifications,
                            onClick = { update { it.copy(scoringAlerts = true) } }
                        )
                    }
                    if (s.scoringAlerts && s.hideScores) {
                        SettingsActionRow(
                            title = com.nuvio.tv.core.ui.trDe("Tor-Karten sind ausgeblendet"),
                            subtitle = com.nuvio.tv.core.ui.trDe("„Ergebnisse ausblenden“ ist an, daher können keine Tor-Meldungen erscheinen."),
                            value = com.nuvio.tv.core.ui.trDe("Serie"),
                            leadingIcon = Icons.Default.Notifications,
                            onClick = { update { it.copy(hideScores = false) } }
                        )
                    }
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Erinnere mich an meine Teams"),
                        "A message before your teams play, with a button to watch. Games you set a reminder on are always reminded",
                        s.remindMyTeams,
                        { update { it.copy(remindMyTeams = !it.remindMyTeams) } }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Wie früh"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Wenn die Erinnerung erscheint"),
                        value = remindLabel(s.remindMinutes),
                        leadingIcon = Icons.Default.Notifications,
                        onClick = { dialog = "remind" }
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Automatisch zum Spiel wechseln"),
                        com.nuvio.tv.core.ui.trDe("Wenn eine Erinnerung ausgelöst wird, wechselt Nuvio eine Minute vor Beginn zum Spiel (mit 10 Sekunden zum Abbrechen). Nur solange Nuvio geöffnet ist. Die eigene Wahl eines Spiels auf seiner Seite hat Vorrang"),
                        s.autoSwitch,
                        { update { it.copy(autoSwitch = !it.autoSwitch) } }
                    )
                    SettingsToggleRow(
                        com.nuvio.tv.core.ui.trDe("Tor-Meldungen für meine Teams"),
                        "A small card in the corner when one of your teams scores, and the final score when the game ends, wherever you are in the app",
                        s.scoringAlerts,
                        { update { it.copy(scoringAlerts = !it.scoringAlerts) } }
                    )
                    SettingsToggleRow(
                        "Tap a Game Opens Its Info",
                        "Tap (OK) a game to open its info page, hold OK to watch it in the video window. Off: tap watches, hold OK opens info",
                        s.tapOpensGameInfo,
                        { update { it.copy(tapOpensGameInfo = !it.tapOpensGameInfo) } }
                    )
                }
            }
            item(key = "channels") {
                SettingsGroupCard(title = com.nuvio.tv.core.ui.trDe("Kanäle")) {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Kanäle neu suchen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Durchsucht jetzt deine Kanäle und den Programmführer nach den heutigen Spielen"),
                        leadingIcon = Icons.Default.Refresh,
                        onClick = { viewModel.repo.refreshNow(); LiveTvNotice.show(com.nuvio.tv.core.ui.trDe("Sports wird aktualisiert…")) }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Kanäle von"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Jedes Spiel listet nur die Kanäle dieser Region (oder Sprache), die anderen sind einen Klick entfernt. Auch auf der Seite jedes Spiels"),
                        value = ChannelRegions.shortName(s.channelRegion),
                        leadingIcon = Icons.Default.Public,
                        onClick = { dialog = "channelRegion" }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Bevorzugte Kanalgruppen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Kanäle in diesen Gruppen stehen oben in der Liste jedes Spiels (zum Beispiel deine britischen Sportkanäle). Ohne Auswahl kommen Kanäle deiner Region zuerst"),
                        value = if (s.preferredGroups.isEmpty()) com.nuvio.tv.core.ui.trDe("Keine") else s.preferredGroups.size.toString(),
                        leadingIcon = Icons.Default.Star,
                        onClick = { dialog = "groups" }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Deine Kanalverknüpfungen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Kanäle, die du mit „Kanal korrigieren“ für einen Sender, ein Team, eine Liga oder ein Spiel gewählt hast. Ansehen oder einen entfernen"),
                        value = if (links == 0) "None" else links.toString(),
                        leadingIcon = Icons.Default.LiveTv,
                        onClick = { dialog = "links" }
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Meine Kanal-Korrekturen vergessen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Alle Kanäle, die du mit „Kanal korrigieren“ gewählt (oder entfernt) hast, auch die für ganze Sender"),
                        value = if (fixes == 0) "None" else fixes.toString(),
                        leadingIcon = Icons.Default.Refresh,
                        enabled = fixes > 0,
                        onClick = { dialog = "clear" }
                    )
                }
            }
            item(key = "about") {
                Text(
                    text = com.nuvio.tv.core.ui.trDe("Spielstände, Spielpläne, Teamlogos und Farben stammen aus dem kostenlosen öffentlichen Feed von ESPN und den Ligadaten von FotMob über unseren Sportdatendienst. Einige Event-Termine stammen von sporting-events.org") +
                        (if (SportsCatalog.SHARED_DATA_ENABLED) ", and wrestling/boxing schedules from WWE, AEW, TNA and boxing sources" else "") +
                        ". Darts, snooker, rugby and other sports they don't cover are found in your own TV guide.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NuvioTheme.colors.TextTertiary,
                    modifier = Modifier.padding(start = NuvioTheme.spacing.lg, end = NuvioTheme.spacing.lg)
                )
            }
        }
    }

    val close: () -> Unit = { dialog = null }
    when (dialog) {
        "gameAutoplay" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.iptv_sports_autoplay),
            options = SportsAutoplayMode.entries.map { mode ->
                val description = when (mode) {
                    SportsAutoplayMode.OFF -> R.string.iptv_sports_autoplay_off_hint
                    SportsAutoplayMode.IMMEDIATE -> R.string.iptv_sports_autoplay_immediate_hint
                    SportsAutoplayMode.CHECK -> R.string.iptv_sports_autoplay_check_hint
                }
                SettingsPickerOption(mode, stringResource(mode.titleResource()), description = stringResource(description))
            },
            selectedValue = s.gameAutoplay,
            onOptionSelected = { mode -> update { it.copy(gameAutoplayChoice = mode) }; dialog = null },
            onDismiss = { dialog = null },
        )
        "gameAutoplayChecks" -> SettingsSingleChoiceDialog(
            title = stringResource(R.string.iptv_sports_autoplay_limit),
            options = SportsAutoplay.checkChoices.map { SettingsPickerOption(it, it.toString()) },
            selectedValue = s.gameAutoplayChecks,
            onOptionSelected = { count -> update { it.copy(gameAutoplayChecks = count) }; dialog = null },
            onDismiss = { dialog = null },
        )
        "region" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("Deine Region"),
            options = listOf(SettingsPickerOption("", com.nuvio.tv.core.ui.tr("Like this TV (${SportsCatalog.regionName(SportsCatalog.deviceRegion())})", "Wie dieser Fernseher (${SportsCatalog.regionName(SportsCatalog.deviceRegion())})", "Kot ta televizor (${SportsCatalog.regionName(SportsCatalog.deviceRegion())})", "Kao ovaj TV (${SportsCatalog.regionName(SportsCatalog.deviceRegion())})", "Kao ovaj TV (${SportsCatalog.regionName(SportsCatalog.deviceRegion())})"))) +
                SportsCatalog.regions.map { SettingsPickerOption(it.first, it.second) },
            selectedValue = s.region,
            onOptionSelected = { v -> update { it.copy(region = v) }; close() },
            onDismiss = close
        )
        "channelRegion" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("Kanäle von"),
            options = ChannelRegions.all.map { SettingsPickerOption(it.first, it.second) },
            selectedValue = s.channelRegion,
            onOptionSelected = { v -> update { it.copy(channelRegion = v) }; close() },
            onDismiss = close
        )
        "scoreDelay" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("Spielstand-Verzögerung"),
            options = SportsScoreDelay.CHOICES.map { SettingsPickerOption(it, SportsScoreDelay.label(it)) },
            selectedValue = s.scoreDelaySeconds,
            onOptionSelected = { v -> update { it.copy(scoreDelaySeconds = v) }; close() },
            onDismiss = close
        )
        "remind" -> SettingsSingleChoiceDialog(
            title = com.nuvio.tv.core.ui.trDe("Erinnere mich"),
            options = REMIND_TIMES.map { SettingsPickerOption(it, remindLabel(it)) },
            selectedValue = s.remindMinutes,
            onOptionSelected = { v -> update { it.copy(remindMinutes = v) }; close() },
            onDismiss = close
        )
        "groups" -> GroupsDialog(
            viewModel = viewModel,
            chosen = s.preferredGroups,
            onToggle = { g ->
                val key = g.lowercase().trim()
                update { cur -> cur.copy(preferredGroups = if (key in cur.preferredGroups) cur.preferredGroups - key else cur.preferredGroups + key) }
            },
            onDismiss = close
        )
        "leagues" -> LeaguesDialog(s, onToggle = { l -> update { cur -> SportsCatalog.toggleShown(l, cur) } }, onDismiss = close)
        "links" -> LinksDialog(s, viewModel, onForgetAll = { dialog = "clear" }, onDismiss = close)
        "clear" -> {
            val first = remember { FocusRequester() }
            LiveDialog(onDismiss = close, width = 480.dp) {
                LiveText(com.nuvio.tv.core.ui.trDe("Deine Kanal-Korrekturen vergessen?"), size = 20.sp, weight = FontWeight.Bold)
                LiveText(
                    com.nuvio.tv.core.ui.trDe("Sports sucht Kanäle wieder selbst. Deine Teams und Einstellungen bleiben."),
                    color = NuvioTheme.colors.TextSecondary, size = 13.sp, maxLines = 3
                )
                Spacer(Modifier.height(12.dp))
                MenuItem(com.nuvio.tv.core.ui.trDe("Vergessen")) { viewModel.repo.clearFixes(); close() }
                MenuItem(com.nuvio.tv.core.ui.trDe("Abbrechen"), Modifier.focusRequester(first)) { close() }
            }
            LaunchedEffect(Unit) { delay(80); runCatching { first.requestFocus() } }
        }
    }
}

@Composable
private fun LeaguesDialog(s: SportsSettings, onToggle: (League) -> Unit, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    val leagues = remember(s.region) { SportsCatalog.ordered(s) }
    LiveDialog(onDismiss = onDismiss, width = 620.dp) {
        LiveText(com.nuvio.tv.core.ui.trDe("Ligen auf der Sportseite"), size = 20.sp, weight = FontWeight.Bold)
        LiveText(
            "OK turns one on or off. Leagues you follow a team in always show.",
            color = NuvioTheme.colors.TextSecondary, size = 13.sp
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(leagues, key = { it.id }) { l ->
                val on = SportsCatalog.shown(l, s)
                LiveFocusRow(
                    modifier = (if (l == leagues.first()) Modifier.focusRequester(first) else Modifier).fillMaxWidth(),
                    onClick = { onToggle(l) }
                ) { focused ->
                    LiveText(if (on) "✓" else " ", color = focusedTextColor(focused), size = 16.sp, weight = FontWeight.Bold)
                    LiveText("${l.sport.icon}  ${l.name}", color = focusedTextColor(focused), size = 15.sp, modifier = Modifier.weight(1f))
                    LiveText(
                        if (l.guideOnly) com.nuvio.tv.core.ui.trDe("Aus deinem Programm") else l.sport.label,
                        color = if (focused) focusedTextColor(true) else NuvioTheme.colors.TextSecondary, size = 12.sp
                    )
                }
            }
        }
    }
    LaunchedEffect(Unit) { delay(80); runCatching { first.requestFocus() } }
}

/** Your channel groups (most channels first, sports-looking ones at the top); OK ticks one. */
@Composable
private fun GroupsDialog(viewModel: SportsViewModel, chosen: Set<String>, onToggle: (String) -> Unit, onDismiss: () -> Unit) {
    val first = remember { FocusRequester() }
    val groups = remember {
        viewModel.repo.channelsForPicker()
            .filter { it.group.isNotBlank() }
            .groupingBy { it.group }.eachCount()
            .entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.key.contains("sport", ignoreCase = true) }
                    .thenBy { it.key.lowercase() }
            )
            .map { it.key to it.value }
    }
    LiveDialog(onDismiss = onDismiss, width = 620.dp) {
        LiveText(com.nuvio.tv.core.ui.trDe("Bevorzugte Kanalgruppen"), size = 20.sp, weight = FontWeight.Bold)
        LiveText(
            "OK ticks a group. Its channels go to the top of each game's list, above channels from elsewhere. Channels you picked with Fix Channel still come first.",
            color = NuvioTheme.colors.TextSecondary, size = 13.sp, maxLines = 3
        )
        Spacer(Modifier.height(10.dp))
        if (groups.isEmpty()) LiveText(com.nuvio.tv.core.ui.trDe("Noch keine Kanalgruppen. Füge zuerst in Live TV eine Playlist hinzu."), color = NuvioTheme.colors.TextSecondary, size = 13.sp)
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            items(groups, key = { it.first }) { (g, n) ->
                val on = g.lowercase().trim() in chosen
                LiveFocusRow(
                    modifier = (if (g == groups.first().first) Modifier.focusRequester(first) else Modifier).fillMaxWidth(),
                    onClick = { onToggle(g) }
                ) { focused ->
                    LiveText(if (on) "✓" else " ", color = focusedTextColor(focused), size = 16.sp, weight = FontWeight.Bold)
                    LiveText(g, color = focusedTextColor(focused), size = 15.sp, modifier = Modifier.weight(1f))
                    LiveText("$n", color = if (focused) focusedTextColor(true) else NuvioTheme.colors.TextSecondary, size = 12.sp)
                }
            }
        }
    }
    LaunchedEffect(Unit) { delay(80); runCatching { first.requestFocus() } }
}

/** Your channel links, by kind; OK removes one. */
@Composable
private fun LinksDialog(s: SportsSettings, viewModel: SportsViewModel, onForgetAll: () -> Unit, onDismiss: () -> Unit) {
    val links = remember(s.networkChannels, s.teamChannels, s.leagueChannels, s.eventChannels) { viewModel.repo.channelLinks() }
    val requesters = remember(links) { links.map { FocusRequester() } }
    val forgetAll = remember { FocusRequester() }
    // Where focus goes after a removal (the row that took its place), or -1 on opening.
    var focusAt by remember { mutableStateOf(-1) }
    LiveDialog(onDismiss = onDismiss, width = 620.dp) {
        LiveText(com.nuvio.tv.core.ui.trDe("Deine Kanalverknüpfungen"), size = 20.sp, weight = FontWeight.Bold)
        LiveText(
            "OK removes a link. Its games go back to finding their channel by themselves.",
            color = NuvioTheme.colors.TextSecondary, size = 13.sp, maxLines = 2
        )
        Spacer(Modifier.height(10.dp))
        if (links.isEmpty()) LiveText(
            com.nuvio.tv.core.ui.trDe("Noch keine Verknüpfungen. Bei einem Spiel OK halten → „Kanal korrigieren“, den richtigen Kanal wählen und dann einen Sender oder ein Team wählen, um ihn weiter zu nutzen."),
            color = NuvioTheme.colors.TextSecondary, size = 13.sp, maxLines = 3
        )
        LazyColumn(Modifier.heightIn(max = 420.dp)) {
            links.forEachIndexed { i, l ->
                if (i == 0 || links[i - 1].kind != l.kind) item(key = "h:" + l.kind.name) {
                    LiveText(
                        l.kind.heading.uppercase(), color = NuvioTheme.colors.TextSecondary, size = 11.sp, weight = FontWeight.Bold,
                        modifier = Modifier.padding(top = if (i == 0) 0.dp else 10.dp, bottom = 4.dp)
                    )
                }
                item(key = l.kind.name + ":" + l.key) {
                    LiveFocusRow(
                        modifier = Modifier.focusRequester(requesters[i]).fillMaxWidth(),
                        onClick = {
                            viewModel.repo.removeLink(l)
                            LiveTvNotice.show(com.nuvio.tv.core.ui.tr("Removed: ${l.label}", "Entfernt: ${l.label}", "Odstranjeno: ${l.label}", "Uklonjeno: ${l.label}", "Uklonjeno: ${l.label}"))
                            focusAt = i
                        }
                    ) { focused ->
                        LiveText(l.label, color = focusedTextColor(focused), size = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
                        LiveText(
                            l.channelName ?: com.nuvio.tv.core.ui.trDe("Kanal ist nicht mehr in deinen Playlists"),
                            color = if (focused) focusedTextColor(true) else NuvioTheme.colors.TextSecondary, size = 12.sp, maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        MenuItem(com.nuvio.tv.core.ui.trDe("Alle Kanal-Korrekturen vergessen"), Modifier.focusRequester(forgetAll)) { onForgetAll() }
    }
    LaunchedEffect(links) {
        delay(80)
        val target = when {
            links.isEmpty() -> forgetAll
            focusAt < 0 -> requesters.first()
            else -> requesters[focusAt.coerceAtMost(links.size - 1)]
        }
        runCatching { target.requestFocus() }
    }
}

private fun SportsAutoplayMode.titleResource(): Int = when (this) {
    SportsAutoplayMode.OFF -> R.string.iptv_sports_autoplay_off
    SportsAutoplayMode.IMMEDIATE -> R.string.iptv_sports_autoplay_immediate
    SportsAutoplayMode.CHECK -> R.string.iptv_sports_autoplay_check
}
