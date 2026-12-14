package com.iching.ai.ui.layout

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One page as on any phone, two facing pages like an open scripture, or one tall page (a tablet stood up, a fold lying flat). */
enum class LayoutMode { COMPACT, BOOK, TALL }

enum class SideEdge { LEFT, RIGHT }

/** The screen's fold, in window coordinates: across the width when [vertical], else down the height. */
data class Fold(val vertical: Boolean, val start: Dp, val end: Dp, val halfOpen: Boolean)

/**
 * What the device says about itself. [barEdge] is where iOS keeps its vertical bar (the clock and camera sit
 * above it), [barTop] where the free part of that strip begins.
 */
data class Posture(val fold: Fold? = null, val barEdge: SideEdge? = null, val barTop: Dp = 0.dp)

/**
 * A strip at the side for the tab bar. On iOS it is there [onEveryPage] and holds the back button too;
 * on Android only the tab pages have one.
 */
data class SideStrip(val edge: SideEdge, val width: Dp, val top: Dp, val onEveryPage: Boolean)

/**
 * How the app lays itself out in this window. The seam is where the two pages meet (BOOK, across the width)
 * or the two halves do (TALL, down the height); zero in COMPACT.
 */
data class WindowLayout(
    val mode: LayoutMode,
    val width: Dp,
    val height: Dp,
    val seamStart: Dp,
    val seamEnd: Dp,
    val halfOpen: Boolean,
    val strip: SideStrip?,
)

private val COMPACT_BELOW = 600.dp
private val BOOK_FROM = 720.dp
private val MIN_PAGE = 280.dp
private val STRIP_WIDTH = 84.dp

/**
 * Decides from the window and its fold alone, never from the device's name or orientation: in split screen an
 * open foldable is just a phone-sized window. A fold that leaves less than a page beside it is ignored.
 */
fun windowLayout(
    width: Dp,
    height: Dp,
    posture: Posture,
    safeLeft: Dp,
    safeRight: Dp,
    stripInBook: Boolean,
): WindowLayout {
    val fold = posture.fold?.takeIf { f ->
        val size = if (f.vertical) width else height
        f.start >= MIN_PAGE && size - f.end >= MIN_PAGE
    }
    val mode = when {
        width < COMPACT_BELOW -> LayoutMode.COMPACT
        width >= BOOK_FROM && (fold?.vertical ?: (width >= height)) -> LayoutMode.BOOK
        else -> LayoutMode.TALL
    }
    val middle = when (mode) {
        LayoutMode.COMPACT -> 0.dp
        LayoutMode.BOOK -> width / 2
        LayoutMode.TALL -> height / 2
    }
    val seam = fold?.takeIf { mode != LayoutMode.COMPACT && it.vertical == (mode == LayoutMode.BOOK) }
    val strip = when {
        posture.barEdge != null -> {
            val safe = if (posture.barEdge == SideEdge.LEFT) safeLeft else safeRight
            SideStrip(posture.barEdge, maxOf(STRIP_WIDTH, safe), posture.barTop, onEveryPage = true)
        }
        stripInBook && mode == LayoutMode.BOOK -> SideStrip(SideEdge.LEFT, STRIP_WIDTH, 0.dp, onEveryPage = false)
        else -> null
    }
    return WindowLayout(
        mode = mode,
        width = width,
        height = height,
        seamStart = seam?.start ?: middle,
        seamEnd = seam?.end ?: middle,
        halfOpen = seam?.halfOpen == true,
        strip = strip,
    )
}

/** The whole window's layout; the same everywhere in the app, so dialogs and the tab bar can place themselves. */
val LocalWindowLayout = staticCompositionLocalOf {
    WindowLayout(LayoutMode.COMPACT, 0.dp, 0.dp, 0.dp, 0.dp, halfOpen = false, strip = null)
}

/** What the page being drawn should look like: COMPACT inside either page of a book and inside a tall page's column. */
val LocalLayoutMode = staticCompositionLocalOf { LayoutMode.COMPACT }
