package com.iching.ai.ui.layout

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How far the window goes on past this page's left and right: the strip a folded phone keeps beside it, else nothing. */
internal val LocalStripReach = compositionLocalOf { 0.dp to 0.dp }

/**
 * Lays a page's ground out over the strip beside it as well, so its colours run to the window's edge. Put it
 * before the background (or the scroll container that holds it) and [outOfStrip] after, around the contents.
 */
@Composable
fun Modifier.intoStrip(): Modifier {
    val (left, right) = LocalStripReach.current
    if (left == 0.dp && right == 0.dp) return this
    return widened(left, right)
}

/** Keeps the contents of a ground laid out by [intoStrip] clear of the strip. */
@Composable
fun Modifier.outOfStrip(): Modifier {
    val (left, right) = LocalStripReach.current
    if (left == 0.dp && right == 0.dp) return this
    return absolutePadding(left = left, right = right)
}

/** [outOfStrip] for a lazy list laid out by [intoStrip], added to the padding of its own. */
@Composable
fun stripPadding(horizontal: Dp, bottom: Dp): PaddingValues {
    val (left, right) = LocalStripReach.current
    return PaddingValues.Absolute(left = horizontal + left, right = horizontal + right, bottom = bottom)
}

private fun Modifier.widened(left: Dp, right: Dp): Modifier = layout { measurable, constraints ->
    val start = left.roundToPx()
    val extra = start + right.roundToPx()
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(placeable.width - extra, placeable.height) { placeable.place(-start, 0) }
}
