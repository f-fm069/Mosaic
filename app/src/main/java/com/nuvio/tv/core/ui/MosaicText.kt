package com.nuvio.tv.core.ui

import com.nuvio.tv.core.util.withAppLocale
import java.util.Locale

/**
 * Mosaic: a text in the TV's language for places that never had translations (the Sport hub and
 * a few Mosaic screens): German on a German TV, English everywhere else.
 */
fun tr(en: String, de: String): String = when (val lang = mosaicUiLanguage()) {
    "de" -> de
    "sl", "bs", "hr" -> MosaicTrSlavic[en]?.get(slavicIndex(lang)) ?: en
    else -> en
}

/** Mosaic 0.29: the same with Slovenian, Bosnian and Croatian given in place (texts with values in them). */
fun tr(en: String, de: String, sl: String, bs: String, hr: String): String = when (mosaicUiLanguage()) {
    "de" -> de
    "sl" -> sl
    "bs" -> bs
    "hr" -> hr
    else -> en
}

/**
 * Mosaic 0.29.1: a text that was written in German only (settings pages, calendar, sports, Live TV
 * messages), in the app's language: German, English, Slovenian, Bosnian or Croatian.
 */
fun trDe(de: String): String {
    val lang = mosaicUiLanguage()
    if (lang == "de") return de
    val t = MosaicTrGerman[de] ?: return de
    return when (lang) {
        "sl" -> t[1]
        "bs" -> t[2]
        "hr" -> t[3]
        else -> t[0]
    }
}

private fun slavicIndex(lang: String): Int = when (lang) {
    "sl" -> 0
    "hr" -> 2
    else -> 1
}

/**
 * Mosaic: the language the app shows, not the TV's. The app's own language (Settings) wins;
 * only when none is set does the TV's language count. (Before 0.29 this read the TV's language
 * only, so a German app on an English TV showed these texts in English.)
 */
internal fun mosaicUiLanguage(): String {
    val tag = com.nuvio.tv.LocaleCache.localeTag
    if (tag.isNotBlank() && tag != com.nuvio.tv.LocaleCache.UNSET) {
        val lang = runCatching { Locale.forLanguageTag(tag).language }.getOrNull()
        if (!lang.isNullOrBlank()) return lang
    }
    return Locale.getDefault().language
}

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
