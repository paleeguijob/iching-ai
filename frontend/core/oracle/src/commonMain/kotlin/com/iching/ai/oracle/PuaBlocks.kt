package com.iching.ai.oracle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.unit.Dp
import com.iching.ai.platform.ShakeAccumulator
import com.iching.ai.platform.rememberHaptics
import com.iching.ai.platform.rememberShakeDetector
import kotlin.math.sin
import kotlin.time.Clock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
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
 * The two crescent blocks with หงาย / คว่ำ under each, sized to fill the width (up to [MAX_BLOCK_W] each). A new
 * [result] replays a toss before they settle, with a firm buzz as they land; null shows them resting, unlabelled.
 * While [onToss] is set they can be tossed by a tap or by shaking the phone: they bob gently to invite it, and
 * rattle as if cupped in the hands while the phone shakes, until enough shaking throws them.
 * A [landed] result is drawn where it fell, so folding the phone never throws it again; [onLanded] reports the rest.
 * [onTouchdown] is called with that buzz, for a sound. With [restApart] the waiting pair lies side by side instead of
 * held together; [maxBlockWidth] keeps the blocks smaller where there is little height. [describe] is what a screen reader says of a [result], in the
 * air as well as fallen; Siam Si's words unless the page has its own.
 */
@Composable
fun PuaBlocks(
    result: PuaResult?,
    onToss: (() -> Unit)?,
    modifier: Modifier = Modifier,
    landed: Boolean = false,
    onLanded: () -> Unit = {},
    throwHeight: Float = DEFAULT_THROW,
    restApart: Boolean = false,
    onTouchdown: () -> Unit = {},
    maxBlockWidth: Dp = MAX_BLOCK_W,
    describe: (PuaResult) -> String = LocalStrings.current.siamsi::puaLabel,
) {
    val touchdown by rememberUpdatedState(onTouchdown)
    val haptics = rememberHaptics()
    // A toss still to fly starts in the air, so its first frame never shows where it will land.
    val hop = remember { Animatable(if (result != null && !landed) 1f else 0f) }
    // The faces are named only once the blocks are down, never while they still turn in the air.
    val settled by remember { derivedStateOf { hop.value < LANDED } }
    LaunchedEffect(result) {
        if (result == null || landed) return@LaunchedEffect
        hop.snapTo(1f)
        launch {
            snapshotFlow { hop.value }.first { it < LANDED }
            haptics.thud()
            touchdown()
        }
        hop.animateTo(0f, tween(TOSS_MILLIS, easing = LinearOutSlowInEasing))
        onLanded()
    }

    // A clock for the idle bob and the rattle, running only while the blocks wait to be tossed.
    var seconds by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(onToss != null) {
        if (onToss == null) return@LaunchedEffect
        val start = withFrameMillis { it }
        while (true) withFrameMillis { seconds = (it - start) / 1000f }
    }

    // Shaking the phone: each strong sample rattles the blocks for a moment; enough of it throws them.
    var lastShakeAt by remember { mutableLongStateOf(0L) }
    var rattling by remember { mutableStateOf(false) }
    if (onToss != null) {
        val detector = rememberShakeDetector()
        val toss by rememberUpdatedState(onToss)
        DisposableEffect(detector) {
            val accumulator = ShakeAccumulator(thresholdG = SHAKE_G, needMillis = SHAKE_TOSS_MILLIS, maxGapMillis = 400)
            detector.start { g ->
                val at = Clock.System.now().toEpochMilliseconds()
                if (g >= SHAKE_G) lastShakeAt = at
                if (accumulator.onSample(g, at)) toss()
            }
            onDispose { detector.stop() }
        }
    }
    LaunchedEffect(lastShakeAt) {
        if (lastShakeAt == 0L) return@LaunchedEffect
        rattling = true
        delay(RATTLE_HOLD_MILLIS)
        rattling = false
    }
    LaunchedEffect(rattling, onToss != null) {
        while (rattling && onToss != null) {
            haptics.tick()
            delay(BUZZ_EVERY_MILLIS)
        }
    }
    val rattle by animateFloatAsState(if (rattling && onToss != null) 1f else 0f, tween(120), label = "rattle")
    val waiting = onToss != null && result == null
    val motion = { i: Int ->
        // Rotation and lift for block [i]: a slow bob while waiting, a quick knock about while rattled.
        val t = seconds
        val bob = if (waiting) sin(t * 2.4f + i * 1.7f) else 0f
        val knock = sin(t * 38f + i * 2.1f) * rattle
        Offset(x = bob * 1.6f + knock * 9f, y = bob * 3f - abs(sin(t * 31f + i)) * rattle * 10f)
    }

    val strings = LocalStrings.current.siamsi
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .then(
                if (onToss != null) {
                    Modifier.clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = strings.tossLabel, onClick = onToss)
                } else {
                    Modifier
                },
            )
            .semantics { contentDescription = result?.let(describe) ?: strings.blocksDescription },
        contentAlignment = Alignment.Center,
    ) {
        val w = ((maxWidth - BLOCK_GAP) / 2).coerceAtMost(maxBlockWidth)
        val size = BlockSize(width = w, height = w * (52f / 96f), depth = w * (16f / 96f))
        if (result == null && restApart) {
            // Waiting side by side, one of each face, so the pair reads as moon blocks before the first toss.
            Row(horizontalArrangement = Arrangement.spacedBy(BLOCK_GAP), verticalAlignment = Alignment.Top) {
                Block(up = true, spin = -1, size, { hop.value }, { motion(0) }, label = null, throwHeight)
                Block(up = false, spin = 1, size, { hop.value }, { motion(1) }, label = null, throwHeight)
            }
        } else if (result == null) {
            // Waiting: the pair held flat face to flat face, as in the hands before a toss, so no answer shows yet.
            Box(contentAlignment = Alignment.BottomCenter) {
                Block(up = true, spin = -1, size, { hop.value }, { motion(0) }, label = null, throwHeight, lean = 0f)
                Block(
                    up = false, spin = 1, size, { hop.value }, { motion(0) }, label = null, throwHeight, lean = 0f, shadow = false,
                    modifier = Modifier.padding(bottom = size.height * HELD_LIFT),
                )
            }
        } else {
            val (leftUp, rightUp) = result.faces()
            Row(horizontalArrangement = Arrangement.spacedBy(BLOCK_GAP), verticalAlignment = Alignment.Top) {
                Block(leftUp, spin = -1, size, { hop.value }, { motion(0) }, label = leftUp.takeIf { settled }, throwHeight)
                Block(rightUp, spin = 1, size, { hop.value }, { motion(1) }, label = rightUp.takeIf { settled }, throwHeight)
            }
        }
    }
}

/** How big one block is drawn: its face [width]×[height] and the [depth] of thickness that shows. */
private data class BlockSize(val width: Dp, val height: Dp, val depth: Dp)

/** Each block takes half the width, up to this, so they read as the solid wooden pieces in the hand. */
private val MAX_BLOCK_W = 168.dp
private val BLOCK_GAP = 18.dp
private const val LAYERS = 30
/** How high a toss flies, in block-widths. */
const val DEFAULT_THROW = 0.62f
/** Held together, the upper block sits this many face-heights above the lower one, flat face on flat face. */
private const val HELD_LIFT = 0.70f
private const val TOSS_MILLIS = 950
/** The toss counts as landed once it is this close to the floor: the buzz goes then, not after the slow settle. */
private const val LANDED = 0.06f
private const val SHAKE_G = 1.8f
/** Less shaking than the cylinder needs: the blocks are thrown with a flick, not a long rattle. */
private const val SHAKE_TOSS_MILLIS = 450L
private const val RATTLE_HOLD_MILLIS = 260L
private const val BUZZ_EVERY_MILLIS = 120L

/**
 * One crescent block drawn as a solid: its front face is a half-moon with a hollowed base, swept back and up
 * by its depth so the flat face (หงาย) or the lit curved back (คว่ำ) shows above it. Once the
 * renders ship (docs/design/3d-hexagram-pieces.md) they are drawn instead, tumbling the same way. While tossed it
 * tumbles end over end and spins, then lands on a soft ground shadow.
 */
@Composable
private fun Block(
    up: Boolean,
    spin: Int,
    blockSize: BlockSize,
    hopProvider: () -> Float,
    motionProvider: () -> Offset,
    label: Boolean?,
    throwHeight: Float,
    lean: Float? = null,
    shadow: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val p = ZenColors.current
    // The หงาย one leaning left and the คว่ำ one right, as in the design.
    val upArt = rememberArt(ArtPaths.PUA_UP)
    val downArt = rememberArt(ArtPaths.PUA_DOWN)
    // The face it lands on, and the other one it shows while turning over in the air.
    val art = (if (up) upArt else downArt)?.takeIf { upArt != null && downArt != null }
    val flipArt = if (up) downArt else upArt
    // The renders lie flat on the floor, so they only lean a touch, or a tip would sink into it.
    val lean = lean ?: when {
        art != null -> if (up) -2f else 3f
        up -> -6f
        else -> 9f
    }
    val front = if (up) listOf(p.puaLight, p.puaDeep) else listOf(p.puaShade, p.puaDark)
    val top = if (up) lerp(p.puaLight, p.puaShade, 0.35f) else lerp(p.puaLight, Color.White, 0.12f)
    val side = if (up) p.puaDeep else p.puaDark
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(blockSize.width, blockSize.height + blockSize.depth)) {
            if (shadow) Spacer(
                Modifier.matchParentSize().drawBehind {
                    val t = 1f - hopProvider()
                    val air = 4f * t * (1f - t)
                    val spread = 1f - air * 0.4f
                    val w = size.width * 0.9f * spread
                    val h = blockSize.width.toPx() * 0.13f * spread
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
                        val motion = motionProvider()
                        rotationZ = lean + spin * 320f * hop + motion.x
                        if (art == null) {
                            rotationY = spin * 360f * hop
                            rotationX = 180f * hop
                        } else {
                            // A gentle swing only: the tumble itself is drawn below, so the block never goes edge-on.
                            rotationY = spin * 18f * air
                        }
                        cameraDistance = 12f * density
                        // Thrown about a block-width up, so the bigger blocks still clear the floor in an arc.
                        translationY = -blockSize.width.toPx() * throwHeight * air + motion.y.dp.toPx()
                    }
                    .drawWithCache {
                        if (art != null && flipArt != null) {
                            val depth = blockSize.depth.toPx()
                            val shade = ColorFilter.tint(Color.Black.copy(alpha = 0.35f), BlendMode.SrcAtop)
                            return@drawWithCache onDrawBehind { drawTumblingBlock(art, flipArt, turns = hopProvider(), depth, shade) }
                        }
                        val depth = blockSize.depth.toPx()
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
        Spacer(Modifier.height(16.dp))
        Text(
            when (label) {
                true -> LocalStrings.current.siamsi.blockUp
                false -> LocalStrings.current.siamsi.blockDown
                null -> " "
            },
            style = MaterialTheme.typography.titleSmall,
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
