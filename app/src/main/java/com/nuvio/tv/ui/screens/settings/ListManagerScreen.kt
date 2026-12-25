package com.nuvio.tv.ui.screens.settings

import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.IndeterminateCheckBox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Text
import com.nuvio.tv.livetv.data.LiveTvChannelStore
import com.nuvio.tv.livetv.data.LiveTvPreferences
import com.nuvio.tv.livetv.data.LiveTvPreferences.ListArea
import com.nuvio.tv.livetv.model.ChannelGroup
import com.nuvio.tv.livetv.ondemand.OnDemandRepository
import com.nuvio.tv.livetv.ondemand.VodCategory
import com.nuvio.tv.livetv.ondemand.VodKind
import com.nuvio.tv.livetv.ui.buildUi
import com.nuvio.tv.ui.screens.collection.NuvioTextField
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Mosaic: one list as the provider sends it. [id] is the guide's group id (TV) or the category
 * uid (Movies, Series); [name] is never changed; [group] is just how the name starts.
 */
data class ManagedList(
    val id: String,
    val name: String,
    val count: Int,
    val shown: Boolean,
    val group: String
)

/**
 * How a list name starts, written exactly as it is: the text before "|", else before " - ",
 * else the first word. Nothing is translated or guessed ("AG" stays "AG").
 */
internal fun listGroupOf(name: String): String {
    val t = name.trim()
    val bar = t.indexOf('|')
    if (bar in 1..8) return t.substring(0, bar).trim()
    val dash = t.indexOf(" - ")
    if (dash in 1..8) return t.substring(0, dash).trim()
    return t.split(' ', limit = 2).first().ifBlank { t }
}

@HiltViewModel
class ListManagerViewModel @Inject constructor(
    private val prefs: LiveTvPreferences,
    channelStore: LiveTvChannelStore,
    private val onDemand: OnDemandRepository
) : ViewModel() {

    private val vodCats = MutableStateFlow<Map<VodKind, List<VodCategory>>>(emptyMap())

    init {
        viewModelScope.launch {
            onDemand.version.collect {
                vodCats.value = mapOf(
                    VodKind.MOVIE to onDemand.categories(VodKind.MOVIE),
                    VodKind.SERIES to onDemand.categories(VodKind.SERIES)
                )
            }
        }
    }

    /** TV: the guide's own groups in the guide's own order, hidden ones included, names as sent. */
    val live: StateFlow<List<ManagedList>> = combine(channelStore.displayChannels, prefs.userState, prefs.settings) { channels, user, s ->
        val hidden = user.hiddenGroups
        val open = user.copy(hiddenGroups = emptySet(), groupTagFilters = emptySet(), groupNames = emptyMap())
        buildUi(channels, open, s, null, "", true).groups
            .filter { !it.special && !it.id.startsWith(ChannelGroup.CUSTOM_PREFIX) }
            .map { g ->
                val isHidden = g.id in hidden || g.title in hidden || g.id.substringAfter("::") in hidden
                ManagedList(g.id, g.title, g.count, !isHidden, listGroupOf(g.title))
            }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun vodFlow(kind: VodKind): StateFlow<List<ManagedList>> = combine(vodCats, prefs.userState) { cats, user ->
        val list = cats[kind].orEmpty()
        val orderIndex = HashMap<String, Int>()
        user.vodGroupOrder.forEachIndexed { i, uid -> orderIndex.putIfAbsent(uid, i) }
        list.withIndex()
            .sortedWith(compareBy({ orderIndex[it.value.uid] ?: Int.MAX_VALUE }, { it.index }))
            .map { iv ->
                val c = iv.value
                ManagedList(c.uid, c.name, c.count, c.uid !in user.vodHiddenCategories, listGroupOf(c.name))
            }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val movies: StateFlow<List<ManagedList>> = vodFlow(VodKind.MOVIE)
    val series: StateFlow<List<ManagedList>> = vodFlow(VodKind.SERIES)

    fun listsOf(area: ListArea): StateFlow<List<ManagedList>> = when (area) {
        ListArea.LIVE -> live
        ListArea.MOVIES -> movies
        ListArea.SERIES -> series
    }

    fun autoNew(area: ListArea): Flow<Boolean> = prefs.autoShowNew(area)

    fun setAutoNew(area: ListArea, on: Boolean) {
        viewModelScope.launch { prefs.setAutoShowNew(area, on) }
    }

    /** Shows [show] and hides [hide]; on TV the older ways a hidden group was written are cleared too. */
    fun apply(area: ListArea, show: List<ManagedList>, hide: List<ManagedList>) {
        if (show.isEmpty() && hide.isEmpty()) return
        viewModelScope.launch {
            val showIds = show.mapTo(HashSet()) { it.id }
            val hideIds = hide.mapTo(HashSet()) { it.id }
            if (area == ListArea.LIVE) {
                val showAll = HashSet<String>(showIds)
                show.forEach { showAll += it.name; showAll += it.id.substringAfter("::") }
                prefs.updateHiddenGroups(show = showAll, hide = hideIds)
            } else {
                prefs.updateVodHiddenCategories(show = showIds, hide = hideIds)
            }
        }
    }

    /**
     * Moves [id] one place up ([delta] -1) or down (+1) past its neighbour in [visible] (what's on
     * screen), within the whole order [all] of the page.
     */
    fun move(area: ListArea, all: List<ManagedList>, visible: List<ManagedList>, id: String, delta: Int) {
        val vi = visible.indexOfFirst { it.id == id }
        val ni = vi + delta
        if (vi < 0 || ni !in visible.indices) return
        val neighbour = visible[ni].id
        val ids = all.map { it.id }.toMutableList()
        ids.remove(id)
        val n = ids.indexOf(neighbour)
        if (n < 0) return
        ids.add(if (delta < 0) n else n + 1, id)
        when (area) {
            ListArea.LIVE -> prefs.saveGroupOrder(ids)
            ListArea.MOVIES -> viewModelScope.launch { prefs.saveVodListOrder(VodKind.MOVIE.key + ":", ids) }
            ListArea.SERIES -> viewModelScope.launch { prefs.saveVodListOrder(VodKind.SERIES.key + ":", ids) }
        }
    }

    /** Back to the provider's order for this page. */
    fun resetOrder(area: ListArea) {
        viewModelScope.launch {
            when (area) {
                ListArea.LIVE -> prefs.resetLiveListOrder()
                ListArea.MOVIES -> prefs.resetVodListOrder(VodKind.MOVIE.key + ":")
                ListArea.SERIES -> prefs.resetVodListOrder(VodKind.SERIES.key + ":")
            }
        }
    }
}

/**
 * Mosaic: opens "Listen verwalten" on a tab (0 TV, 1 Filme, 2 Serien) from elsewhere, e.g. the
 * hint shown while no list is on. Set right before navigating to Settings; used once.
 */
object ListManagerLaunch {
    @Volatile var pendingTab: Int? = null
        private set

    fun open(tab: Int) {
        pendingTab = tab
        SettingsLaunch.pendingCategory = SettingsCategory.LISTS
    }

    internal fun take(): Int? = pendingTab.also { pendingTab = null }
}

private const val KEY_MINE = "\u0000mine"
private const val KEY_ALL = "\u0000all"
private const val KEY_OTHER = "\u0000other"

/** Mosaic: Settings → Listen verwalten. The one place where lists are shown, hidden and ordered. */
@Composable
internal fun ListManagerContent(
    initialFocusRequester: FocusRequester? = null,
    viewModel: ListManagerViewModel = hiltViewModel()
) {
    var tab by rememberSaveable { mutableStateOf(ListManagerLaunch.take() ?: 0) }
    val area = ListArea.entries[tab.coerceIn(0, ListArea.entries.lastIndex)]
    val all by viewModel.listsOf(area).collectAsStateWithLifecycle()
    val autoNew by remember(area) { viewModel.autoNew(area) }.collectAsStateWithLifecycle(initialValue = false)
    var selected by remember(area) { mutableStateOf(KEY_ALL) }
    var query by remember(area) { mutableStateOf("") }
    val unit = if (area == ListArea.LIVE) com.nuvio.tv.core.ui.tr("channels", "Sender") else com.nuvio.tv.core.ui.tr("titles", "Titel")

    // Groups by how the names start; a start with only one list goes to "Sonstige".
    val groupCounts = remember(all) { all.groupingBy { it.group }.eachCount() }
    val single = remember(groupCounts) { groupCounts.filterValues { it < 2 }.keys }
    val groups = remember(all, groupCounts) {
        val withShown = all.filter { it.shown }.mapTo(HashSet()) { it.group }
        groupCounts.keys.filter { it !in single }
            .sortedWith(compareBy<String>({ if (it in withShown) 0 else 1 }, { it.lowercase() }))
    }
    val q = query.trim()
    val visible = remember(all, selected, q, single) {
        when {
            q.isNotEmpty() -> all.filter { it.name.contains(q, ignoreCase = true) }
            selected == KEY_MINE -> all.filter { it.shown }
            selected == KEY_ALL -> all
            selected == KEY_OTHER -> all.filter { it.group in single }
            else -> all.filter { it.group == selected }
        }
    }
    // 0.29.1: where focus goes after switching or moving a list (it used to jump up to the tabs).
    var refocus by remember(area) { mutableStateOf<ListRefocus?>(null) }
    val toggleReqs = remember(area) { HashMap<String, FocusRequester>() }
    val upReqs = remember(area) { HashMap<String, FocusRequester>() }
    val downReqs = remember(area) { HashMap<String, FocusRequester>() }
    androidx.compose.runtime.LaunchedEffect(visible) {
        val r = refocus ?: return@LaunchedEffect
        val requester = when (r) {
            is ListRefocus.Toggle -> {
                val target = r.nextId?.takeIf { id -> visible.any { it.id == id } }
                    ?: visible.getOrNull(r.index.coerceAtMost(visible.lastIndex))?.id
                target?.let { requesterOf(toggleReqs, it) }
            }
            is ListRefocus.Move -> requesterOf(if (r.up) upReqs else downReqs, r.id)
        }
        refocus = null
        if (requester == null) return@LaunchedEffect
        // The rows may need a frame or two to be laid out after the list changed.
        repeat(4) {
            androidx.compose.runtime.withFrameNanos { }
            if (runCatching { requester.requestFocus() }.isSuccess) return@LaunchedEffect
        }
    }
    val shownCount = all.count { it.shown }
    val selectedLabel = when {
        q.isNotEmpty() -> null
        selected == KEY_MINE || selected == KEY_ALL -> null
        selected == KEY_OTHER -> com.nuvio.tv.core.ui.tr("Other", "Sonstige")
        else -> selected
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
    ) {
        SettingsDetailHeader(
            title = com.nuvio.tv.core.ui.tr("Manage lists", "Listen verwalten"),
            subtitle = com.nuvio.tv.core.ui.tr("$shownCount of ${all.size} on · names exactly as your provider sends them", "$shownCount von ${all.size} an · Namen genau wie vom Anbieter", "vklopljenih $shownCount od ${all.size} · imena točno tako, kot jih pošilja ponudnik", "uključeno $shownCount od ${all.size} · nazivi tačno kako ih šalje pružalac", "uključeno $shownCount od ${all.size} · nazivi točno kako ih šalje pružatelj")
        )
        // The tabs and the search in one row, so more lists fit below.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            SettingsTabRow(
                labels = listOf("TV", com.nuvio.tv.core.ui.tr("Movies", "Filme"), com.nuvio.tv.core.ui.tr("Series", "Serien")),
                selected = tab,
                first = initialFocusRequester,
                // Mosaic 0.29: as wide as the column below, so the search starts where the lists do.
                modifier = Modifier.width(210.dp),
                onSelect = { tab = it }
            )
            NuvioTextField(
                value = query,
                onValueChange = { query = it; if (it.isNotBlank()) selected = KEY_ALL },
                modifier = Modifier.weight(1f),
                placeholder = com.nuvio.tv.core.ui.tr("Search, e.g. netflix", "Suchen, z. B. netflix")
            )
        }
        if (all.isNotEmpty() && q.isEmpty() && (shownCount == all.size || shownCount == 0)) {
            Text(
                text = if (shownCount == 0) {
                    com.nuvio.tv.core.ui.tr("All lists are off. Switch on the ones you want to see.", "Alle Listen sind aus. Schalte die ein, die du sehen möchtest.")
                } else {
                    com.nuvio.tv.core.ui.tr("Tip: pick your language on the left and press “Only … on”.", "Tipp: Wähle links deine Sprache und drücke „Nur … anzeigen“.")
                },
                fontSize = 13.sp,
                color = NuvioTheme.colors.TextSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
        ) {
            // ---------------------------------------------------------------- left: how names start
            LazyColumn(
                modifier = Modifier.width(210.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = KEY_MINE) {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.tr("My lists", "Meine Listen"),
                        subtitle = null,
                        value = "$shownCount",
                        onClick = { selected = KEY_MINE; query = "" },
                        onFocused = { if (q.isEmpty()) selected = KEY_MINE }
                    )
                }
                item(key = KEY_ALL) {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.tr("All", "Alle"),
                        subtitle = null,
                        value = "${all.size}",
                        onClick = { selected = KEY_ALL; query = "" },
                        onFocused = { if (q.isEmpty()) selected = KEY_ALL }
                    )
                }
                items(groups, key = { "g:$it" }) { g ->
                    // Mosaic 0.29: OK on a group switches all its lists on (✓) or, when they are
                    // all on, off again; "–" shows a group that is only partly on.
                    val inGroup = all.filter { it.group == g }
                    val on = inGroup.count { it.shown }
                    val mark = when {
                        inGroup.isNotEmpty() && on == inGroup.size -> "✓  "
                        on > 0 -> "–  "
                        else -> ""
                    }
                    SettingsActionRow(
                        title = g,
                        subtitle = null,
                        value = "${groupCounts[g] ?: 0}",
                        // Mosaic 0.29: a green box: ticked when all of the group is on, a dash when part of it is.
                        titleTrailingIcon = when (mark) {
                            "✓  " -> androidx.compose.material.icons.Icons.Filled.CheckBox
                            "–  " -> androidx.compose.material.icons.Icons.Filled.IndeterminateCheckBox
                            else -> null
                        },
                        titleTrailingIconTint = androidx.compose.ui.graphics.Color(0xFF34C759),
                        onClick = {
                            selected = g
                            query = ""
                            if (on == inGroup.size) {
                                viewModel.apply(area, show = emptyList(), hide = inGroup)
                            } else {
                                viewModel.apply(area, show = inGroup.filter { !it.shown }, hide = emptyList())
                            }
                        },
                        onFocused = { if (q.isEmpty()) selected = g }
                    )
                }
                if (single.isNotEmpty()) item(key = KEY_OTHER) {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.tr("Other", "Sonstige"),
                        subtitle = null,
                        value = "${all.count { it.group in single }}",
                        onClick = { selected = KEY_OTHER; query = "" },
                        onFocused = { if (q.isEmpty()) selected = KEY_OTHER }
                    )
                }
            }

            // ---------------------------------------------------------------- right: the lists
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                item(key = "actions") {
                    // Mosaic 0.29: "All on" / "All off" share the search field's width half and half.
                    Column(verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)) {
                        if (selectedLabel != null) {
                            SettingsDialogActionButton(
                                text = com.nuvio.tv.core.ui.tr("Only $selectedLabel on", "Nur $selectedLabel anzeigen", "Samo $selectedLabel vklopljeno", "Samo $selectedLabel uključeno", "Samo $selectedLabel uključeno"),
                                onClick = { viewModel.apply(area, show = visible, hide = all.filter { a -> visible.none { it.id == a.id } }) },
                                primary = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.sm)
                        ) {
                            SettingsDialogActionButton(
                                text = if (q.isNotEmpty()) com.nuvio.tv.core.ui.tr("All matches on", "Alle Treffer an") else com.nuvio.tv.core.ui.tr("All on", "Alle an"),
                                onClick = { viewModel.apply(area, show = visible.filter { !it.shown }, hide = emptyList()) },
                                modifier = Modifier.weight(1f)
                            )
                            SettingsDialogActionButton(
                                text = if (q.isNotEmpty()) com.nuvio.tv.core.ui.tr("All matches off", "Alle Treffer aus") else com.nuvio.tv.core.ui.tr("All off", "Alle aus"),
                                onClick = { viewModel.apply(area, show = emptyList(), hide = visible.filter { it.shown }) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (visible.isEmpty()) item(key = "empty") {
                    Text(
                        text = if (all.isEmpty()) com.nuvio.tv.core.ui.tr("No lists loaded yet.", "Noch keine Listen geladen.") else com.nuvio.tv.core.ui.tr("No matching lists.", "Keine passenden Listen."),
                        fontSize = 14.sp,
                        color = NuvioTheme.colors.TextSecondary,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                items(visible, key = { "l:" + it.id }) { list ->
                    val idx = visible.indexOfFirst { it.id == list.id }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.weight(1f)) {
                            SettingsToggleRow(
                                title = list.name,
                                subtitle = "${list.count} $unit",
                                checked = list.shown,
                                compact = true,
                                modifier = Modifier.focusRequester(requesterOf(toggleReqs, list.id)),
                                onToggle = {
                                    // 0.29.1: focus goes on to the list below (the switched one may move away).
                                    refocus = ListRefocus.Toggle(visible.getOrNull(idx + 1)?.id, idx)
                                    if (list.shown) viewModel.apply(area, show = emptyList(), hide = listOf(list))
                                    else viewModel.apply(area, show = listOf(list), hide = emptyList())
                                }
                            )
                        }
                        MoveButton(text = "▲", modifier = Modifier.focusRequester(requesterOf(upReqs, list.id)), onClick = {
                            refocus = ListRefocus.Move(list.id, up = true)
                            viewModel.move(area, all, visible, list.id, -1)
                        })
                        MoveButton(text = "▼", modifier = Modifier.focusRequester(requesterOf(downReqs, list.id)), onClick = {
                            refocus = ListRefocus.Move(list.id, up = false)
                            viewModel.move(area, all, visible, list.id, 1)
                        })
                    }
                }
                item(key = "auto_new") {
                    SettingsToggleRow(
                        title = com.nuvio.tv.core.ui.tr("Show new lists automatically", "Neue Listen automatisch anzeigen"),
                        subtitle = com.nuvio.tv.core.ui.tr("Off: lists your provider adds later stay hidden at first.", "Aus: Listen, die dein Anbieter später anlegt, bleiben zuerst ausgeblendet."),
                        checked = autoNew,
                        compact = true,
                        onToggle = { viewModel.setAutoNew(area, !autoNew) }
                    )
                }
                item(key = "reset_order") {
                    SettingsActionRow(
                        title = com.nuvio.tv.core.ui.tr("Default order", "Standard-Reihenfolge"),
                        subtitle = com.nuvio.tv.core.ui.tr("Puts the lists back in your provider's order.", "Stellt die Reihenfolge des Anbieters wieder her."),
                        onClick = { viewModel.resetOrder(area) }
                    )
                }
            }
        }
    }
}

/** A small ▲ / ▼ button, so the list names get the room. */
@Composable
private fun MoveButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    androidx.tv.material3.Button(
        onClick = onClick,
        modifier = modifier.width(44.dp).height(36.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
        colors = androidx.tv.material3.ButtonDefaults.colors(
            containerColor = NuvioTheme.colors.BackgroundCard,
            contentColor = NuvioTheme.colors.TextPrimary
        )
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(text = text, fontSize = 13.sp)
        }
    }
}

/** 0.29.1: where focus goes once the list has changed. */
private sealed interface ListRefocus {
    /** A list was switched on or off: on to the one that was below it (or the same place). */
    data class Toggle(val nextId: String?, val index: Int) : ListRefocus
    /** A list was moved: stays on its ▲ or ▼. */
    data class Move(val id: String, val up: Boolean) : ListRefocus
}

private fun requesterOf(map: HashMap<String, FocusRequester>, id: String): FocusRequester =
    map.getOrPut(id) { FocusRequester() }
