@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.updater.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.nuvio.tv.core.ui.tr
import com.nuvio.tv.ui.theme.NuvioTheme
import com.nuvio.tv.updater.UpdateUiState
import com.nuvio.tv.updater.model.AppUpdate

/**
 * Mosaic 0.28.0: a small card in the top right corner when a new version is out, instead of a
 * window over the screen. Move onto it with the remote; OK downloads and installs.
 */
@Composable
internal fun UpdateCornerCard(
    state: UpdateUiState,
    update: AppUpdate,
    onDownload: () -> Unit,
    onInstall: () -> Unit
) {
    // After OK, install as soon as the download is done.
    var wantsInstall by remember(update.tag) { mutableStateOf(false) }
    LaunchedEffect(wantsInstall, state.downloadedApkPath, state.isDownloading) {
        if (wantsInstall && !state.isDownloading && state.downloadedApkPath != null) {
            wantsInstall = false
            onInstall()
        }
    }
    val version = update.tag.removePrefix("v")
    val line = when {
        state.isDownloading && state.downloadProgress != null ->
            tr("Downloading… ${(state.downloadProgress.coerceIn(0f, 1f) * 100).toInt()} %", "Wird geladen… ${(state.downloadProgress.coerceIn(0f, 1f) * 100).toInt()} %", "Prenašam … ${(state.downloadProgress.coerceIn(0f, 1f) * 100).toInt()} %", "Preuzimam… ${(state.downloadProgress.coerceIn(0f, 1f) * 100).toInt()} %", "Preuzimam… ${(state.downloadProgress.coerceIn(0f, 1f) * 100).toInt()} %")
        state.isDownloading -> tr("Downloading…", "Wird geladen…")
        state.errorMessage != null -> tr("Failed. OK to try again", "Fehlgeschlagen. OK für neuen Versuch")
        state.downloadedApkPath != null -> tr("OK to install", "OK zum Installieren")
        else -> tr("OK to install", "OK zum Installieren")
    }
    Box(modifier = Modifier.fillMaxSize().padding(top = 20.dp, end = 28.dp), contentAlignment = Alignment.TopEnd) {
        Card(
            onClick = {
                when {
                    state.isDownloading -> Unit
                    state.downloadedApkPath != null -> onInstall()
                    else -> { wantsInstall = true; onDownload() }
                }
            },
            modifier = Modifier.widthIn(max = 300.dp),
            shape = CardDefaults.shape(RoundedCornerShape(14.dp)),
            colors = CardDefaults.colors(
                containerColor = NuvioTheme.colors.BackgroundCard.copy(alpha = 0.92f),
                focusedContainerColor = NuvioTheme.colors.SecondaryVariant
            ),
            scale = CardDefaults.scale(focusedScale = 1.04f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(22.dp), tint = NuvioTheme.colors.TextPrimary)
                Column {
                    Text(tr("Update $version", "Update $version", "Posodobitev $version", "Ažuriranje $version", "Ažuriranje $version"), color = NuvioTheme.colors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(line, color = NuvioTheme.colors.TextSecondary, fontSize = 12.sp)
                }
            }
        }
    }
}
