package com.iching.ai.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.LineType
import com.iching.ai.ui.theme.ZenColors

/**
 * Draws a hexagram from a bottom-to-top pattern ("111111").
 * Optional [lines] marks changing lines (old yang / old yin) with a cinnabar ring around the line.
 * Positions beyond [revealed] are drawn as faint placeholders while a cast is in progress; lines
 * ink in as they are revealed only with [animateReveal]. Without it the figure is one Canvas instead
 * of a tree per line, which is what keeps lists of them cheap to scroll.
 * Lines are the 3D renders from [ArtPaths] (HEX_*) where they ship, else small bronze bars drawn here;
 * changing lines use the brass renders in place of the cinnabar ring. Pass [color] for the flat ink look
 * (the share card does), which never uses the renders.
 */
@Composable
fun HexagramFigure(
    pattern: String?,
    modifier: Modifier = Modifier,
    lines: List<LineType>? = null,
    revealed: Int = 6,
    lineWidth: Dp = 96.dp,
    lineHeight: Dp = 12.dp,
    gap: Dp = 8.dp,
    // The 3D renders by default, so every screen shares one world, lists included; pass an ink colour for
    // the flat look (the share card's light grounds).
    color: Color? = null,
    showChangeMarks: Boolean = true,
    animateReveal: Boolean = false,
) {
    val pieces = if (color == null) rememberHexPieces() else null
    if (!animateReveal) {
        StaticHexagram(pattern, lines, revealed, lineWidth, lineHeight, gap, color, pieces, showChangeMarks, modifier)
        return
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(gap),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Drawn top (line 6) to bottom (line 1).
        for (position in 5 downTo 0) {
            val isRevealed = position < revealed
            val isYang = isYangAt(position, pattern, lines)
            val change = lines?.getOrNull(position)?.takeIf { it.isChanging && showChangeMarks }
            HexagramLine(
                isYang = isYang,
                visible = isRevealed,
                change = change,
                width = lineWidth,
                height = lineHeight,
                color = color,
                pieces = pieces,
            )
        }
    }
}

private fun isYangAt(position: Int, pattern: String?, lines: List<LineType>?): Boolean = when {
    lines != null && position < lines.size -> lines[position].isYang
    pattern != null && position < pattern.length -> pattern[position] == '1'
    else -> true
}

@Composable
private fun StaticHexagram(
    pattern: String?,
    lines: List<LineType>?,
    revealed: Int,
    lineWidth: Dp,
    lineHeight: Dp,
    gap: Dp,
    color: Color?,
    pieces: HexPieces?,
    showChangeMarks: Boolean,
    modifier: Modifier,
) {
    val markWidth = lineHeight * 0.5f
    Canvas(modifier.size(lineWidth + markWidth * 2, lineHeight * 6 + gap * 5)) {
        val w = lineWidth.toPx()
        val h = lineHeight.toPx()
        val markW = markWidth.toPx()
        for (position in 5 downTo 0) {
            val isRevealed = position < revealed
            val y = (5 - position) * (h + gap.toPx())
            if (isRevealed) {
                val changing = lines?.getOrNull(position)?.isChanging == true && showChangeMarks
                val marked = drawHexLine(isYangAt(position, pattern, lines), changing, color, pieces, progress = 1f, left = markW, top = y, width = w, height = h)
                if (changing && !marked) drawChangeRing(left = markW, top = y, width = w, height = h)
            } else {
                drawPlaceholder(alpha = 1f, left = markW, top = y, width = w, height = h)
            }
        }
    }
}

@Composable
private fun HexagramLine(
    isYang: Boolean,
    visible: Boolean,
    change: LineType?,
    width: Dp,
    height: Dp,
    color: Color?,
    pieces: HexPieces?,
) {
    val progress by animateFloatAsState(if (visible) 1f else 0f, tween(700), label = "line")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(height * 0.5f))
        Box(Modifier.width(width).height(height)) {
            Canvas(Modifier.fillMaxWidth().height(height)) {
                drawPlaceholder(alpha = 1f - progress)
                val marked = drawHexLine(isYang, change != null, color, pieces, progress)
                if (change != null && visible && !marked) drawChangeRing(alpha = progress)
            }
        }
        Box(Modifier.width(height * 0.5f))
    }
}

/** Cinnabar ring around a changing line; drawn past the line's bounds into the gap around it. */
private fun DrawScope.drawChangeRing(
    alpha: Float = 1f,
    left: Float = 0f,
    top: Float = 0f,
    width: Float = size.width,
    height: Float = size.height,
) {
    if (alpha <= 0.01f) return
    val inset = height * 0.3f
    drawRoundRect(
        color = ZenColors.CinnabarSoft.copy(alpha = alpha),
        topLeft = Offset(left - inset, top - inset),
        size = Size(width + inset * 2, height + inset * 2),
        cornerRadius = CornerRadius(height * 0.65f),
        style = Stroke(width = height * 0.18f),
    )
}

private fun DrawScope.drawPlaceholder(
    alpha: Float,
    left: Float = 0f,
    top: Float = 0f,
    width: Float = size.width,
    height: Float = size.height,
) {
    if (alpha <= 0.01f) return
    // A dashed outline: the line that has not been cast yet.
    drawRoundRect(
        color = ZenColors.current.outline.copy(alpha = 0.7f * alpha),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(height / 2),
        // Long, sparse dashes read as "not yet"; short ones turned the six outlines into noise.
        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(height * 2.4f, height * 1.2f))),
    )
}

/**
 * A hexagram line: flat ink in [color]; else the 3D render from [pieces], or a bronze bar drawn here when that
 * render has not shipped. Returns true when a brass render already marks the line as [changing], so no ring is needed.
 */
private fun DrawScope.drawHexLine(
    isYang: Boolean,
    changing: Boolean,
    color: Color?,
    pieces: HexPieces?,
    progress: Float,
    left: Float = 0f,
    top: Float = 0f,
    width: Float = size.width,
    height: Float = size.height,
): Boolean {
    if (color != null) {
        drawInkLine(isYang, color, progress, left, top, width, height)
        return false
    }
    val moving = if (changing) pieces?.piece(isYang, moving = true) else null
    val image = moving ?: pieces?.piece(isYang, moving = false)
    if (image == null) {
        drawBronzeLine(isYang, progress, left, top, width, height)
        return false
    }
    // Every piece, red or brass, yang or yin, fills the same box: one length and one thickness for the whole
    // line, so the six lines stand flush and even whichever renders they are built from.
    var lineW = width
    var lineH = lineW * PIECE_THICKNESS
    if (lineH > height * 1.8f) {
        lineH = height * 1.8f
        lineW = lineH / PIECE_THICKNESS
    }
    val lineLeft = left + (width - lineW) / 2
    if (isYang) {
        drawPiece(image, lineLeft, top, lineW, height, lineH, progress)
    } else {
        val gap = lineW * 0.16f
        val segment = (lineW - gap) / 2
        drawPiece(image, lineLeft, top, segment, height, lineH, progress)
        drawPiece(image, lineLeft + segment + gap, top, segment, height, lineH, progress)
    }
    return moving != null
}

/**
 * A small 3D bronze bar, lit from above like the coins: a soft shadow under it, a light-to-dark body and a
 * thin highlight along its top. Same geometry as [drawInkLine], so it grows from the centre the same way.
 */
private fun DrawScope.drawBronzeLine(
    isYang: Boolean,
    progress: Float,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
) {
    if (progress <= 0f) return
    val p = ZenColors.current
    val radius = CornerRadius(height * 0.35f)
    val body = Brush.verticalGradient(listOf(p.bronzeLight, p.bronze, p.bronzeDark), startY = top, endY = top + height)
    // Squared, so the shadow does not show through the half-faded bar while it grows in.
    val shadow = p.bronzeDark.copy(alpha = 0.28f * progress * progress)
    val shine = Color.White.copy(alpha = 0.45f * progress)
    val drop = height * 0.22f
    fun bar(x: Float, w: Float) {
        if (w <= 0f) return
        drawRoundRect(shadow, Offset(x, top + drop), Size(w, height), radius)
        drawRoundRect(body, Offset(x, top), Size(w, height), radius, alpha = progress)
        val inset = height * 0.15f
        if (w > inset * 2) {
            drawRoundRect(shine, Offset(x + inset, top + height * 0.12f), Size(w - inset * 2, height * 0.18f), CornerRadius(height * 0.09f))
        }
    }
    if (isYang) {
        val w = width * progress
        bar(left + (width - w) / 2, w)
    } else {
        val gap = width * 0.16f
        val segment = (width - gap) / 2
        val w = segment * progress
        bar(left + segment - w, w)
        bar(left + segment + gap, w)
    }
}

/** Brush-like line that grows from the centre outwards as [progress] goes 0 → 1. */
private fun DrawScope.drawInkLine(
    isYang: Boolean,
    color: Color,
    progress: Float,
    left: Float = 0f,
    top: Float = 0f,
    width: Float = size.width,
    height: Float = size.height,
) {
    if (progress <= 0f) return
    val radius = CornerRadius(height * 0.35f)
    val inked = color.copy(alpha = progress)
    if (isYang) {
        val w = width * progress
        drawRoundRect(inked, Offset(left + (width - w) / 2, top), Size(w, height), radius)
    } else {
        val gap = width * 0.16f
        val segment = (width - gap) / 2
        val w = segment * progress
        drawRoundRect(inked, Offset(left + segment - w, top), Size(w, height), radius)
        drawRoundRect(inked, Offset(left + segment + gap, top), Size(w, height), radius)
    }
}

/** A single yin or yang line, for compact lists: the 3D piece, or flat ink in [color]. */
@Composable
fun LineGlyph(isYang: Boolean, modifier: Modifier = Modifier, color: Color? = null) {
    val pieces = if (color == null) rememberHexPieces() else null
    Canvas(modifier) { drawHexLine(isYang, changing = false, color = color, pieces = pieces, progress = 1f) }
}
