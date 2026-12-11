package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.R
import com.nuvio.tv.livetv.model.LiveTvGroupTags
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.theme.NuvioTheme

/**
 * One list of the country codes found at the start of group titles ("US| Sports" gives US).
 * Switched on = shown; everything else is hidden, new countries too. Until a country is chosen
 * every country is shown. Favorites always stay visible. Groups without a code are "Other".
 */
@Composable
internal fun CountriesDialog(
    countries: List<LiveTvGroupTags.Tag>,
    filterOn: Boolean,
    visible: Set<String>,
    onScan: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onShowAll: () -> Unit,
    onHideAll: () -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    LaunchedEffect(Unit) { onScan() }

    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.iptv_settings_countries_title),
        subtitle = stringResource(R.string.iptv_settings_countries_hint),
        width = (LocalConfiguration.current.screenWidthDp * 0.94f).dp.coerceAtMost(1100.dp),
        usePlatformDefaultWidth = false
    ) {
        if (countries.isNotEmpty()) {
            // One slim row per country: code, channels and groups on one line.
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs)
            ) {
                items(countries, key = { it.label }) { country ->
                    val isOn = filterOn && country.label in visible
                    val name = if (country.label == LiveTvGroupTags.OTHER_KEY) {
                        stringResource(R.string.iptv_settings_countries_other)
                    } else {
                        LiveTvGroupTags.displayName(country.label)
                    }
                    val liveText = if (country.channelCount > 0) {
                        stringResource(R.string.iptv_settings_group_tags_count, country.channelCount, country.groupCount)
                    } else {
                        null
                    }
                    val vodText = if (country.vodGroupCount > 0) {
                        stringResource(R.string.iptv_settings_countries_vod_count, country.vodGroupCount)
                    } else {
                        null
                    }
                    val counts = listOfNotNull(liveText, vodText).joinToString("  ·  ")
                    SettingsToggleRow(
                        title = name + "   ·   " + counts,
                        subtitle = null,
                        compact = true,
                        checked = isOn,
                        onToggle = { onToggle(country.label, !isOn) }
                    )
                }
            }
        } else {
            Text(
                text = stringResource(R.string.iptv_settings_countries_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary
            )
        }

        SettingsDialogActionRow {
            if (countries.isNotEmpty()) {
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_countries_show_all),
                    onClick = onShowAll
                )
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_group_tags_hide_all),
                    onClick = onHideAll
                )
            }
            if (filterOn) {
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_countries_reset),
                    onClick = onReset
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
