package com.nuvio.tv.core.tmdb

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Mosaic: the TMDB key is the user's own, typed in Settings (Filme und Serien → TMDB). There is no
 * key built into the app any more. Read it with [get] wherever a TMDB request is made.
 */
object TmdbKey {
    private const val PREFS = "mosaic_tmdb"
    private const val KEY = "api_key"

    @Volatile private var appContext: Context? = null
    @Volatile private var cached: String? = null
    private val _state = MutableStateFlow("")

    /** The key now (empty when none is set); for screens that show whether one is set. */
    val state: StateFlow<String> = _state.asStateFlow()

    fun init(context: Context) {
        appContext = context.applicationContext
        cached = null
        _state.value = get()
    }

    /** The user's key, or an empty string. */
    fun get(): String {
        cached?.let { return it }
        val ctx = appContext ?: return ""
        val value = runCatching {
            ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "").orEmpty().trim()
        }.getOrDefault("")
        cached = value
        return value
    }

    fun hasKey(): Boolean = get().isNotBlank()

    fun set(value: String) {
        val clean = value.trim()
        appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)?.edit()?.putString(KEY, clean)?.apply()
        cached = clean
        _state.value = clean
    }

    /** The key with all but its last four characters hidden, for showing in a row. */
    fun masked(value: String = get()): String =
        if (value.length <= 4) "••••" else "•".repeat(minOf(value.length - 4, 12)) + value.takeLast(4)
}
