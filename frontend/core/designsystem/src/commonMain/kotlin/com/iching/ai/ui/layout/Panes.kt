package com.iching.ai.ui.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.theme.ZenSpacing

/** The widest a single column gets on a tall window. */
val TallColumnWidth = 560.dp

/** The corner of the right-hand page where it meets the fold, as on the sheets of a phone. */
private val PageCorner = 28.dp

/** Whether this page is a tab's main page, which shares the window with the tab bar. */
val LocalOnTabPage = staticCompositionLocalOf { false }

/**
 * What a page keeps clear on the window's left and right: the strip where this page has one, else the safe area.
 * iOS counts its strip in the safe area already; the one this app adds on Android stands beside it.
 */
internal fun sideInsets(layout: WindowLayout, onTabPage: Boolean, safeLeft: Dp, safeRight: Dp): Pair<Dp, Dp> {
    val strip = layout.strip?.takeIf { it.onEveryPage || onTabPage } ?: return safeLeft to safeRight
    fun beside(edge: SideEdge, safe: Dp) = when {
        strip.edge != edge -> safe
        strip.onEveryPage -> maxOf(strip.width, safe)
        else -> strip.width + safe
    }
    return beside(SideEdge.LEFT, safeLeft) to beside(SideEdge.RIGHT, safeRight)
}

@Composable
private fun currentSideInsets(): Pair<Dp, Dp> {
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing
    return sideInsets(
        layout = LocalWindowLayout.current,
        onTabPage = LocalOnTabPage.current,
        safeLeft = with(density) { safe.getLeft(this, direction).toDp() },
        safeRight = with(density) { safe.getRight(this, direction).toDp() },
    )
}

/**
 * Two facing pages that meet at the fold: [left] on the warm field holds what is asked and what is happening,
 * [right] on the sheet holds the text and the main buttons. The grounds reach the window's edges, the contents
 * stay off the side strip. Inside, each page is laid out like a phone's.
 *
 * Keep scroll positions, text and open sheets above the point where a screen chooses this layout: folding the
 * phone swaps the layout, and whatever was remembered inside it goes with it.
 */
@Composable
fun BookPanes(
    modifier: Modifier = Modifier,
    left: @Composable BoxScope.() -> Unit,
    right: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize().background(warmColors().field)) {
        BookPage(SideEdge.LEFT, content = left)
        BookPage(SideEdge.RIGHT, content = right)
    }
}

/**
 * One of the two facing pages of [BookPanes], for a screen whose two parts lie over each other on a phone and
 * stand side by side here: with no [side] it is the whole window and paints nothing. The [content] keeps its one
 * place in the composition either way, so folding the phone keeps what it had remembered.
 * [modifier] is applied inside the page's bounds, on a ground the caller may fade or move its content over.
 */
@Composable
fun BookPage(side: SideEdge?, modifier: Modifier = Modifier, zIndex: Float = 0f, content: @Composable BoxScope.() -> Unit) {
    val layout = LocalWindowLayout.current
    val sheet = warmColors().sheet
    val (leftInset, rightInset) = currentSideInsets()
    val bounds = when (side) {
        null -> Modifier.fillMaxSize()
        SideEdge.LEFT -> Modifier.width(layout.seamStart).fillMaxHeight().absolutePadding(left = leftInset)
        SideEdge.RIGHT ->
            Modifier
                .absoluteOffset(x = layout.seamEnd)
                .width(layout.width - layout.seamEnd)
                .fillMaxHeight()
                .clip(RoundedCornerShape(topStart = PageCorner, bottomStart = PageCorner))
                .background(sheet)
                .absolutePadding(right = rightInset)
    }
    val order = if (side == null) Modifier else Modifier.semantics {
        isTraversalGroup = true
        traversalIndex = if (side == SideEdge.LEFT) 0f else 1f
    }
    Box(Modifier.zIndex(zIndex).then(bounds).then(order).then(modifier)) {
        CompositionLocalProvider(LocalLayoutMode provides if (side == null) LocalLayoutMode.current else LayoutMode.COMPACT) { content() }
    }
}

/**
 * One page's contents, centred in the room there is and scrolling once they are taller. The column is as tall as
 * its place, so weights inside it work.
 */
@Composable
fun CentredScroll(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = ZenSpacing.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            content = content,
        )
    }
}

/** On two pages, the title on the left and [content] on the right; on a phone just [content], under the screen's own title. */
@Composable
fun TitledPages(topBar: @Composable () -> Unit, content: @Composable () -> Unit) {
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(left = { topBar() }, right = { Box(Modifier.fillMaxSize().statusBarsPadding()) { content() } })
    } else {
        content()
    }
}

/** Where a passing message floats: over the right-hand page on two pages, else over the whole window. It paints nothing. */
@Composable
fun MessageArea(content: @Composable BoxScope.() -> Unit) {
    val layout = LocalWindowLayout.current
    val rightInset = currentSideInsets().second
    val book = LocalLayoutMode.current == LayoutMode.BOOK
    Box(Modifier.fillMaxSize().then(if (book) Modifier.absolutePadding(left = layout.seamEnd, right = rightInset) else Modifier), content = content)
}

/** The same two pages one above the other, for a phone lying half folded on a table: [top] to watch, [bottom] to touch. */
@Composable
fun TabletopPanes(
    modifier: Modifier = Modifier,
    top: @Composable BoxScope.() -> Unit,
    bottom: @Composable BoxScope.() -> Unit,
) {
    val layout = LocalWindowLayout.current
    val (field, sheet) = warmColors()
    val (leftInset, rightInset) = currentSideInsets()
    Box(modifier.fillMaxSize().background(field)) {
        Pane(0f, Modifier.fillMaxWidth().height(layout.seamStart).absolutePadding(left = leftInset, right = rightInset), top)
        Pane(
            1f,
            Modifier
                .absoluteOffset(y = layout.seamEnd)
                .fillMaxWidth()
                .height(layout.height - layout.seamEnd)
                .clip(RoundedCornerShape(topStart = PageCorner, topEnd = PageCorner))
                .background(sheet)
                .absolutePadding(left = leftInset, right = rightInset),
            bottom,
        )
    }
}

/** One page of the two, read aloud in order: the first page, the second, then the tab bar. */
@Composable
private fun Pane(order: Float, modifier: Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.semantics {
            isTraversalGroup = true
            traversalIndex = order
        },
    ) {
        CompositionLocalProvider(LocalLayoutMode provides LayoutMode.COMPACT) { content() }
    }
}

/**
 * For a page that draws its own two halves on a tall window ([PageFrame]'s `drawsTall`): while [enabled] its
 * [content] stands in the middle as one column, laid out like a phone's. Elsewhere it changes nothing, and
 * [content] keeps its one place in the composition, so turning or folding the phone never starts it over.
 */
@Composable
fun TallColumn(enabled: Boolean = true, content: @Composable () -> Unit) {
    val mode = LocalLayoutMode.current
    val column = enabled && mode == LayoutMode.TALL
    val (leftInset, rightInset) = currentSideInsets()
    Box(
        Modifier
            .fillMaxSize()
            .then(if (column) Modifier.background(warmColors().field).absolutePadding(left = leftInset, right = rightInset) else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.then(if (column) Modifier.widthIn(max = TallColumnWidth) else Modifier).fillMaxSize()) {
            CompositionLocalProvider(LocalLayoutMode provides if (column) LayoutMode.COMPACT else mode, content = content)
        }
    }
}

/**
 * Stands every page in the window: beside the strip on a folded phone that has one, in a column on a tall
 * window, and over the whole window when the page draws its own two panes ([drawsTall] for a tall window too).
 * A page shown on one of another page's two ([inPane]) already has its bounds, so it only passes them on.
 * [content] has one place in the composition whatever the layout, so folding never starts a page over.
 */
@Composable
fun PageFrame(drawsTall: Boolean = false, inPane: Boolean = false, content: @Composable () -> Unit) {
    val layout = LocalWindowLayout.current
    val (field, sheet) = warmColors()
    val mode = if (inPane) LocalLayoutMode.current else layout.mode
    val column = !inPane && layout.mode == LayoutMode.TALL && !drawsTall
    val besideStrip = !inPane && layout.strip?.onEveryPage == true && (layout.mode == LayoutMode.COMPACT || column)
    val (leftInset, rightInset) = currentSideInsets()
    Box(
        Modifier
            .fillMaxSize()
            .then(if (column) Modifier.background(field) else if (besideStrip) Modifier.background(sheet) else Modifier)
            .then(if (besideStrip) Modifier.absolutePadding(left = leftInset, right = rightInset) else Modifier),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.then(if (column) Modifier.widthIn(max = TallColumnWidth) else Modifier).fillMaxSize()) {
            CompositionLocalProvider(
                LocalLayoutMode provides if (column) LayoutMode.COMPACT else mode,
                // The sides of a column are field already; a page that fills what the strip leaves runs its own ground under it.
                LocalStripReach provides if (besideStrip && !column) leftInset to rightInset else 0.dp to 0.dp,
                content = content,
            )
        }
    }
}
