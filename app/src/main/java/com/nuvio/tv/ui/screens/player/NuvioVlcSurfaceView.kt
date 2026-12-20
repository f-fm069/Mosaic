package com.nuvio.tv.ui.screens.player

import android.content.Context
import android.widget.FrameLayout
import com.nuvio.tv.core.audio.SevenBandEqualizerProfile

/**
 * Mosaic: libVLC is not part of Mosaic (it was experimental, used only for movies/series and made
 * the app ~46 MB larger). This placeholder keeps the old player code compiling; VLC is never chosen
 * as engine any more (see InternalPlayerEngine handling), so none of this runs.
 */
class NuvioVlcSurfaceView @JvmOverloads constructor(
    context: Context
) : FrameLayout(context) {

    data class State(
        val isPlaying: Boolean = false,
        val isBuffering: Boolean = true,
        val isEnded: Boolean = false,
        val durationMs: Long = 0L,
        val positionMs: Long = 0L,
        val isLive: Boolean = false,
        val error: String? = null
    )

    data class MediaConfig(
        val networkCachingMs: Int = 1500,
        val liveCachingMs: Int = 1500,
        val hardwareDecoding: Boolean = true,
        val passthrough: Boolean = false,
        val audioChannels: Int? = null,
        val subtitlesDisabled: Boolean = false
    )

    var onStateChanged: ((State) -> Unit)? = null
    var onTracksChanged: (() -> Unit)? = null

    fun ensureInitialized() {}
    fun setMedia(
        url: String,
        headers: Map<String, String>,
        startPositionMs: Long = 0L,
        audioUrl: String? = null,
        config: MediaConfig = MediaConfig()
    ) {
        onStateChanged?.invoke(State(isBuffering = false, error = "VLC is not available in Mosaic"))
    }
    fun setPaused(paused: Boolean) {}
    fun setSevenBandEqualizerProfile(profile: SevenBandEqualizerProfile) {}
    fun isPlayingNow(): Boolean = false
    fun isBufferingNow(): Boolean = false
    fun hasRenderedFrame(): Boolean = false
    fun isEndedNow(): Boolean = false
    fun currentError(): String? = null
    fun currentPositionMs(): Long = 0L
    fun durationMs(): Long = 0L
    fun isLiveStreamNow(): Boolean = false
    fun isSeekableNow(): Boolean = false
    fun seekToMs(positionMs: Long) {}
    fun setPlaybackSpeed(speed: Float) {}
    fun setSubtitleDelayMs(delayMs: Int) {}
    fun setAudioDelayMs(delayMs: Int) {}
    fun audioTrackInfos(): List<TrackInfo> = emptyList()
    fun subtitleTrackInfos(): List<TrackInfo> = emptyList()
    fun selectAudioTrackById(trackId: Int): Boolean = false
    fun selectSubtitleTrackById(trackId: Int): Boolean = false
    fun addSubtitleFile(path: String): Boolean = false
    fun setAspectMode(mode: AspectMode, crop: AspectCrop = AspectCrop.Zero) {}
    fun releasePlayer() {}
    fun describe(): String = "vlc removed"
}
