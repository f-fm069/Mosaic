package com.nuvio.tv.core.ui

import com.nuvio.tv.core.util.withAppLocale
import java.util.Locale

/**
 * Mosaic: a text in the TV's language for places that never had translations (the Sport hub and
 * a few Mosaic screens): German on a German TV, English everywhere else.
 */
fun tr(en: String, de: String): String = if (Locale.getDefault().language == "de") de else en

/**
 * Mosaic: a translated text for code that has no Compose or Android context at hand (Nuvio's
 * Live TV screens were changed to fixed English texts in 1.2.0-beta.5; this brings their
 * translations back). Follows the app's language; [en] is used until the app has started.
 */
object MosaicStrings {
    @Volatile private var app: android.content.Context? = null
    @Volatile private var cachedTag: String? = null
    @Volatile private var cached: android.content.Context? = null

    fun init(context: android.content.Context) { app = context.applicationContext }

    internal fun context(): android.content.Context? {
        val a = app ?: return null
        val tag = com.nuvio.tv.LocaleCache.localeTag
        val c = cached
        if (c != null && tag == cachedTag) return c
        return runCatching { a.withAppLocale() }.getOrNull()
            ?.also { cached = it; cachedTag = tag }
    }
}

fun str(id: Int, en: String): String =
    MosaicStrings.context()?.let { runCatching { it.getString(id) }.getOrNull() } ?: en
