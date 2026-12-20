package com.iching.ai.feature.wish

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.theme.ZenSpacing

internal val TRAY_GAP = 8.dp
/** A picture on the tray gives way this far before the table does. */
internal val TRAY_PICTURE_MIN = 40.dp
private val TRAY_PICTURE_MAX = 60.dp
/** The table never gets narrower than this share of the page; past that the page scrolls. */
internal const val ALTAR_MIN_WIDTH = 0.55f

/** The altar's width for the [height] left to it on a page [full] wide. */
internal fun fittedAltarWidth(height: Float, full: Float): Float = (height * ALTAR_ASPECT).coerceIn(full * ALTAR_MIN_WIDTH, full)

/**
 * The offerings page in [room]: the [heading] on top, then the [altar] over its [tray] in the middle of what is left.
 * Where there is too little height the tray's pictures shrink first, then the table, so every offering stays in sight.
 * The tray's least height must be the one with its pictures at [TRAY_PICTURE_MIN], in [trayRows] rows.
 */
@Composable
internal fun FittedAltar(
    room: Dp,
    trayRows: Int,
    heading: @Composable () -> Unit,
    altar: @Composable () -> Unit,
    tray: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) = Layout(listOf(heading, altar, tray), modifier) { (head, table, below), constraints ->
    val width = constraints.maxWidth
    val gap = ZenSpacing.md.roundToPx()
    val h = head.single().measure(Constraints(maxWidth = width))
    val least = below.single().minIntrinsicHeight(width)
    val grow = (TRAY_PICTURE_MAX - TRAY_PICTURE_MIN).roundToPx() * trayRows
    val free = room.roundToPx() - h.height - 2 * gap
    val spare = free - least - (width / ALTAR_ASPECT).toInt()
    val trayHeight = least + spare.coerceIn(0, grow)
    val b = below.single().measure(Constraints.fixed(width, trayHeight))
    val a = table.single().measure(Constraints.fixedWidth(fittedAltarWidth((free - trayHeight).toFloat(), width.toFloat()).toInt()))
    val content = h.height + 2 * gap + a.height + b.height
    val height = maxOf(content, room.roundToPx())
    layout(width, height) {
        h.place(0, 0)
        val top = h.height + gap + (height - content) / 2
        a.place((width - a.width) / 2, top)
        b.place(0, top + a.height + gap)
    }
}
