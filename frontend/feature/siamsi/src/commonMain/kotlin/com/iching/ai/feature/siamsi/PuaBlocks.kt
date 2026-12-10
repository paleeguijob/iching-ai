package com.iching.ai.feature.siamsi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.rememberArt
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.siamsi.MAX_PUA_ROUNDS
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** Which faces land up for each result: true = หงาย (flat face up). */
private fun PuaResult.faces(): Pair<Boolean, Boolean> = when (this) {
    PuaResult.SAK -> true to false
    PuaResult.LAUGH -> true to true
    PuaResult.NO -> false to false
}

/**
 * The two crescent blocks with หงาย / คว่ำ under each. A new [result] replays a short toss before they settle;
 * null shows them resting, unlabelled. Tapping them tosses ([onToss], null once tossed).
 */
@Composable
fun PuaBlocks(result: PuaResult?, onToss: (() -> Unit)?, modifier: Modifier = Modifier) {
    val hop = remember { Animatable(0f) }
    LaunchedEffect(result) {
        if (result == null) return@LaunchedEffect
        hop.snapTo(1f)
        hop.animateTo(0f, tween(950, easing = LinearOutSlowInEasing))
    }
    val (leftUp, rightUp) = result?.faces() ?: (true to false)
    val strings = LocalStrings.current.siamsi
    Row(
        modifier
            .then(
                if (onToss != null) {
                    Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = strings.tossLabel, onClick = onToss)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = result?.let(strings::puaLabel) ?: strings.blocksDescription },
        horizontalArrangement = Arrangement.spacedBy(34.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Block(up = leftUp, spin = -1, hopProvider = { hop.value }, label = if (result != null) leftUp else null)
        Block(up = rightUp, spin = 1, hopProvider = { hop.value }, label = if (result != null) rightUp else null)
    }
}

/** Block size from the design (74×40 at 300 wide), scaled up for a phone; [BLOCK_DEPTH] is how much of its thickness shows. */
private val BLOCK_W = 96.dp
private val BLOCK_H = 52.dp
private val BLOCK_DEPTH = 16.dp
private const val LAYERS = 30

/**
 * One crescent block drawn as a solid: its front face is a half-moon with a hollowed base, swept back and up
 * by [BLOCK_DEPTH] so the flat face (หงาย) or the lit curved back (คว่ำ) shows above it. Once the
 * renders ship (docs/design/3d-hexagram-pieces.md) they are drawn instead, tumbling the same way. While tossed it
 * tumbles end over end and spins, then lands on a soft ground shadow.
 */
@Composable
private fun Block(up: Boolean, spin: Int, hopProvider: () -> Float, label: Boolean?) {
    val p = ZenColors.current
    // The หงาย one leaning left and the คว่ำ one right, as in the design.
    val upArt = rememberArt(ArtPaths.PUA_UP)
    val downArt = rememberArt(ArtPaths.PUA_DOWN)
    // The face it lands on, and the other one it shows while turning over in the air.
    val art = (if (up) upArt else downArt)?.takeIf { upArt != null && downArt != null }
    val flipArt = if (up) downArt else upArt
    // The renders lie flat on the floor, so they only lean a touch, or a tip would sink into it.
    val lean = when {
        art != null -> if (up) -2f else 3f
        up -> -6f
        else -> 9f
    }
    val front = if (up) listOf(p.puaLight, p.puaDeep) else listOf(p.puaShade, p.puaDark)
    val top = if (up) lerp(p.puaLight, p.puaShade, 0.35f) else lerp(p.puaLight, Color.White, 0.12f)
    val side = if (up) p.puaDeep else p.puaDark
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(BLOCK_W, BLOCK_H + BLOCK_DEPTH)) {
            Spacer(
                Modifier.matchParentSize().drawBehind {
                    val t = 1f - hopProvider()
                    val air = 4f * t * (1f - t)
                    val spread = 1f - air * 0.4f
                    val w = size.width * 0.9f * spread
                    val h = 12.dp.toPx() * spread
                    drawOval(
                        p.cardShadow.copy(alpha = (p.cardShadow.alpha * 3f).coerceAtMost(0.4f) * (1f - air * 0.7f)),
                        topLeft = Offset((size.width - w) / 2, size.height - h * 0.6f),
                        size = Size(w, h),
                    )
                },
            )
            Spacer(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        val hop = hopProvider()
                        // 0 → 1 over the toss: up and back down in an arc, rather than starting at the top.
                        val t = 1f - hop
                        val air = 4f * t * (1f - t)
                        rotationZ = lean + spin * 320f * hop
                        if (art == null) {
                            rotationY = spin * 360f * hop
                            rotationX = 180f * hop
                        } else {
                            // A gentle swing only: the tumble itself is drawn below, so the block never goes edge-on.
                            rotationY = spin * 18f * air
                        }
                        cameraDistance = 12f * density
                        translationY = -46.dp.toPx() * air
                    }
                    .drawWithCache {
                        if (art != null && flipArt != null) {
                            val depth = BLOCK_DEPTH.toPx()
                            val shade = ColorFilter.tint(Color.Black.copy(alpha = 0.35f), BlendMode.SrcAtop)
                            return@drawWithCache onDrawBehind { drawTumblingBlock(art, flipArt, turns = hopProvider(), depth, shade) }
                        }
                        val depth = BLOCK_DEPTH.toPx()
                        val shiftX = depth * 0.22f
                        val w = size.width - shiftX
                        val h = size.height - depth
                        val face = crescent(w, h, domeUp = !up)
                        val faceBrush = Brush.verticalGradient(front, startY = 0f, endY = h)
                        val edge = crescentEdge(w, h, domeUp = !up)
                        val edgeStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        val sheen = Brush.radialGradient(
                            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(w * 0.32f, if (up) h * 0.7f else h * 0.3f),
                            radius = w * 0.35f,
                        )
                        onDrawBehind {
                            // Back to front: each slice a little nearer and darker, ending at the front face.
                            for (i in LAYERS downTo 1) {
                                val f = i / LAYERS.toFloat()
                                translate(left = shiftX * f, top = depth * (1f - f)) {
                                    drawPath(face, lerp(side, top, f))
                                }
                            }
                            translate(top = depth) {
                                drawPath(face, faceBrush)
                                drawPath(face, sheen)
                                drawPath(edge, Color.White.copy(alpha = 0.35f), style = edgeStroke)
                            }
                        }
                    },
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            when (label) {
                true -> LocalStrings.current.siamsi.blockUp
                false -> LocalStrings.current.siamsi.blockDown
                null -> " "
            },
            style = MaterialTheme.typography.labelSmall,
            color = ZenColors.InkSoft,
        )
    }
}

/**
 * A rendered block turning end over end without ever going paper-thin: [turns] runs 1 → 0 over the toss, two
 * full turns in all. Facing more one way, the face it lands on shows; more the other, the face it shows when
 * flipped. As it turns it squashes (never below 45 %) and its thickness shows as darker copies stacked under it,
 * the most when it is most on edge. Settled ([turns] 0), it is the landing render as is, on the floor.
 */
private fun DrawScope.drawTumblingBlock(landing: ImageBitmap, flipped: ImageBitmap, turns: Float, depth: Float, shade: ColorFilter) {
    val angle = turns * 4f * PI.toFloat()
    val c = cos(angle)
    val image = if (c >= 0f) landing else flipped
    val squash = 0.45f + 0.55f * abs(c)
    val w = size.width
    val fullH = w * image.height / image.width.toFloat()
    val h = fullH * squash
    // Thickness, at its most on edge: up to [depth], centred on where the block would be.
    val thick = depth * (1f - abs(c)) * 0.9f
    val top = size.height - fullH + (fullH - h) / 2 - thick / 2
    // One slice per pixel of thickness, so the side reads as a smooth wall rather than stacked sheets.
    val slices = thick.roundToInt().coerceIn(0, 24)
    for (i in slices downTo 1) {
        val y = top + thick * i / slices
        drawImage(
            image,
            dstOffset = IntOffset(0, y.roundToInt()),
            dstSize = IntSize(w.roundToInt(), h.roundToInt().coerceAtLeast(1)),
            filterQuality = FilterQuality.Low,
            colorFilter = shade,
        )
    }
    drawImage(
        image,
        dstOffset = IntOffset(0, top.roundToInt()),
        dstSize = IntSize(w.roundToInt(), h.roundToInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.High,
    )
}

/** A half-moon [w]×[h] with a hollowed base: curved back up when [domeUp] (คว่ำ), else flipped so the flat face is on top (หงาย). */
private fun crescent(w: Float, h: Float, domeUp: Boolean) = Path().apply {
    fun y(v: Float) = if (domeUp) v else h - v
    moveTo(0f, y(h))
    cubicTo(w * 0.06f, y(-h * 0.3f), w * 0.94f, y(-h * 0.3f), w, y(h))
    quadraticTo(w / 2, y(h * 0.42f), 0f, y(h))
    close()
}

/** The edge where the front face meets the top, caught by the light. */
private fun crescentEdge(w: Float, h: Float, domeUp: Boolean) = Path().apply {
    if (domeUp) {
        moveTo(w * 0.06f, h * 0.62f)
        cubicTo(w * 0.12f, -h * 0.12f, w * 0.88f, -h * 0.12f, w * 0.94f, h * 0.62f)
    } else {
        moveTo(w * 0.04f, h * 0.02f)
        quadraticTo(w / 2, h * 0.55f, w * 0.96f, h * 0.02f)
    }
}

/** The outcome of the last toss, with one dot per round: cinnabar = ศักดิ์, grey = not, empty = still to come. */
@Composable
fun PuaResultCard(results: List<PuaResult>, autoConfirmed: Boolean, modifier: Modifier = Modifier) {
    val last = results.lastOrNull() ?: return
    val (headline, detail) = LocalStrings.current.siamsi.puaHeadline(last, autoConfirmed)
    ZenCard(modifier.fillMaxWidth()) {
        Text(
            headline,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(ZenSpacing.xs))
        Text(detail, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(ZenSpacing.md))
        RoundDots(results, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun RoundDots(results: List<PuaResult>, modifier: Modifier = Modifier) {
    val p = ZenColors.current
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(MAX_PUA_ROUNDS) { i ->
            val color = when (results.getOrNull(i)) {
                PuaResult.SAK -> p.cinnabarRed
                null -> p.outlineVariant
                else -> p.inkFaint
            }
            Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        }
    }
}
