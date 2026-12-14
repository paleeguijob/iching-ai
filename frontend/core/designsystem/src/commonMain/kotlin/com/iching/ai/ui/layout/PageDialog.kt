package com.iching.ai.ui.layout

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenMotion
import com.iching.ai.ui.theme.ZenSpacing

/**
 * Where a dialog or a sheet may stand: the right-hand page of a book, the middle of a tall window, its lower half
 * when the phone lies half folded. Null keeps the platform's own placing, as on any phone.
 */
fun dialogBounds(layout: WindowLayout): DpRect? = when (layout.mode) {
    LayoutMode.COMPACT -> null
    LayoutMode.BOOK -> {
        val strip = layout.strip?.takeIf { it.onEveryPage && it.edge == SideEdge.RIGHT }?.width ?: 0.dp
        DpRect(left = layout.seamEnd, top = 0.dp, right = layout.width - strip, bottom = layout.height)
    }
    LayoutMode.TALL -> {
        val width = minOf(TallColumnWidth, layout.width)
        val left = (layout.width - width) / 2
        DpRect(left = left, top = if (layout.halfOpen) layout.seamEnd else 0.dp, right = left + width, bottom = layout.height)
    }
}

/** A dialog over the whole window, system bars included, so its content can be placed against the fold. */
internal expect fun wholeWindowDialog(dismissible: Boolean): DialogProperties

/**
 * A dialog that stands within [dialogBounds]: the dimmed backdrop covers the whole window, [content] stays off
 * the fold. A tap outside and the system's back close it unless it is not [dismissible] (an ad is running).
 * Only where [dialogBounds] is not null; elsewhere use the platform's dialog. [content] at the centre is kept
 * clear of the system bars and the keyboard; at the bottom it reaches the window's foot and pads itself.
 */
@Composable
fun PageDialog(
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    alignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit,
) {
    val layout = LocalWindowLayout.current
    val bounds = dialogBounds(layout) ?: DpRect(0.dp, 0.dp, layout.width, layout.height)
    Dialog(onDismissRequest = { if (dismissible) onDismiss() }, properties = wholeWindowDialog(dismissible)) {
        val density = LocalDensity.current
        val safe = WindowInsets.safeDrawing
        val top = maxOf(bounds.top, with(density) { WindowInsets.statusBars.getTop(this).toDp() })
        val foot = with(density) { safe.getBottom(this).toDp() }
        val bottom = if (alignment == Alignment.BottomCenter) bounds.bottom else minOf(bounds.bottom, layout.height - foot)
        Box(
            Modifier.fillMaxSize().pointerInput(dismissible, onDismiss) {
                detectTapGestures { if (dismissible) onDismiss() }
            },
        ) {
            Box(
                Modifier.absoluteOffset(bounds.left, top).size(bounds.width, (bottom - top).coerceAtLeast(0.dp)),
                contentAlignment = alignment,
            ) {
                // Its own taps stop here instead of closing it.
                Box(Modifier.pointerInput(Unit) { detectTapGestures { } }) { content() }
            }
        }
    }
}

/** [PageDialog] for what is a bottom sheet on a phone: full width, at the foot of the page, rising as it opens. */
@Composable
fun PageSheet(onDismiss: () -> Unit, dismissible: Boolean = true, content: @Composable () -> Unit) {
    PageDialog(onDismiss, dismissible, Alignment.BottomCenter) {
        val rise = remember { Animatable(1f) }
        LaunchedEffect(Unit) { rise.animateTo(0f, ZenMotion.push()) }
        Box(
            Modifier
                .graphicsLayer { translationY = rise.value * size.height }
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(ZenColors.PaperCream)
                .verticalScroll(rememberScrollState())
                .padding(top = ZenSpacing.lg),
        ) { content() }
    }
}
