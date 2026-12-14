package com.nuvio.tv.core.ui

import android.app.ActivityManager
import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Mosaic: "Verbesserte Darstellung und Effekte" (Settings → Appearance).
 *
 * AUTO (the default) looks at the device: enough memory and cores → effects on. YES always has
 * them, NO never (pages, pictures and info switch at once, nothing is preloaded). The menu slides
 * in either way, and Android's own "animations off" switch turns the effects off too.
 */
object MosaicEffects {
    enum class Mode(val key: String) { AUTO("auto"), ON("on"), OFF("off") }

    private const val PREFS = "mosaic_effects"
    private const val KEY = "mode"

    var mode: Mode by mutableStateOf(Mode.AUTO)
        private set

    /** What the device can do, worked out once at start. */
    private var capable: Boolean = true
    private var systemAnimationsOff: Boolean = false

    /** Whether the smooth effects are on right now (read from composables; it's state). */
    val enabled: Boolean
        get() = !systemAnimationsOff && when (mode) {
            Mode.ON -> true
            Mode.OFF -> false
            Mode.AUTO -> capable
        }

    fun init(context: Context) {
        val app = context.applicationContext
        mode = runCatching {
            val saved = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            Mode.entries.firstOrNull { it.key == saved }
        }.getOrNull() ?: Mode.AUTO
        capable = runCatching {
            val am = app.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }
            val cores = Runtime.getRuntime().availableProcessors()
            // A Shield has 3 GB and 4 cores; small sticks often 1-1.5 GB or report "low RAM".
            !am.isLowRamDevice && info.totalMem >= 2_400L * 1024 * 1024 && cores >= 4
        }.getOrDefault(true)
        systemAnimationsOff = runCatching {
            Settings.Global.getFloat(app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }

    fun set(context: Context, value: Mode) {
        mode = value
        runCatching {
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(KEY, value.key).apply()
        }
    }
}
