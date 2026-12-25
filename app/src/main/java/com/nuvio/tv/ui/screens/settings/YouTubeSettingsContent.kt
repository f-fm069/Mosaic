package com.nuvio.tv.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.nuvio.tv.R
import com.nuvio.tv.youtube.OneTubeControl
import com.nuvio.tv.youtube.YouTubeContentRegion
import com.nuvio.tv.youtube.YouTubeSettings
import com.nuvio.tv.youtube.YtTab
import java.util.Locale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.youtube.YouTubeAccountViewModel

/** Settings → YouTube: sign in with a code from youtube.com/activate, or sign out. */
@Composable
internal fun YouTubeSettingsContent(
    viewModel: YouTubeAccountViewModel = hiltViewModel(),
    initialFocusRequester: FocusRequester? = null
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }

    val context = LocalContext.current
    var sponsorOn by remember { mutableStateOf(YouTubeSettings.sponsorBlockEnabled(context)) }
    var categories by remember { mutableStateOf(YouTubeSettings.sponsorCategoriesOn(context)) }
    var quality by remember { mutableStateOf(YouTubeSettings.preferredHeight(context)) }
    var volumeOffset by remember { mutableStateOf(YouTubeSettings.volumeOffsetDb(context)) }
    var hiddenTabs by remember { mutableStateOf(YouTubeSettings.hiddenTabs(context)) }
    var autoplay by remember { mutableStateOf(YouTubeSettings.autoplayNext(context)) }
    var autoSubtitles by remember { mutableStateOf(YouTubeSettings.autoSubtitles(context)) }
    var videoPreviews by remember { mutableStateOf(YouTubeSettings.videoPreviews(context)) }
    var homeStage by remember { mutableStateOf(YouTubeSettings.homeStage(context)) }
    var seekPreview by remember { mutableStateOf(YouTubeSettings.seekPreviewEnabled(context)) }
    var autoRefreshTabs by remember { mutableStateOf(YouTubeSettings.autoRefreshTabs(context)) }
    var sponsorAsk by remember { mutableStateOf(YouTubeSettings.sponsorAsk(context)) }
    var sponsorNotice by remember { mutableStateOf(YouTubeSettings.sponsorNotice(context)) }
    var deTitles by remember { mutableStateOf(YouTubeSettings.deArrowTitles(context)) }
    var tabOrder by remember { mutableStateOf(YouTubeSettings.tabOrder(context)) }
    var reordering by remember { mutableStateOf(false) }
    var rememberTab by remember { mutableStateOf(YouTubeSettings.rememberLastTab(context)) }
    var deThumbs by remember { mutableStateOf(YouTubeSettings.deArrowThumbnails(context)) }
    var hiddenWords by remember { mutableStateOf(YouTubeSettings.hiddenKeywords(context)) }
    var hiddenChannels by remember { mutableStateOf(YouTubeSettings.hiddenChannels(context)) }
    var newWord by remember { mutableStateOf("") }
    var addingWord by remember { mutableStateOf(false) }
    var hideShorts by remember { mutableStateOf(YouTubeSettings.hideShorts(context)) }
    var hideWatched by remember { mutableStateOf(YouTubeSettings.hideWatched(context)) }
    var hideUpcoming by remember { mutableStateOf(YouTubeSettings.hideUpcoming(context)) }
    var codec by remember { mutableStateOf(YouTubeSettings.codecPreference(context)) }
    var compatibility by remember { mutableStateOf(YouTubeSettings.compatibilityMode(context)) }
    var contentRegion by remember { mutableStateOf(YouTubeSettings.contentRegion(context)) }
    var showContentRegion by remember { mutableStateOf(false) }
    var posterColumns by remember { mutableStateOf(YouTubeSettings.posterColumns(context)) }
    var clockOn by remember { mutableStateOf(YouTubeSettings.showClock(context)) }
    var continueWatchingHome by remember { mutableStateOf(YouTubeSettings.continueWatchingOnHome(context)) }
    var hiddenControls by remember { mutableStateOf(YouTubeSettings.hiddenControls(context)) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
    ) {
        SettingsDetailHeader(
            title = "OneTube",
            subtitle = com.nuvio.tv.core.ui.trDe("Melde dich an, um deine Abos und deinen Verlauf im OneTube-Bereich zu sehen")
        )

        SettingsGroupCard(title = stringResource(R.string.onetube_settings_account)) {
            val first = if (initialFocusRequester != null) Modifier.focusRequester(initialFocusRequester) else Modifier
            when {
                state.code != null -> {
                    Text(
                        text = com.nuvio.tv.core.ui.tr("On your phone or computer go to ${state.url} and enter:", "Gehe auf deinem Handy oder Computer zu ${state.url} und gib ein:", "Na telefonu ali računalniku pojdite na ${state.url} in vnesite:", "Na telefonu ili računaru idi na ${state.url} i unesi:", "Na mobitelu ili računalu idi na ${state.url} i unesi:"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = NuvioTheme.colors.TextSecondary,
                        modifier = Modifier.padding(vertical = NuvioTheme.spacing.sm)
                    )
                    Text(
                        text = state.code.orEmpty(),
                        style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                        color = NuvioTheme.colors.TextPrimary,
                        modifier = Modifier.fillMaxWidth().padding(vertical = NuvioTheme.spacing.sm)
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Abbrechen"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Warte auf deine Bestätigung auf dem anderen Gerät"),
                        onClick = viewModel::cancelSignIn,
                        modifier = first
                    )
                }
                state.signedIn -> {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Angemeldet"),
                        subtitle = state.accountName ?: com.nuvio.tv.core.ui.trDe("Dein OneTube-Konto ist verbunden"),
                        onClick = {},
                        enabled = false
                    )
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Abmelden"),
                        subtitle = com.nuvio.tv.core.ui.trDe("Entfernt das Konto von diesem Gerät"),
                        onClick = viewModel::signOut,
                        leadingIcon = Icons.Default.Logout,
                        modifier = first
                    )
                }
                else -> {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.trDe("Anmelden"),
                        subtitle = state.error ?: com.nuvio.tv.core.ui.trDe("Code holen, der auf youtube.com/activate eingegeben wird"),
                        onClick = viewModel::startSignIn,
                        leadingIcon = Icons.Default.Login,
                        modifier = first
                    )
                }
            }
        }

        SettingsGroupCard(title = stringResource(R.string.onetube_settings_header)) {
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Uhr"),
                subtitle = com.nuvio.tv.core.ui.trDe("Uhrzeit in der OneTube-Kopfzeile anzeigen"),
                checked = clockOn,
                onToggle = {
                    clockOn = !clockOn
                    YouTubeSettings.setShowClock(context, clockOn)
                }
            )
            SettingsToggleRow(
                title = stringResource(R.string.youtube_settings_continue_watching_on_home),
                subtitle = stringResource(R.string.youtube_settings_continue_watching_on_home_desc),
                checked = continueWatchingHome,
                onToggle = {
                    continueWatchingHome = !continueWatchingHome
                    YouTubeSettings.setContinueWatchingOnHome(context, continueWatchingHome)
                }
            )
        }

        SettingsGroupCard(title = "OneTube player buttons") {
            OneTubeControl.values().forEach { control ->
                val shown = control !in hiddenControls
                SettingsToggleRow(
                    title = control.label,
                    subtitle = "Show this button on the OneTube player's control bar",
                    checked = shown,
                    onToggle = {
                        YouTubeSettings.setControlShown(context, control, shown = !shown)
                        hiddenControls = YouTubeSettings.hiddenControls(context)
                    }
                )
            }
        }

        SettingsGroupCard(title = stringResource(R.string.onetube_settings_playback)) {
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Vorschau oben auf der Startseite"),
                subtitle = com.nuvio.tv.core.ui.trDe("Details und Vorschau des ausgewählten Videos oben auf der Startseite halten. Aus: nur die Reihen."),
                checked = homeStage,
                onToggle = {
                    homeStage = !homeStage
                    YouTubeSettings.setHomeStage(context, homeStage)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Vorschaubilder mit Ton"),
                subtitle = com.nuvio.tv.core.ui.trDe("Vorschau abspielen, wenn du bei einem OneTube-Video pausierst"),
                checked = videoPreviews,
                onToggle = {
                    videoPreviews = !videoPreviews
                    YouTubeSettings.setVideoPreviews(context, videoPreviews)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.tr("Seek bar preview", "Vorschau beim Spulen"),
                subtitle = com.nuvio.tv.core.ui.tr("Show a thumbnail above the seek bar while scrubbing a OneTube video", "Beim Spulen in OneTube-Videos ein Vorschaubild über der Zeitleiste zeigen"),
                checked = seekPreview,
                onToggle = {
                    seekPreview = !seekPreview
                    YouTubeSettings.setSeekPreviewEnabled(context, seekPreview)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.tr("Auto-refresh tabs", "Reiter automatisch aktualisieren"),
                subtitle = com.nuvio.tv.core.ui.tr("Reload a tab's feed after an hour. Turn off to keep what's loaded until you refresh it yourself", "Inhalte eines Reiters nach einer Stunde neu laden. Aus: Geladenes bleibt, bis du selbst aktualisierst"),
                checked = autoRefreshTabs,
                onToggle = {
                    autoRefreshTabs = !autoRefreshTabs
                    YouTubeSettings.setAutoRefreshTabs(context, autoRefreshTabs)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Untertitel automatisch auswählen"),
                subtitle = com.nuvio.tv.core.ui.trDe("OneTube-Videos mit deinen bevorzugten Untertiteln starten, wenn verfügbar"),
                checked = autoSubtitles,
                onToggle = {
                    autoSubtitles = !autoSubtitles
                    YouTubeSettings.setAutoSubtitles(context, autoSubtitles)
                }
            )
            SettingsActionRow(
                title = "Inhaltsregion",
                subtitle = com.nuvio.tv.core.ui.trDe("Das Land, dessen Videos in „Nachrichten“ und „Live“ erscheinen. Automatisch folgt diesem Gerät."),
                value = contentRegionLabel(contentRegion),
                onClick = { showContentRegion = true }
            )
            SettingsActionRow(
                title = com.nuvio.tv.core.ui.trDe("Poster pro Reihe"),
                subtitle = com.nuvio.tv.core.ui.trDe("Wie viele Videos in OneTube-Reihen und -Rastern nebeneinander passen"),
                value = "$posterColumns",
                onClick = {
                    posterColumns = if (posterColumns >= 5) 3 else posterColumns + 1
                    YouTubeSettings.setPosterColumns(context, posterColumns)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Nächstes Video automatisch abspielen"),
                subtitle = com.nuvio.tv.core.ui.trDe("Wenn ein Video endet, ein ähnliches Video oder das nächste der Liste abspielen"),
                checked = autoplay,
                onToggle = {
                    autoplay = !autoplay
                    YouTubeSettings.setAutoplayNext(context, autoplay)
                }
            )
            SettingsActionRow(
                title = com.nuvio.tv.core.ui.trDe("Gerätekompatibilität"),
                subtitle = YouTubeSettings.compatibilityDescription(context, compatibility),
                value = YouTubeSettings.compatibilityLabel(context, compatibility),
                onClick = {
                    val next = when (compatibility) {
                        "auto" -> "on"
                        "on" -> "off"
                        else -> "auto"
                    }
                    YouTubeSettings.setCompatibilityMode(context, next)
                    compatibility = next
                }
            )
            SettingsActionRow(
                title = "Videoformat",
                subtitle = if (YouTubeSettings.compatibilityActive(context))
                    com.nuvio.tv.core.ui.trDe("Auto nutzt auf diesem Gerät H.264 für flüssigere Wiedergabe. Wähle H.264, wenn das Video ruckelt.")
                else com.nuvio.tv.core.ui.trDe("Auto bevorzugt VP9, dann H.264 und nimmt AV1 zuletzt. Wähle H.264, wenn das Video ruckelt."),
                value = YouTubeSettings.codecLabel(codec),
                onClick = {
                    val before = compatibility
                    val choices = YouTubeSettings.codecChoices
                    codec = choices[(choices.indexOf(codec).coerceAtLeast(0) + 1) % choices.size]
                    YouTubeSettings.setCodecPreference(context, codec)
                    YouTubeSettings.onUserSelectedCodec(context, codec)
                    compatibility = YouTubeSettings.compatibilityMode(context)
                    if (before != "off" && compatibility == "off") {
                        Toast.makeText(
                            context,
                            com.nuvio.tv.core.ui.trDe("Kompatibilitätsmodus aus für volle Codec-Qualität"),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            )
            SettingsActionRow(
                title = com.nuvio.tv.core.ui.trDe("Standardqualität"),
                subtitle = if (quality <= 0 && YouTubeSettings.compatibilityActive(context))
                    com.nuvio.tv.core.ui.tr("Auto currently starts at ${YouTubeSettings.compatibilityMaxHeight(context)}p on this device. You can still change it in the player.", "Auto startet auf diesem Gerät derzeit mit ${YouTubeSettings.compatibilityMaxHeight(context)}p. Du kannst es weiterhin im Player ändern.", "Samodejno se na tej napravi trenutno začne pri ${YouTubeSettings.compatibilityMaxHeight(context)}p. V predvajalniku jo lahko še vedno spremenite.", "Auto na ovom uređaju trenutno počinje na ${YouTubeSettings.compatibilityMaxHeight(context)}p. I dalje ga možeš promijeniti u playeru.", "Auto na ovom uređaju trenutačno počinje na ${YouTubeSettings.compatibilityMaxHeight(context)}p. I dalje ga možeš promijeniti u playeru.")
                else com.nuvio.tv.core.ui.trDe("Die Videogröße, mit der gestartet wird. Du kannst sie weiterhin im Player ändern."),
                value = YouTubeSettings.qualityLabel(quality),
                onClick = {
                    val before = compatibility
                    val choices = YouTubeSettings.qualityCycle(context)
                    quality = choices[(choices.indexOf(quality).coerceAtLeast(0) + 1) % choices.size]
                    YouTubeSettings.setPreferredHeight(context, quality)
                    YouTubeSettings.onUserSelectedQuality(context, quality)
                    compatibility = YouTubeSettings.compatibilityMode(context)
                    when {
                        before != "off" && compatibility == "off" ->
                            Toast.makeText(
                                context,
                                com.nuvio.tv.core.ui.trDe("Kompatibilitätsmodus aus für höhere Qualität"),
                                Toast.LENGTH_SHORT,
                            ).show()
                        before == "off" && compatibility == "auto" && quality <= 0 ->
                            Toast.makeText(
                                context,
                                com.nuvio.tv.core.ui.trDe("Kompatibilitätsmodus wieder auf Automatisch"),
                                Toast.LENGTH_SHORT,
                            ).show()
                    }
                }
            )
            SettingsActionRow(
                title = com.nuvio.tv.core.ui.trDe("Lautstärke-Anpassung"),
                subtitle = com.nuvio.tv.core.ui.trDe("Macht OneTube leiser oder lauter als die anderen Bereiche. Negativ ist leiser."),
                value = YouTubeSettings.volumeOffsetLabel(volumeOffset),
                onClick = {
                    val choices = YouTubeSettings.volumeOffsetChoices
                    volumeOffset = choices[(choices.indexOf(volumeOffset).coerceAtLeast(0) + 1) % choices.size]
                    YouTubeSettings.setVolumeOffsetDb(context, volumeOffset)
                }
            )
        }

        SettingsGroupCard(
            title = "DeArrow",
            subtitle = com.nuvio.tv.core.ui.trDe("Von der Community geschriebene Titel und Vorschaubilder statt Clickbait. Wirkt beim nächsten Laden einer Seite.")
        ) {
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Bessere Titel"),
                subtitle = com.nuvio.tv.core.ui.trDe("Schlichte Titel, wo die Community einen geschrieben hat"),
                checked = deTitles,
                onToggle = {
                    deTitles = !deTitles
                    YouTubeSettings.setDeArrowTitles(context, deTitles)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Bessere Vorschaubilder"),
                subtitle = com.nuvio.tv.core.ui.trDe("Vorschaubilder aus dem Video selbst"),
                checked = deThumbs,
                onToggle = {
                    deThumbs = !deThumbs
                    YouTubeSettings.setDeArrowThumbnails(context, deThumbs)
                }
            )
        }

        SettingsGroupCard(
            title = stringResource(R.string.onetube_settings_feeds),
            subtitle = com.nuvio.tv.core.ui.trDe("Dinge von der OneTube-Seite ausblenden. Der Verlauf zeigt immer alles, was du gesehen hast.")
        ) {
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Shorts ausblenden"),
                subtitle = com.nuvio.tv.core.ui.trDe("Kurze Hochformat-Videos"),
                checked = hideShorts,
                onToggle = {
                    hideShorts = !hideShorts
                    YouTubeSettings.setHideShorts(context, hideShorts)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Gesehene Videos ausblenden"),
                subtitle = com.nuvio.tv.core.ui.trDe("Videos, die du größtenteils gesehen hast, auf diesem Gerät oder in deinem Konto"),
                checked = hideWatched,
                onToggle = {
                    hideWatched = !hideWatched
                    YouTubeSettings.setHideWatched(context, hideWatched)
                }
            )
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Kommende Videos ausblenden"),
                subtitle = com.nuvio.tv.core.ui.trDe("Premieren und Streams, die noch nicht begonnen haben und noch nicht abgespielt werden können"),
                checked = hideUpcoming,
                onToggle = {
                    hideUpcoming = !hideUpcoming
                    YouTubeSettings.setHideUpcoming(context, hideUpcoming)
                }
            )
        }

        SettingsGroupCard(
            title = com.nuvio.tv.core.ui.trDe("Ausgeblendete Wörter und Kanäle"),
            subtitle = com.nuvio.tv.core.ui.trDe("Videos mit diesen Wörtern im Titel oder Kanalnamen und diese Kanäle bleiben von der OneTube-Seite fern")
        ) {
            // The keyboard only opens once you choose to type, not when you scroll past the field.
            if (!addingWord) {
                SettingsActionRow(
                    title = com.nuvio.tv.core.ui.trDe("Wort oder Ausdruck hinzufügen"),
                    subtitle = com.nuvio.tv.core.ui.trDe("OK drücken, um eines einzugeben"),
                    onClick = { addingWord = true }
                )
            } else {
                val wordFocus = remember { FocusRequester() }
                val keyboard = LocalSoftwareKeyboardController.current
                LaunchedEffect(Unit) {
                    runCatching { wordFocus.requestFocus() }
                    keyboard?.show()
                }
                // Back puts the box away without adding anything.
                BackHandler {
                    newWord = ""
                    addingWord = false
                }
                OutlinedTextField(
                    value = newWord,
                    onValueChange = { newWord = it },
                    singleLine = true,
                    label = { Text(com.nuvio.tv.core.ui.trDe("Gib ein Wort oder einen Ausdruck ein und drücke dann Fertig")) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        YouTubeSettings.addHiddenKeyword(context, newWord)
                        hiddenWords = YouTubeSettings.hiddenKeywords(context)
                        newWord = ""
                        addingWord = false
                        keyboard?.hide()
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = Color.Gray,
                        focusedLabelColor = Color.White,
                        unfocusedLabelColor = Color.Gray
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = NuvioTheme.spacing.xs).focusRequester(wordFocus)
                )
            }
            hiddenWords.forEach { word ->
                SettingsActionRow(
                    title = word,
                    subtitle = com.nuvio.tv.core.ui.trDe("OK drücken, um dieses Wort nicht mehr auszublenden"),
                    onClick = {
                        YouTubeSettings.removeHiddenKeyword(context, word)
                        hiddenWords = YouTubeSettings.hiddenKeywords(context)
                    }
                )
            }
            hiddenChannels.forEach { (id, name) ->
                SettingsActionRow(
                    title = name,
                    subtitle = com.nuvio.tv.core.ui.trDe("Ausgeblendeter Kanal. Zum erneuten Anzeigen OK drücken"),
                    onClick = {
                        YouTubeSettings.unhideChannel(context, id)
                        hiddenChannels = YouTubeSettings.hiddenChannels(context)
                    }
                )
            }
            if (hiddenWords.isEmpty() && hiddenChannels.isEmpty()) {
                Text(
                    text = com.nuvio.tv.core.ui.trDe("Noch nichts ausgeblendet. Blende einen Kanal im OneTube-Bereich des Players aus."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NuvioTheme.colors.TextSecondary,
                    modifier = Modifier.padding(vertical = NuvioTheme.spacing.sm)
                )
            }
        }

        SettingsGroupCard(
            title = stringResource(R.string.onetube_settings_tabs),
            subtitle = com.nuvio.tv.core.ui.trDe("Wähle, welche Tabs oben auf der OneTube-Seite angezeigt werden")
        ) {
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Auf dem zuletzt genutzten Tab öffnen"),
                subtitle = com.nuvio.tv.core.ui.trDe("Aus: die Seite öffnet immer auf dem ersten Tab"),
                checked = rememberTab,
                onToggle = {
                    rememberTab = !rememberTab
                    YouTubeSettings.setRememberLastTab(context, rememberTab)
                }
            )
            SettingsActionRow(
                title = com.nuvio.tv.core.ui.trDe("Reihenfolge ändern"),
                subtitle = com.nuvio.tv.core.ui.trDe("Wähle einen Tab und verschiebe ihn nach oben oder unten"),
                onClick = { reordering = true }
            )
            if (reordering) {
                TabOrderEditor(
                    order = tabOrder,
                    hidden = hiddenTabs,
                    onChange = {
                        tabOrder = it
                        YouTubeSettings.setTabOrder(context, it)
                    },
                    onDone = { reordering = false }
                )
            }
            // The switches show in your order, except while you're moving tabs around.
            tabOrder.filter { !reordering }.forEach { tab ->
                val shown = tab.name !in hiddenTabs
                val onlyOneLeft = shown && YtTab.entries.count { it.name !in hiddenTabs } <= 1
                SettingsToggleRow(
                    title = stringResource(tab.titleRes),
                    subtitle = when {
                        onlyOneLeft -> com.nuvio.tv.core.ui.trDe("Mindestens ein Tab muss aktiv bleiben")
                        tab.needsSignIn -> com.nuvio.tv.core.ui.trDe("Benötigt ein angemeldetes Konto")
                        else -> null
                    },
                    checked = shown,
                    enabled = !onlyOneLeft,
                    onToggle = {
                        YouTubeSettings.setTabVisible(context, tab, !shown)
                        hiddenTabs = YouTubeSettings.hiddenTabs(context)
                    }
                )
            }
        }

        SettingsGroupCard(
            title = stringResource(R.string.onetube_settings_sponsorblock),
            subtitle = com.nuvio.tv.core.ui.trDe("Überspringt Teile von Videos, die Zuschauer markiert haben, etwa Werbeeinblendungen")
        ) {
            SettingsToggleRow(
                title = com.nuvio.tv.core.ui.trDe("Markierte Segmente überspringen"),
                subtitle = com.nuvio.tv.core.ui.trDe("Springt darüber hinweg und zeigt, was übersprungen wurde"),
                checked = sponsorOn,
                onToggle = {
                    sponsorOn = !sponsorOn
                    YouTubeSettings.setSponsorBlockEnabled(context, sponsorOn)
                }
            )
            if (sponsorOn) {
                SettingsToggleRow(
                    title = com.nuvio.tv.core.ui.trDe("Vor dem Überspringen fragen"),
                    subtitle = com.nuvio.tv.core.ui.trDe("Zeigt eine Karte, wenn ein markierter Abschnitt beginnt; mit OK überspringen"),
                    checked = sponsorAsk,
                    onToggle = {
                        sponsorAsk = !sponsorAsk
                        YouTubeSettings.setSponsorAsk(context, sponsorAsk)
                    }
                )
                SettingsToggleRow(
                    title = com.nuvio.tv.core.ui.trDe("Hinweis beim Überspringen anzeigen"),
                    subtitle = "A short message such as \"Skipped: Sponsor\"",
                    checked = sponsorNotice,
                    onToggle = {
                        sponsorNotice = !sponsorNotice
                        YouTubeSettings.setSponsorNotice(context, sponsorNotice)
                    }
                )
            }
            if (sponsorOn) {
                YouTubeSettings.sponsorCategories.forEach { (key, label) ->
                    SettingsToggleRow(
                        title = label,
                        subtitle = null,
                        checked = key in categories,
                        onToggle = {
                            val on = key !in categories
                            YouTubeSettings.setSponsorCategory(context, key, on)
                            categories = YouTubeSettings.sponsorCategoriesOn(context)
                        }
                    )
                }
            }
        }
    }

    if (showContentRegion) {
        SettingsSingleChoiceDialog(
            title = "Inhaltsregion",
            subtitle = com.nuvio.tv.core.ui.trDe("Videos welches Landes in „Nachrichten“ und „Live“ erscheinen"),
            options = contentRegionChoices(),
            selectedValue = contentRegion,
            onOptionSelected = { region ->
                contentRegion = region
                YouTubeSettings.setContentRegion(context, region)
                YouTubeContentRegion.apply(context)
                showContentRegion = false
            },
            onDismiss = { showContentRegion = false }
        )
    }
}

private fun contentRegionChoices(): List<SettingsPickerOption<String>> =
    (listOf(SettingsPickerOption("", com.nuvio.tv.core.ui.trDe("Automatisch (Gerät)"))) +
        Locale.getISOCountries()
            .map { code ->
                SettingsPickerOption(code, runCatching {
                    Locale.Builder().setRegion(code).build().getDisplayCountry(Locale.getDefault())
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: code)
            })
        .sortedBy { it.title }

private fun contentRegionLabel(region: String): String =
    if (region.isBlank()) com.nuvio.tv.core.ui.trDe("Automatisch")
    else runCatching {
        Locale.Builder().setRegion(region).build().getDisplayCountry(Locale.getDefault())
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: region
