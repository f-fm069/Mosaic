package com.nuvio.tv.livetv.branding

import com.nuvio.tv.R

/**
 * Nuvio One branding. The fork's own logo images sit next to Nuvio's (they don't replace
 * them), so Nuvio's artwork stays untouched and future Nuvio updates merge cleanly.
 */
object LiveTvBranding {
    const val APP_NAME = "Mosaic"
    const val TAGLINE = "All your entertainment. One app."

    /**
     * Mosaic runs with one profile and without the Nuvio account: no sign-in screen at the first
     * start, no "Who's watching?", and no Account, Profiles, Watch Party or Trakt/Simkl entries in
     * the settings. The code behind them stays, so setting these back turns everything on again.
     */
    const val SINGLE_PROFILE_MODE = true
    const val ACCOUNT_FEATURES = false

    /** The Nuvio One version of a theme's Nuvio wordmark. */
    fun iptvWordmark(nuvioWordmark: Int): Int = R.drawable.livetv_wordmark_iptv
}
