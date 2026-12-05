package com.iching.ai.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween

/**
 * The app's one way of moving between pages, so every change of page reads the same:
 * - a push slides the new page in from the end edge while the old one drifts a quarter of the way out to the
 *   start edge, and back is the same in reverse ([push], [PARALLAX]);
 * - pages side by side, the tabs, cross-fade in place without sliding ([fadeIn], [fadeOut]);
 * - something that replaces what is on screen in place, as the card over a new reading, fades through.
 */
object ZenMotion {
    const val PUSH_MILLIS = 300
    const val FADE_IN_MILLIS = 220
    const val FADE_OUT_MILLIS = 120

    /** How far the page underneath drifts, as a share of the width. */
    const val PARALLAX = 4

    fun <T> push(): FiniteAnimationSpec<T> = tween(PUSH_MILLIS, easing = FastOutSlowInEasing)

    /** The incoming tab waits for the outgoing one to clear, so the two never show at half strength together. */
    fun <T> fadeIn(): FiniteAnimationSpec<T> = tween(FADE_IN_MILLIS, delayMillis = FADE_OUT_MILLIS / 2)
    fun <T> fadeOut(): FiniteAnimationSpec<T> = tween(FADE_OUT_MILLIS)
}
