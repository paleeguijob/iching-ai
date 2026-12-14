package com.iching.ai.feature.share

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import com.iching.ai.ui.layout.LocalSideBack
import com.iching.ai.ui.layout.SideBackState
import com.iching.ai.ui.theme.ZenMotion

/**
 * A page that opens on its card: [card] over [page], moving as the rest of the app does (see [ZenMotion]).
 *
 * The first time the card shows it fades in where it stands, as it replaces the cast or the draw. After that
 * the card is the page before [page]: "read in full" pushes [page] in from the end edge over the card, which
 * drifts a quarter of the way out, and back pops it off again. The card stays composed once shown, so coming
 * back to it neither replays its entrance nor decodes its pictures again.
 */
@Composable
fun CardPageHost(
    cardOpen: Boolean,
    modifier: Modifier = Modifier,
    card: @Composable () -> Unit,
    page: @Composable () -> Unit,
) {
    // Until the card has first settled, it fades; from then on the two pages slide.
    var sliding by rememberSaveable { mutableStateOf(false) }
    var everOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(cardOpen) { if (cardOpen) everOpened = true }
    val shown = everOpened || cardOpen
    val transition = updateTransition(cardOpen, label = "card page")
    val open by transition.animateFloat(transitionSpec = { ZenMotion.push() }, label = "card") { if (it) 1f else 0f }
    // currentState turns to open only once the card has finished coming in, not the frame the request is made.
    LaunchedEffect(transition.currentState) {
        if (transition.currentState) sliding = true
    }
    val moving = transition.isRunning
    val covered = remember { SideBackState() }

    Box(modifier.fillMaxSize().clipToBounds()) {
        // The page: still under the card while the card first fades in; above it, sliding, from then on.
        Box(
            Modifier
                .fillMaxSize()
                .zIndex(if (sliding) 1f else 0f)
                .graphicsLayer {
                    if (sliding) {
                        translationX = open * size.width
                        // Off screen behind the open card: skip drawing it at all.
                        alpha = if (open >= 1f) 0f else 1f
                    }
                    compositingStrategy = if (moving) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                },
        ) { page() }
        if (shown) {
            Box(
                Modifier
                    .fillMaxSize()
                    .zIndex(if (sliding) 0f else 1f)
                    .graphicsLayer {
                        if (sliding) {
                            // Fully covered, it moves well off screen too, so no tap can reach it under the page.
                            translationX = if (open <= 0f) -2f * size.width else -(1f - open) * size.width / ZenMotion.PARALLAX
                        } else {
                            alpha = open
                        }
                        compositingStrategy = if (moving) CompositingStrategy.Offscreen else CompositingStrategy.Auto
                    },
            ) {
                // Under the page, the card stays composed but its cross must not take the side strip from the page.
                CompositionLocalProvider(LocalSideBack provides if (cardOpen) LocalSideBack.current else covered) { card() }
            }
        }
    }
}
