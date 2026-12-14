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
import com.nuvio.tv.livetv.startup.LiveTvStartupEntryPoint
import com.nuvio.tv.ui.theme.NuvioTheme
import dagger.hilt.android.EntryPointAccessors
import org.json.JSONObject

/**
 * Mosaic: "Sicherung erstellen". Offers this TV's setup (playlists with their logins, guides,
 * lists, favourites, Live TV and On Demand settings, and the TMDB key) as a file on the home
 * network, to save on the phone. "Vom Telefon wiederherstellen" reads it back.
 * Runs only while this window is open; the address carries a random code.
 */
@Composable
fun BackupToPhoneDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var backup by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        backup = runCatching { buildBackup(context) }.getOrElse { failed = true; null }
    }

    var handle by remember { mutableStateOf<com.nuvio.tv.livetv.crash.ReportServer.Handle?>(null) }
    var noNetwork by remember { mutableStateOf(false) }
    val ready = backup
    val fileName = remember {
        "Mosaic-Sicherung-" + java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.GERMANY).format(java.util.Date()) + ".json"
    }
    DisposableEffect(ready != null) {
        if (ready == null) return@DisposableEffect onDispose { }
        val h = com.nuvio.tv.livetv.crash.ReportServer.startFile(
            title = com.nuvio.tv.core.ui.tr("Mosaic backup", "Mosaic-Sicherung"),
            hint = com.nuvio.tv.core.ui.tr(
                "Tap the button and save the file on your phone. It contains your logins: don't share it. " +
                    "To restore: Settings → Playlists and TV guide → Backup → Restore from phone.",
                "Tippe auf den Knopf und speichere die Datei auf deinem Handy. Sie enthält deine " +
                    "Zugangsdaten: Gib sie niemandem weiter. Wiederherstellen: Optionen → Playlists und " +
                    "TV-Programm → Sicherung → Vom Telefon wiederherstellen."
            ),
            fileName = fileName
        ) { backup.orEmpty() }
        handle = h
        noNetwork = h == null
        onDispose { h?.stop() }
    }
    val qr = remember(handle?.url) {
        handle?.url?.let { runCatching { com.nuvio.tv.core.qr.QrCodeGenerator.generate(it, 360) }.getOrNull() }
    }

    LiveDialog(onDismiss = onDismiss, width = 760.dp) {
        LiveText(com.nuvio.tv.core.ui.tr("Create backup", "Sicherung erstellen"), size = 20.sp, weight = FontWeight.Bold)
        LiveText(
            com.nuvio.tv.core.ui.tr(
                "Scan the code with your phone (same Wi-Fi) and save the file. It contains your playlists with their logins: don't share it.",
                "Scanne den Code mit deinem Handy (gleiches WLAN) und speichere die Datei. Sie enthält deine Playlists mit Zugangsdaten: Gib sie niemandem weiter."
            ),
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
                    failed -> LiveText(com.nuvio.tv.core.ui.tr("The backup couldn't be created.", "Die Sicherung konnte nicht erstellt werden."), size = 14.sp, maxLines = 2)
                    ready == null -> LiveText(com.nuvio.tv.core.ui.tr("Preparing the backup …", "Sicherung wird vorbereitet …"), size = 14.sp)
                    noNetwork -> LiveText(
                        stringResource(R.string.iptv_settings_support_report_no_network),
                        size = 14.sp, color = NuvioTheme.colors.TextSecondary, maxLines = 3
                    )
                    else -> {
                        LiveText(com.nuvio.tv.core.ui.tr("Or open this address in your phone's browser:", "Oder öffne diese Adresse im Browser deines Handys:"), size = 14.sp, maxLines = 2)
                        handle?.url?.let { LiveText(it, size = 18.sp, weight = FontWeight.Bold) }
                        LiveText(
                            com.nuvio.tv.core.ui.tr(
                                "Included: playlists, TV guides, lists, favourites, Live TV and movie settings, TMDB key. Not included: sign-ins (e.g. OneTube) and appearance.",
                                "Enthalten: Playlists, Programmführer, Listen, Favoriten, Live-TV- und Film-Einstellungen, TMDB-Schlüssel. Nicht enthalten: Anmeldungen (z. B. OneTube) und die Darstellung."
                            ),
                            size = 13.sp, color = NuvioTheme.colors.TextSecondary, maxLines = 4
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        MenuItem(stringResource(R.string.action_close), onClick = onDismiss)
    }
}

/** The backup: the same setup Google Drive sync saves, plus Mosaic's own TMDB key. */
private suspend fun buildBackup(context: android.content.Context): String {
    val entry = EntryPointAccessors.fromApplication(context.applicationContext, LiveTvStartupEntryPoint::class.java)
    val data = entry.liveTvPreferences().exportForSync()
    val mosaic = JSONObject()
    com.nuvio.tv.core.tmdb.TmdbKey.get().takeIf { it.isNotBlank() }?.let { mosaic.put("tmdbKey", it) }
    return JSONObject()
        .put("format", 1)
        .put("app", "Mosaic")
        .put("savedAt", System.currentTimeMillis())
        .put("device", android.os.Build.MODEL ?: "TV")
        .put("data", data)
        .put("mosaic", mosaic)
        .toString()
}
