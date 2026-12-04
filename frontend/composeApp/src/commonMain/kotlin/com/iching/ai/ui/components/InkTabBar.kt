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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The three tab marks, drawn in the app's own hand rather than taken from a stock icon set. */
enum class TabGlyph { PAVILION, SCROLL, BRUSH }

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
    val scope = androidx.compose.runtime.rememberCoroutineScope()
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

@Composable
private fun InkTabItem(
    tab: InkTab,
    selected: Boolean,
    onPressChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier,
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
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
        val stroke = Stroke(width = 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thin = Stroke(width = 1.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
        // A sala: an upswept roof on two pillars, with a door in the middle.
        TabGlyph.PAVILION -> {
            val roofCurve = Path().apply {
                moveTo(2.5f, 10.5f)
                cubicTo(6f, 9.6f, 9.2f, 7.2f, 12f, 4f)
                cubicTo(14.8f, 7.2f, 18f, 9.6f, 21.5f, 10.5f)
            }
            val frame = Path().apply {
                moveTo(5f, 10.5f); lineTo(19f, 10.5f)
                moveTo(7f, 10.5f); lineTo(7f, 19f)
                moveTo(17f, 10.5f); lineTo(17f, 19f)
                moveTo(7f, 13.5f); lineTo(17f, 13.5f)
                moveTo(4f, 19.5f); lineTo(20f, 19.5f)
            }
            val solid = Path().apply {
                moveTo(2.5f, 10.5f)
                cubicTo(6f, 9.6f, 9.2f, 7.2f, 12f, 4f)
                cubicTo(14.8f, 7.2f, 18f, 9.6f, 21.5f, 10.5f)
                close()
                addRoundRect(androidx.compose.ui.geometry.RoundRect(7f, 10f, 17f, 19.5f, CornerRadius(0.6f)))
            }
            val door = Path().apply {
                moveTo(10.5f, 19f); lineTo(10.5f, 15.8f)
                quadraticTo(12f, 14.6f, 13.5f, 15.8f); lineTo(13.5f, 19f)
                moveTo(8.6f, 12f); lineTo(15.4f, 12f)
            }
            GlyphShapes(outline = listOf(roofCurve, frame), fill = listOf(solid), cutouts = listOf(door))
        }
        // Bamboo slips (竹簡) bound with two cords, the last slip rolled.
        TabGlyph.SCROLL -> {
            val slips = Path().apply {
                for (x in listOf(5.5f, 9f, 12.5f, 16f)) { moveTo(x, 5f); lineTo(x, 19f) }
                moveTo(4f, 8.5f); lineTo(18f, 8.5f)
                moveTo(4f, 15.5f); lineTo(18f, 15.5f)
                moveTo(17.5f, 5f); cubicTo(20.1f, 5f, 20.1f, 19f, 17.5f, 19f)
            }
            val solid = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(4.6f, 4.2f, 18f, 19.8f, CornerRadius(1.2f)))
                moveTo(17.5f, 4.2f); cubicTo(20.9f, 4.2f, 20.9f, 19.8f, 17.5f, 19.8f); close()
            }
            val seams = Path().apply {
                for (x in listOf(8.3f, 11.8f, 15.3f)) { moveTo(x, 5.6f); lineTo(x, 18.4f) }
            }
            GlyphShapes(outline = listOf(slips), fill = listOf(solid), cutouts = listOf(seams))
        }
        // A page with a turned corner and a brush laid across it.
        TabGlyph.BRUSH -> {
            val page = Path().apply {
                moveTo(5f, 4f); lineTo(13.5f, 4f); lineTo(17f, 7.5f); lineTo(17f, 20f); lineTo(5f, 20f); close()
                moveTo(13.5f, 4f); lineTo(13.5f, 7.5f); lineTo(17f, 7.5f)
                moveTo(8f, 12f); lineTo(12f, 12f)
                moveTo(8f, 15.5f); lineTo(11f, 15.5f)
            }
            val solid = Path().apply {
                moveTo(5f, 4f); lineTo(13.5f, 4f); lineTo(17f, 7.5f); lineTo(17f, 20f); lineTo(5f, 20f); close()
            }
            val lines = Path().apply {
                moveTo(13.5f, 4.6f); lineTo(13.5f, 7.5f); lineTo(16.4f, 7.5f)
                moveTo(8f, 12f); lineTo(12f, 12f)
                moveTo(8f, 15.5f); lineTo(11f, 15.5f)
            }
            val brush = Path().apply {
                moveTo(21f, 9.5f); lineTo(13.5f, 17f)
                moveTo(13.5f, 17f); lineTo(11.7f, 19.8f); lineTo(14.6f, 18.2f)
            }
            GlyphShapes(outline = listOf(page), fill = listOf(solid), cutouts = listOf(lines), always = listOf(brush))
        }
    }
}
