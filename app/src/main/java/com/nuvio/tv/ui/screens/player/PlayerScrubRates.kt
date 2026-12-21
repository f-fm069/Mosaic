package com.nuvio.tv.ui.screens.player

/**
 * Scrub / seek step sizes for remote D-pad and media keys.
 *
 * Mosaic 0.29: one press jumps 1 minute. Holding the key keeps jumping in steps you can follow:
 * first five more 1-minute steps, then 5-minute steps (five of them), then 10-minute steps.
 * Android TV remotes repeat a held key about every 50 ms, so only every [REPEATS_PER_STEP]th
 * repeat makes a step; the repeats in between return 0 (no move).
 */
object PlayerScrubRates {
    const val STEP_SHORT_MS = 60_000L
    const val STEP_MEDIUM_MS = 300_000L
    const val STEP_LONG_MS = 600_000L

    private const val REPEATS_PER_STEP = 6
    private const val SHORT_STEPS = 5
    private const val MEDIUM_STEPS = 5

    /**
     * The seek delta magnitude (always positive, or 0 for a repeat between two steps) for the
     * given key repeat count. Callers apply the sign for forward / backward.
     */
    fun stepMsForKeyRepeat(repeatCount: Int): Long {
        val count = repeatCount.coerceAtLeast(0)
        if (count == 0) return STEP_SHORT_MS
        if (count % REPEATS_PER_STEP != 0) return 0L
        val step = count / REPEATS_PER_STEP
        return when {
            step <= SHORT_STEPS -> STEP_SHORT_MS
            step <= SHORT_STEPS + MEDIUM_STEPS -> STEP_MEDIUM_MS
            else -> STEP_LONG_MS
        }
    }

    /** Signed delta for a left/rewind (negative) or right/forward (positive) scrub; 0 = no step. */
    fun deltaMsForKeyRepeat(repeatCount: Int, forward: Boolean): Long {
        val step = stepMsForKeyRepeat(repeatCount)
        return if (forward) step else -step
    }
}
