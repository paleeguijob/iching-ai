package com.iching.ai.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Keeps content clear of the top and side safe areas. Use it where a page used `statusBarsPadding()`,
 * after the page's background, so the background still reaches every edge.
 *
 * A side inset is not a landscape-only case: on the foldable iPhone Duo the status bar stands upright
 * on one side, so one edge carries a large inset and the other none. Each edge keeps its own value.
 */
fun Modifier.safeTopPadding(): Modifier =
    composed { windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)) }

/**
 * Keeps content clear of the top safe area only, for a page whose sheet reaches the side edges: the top bar,
 * the content on the field and the sheet's content each keep the sides clear with [safeHorizontalPadding].
 */
fun Modifier.safeTopOnlyPadding(): Modifier =
    composed { windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)) }

/** Keeps content clear of the side safe areas, for a body that sits below a header already padded at the top. */
fun Modifier.safeHorizontalPadding(): Modifier =
    composed { windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)) }

/**
 * [horizontal] on each side plus the side safe areas, as padding values: for a lazy list's contentPadding, or a column
 * whose first child is a head that bleeds to the screen edges ([bleedPastSafeSides]). Unlike [safeHorizontalPadding]
 * it consumes nothing, so such a head still pads its own words clear with [safeTopPadding]. Don't use it under a
 * parent that already keeps the sides clear, or the inset counts twice.
 */
@Composable
fun safeSidePadding(horizontal: Dp = 0.dp, top: Dp = 0.dp, bottom: Dp = 0.dp): PaddingValues {
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).asPaddingValues()
    val direction = LocalLayoutDirection.current
    return PaddingValues(
        start = horizontal + sides.calculateStartPadding(direction),
        top = top,
        end = horizontal + sides.calculateEndPadding(direction),
        bottom = bottom,
    )
}

/** The widest a column of text and controls grows on a wide window, such as an unfolded iPhone Duo. */
val ReadableWidth: Dp = 600.dp

/** Centers the content and caps its width at [max], so lines and buttons stay a comfortable length on a wide window. */
fun Modifier.readableWidth(max: Dp = ReadableWidth): Modifier =
    fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()
