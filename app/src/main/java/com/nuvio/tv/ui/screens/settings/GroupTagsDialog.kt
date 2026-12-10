package com.nuvio.tv.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import kotlinx.coroutines.delay

/**
 * Manual group-tag scan and selection. The scan only runs when the user presses Scan tags;
 * choosing a tag hides its groups, except channels that are favorited (and the other
 * channels the guide already keeps visible outside their group).
 */
@Composable
internal fun GroupTagsDialog(
    tags: List<LiveTvGroupTags.Tag>,
    selected: Set<String>,
    scanning: Boolean,
    channelCount: Int,
    onScan: () -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onHideAll: () -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80)
        runCatching { first.requestFocus() }
    }

    NuvioDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.iptv_settings_filter_by_group_tag),
        subtitle = stringResource(R.string.iptv_settings_group_tags_hint),
        width = (LocalConfiguration.current.screenWidthDp * 0.94f).dp.coerceAtMost(1100.dp)
    ) {
        SettingsActionRow(
            title = when {
                scanning -> stringResource(R.string.iptv_settings_group_tags_scanning)
                tags.isEmpty() -> stringResource(R.string.iptv_settings_group_tags_scan)
                else -> stringResource(R.string.iptv_settings_group_tags_scan_again)
            },
            subtitle = if (channelCount == 0) {
                stringResource(R.string.iptv_settings_group_tags_no_channels)
            } else {
                null
            },
            value = selected.size.takeIf { it > 0 }?.let {
                stringResource(R.string.iptv_settings_group_tags_selected, it)
            },
            onClick = onScan,
            modifier = Modifier.focusRequester(first),
            enabled = !scanning && channelCount > 0
        )

        if (tags.isNotEmpty() && !scanning) {
            // One slim row per tag (name, channels and groups on one line) in a wide dialog.
            LazyVerticalGrid(
                columns = GridCells.Fixed(1),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                contentPadding = PaddingValues(0.dp),
                verticalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs),
                horizontalArrangement = Arrangement.spacedBy(NuvioTheme.spacing.xxs)
            ) {
                items(tags, key = { it.label }) { tag ->
                    val isSelected = selected.any { it.equals(tag.label, ignoreCase = true) }
                    SettingsToggleRow(
                        title = tag.label + "   ·   " + stringResource(
                            R.string.iptv_settings_group_tags_count,
                            tag.channelCount,
                            tag.groupCount
                        ),
                        subtitle = null,
                        compact = true,
                        checked = isSelected,
                        onToggle = { onToggle(tag.label, !isSelected) }
                    )
                }
            }
        } else if (!scanning) {
            Text(
                text = stringResource(R.string.iptv_settings_group_tags_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = NuvioTheme.colors.TextSecondary
            )
        }

        SettingsDialogActionRow {
            if (tags.isNotEmpty() && !scanning) {
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_group_tags_hide_all),
                    onClick = onHideAll
                )
            }
            if (selected.isNotEmpty()) {
                SettingsDialogActionButton(
                    text = stringResource(R.string.iptv_settings_group_tags_clear),
                    onClick = onClear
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
