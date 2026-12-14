package com.nuvio.tv.core.ui

import java.util.Locale

/**
 * Mosaic: a text in the TV's language for places that never had translations (the Sport hub and
 * a few Mosaic screens): German on a German TV, English everywhere else.
 */
fun tr(en: String, de: String): String = if (Locale.getDefault().language == "de") de else en
