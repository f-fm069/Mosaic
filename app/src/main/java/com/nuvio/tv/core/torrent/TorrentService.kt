package com.nuvio.tv.core.torrent

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Mosaic: torrent playback is not part of Mosaic (removed in 0.28.0 together with its ~11 MB
 * engine). This placeholder keeps the shared playback code compiling; starting a torrent fails
 * with a clear message instead.
 */
@Singleton
class TorrentService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val torrentSettings: TorrentSettings
) {
    private val _state = MutableStateFlow<TorrentState>(TorrentState.Idle)
    val state: StateFlow<TorrentState> = _state.asStateFlow()
    private val _cacheState = MutableStateFlow(TorrentCacheState())
    val cacheState: StateFlow<TorrentCacheState> = _cacheState.asStateFlow()

    suspend fun startStream(
        infoHash: String,
        fileIdx: Int?,
        filename: String? = null,
        trackers: List<String> = emptyList()
    ): String {
        throw IllegalStateException(
            com.nuvio.tv.core.ui.tr(
                "Torrent playback is not available in Mosaic",
                "Torrent-Wiedergabe gibt es in Mosaic nicht"
            )
        )
    }

    suspend fun clearCache(): TorrentCacheClearResult = TorrentCacheClearResult(0L, 0L, 0L)

    fun stopStream() {}

    fun shutdown() {}
}
