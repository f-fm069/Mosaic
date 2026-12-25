package com.nuvio.tv.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.nuvio.tv.core.player.AnimeShaderSupport
import com.nuvio.tv.core.player.DeviceCapabilities
import com.nuvio.tv.core.player.LastPlaybackDiagnostics
import com.nuvio.tv.ui.screens.player.AudioOutputRouteDetector
import com.nuvio.tv.data.local.AudioOutputChannels
import com.nuvio.tv.data.local.FrameRateMatchingMode
import com.nuvio.tv.data.local.PlayerSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "What can this box really play?" — a read-only probe of the display, hardware decoders
 * and audio outputs, with suggestions the user can apply one at a time.
 */
@Composable
internal fun PlaybackCapabilitySection(
    settings: PlayerSettings,
    onUpdate: PlaybackSettingsUpdate,
    viewModel: PlaybackSettingsViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var generation by remember { mutableIntStateOf(0) }
    var report by remember { mutableStateOf<DeviceCapabilities.Report?>(null) }
    var checking by remember { mutableStateOf(true) }
    var animeShader by remember { mutableStateOf<AnimeShaderSupport.Report?>(null) }
    val lastPlayback by viewModel.lastPlaybackDiagnostics.collectAsState(initial = LastPlaybackDiagnostics.EMPTY)

    LaunchedEffect(activity, generation) {
        checking = true
        report = withContext(Dispatchers.IO) {
            runCatching { DeviceCapabilities.detect(context, activity) }.getOrNull()
        }
        animeShader = withContext(Dispatchers.IO) { AnimeShaderSupport.probe() }
        checking = false
        report?.logSummary()
    }

    val current = report
    val activeAudioRoute = remember(current, generation) {
        AudioOutputRouteDetector.detect(context)
    }
    SettingsSectionLabel(text = com.nuvio.tv.core.ui.trDe("Dieses Gerät"))
    SettingsNote(
        text = com.nuvio.tv.core.ui.trDe("Auf diesem Fernseher geprüft. Die Angaben der Hardware sind ein Anhaltspunkt, keine Garantie: a real file is the only way to prove a format plays, especially Dolby Vision and DTS.")
    )

    if (checking || current == null) {
        SettingsActionRow(
            title = com.nuvio.tv.core.ui.trDe("Prüfe, was dieses Gerät unterstützt…"),
            subtitle = null,
            value = null,
            enabled = false,
            onClick = {}
        )
    } else {
        SettingsActionRow(
            title = com.nuvio.tv.core.ui.trDe("Anzeige"),
            subtitle = buildString {
                append(
                    if (current.displayModesKnown) {
                        "Refresh-rate switching: ${yesNo(current.frameRateSwitching)} · " +
                            "resolution switching: ${yesNo(current.resolutionSwitching)}"
                    } else {
                        com.nuvio.tv.core.ui.trDe("Diese Box meldet ihre Anzeigemodi nicht.")
                    }
                )
                if (current.refreshRates.size > 1) {
                    append(" · Rates: ")
                    append(current.refreshRates.joinToString(", ") { "$it Hz" })
                }
                if (current.resolutions.size > 1) {
                    append(" · Resolutions: ")
                    append(current.resolutions.joinToString(", "))
                }
            },
            value = "${current.displaySize} · ${current.displayRefreshRate} Hz",
            onClick = { generation++ }
        )
        SettingsActionRow(
            title = "HDR",
            subtitle = if (current.hdrTypes.isEmpty()) {
                com.nuvio.tv.core.ui.trDe("Das Display meldet keine HDR-Typen. HDR-Titel werden auf SDR heruntergerechnet.")
            } else {
                com.nuvio.tv.core.ui.trDe("Vom Fernseher über HDMI gemeldet. Dolby Vision braucht Unterstützung von Fernseher und Player.")
            },
            value = current.hdrTypes.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "SDR only",
            onClick = { generation++ }
        )
        SettingsActionRow(
            title = com.nuvio.tv.core.ui.trDe("Video-Dekodierung"),
            subtitle = codecDetail(current.supportedVideoLabels, current.missingVideoLabels),
            value = current.supportedVideoLabels.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: com.nuvio.tv.core.ui.trDe("Keine gemeldet"),
            onClick = { generation++ }
        )
        val anime = animeShader
        SettingsActionRow(
            title = "Anime 4K shaders",
            subtitle = animeShaderDetail(anime),
            value = when (anime?.level) {
                AnimeShaderSupport.Level.SUPPORTED -> "Supported"
                AnimeShaderSupport.Level.MAY_BE_SLOW -> "May be slow"
                AnimeShaderSupport.Level.UNSUPPORTED -> "Not supported"
                null -> null
            },
            onClick = {
                AnimeShaderSupport.reset()
                generation++
            }
        )
        SettingsActionRow(
            title = com.nuvio.tv.core.ui.trDe("Audio-Dekodierung"),
            subtitle = codecDetail(current.supportedAudioLabels, current.missingAudioLabels) +
                com.nuvio.tv.core.ui.trDe(" The app's built-in FFmpeg decoder also handles AC-3, E-AC-3, DTS, DTS-HD and TrueHD, wenn das Gerät keinen Plattform-Decoder hat."),
            value = current.supportedAudioLabels.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: com.nuvio.tv.core.ui.trDe("Keine gemeldet"),
            onClick = { generation++ }
        )
        SettingsActionRow(
            title = "Audio-Passthrough",
            subtitle = if (activeAudioRoute?.isBluetooth == true) {
                com.nuvio.tv.core.ui.trDe("Bluetooth gibt nur PCM aus; Surround-Passthrough ist über diesen Ausgang nicht möglich.")
            } else {
                com.nuvio.tv.core.ui.trDe("Bitstream-Formate, die der aktuelle Ausgang laut Meldung an einen Receiver weitergeben kann.")
            },
            value = if (activeAudioRoute?.isBluetooth == true) {
                com.nuvio.tv.core.ui.trDe("Nur PCM")
            } else {
                current.passthroughLabels.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: com.nuvio.tv.core.ui.trDe("Keine gemeldet")
            },
            onClick = { generation++ }
        )
        SettingsActionRow(
            title = com.nuvio.tv.core.ui.trDe("Audioausgabe"),
            subtitle = buildString {
                activeAudioRoute?.let { append(com.nuvio.tv.core.ui.tr("Active output: ${it.label}. ", "Aktiver Ausgang: ${it.label}. ", "Aktivni izhod: ${it.label}. ", "Aktivni izlaz: ${it.label}. ", "Aktivni izlaz: ${it.label}.")) }
                append(outputDetail(current))
            },
            value = activeAudioRoute?.label ?: current.audioOutputs.firstOrNull()?.typeName ?: com.nuvio.tv.core.ui.trDe("Keine Ausgabe gemeldet"),
            onClick = { generation++ }
        )
        SettingsNote(text = com.nuvio.tv.core.ui.trDe("Tippe auf eine Zeile, um nach einer Änderung an Fernseher oder Receiver erneut zu prüfen."))

        SettingsSectionLabel(text = "Recent playback")
        if (lastPlayback.timestampMs == 0L || lastPlayback.host.isBlank()) {
            SettingsNote(text = "No playback diagnostics yet. Play a video to capture startup and buffering details.")
        } else {
            SettingsNote(
                text = buildString {
                    append(lastPlayback.result)
                    append(" · ")
                    append(lastPlayback.host)
                    lastPlayback.videoResolution?.let { append(" · "); append(it) }
                    lastPlayback.videoCodec?.let { append(" · "); append(it) }
                }
            )
            SettingsNote(
                text = buildString {
                    append("First frame: ")
                    append(if (lastPlayback.firstFrameMs >= 0) "${lastPlayback.firstFrameMs} ms" else "not rendered")
                    append(" · Rebuffers: ${lastPlayback.rebufferCount} (${lastPlayback.rebufferTotalMs} ms)")
                }
            )
            SettingsNote(text = "Detailed playback diagnostics remain available under Advanced settings.")
        }

        val suggestions = capabilitySuggestions(current, settings)
        SettingsSectionLabel(text = com.nuvio.tv.core.ui.trDe("Vorgeschlagene Einstellungen"))
        if (suggestions.isEmpty()) {
            SettingsNote(text = com.nuvio.tv.core.ui.trDe("Keine Änderungen vorgeschlagen. Die Wiedergabeeinstellungen passen bereits zu diesem Gerät."))
        } else {
            SettingsNote(
                text = com.nuvio.tv.core.ui.trDe("Nur Vorschläge — nichts wird geändert, bis du einen wählst. Jeder öffnet sich hier, so you can undo it in the section above.")
            )
            suggestions.forEach { suggestion ->
                SettingsActionRow(
                    title = suggestion.title,
                    subtitle = suggestion.detail,
                    value = suggestion.actionLabel,
                    onClick = { onUpdate(suggestion.apply) }
                )
            }
        }
    }
}

private fun yesNo(value: Boolean): String = if (value) "yes" else "no"

private fun animeShaderDetail(report: AnimeShaderSupport.Report?): String {
    if (report == null) return "Checking the GPU…"
    val gpu = listOfNotNull(
        report.renderer?.let { "GPU: $it" },
        report.glVersion?.let { Regex("OpenGL ES [\\d.]+").find(it)?.value },
    ).joinToString(" · ")
    val verdict = when (report.level) {
        AnimeShaderSupport.Level.SUPPORTED -> "The GPU can run the Anime 4K shaders."
        AnimeShaderSupport.Level.MAY_BE_SLOW ->
            "The GPU can run the Anime 4K shaders, but they may be slow. Turn them on only if playback stays smooth."
        AnimeShaderSupport.Level.UNSUPPORTED -> "This GPU can't run the Anime 4K shaders, so they stay off."
    }
    return if (gpu.isEmpty()) verdict else "$gpu. $verdict"
}

private fun codecDetail(supported: List<String>, missing: List<String>): String = when {
    missing.isEmpty() -> com.nuvio.tv.core.ui.trDe("Für jedes geprüfte Format gibt es auf diesem Gerät einen Decoder.")
    supported.isEmpty() -> "No decoder found for any of: ${missing.joinToString(", ")}."
    else -> "No decoder for: ${missing.joinToString(", ")}."
}

private fun outputDetail(report: DeviceCapabilities.Report): String {
    if (report.audioOutputs.isEmpty()) return com.nuvio.tv.core.ui.trDe("Kein Ausgabegerät gemeldet.")
    val extra = report.audioOutputs.drop(1).joinToString(", ") { output ->
        if (output.maxChannels > 0) "${output.typeName} · ${output.maxChannels} ch" else output.typeName
    }
    val encodings = report.audioOutputs.first().encodings.takeIf { it.isNotEmpty() }
        ?.joinToString(", ")
    return buildString {
        append(com.nuvio.tv.core.ui.tr("Highest channel count: ${report.maxAudioChannels}.", "Höchste Kanalzahl: ${report.maxAudioChannels}.", "Največje število kanalov: ${report.maxAudioChannels}.", "Najveći broj kanala: ${report.maxAudioChannels}.", "Najveći broj kanala: ${report.maxAudioChannels}."))
        if (encodings != null) append(" Encodings: $encodings.")
        if (extra.isNotBlank()) append(" Also: $extra.")
    }
}

private data class CapabilitySuggestion(
    val key: String,
    val title: String,
    val detail: String,
    val actionLabel: String = com.nuvio.tv.core.ui.trDe("Übernehmen"),
    val apply: suspend PlaybackSettingsViewModel.() -> Unit
)

private fun capabilitySuggestions(
    report: DeviceCapabilities.Report,
    settings: PlayerSettings
): List<CapabilitySuggestion> {
    val suggestions = mutableListOf<CapabilitySuggestion>()
    val afrOn = settings.frameRateMatchingMode != FrameRateMatchingMode.OFF

    if (report.displayModesKnown && report.frameRateSwitching && !afrOn) {
        suggestions += CapabilitySuggestion(
            key = "afr_off",
            title = com.nuvio.tv.core.ui.trDe("Bildwiederholrate des Displays an das Video anpassen"),
            detail = com.nuvio.tv.core.ui.trDe("Dieses Display meldet mehr als eine Bildwiederholrate. Anpassen verringert Ruckeln bei 24 fps films and keeps the TV from doing its own conversion."),
            actionLabel = com.nuvio.tv.core.ui.trDe("Einschalten"),
            apply = { setFrameRateMatchingMode(FrameRateMatchingMode.START_STOP) }
        )
    }
    if (report.displayModesKnown && !report.frameRateSwitching && afrOn) {
        suggestions += CapabilitySuggestion(
            key = "afr_unsupported",
            title = com.nuvio.tv.core.ui.trDe("Anpassen der Bildwiederholrate ausschalten"),
            detail = com.nuvio.tv.core.ui.trDe("Dieses Display meldet nur eine Bildwiederholrate, daher kann Anpassen nichts ändern and only adds a mode switch when playback starts."),
            actionLabel = com.nuvio.tv.core.ui.trDe("Ausschalten"),
            apply = { setFrameRateMatchingMode(FrameRateMatchingMode.OFF) }
        )
    }
    if (report.displayModesKnown && report.resolutionSwitching && !settings.resolutionMatchingEnabled) {
        suggestions += CapabilitySuggestion(
            key = "resolution_off",
            title = com.nuvio.tv.core.ui.trDe("Auflösung des Displays an das Video anpassen"),
            detail = com.nuvio.tv.core.ui.trDe("Dieses Display meldet mehr als eine Auflösung. Anpassen vermeidet, dass der Fernseher skaliert 1080p content up to 4K and back."),
            actionLabel = com.nuvio.tv.core.ui.trDe("Einschalten"),
            apply = { setResolutionMatchingEnabled(true) }
        )
    }
    if (report.displayModesKnown && !report.resolutionSwitching && settings.resolutionMatchingEnabled) {
        suggestions += CapabilitySuggestion(
            key = "resolution_unsupported",
            title = com.nuvio.tv.core.ui.trDe("Anpassen der Auflösung ausschalten"),
            detail = com.nuvio.tv.core.ui.trDe("Dieses Display meldet nur eine Auflösung, daher kann Anpassen nichts ändern."),
            actionLabel = com.nuvio.tv.core.ui.trDe("Ausschalten"),
            apply = { setResolutionMatchingEnabled(false) }
        )
    }
    val hardwareHevcOrAv1 = report.videoCodecs.any {
        it.supported && it.hardware && (it.label == "H.265 / HEVC" || it.label == "AV1")
    }
    if (hardwareHevcOrAv1 && settings.decoderPriority == 2) {
        suggestions += CapabilitySuggestion(
            key = "hardware_decoder",
            title = com.nuvio.tv.core.ui.trDe("Gerätedecoder bevorzugen"),
            detail = com.nuvio.tv.core.ui.trDe("Hardware-HEVC/AV1-Dekodierung ist verfügbar. Der App-Decoder braucht mehr CPU, kann HDR output and may not keep up with 4K."),
            actionLabel = com.nuvio.tv.core.ui.trDe("Gerät bevorzugen"),
            apply = { setDecoderPriority(1) }
        )
    }
    if (settings.downmixEnabled &&
        settings.audioOutputChannels.channelCount > 2 &&
        report.audioOutputs.isNotEmpty() &&
        report.maxAudioChannels in 1..2
    ) {
        suggestions += CapabilitySuggestion(
            key = "downmix_stereo",
            title = com.nuvio.tv.core.ui.trDe("Für diesen Ausgang auf 2.0 heruntermischen"),
            detail = "The output reports at most ${report.maxAudioChannels} channels. A 7.1 downmix is " +
                "folded by the TV anyway; setting 2.0 keeps the mix predictable.",
            actionLabel = com.nuvio.tv.core.ui.trDe("2.0 festlegen"),
            apply = {
                setDownmixEnabled(true)
                setAudioOutputChannels(AudioOutputChannels.CHANNELS_2_0)
            }
        )
    }
    return suggestions
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
