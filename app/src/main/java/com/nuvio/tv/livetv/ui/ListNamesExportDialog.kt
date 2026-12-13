package com.nuvio.tv.livetv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.tv.R
import com.nuvio.tv.livetv.ondemand.VodKind
import com.nuvio.tv.livetv.startup.LiveTvStartupEntryPoint
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.EntryPointAccessors

/**
 * Mosaic: shows the names of all lists (groups and categories) exactly as the provider sends
 * them, with how many channels or titles each holds, as a page on the home network. Only names
 * and counts: no server address, no login, no stream links. Runs only while this window is open.
 */
@Composable
fun ListNamesExportDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val title = stringResource(R.string.mosaic_export_lists_title)
    var text by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        text = runCatching { buildListNames(context) }.getOrElse { "Fehler: ${it.message}" }
    }

    var handle by remember { mutableStateOf<com.nuvio.tv.livetv.crash.ReportServer.Handle?>(null) }
    var noNetwork by remember { mutableStateOf(false) }
    val ready = text
    DisposableEffect(ready != null) {
        if (ready == null) return@DisposableEffect onDispose { }
        val h = com.nuvio.tv.livetv.crash.ReportServer.start(title) { text.orEmpty() }
        handle = h
        noNetwork = h == null
        onDispose { h?.stop() }
    }
    val qr = remember(handle?.url) {
        handle?.url?.let { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(it, 360) }.getOrNull() }
    }

    LiveDialog(onDismiss = onDismiss, width = 760.dp) {
        LiveText(title, size = 20.sp, weight = FontWeight.Bold)
        LiveText(
            stringResource(R.string.mosaic_export_lists_dialog_hint),
            color = NuvioTheme.colors.TextSecondary, size = 13.sp, maxLines = 4
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            qr?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.size(180.dp).background(Color.White).padding(6.dp)
                )
            }
            Column(Modifier.width(420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    ready == null -> LiveText(stringResource(R.string.mosaic_export_lists_loading), size = 14.sp)
                    noNetwork -> LiveText(
                        stringResource(R.string.iptv_settings_support_report_no_network),
                        size = 14.sp, color = NuvioTheme.colors.TextSecondary, maxLines = 3
                    )
                    else -> {
                        LiveText(stringResource(R.string.mosaic_export_lists_open_address), size = 14.sp, maxLines = 2)
                        handle?.url?.let { LiveText(it, size = 18.sp, weight = FontWeight.Bold) }
                        LiveText(
                            summaryLine(ready),
                            size = 13.sp, color = NuvioTheme.colors.TextSecondary, maxLines = 3
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        MenuItem(stringResource(R.string.action_close), onClick = onDismiss)
    }
}

private fun summaryLine(text: String): String =
    text.lineSequence().filter { it.startsWith("== ") }.joinToString("   ") { it.removePrefix("== ") }

/** Names exactly as received, in the provider's order, each with its count. */
private suspend fun buildListNames(context: android.content.Context): String {
    val entry = EntryPointAccessors.fromApplication(context.applicationContext, LiveTvStartupEntryPoint::class.java)
    val sb = StringBuilder()

    val channels = entry.liveTvRepository().channels.value
    val liveCounts = LinkedHashMap<String, Int>()
    channels.forEach { ch -> liveCounts[ch.group] = (liveCounts[ch.group] ?: 0) + 1 }
    sb.append("== TV: ").append(liveCounts.size).append(" Listen, ").append(channels.size).append(" Sender\n")
    liveCounts.forEach { (name, n) -> sb.append(name).append("  (").append(n).append(")\n") }

    val onDemand = entry.onDemandRepository()
    listOf(VodKind.MOVIE to "Filme", VodKind.SERIES to "Serien").forEach { (kind, label) ->
        val cats = onDemand.categories(kind)
        sb.append("\n== ").append(label).append(": ").append(cats.size).append(" Listen, ")
            .append(cats.sumOf { it.count }).append(" Titel\n")
        cats.forEach { c -> sb.append(c.name).append("  (").append(c.count).append(")\n") }
    }
    return sb.toString()
}
