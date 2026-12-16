package com.iching.ai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The tab marks: plain line shapes in one stroke weight, drawn here rather than taken from a stock icon set. */
enum class TabGlyph { HOME, BOOK, NOTEBOOK, MORE }

/** One tab of [InkTabBar]. */
class InkTab(val glyph: TabGlyph, val label: String)

/**
 * A floating capsule tab bar. Idle marks are ink outlines; the open tab's mark fills with cinnabar from the
 * bottom up, like ink soaking into paper, and lands with a small spring. A soft wash shows under the finger
 * while a tab is pressed, and the capsule swells a touch with it.
 */
@Composable
fun InkTabBar(tabs: List<InkTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val swell = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = swell.value; scaleY = swell.value }
                .shadow(10.dp, shape, ambientColor = ZenColors.InkBlack.copy(alpha = 0.2f), spotColor = ZenColors.InkBlack.copy(alpha = 0.2f))
                .clip(shape)
                .background(ZenColors.current.card)
                .border(1.dp, ZenColors.current.outlineVariant, shape)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                InkTabItem(
                    tab = tab,
                    selected = index == selectedIndex,
                    onPressChange = { pressed ->
                        scope.launch { swell.animateTo(if (pressed) 1.012f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) }
                    },
                    onClick = { onSelect(index) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** The same capsule standing up at the side of the window, for a screen with two pages or a strip of its own. */
@Composable
fun InkTabRail(tabs: List<InkTab>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val swell = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(InkTabRailWidth / 2)
    Column(
        modifier
            .width(InkTabRailWidth)
            .graphicsLayer { scaleX = swell.value; scaleY = swell.value }
            .shadow(10.dp, shape, ambientColor = ZenColors.InkBlack.copy(alpha = 0.2f), spotColor = ZenColors.InkBlack.copy(alpha = 0.2f))
            .clip(shape)
            .background(ZenColors.current.card)
            .border(1.dp, ZenColors.current.outlineVariant, shape)
            .padding(horizontal = 2.dp, vertical = 6.dp),
    ) {
        tabs.forEachIndexed { index, tab ->
            InkTabItem(
                tab = tab,
                selected = index == selectedIndex,
                onPressChange = { pressed ->
                    scope.launch { swell.animateTo(if (pressed) 1.012f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)) }
                },
                onClick = { onSelect(index) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
                labelLines = 2,
            )
        }
    }
}

private val InkTabRailWidth = 70.dp

@Composable
private fun InkTabItem(
    tab: InkTab,
    selected: Boolean,
    onPressChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
    labelLines: Int = 1,
) {
    val interaction = remember { MutableInteractionSource() }
    val wash = remember { Animatable(0f) }
    val ink = remember { Animatable(if (selected) 1f else 0f) }
    val bounce = remember { Animatable(1f) }
    val tint by animateColorAsState(if (selected) ZenColors.CinnabarRed else ZenColors.InkFaint, tween(220), label = "tabTint")

    // The wash comes in under the finger and lingers a beat after release, as in a brush lifting off.
    LaunchedEffect(interaction) {
        interaction.interactions.collect { event ->
            when (event) {
                is PressInteraction.Press -> {
                    onPressChange(true)
                    launch { wash.animateTo(1f, tween(120)) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    onPressChange(false)
                    launch {
                        delay(260)
                        wash.animateTo(0f, tween(320))
                    }
                }
            }
        }
    }
    // Opening a tab inks its mark in and lands it with a spring; leaving drains it quickly.
    LaunchedEffect(selected) {
        if (selected) {
            launch { ink.animateTo(1f, tween(420)) }
            bounce.snapTo(0.78f)
            bounce.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMediumLow))
        } else {
            ink.animateTo(0f, tween(180))
        }
    }

    Box(
        modifier
            .clip(RoundedCornerShape(percent = 50))
            .selectable(selected = selected, interactionSource = interaction, indication = null, role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = wash.value }
                .background(ZenColors.InkBlack.copy(alpha = 0.07f), RoundedCornerShape(percent = 50)),
        )
        Column(Modifier.padding(vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val paper = ZenColors.current.card
            Canvas(
                Modifier
                    .size(26.dp)
                    .graphicsLayer {
                        scaleX = bounce.value
                        scaleY = bounce.value
                        // A small lift as it lands, so the mark seems to hop into place.
                        translationY = (1f - bounce.value) * 10.dp.toPx()
                    },
            ) {
                drawGlyph(tab.glyph, tint, paper, ink.value)
            }
            Spacer(Modifier.height(2.dp))
            Text(
                tab.label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = labelLines,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Draws [glyph] on a 24-unit grid. The outline is always there; [ink] (0..1) floods the filled shape from the
 * bottom, and the details are cut back out of it in [paper] so the filled mark still reads.
 */
private fun DrawScope.drawGlyph(glyph: TabGlyph, color: Color, paper: Color, ink: Float) {
    val unit = size.minDimension / 24f
    scale(unit, pivot = Offset.Zero) {
        val stroke = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thin = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val shapes = glyphShapes(glyph)
        // The outline goes down first, so the ink floods over its inner lines and the cut-outs stay clean.
        shapes.outline.forEach { drawPath(it, color, style = stroke) }
        if (ink > 0.01f) {
            // Rises from the bottom of the mark (y=21) to the top (y=3).
            val top = 21f - 18f * ink
            clipRect(top = top) {
                shapes.fill.forEach { drawPath(it, color) }
                shapes.cutouts.forEach { drawPath(it, paper, style = thin) }
            }
        }
        // A paper halo under the brush keeps it clear of the page beneath, inked or not.
        shapes.always.forEach { drawPath(it, paper, style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
        shapes.always.forEach { drawPath(it, color, style = stroke) }
    }
}

private class GlyphShapes(
    /** Strokes of the idle mark. */
    val outline: List<Path>,
    /** The solid that inks in when the tab opens. */
    val fill: List<Path>,
    /** Details drawn back over the solid in paper colour. */
    val cutouts: List<Path>,
    /** Strokes that stay on top in both states (the brush). */
    val always: List<Path> = emptyList(),
)

private val glyphCache = mutableMapOf<TabGlyph, GlyphShapes>()

private fun glyphShapes(glyph: TabGlyph): GlyphShapes = glyphCache.getOrPut(glyph) {
    when (glyph) {
        // A house: a peaked roof over a plain body; filled, a door shows through.
        TabGlyph.HOME -> {
            val house = Path().apply {
                moveTo(4.5f, 10.2f); lineTo(12f, 4.2f); lineTo(19.5f, 10.2f)
                lineTo(19.5f, 19.5f); lineTo(4.5f, 19.5f); close()
            }
            val door = Path().apply { moveTo(12f, 19f); lineTo(12f, 15f) }
            GlyphShapes(outline = listOf(house), fill = listOf(house), cutouts = listOf(door))
        }
        // An open book: two pages meeting at the spine.
        TabGlyph.BOOK -> {
            val pages = Path().apply {
                moveTo(12f, 7f); cubicTo(9.6f, 5.4f, 6.6f, 5f, 3.5f, 5.5f); lineTo(3.5f, 18.2f)
                cubicTo(6.6f, 17.7f, 9.6f, 18.1f, 12f, 19.5f)
                cubicTo(14.4f, 18.1f, 17.4f, 17.7f, 20.5f, 18.2f); lineTo(20.5f, 5.5f)
                cubicTo(17.4f, 5f, 14.4f, 5.4f, 12f, 7f); close()
            }
            val spine = Path().apply { moveTo(12f, 7.6f); lineTo(12f, 18.8f) }
            GlyphShapes(outline = listOf(pages, spine), fill = listOf(pages), cutouts = listOf(spine))
        }
        // A notebook with its binding down the left.
        TabGlyph.NOTEBOOK -> {
            val cover = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(5.5f, 3.5f, 18.5f, 20.5f, CornerRadius(2.2f))) }
            val binding = Path().apply { moveTo(9f, 3.8f); lineTo(9f, 20.2f) }
            val lines = Path().apply { moveTo(9f, 4.2f); lineTo(9f, 19.8f); moveTo(11.8f, 9f); lineTo(15.4f, 9f) }
            GlyphShapes(outline = listOf(cover, binding), fill = listOf(cover), cutouts = listOf(lines))
        }
        // Four rounded squares: everything else.
        TabGlyph.MORE -> {
            val squares = Path().apply {
                for ((x, y) in listOf(4.5f to 4.5f, 13.5f to 4.5f, 4.5f to 13.5f, 13.5f to 13.5f)) {
                    addRoundRect(androidx.compose.ui.geometry.RoundRect(x, y, x + 6f, y + 6f, CornerRadius(1.6f)))
                }
            }
            GlyphShapes(outline = listOf(squares), fill = listOf(squares), cutouts = emptyList())
        }
    }
}
