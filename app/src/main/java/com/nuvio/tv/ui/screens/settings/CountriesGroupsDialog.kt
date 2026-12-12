package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.tv.livetv.data.LiveTvPreferences
import com.nuvio.tv.livetv.startup.LiveTvStartupEntryPoint
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvCountries
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme

/** One group in the picker: a Live TV group or a Movies / Series category. */
internal data class PickGroup(
    /** What the app hides by: the Live TV group id, or the On Demand category uid. */
    val id: String,
    val title: String,
    /** Channels (Live TV) or titles (Movies, Series) in it. */
    val count: Int
)

/**
 * Countries on the left, the groups of the country you stand on to the right. Each has its own
 * switch. A country that is on but has some groups switched off shows as "partly". Switching one
 * group on inside a country that is off turns the country on and keeps its other groups off.
 *
 * [onSetCountries] gets the whole list of countries to show, or null for "no filter" (all shown).
 */
@Composable
internal fun CountriesGroupsDialog(
    title: String,
    area: LiveTvPreferences.CountryArea,
    groups: List<PickGroup>,
    vod: Boolean,
    filterOn: Boolean,
    visibleCountries: Set<String>,
    hiddenGroupIds: Set<String>,
    onLoad: () -> Unit,
    onSetCountries: (List<String>?) -> Unit,
    onSetGroups: (show: Set<String>, hide: Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(Unit) { onLoad() }
    val context = LocalContext.current
    // Mosaic: "show new lists on their own" is kept per page (Live TV, Movies, Series).
    val prefs = remember {
        dagger.hilt.android.EntryPointAccessors.fromApplication(
            context.applicationContext, LiveTvStartupEntryPoint::class.java
        ).liveTvPreferences()
    }
    val autoNew by remember(area) { prefs.autoShowNew(area) }.collectAsStateWithLifecycle(initialValue = true)
    val dialogScope = rememberCoroutineScope()

    // Which countries each group belongs to, worked out once per list.
    val countriesOfGroup = remember(groups, vod) {
        groups.associate { g -> g.id to LiveTvCountries.countriesOf(g.title, vod) }
    }
    val groupsByCountry = remember(groups, vod) {
        val out = LinkedHashMap<String, MutableList<PickGroup>>()
        groups.forEach { g -> countriesOfGroup[g.id].orEmpty().forEach { key -> out.getOrPut(key) { ArrayList() }.add(g) } }
        out
    }
    val countryKeys = remember(groups, vod) {
        val collator = java.text.Collator.getInstance()
        groupsByCountry.keys.sortedWith { x, y ->
            val ox = x == LiveTvCountries.OTHER_KEY
            val oy = y == LiveTvCountries.OTHER_KEY
            when {
                ox != oy -> if (ox) 1 else -1
                else -> collator.compare(LiveTvCountries.displayName(x), LiveTvCountries.displayName(y))
            }
        }
    }

    fun countryOn(key: String) = !filterOn || key in visibleCountries
    fun groupShown(g: PickGroup): Boolean =
        g.id !in hiddenGroupIds && (!filterOn || countriesOfGroup[g.id].orEmpty().any { it in visibleCountries })
    fun countryName(key: String) =
        if (key == LiveTvCountries.OTHER_KEY) context.getString(R.string.iptv_settings_countries_other)
        else LiveTvCountries.displayName(key)
    fun groupsText(n: Int) =
        if (n == 1) context.getString(R.string.mosaic_cg_one_group) else context.getString(R.string.mosaic_cg_n_groups, n)
    fun itemsText(n: Int) =
        context.getString(if (vod) R.string.mosaic_cg_titles else R.string.mosaic_cg_channels, n)

    /** The countries that are on right now, whether or not the filter has been switched on yet. */
    fun countriesOnNow(): List<String> = countryKeys.filter { countryOn(it) }

    var selected by remember(countryKeys) { mutableStateOf(countryKeys.firstOrNull()) }
    val shownGroups = selected?.let { groupsByCountry[it] }.orEmpty()

    NuvioDialog(
        onDismiss = onDismiss,
        title = title,
        subtitle = stringResource(R.string.mosaic_cg_hint),
        width = (LocalConfiguration.current.screenWidthDp * 0.94f).dp.coerceAtMost(1100.dp),
        usePlatformDefaultWidth = false
    ) {
        if (countryKeys.isEmpty()) {
            Text(
                text = stringResource(R.string.iptv_settings_countries_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.md)
            ) {
                // ------------------------------------------------ countries
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs)
                ) {
                    items(countryKeys, key = { it }) { key ->
                        val list = groupsByCountry[key].orEmpty()
                        val shown = list.count { groupShown(it) }
                        val on = countryOn(key) && shown > 0
                        val partly = on && shown < list.size
                        val line = if (partly) {
                            context.getString(R.string.mosaic_cg_partly, shown, list.size)
                        } else {
                            groupsText(list.size) + "  ·  " + itemsText(list.sumOf { it.count })
                        }
                        SettingsToggleRow(
                            title = countryName(key),
                            subtitle = line,
                            checked = on,
                            compact = true,
                            onFocused = { selected = key },
                            onToggle = {
                                if (on) {
                                    // Off: this country leaves the list of countries to show.
                                    onSetCountries(countriesOnNow().filter { it != key })
                                } else {
                                    // On: the country comes back with all its groups.
                                    val now = countriesOnNow().toMutableList().also { if (key !in it) it += key }
                                    onSetCountries(if (now.size >= countryKeys.size) null else now)
                                    onSetGroups(list.map { it.id }.toSet(), emptySet())
                                }
                            }
                        )
                    }
                }

                // ------------------------------------------------ groups of the country
                LazyColumn(
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs)
                ) {
                    item(key = "head") {
                        Text(
                            text = context.getString(
                                when (area) {
                                    LiveTvPreferences.CountryArea.LIVE -> R.string.mosaic_cg_lists_in_live
                                    LiveTvPreferences.CountryArea.MOVIES -> R.string.mosaic_cg_lists_in_movies
                                    LiveTvPreferences.CountryArea.SERIES -> R.string.mosaic_cg_lists_in_series
                                },
                                selected?.let { countryName(it) }.orEmpty()
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = NuvioTheme.colors.TextSecondary,
                            modifier = Modifier.padding(start = 6.dp, bottom = 4.dp)
                        )
                    }
                    // Show or hide every list of the country you stand on.
                    item(key = "country_all_on") {
                        SettingsActionRow(
                            title = stringResource(R.string.mosaic_cg_country_show_all),
                            subtitle = null,
                            onClick = {
                                val key = selected
                                if (key != null) {
                                    val now = countriesOnNow().toMutableList().also { if (key !in it) it += key }
                                    onSetCountries(if (now.size >= countryKeys.size) null else now)
                                    onSetGroups(shownGroups.map { it.id }.toSet(), emptySet())
                                }
                            }
                        )
                    }
                    item(key = "country_all_off") {
                        SettingsActionRow(
                            title = stringResource(R.string.mosaic_cg_country_hide_all),
                            subtitle = null,
                            onClick = { onSetGroups(emptySet(), shownGroups.map { it.id }.toSet()) }
                        )
                    }
                    item(key = "auto_new") {
                        SettingsToggleRow(
                            title = stringResource(R.string.mosaic_cg_auto_new_title),
                            subtitle = stringResource(R.string.mosaic_cg_auto_new_subtitle),
                            checked = autoNew,
                            compact = true,
                            onToggle = { dialogScope.launch { prefs.setAutoShowNew(area, !autoNew) } }
                        )
                    }
                    items(shownGroups, key = { it.id }) { g ->
                        val shown = groupShown(g)
                        SettingsToggleRow(
                            title = g.title,
                            subtitle = itemsText(g.count),
                            checked = shown,
                            compact = true,
                            onToggle = {
                                val key = selected
                                when {
                                    shown -> onSetGroups(emptySet(), setOf(g.id))
                                    g.id in hiddenGroupIds -> onSetGroups(setOf(g.id), emptySet())
                                    key != null -> {
                                        // Its country is off: switch the country on, keep the others of it off.
                                        val others = groupsByCountry[key].orEmpty()
                                            .filter { it.id != g.id && !groupShown(it) }
                                            .map { it.id }.toSet()
                                        val now = countriesOnNow().toMutableList().also { if (key !in it) it += key }
                                        onSetCountries(if (now.size >= countryKeys.size && others.isEmpty()) null else now)
                                        onSetGroups(setOf(g.id), others)
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        SettingsDialogActionRow {
            if (countryKeys.isNotEmpty()) {
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_countries_show_all),
                    onClick = {
                        onSetCountries(null)
                        onSetGroups(groups.map { it.id }.toSet(), emptySet())
                    }
                )
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_group_tags_hide_all),
                    onClick = { onSetCountries(emptyList()) }
                )
            }
            SettingsDialogActionButton(
                text = stringResource(R.string.iptv_settings_group_tags_done),
                onClick = onDismiss,
                primary = true
            )
        }
    }
}
