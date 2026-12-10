package com.iching.ai.oracle

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.rememberArt
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenPalette
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private const val KNOCK_MILLIS = 180
private const val KNOCK_TILT = 7f

private val TUBE_W = 118.dp
private val TUBE_H = 220.dp

/** Half the height of the tube's round ends as seen from slightly above, as a share of its width. */
private const val ELLIPSE = 0.17f

/**
 * A stick in the tube: foot position across the mouth (0..1), height (dp), lean (degrees) and depth
 * (-1 at the back of the mouth, 1 at the front). Listed back to front, the order they are drawn in.
 */
private class Stick(val x: Float, val height: Float, val lean: Float, val depth: Float)

private val STICKS = listOf(
    Stick(0.30f, 104f, -4f, -0.8f), Stick(0.52f, 112f, 2f, -0.9f), Stick(0.72f, 98f, 7f, -0.6f),
    Stick(0.84f, 80f, 10f, -0.2f), Stick(0.18f, 86f, -9f, -0.1f), Stick(0.44f, 100f, -1f, 0.0f), Stick(0.62f, 94f, 4f, 0.1f),
    Stick(0.34f, 84f, -6f, 0.6f), Stick(0.56f, 88f, 5f, 0.7f),
)

/**
 * The cylinder marked 籤 with its sticks, on a soft shadow, drawn as a solid tube seen from a little above:
 * round mouth with a dark inside, bands that wrap around it, sticks standing in the mouth. Holding it shakes
 * it ([onHoldChange]); while [shaking] it rocks and swings in depth, the sticks rattle up and down and the
 * phone taps in time with them.
 */
@Composable
fun SiamSiCylinder(shaking: Boolean, onHoldChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val palette = ZenColors.current
    val strings = LocalStrings.current.siamsi
    val haptics = LocalHapticFeedback.current
    val cylinderArt = rememberArt(ArtPaths.SIAMSI_CYLINDER)
    val stickArt = rememberArt(ArtPaths.SIAMSI_STICK)
    val tilt = remember { Animatable(0f) }
    LaunchedEffect(shaking) {
        if (!shaking) {
            tilt.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
            return@LaunchedEffect
        }
        var beat = 0
        while (true) {
            tilt.animateTo(if (beat % 2 == 0) KNOCK_TILT else -KNOCK_TILT, tween(KNOCK_MILLIS, easing = FastOutSlowInEasing))
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            beat++
        }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(TUBE_H + 150.dp)
            .semantics { contentDescription = strings.cylinderDescription }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    onHoldChange(false)
                }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        ShadowRing(Modifier.padding(bottom = 4.dp))
        Box(
            Modifier
                .padding(bottom = 22.dp)
                .size(width = TUBE_W + 40.dp, height = TUBE_H + 120.dp)
                .graphicsLayer {
                    val t = tilt.value
                    rotationZ = t
                    // Swings toward and away from the viewer as it rocks, and hops on each knock.
                    rotationY = t * 1.6f
                    rotationX = -abs(t) * 0.8f
                    cameraDistance = 10f * density
                    translationY = -abs(t) / KNOCK_TILT * 5.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 0.85f)
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Shapes and gradients are built once per size: the shake redraws this every frame.
            Spacer(
                Modifier.matchParentSize().drawWithCache {
                    val tube = TubeGeometry(
                        left = (size.width - TUBE_W.toPx()) / 2,
                        rim = size.height - TUBE_H.toPx(),
                        width = TUBE_W.toPx(),
                        height = TUBE_H.toPx(),
                        density = this,
                        palette = palette,
                    )
                    // A rendered stick keeps its own proportions (it is drawn upright from its lying-down render).
                    val stickW = stickArt?.let { 96.dp.toPx() * it.height / it.width.toFloat() } ?: 8.dp.toPx()
                    val render = cylinderArt?.let { fitBottom(it, TUBE_W.toPx() * 1.1f, Rect(0f, 0f, size.width, size.height)) }
                    // The opening as measured on siamsi_cylinder.png, as shares of the render.
                    val mouth = render?.let {
                        Rect(it.left + it.width * 0.2f, it.top + it.height * 0.054f, it.left + it.width * 0.76f, it.top + it.height * 0.138f)
                    }
                    val mouthClip = mouth?.let { m ->
                        Path().apply {
                            addRect(Rect(-10_000f, -10_000f, 10_000f, m.center.y))
                            addOval(m)
                        }
                    }
                    val stickBrushes = STICKS.map { s ->
                        val h = s.height.dp.toPx() + 40.dp.toPx()
                        Brush.horizontalGradient(
                            listOf(palette.stickDeep, palette.stickLight, palette.stickDeep),
                            startX = 0f,
                            endX = stickW,
                        ).let { it to h }
                    }
                    onDrawBehind {
                        if (cylinderArt != null && render != null && mouth != null && mouthClip != null) {
                            // Sticks stand in the render's mouth: in front of its far lip, behind its near one.
                            drawArt(cylinderArt, render)
                            clipPath(mouthClip) {
                                drawSticks(palette, mouth, mouth.center.y, mouth.height / 2, tilt.value, stickW, stickBrushes, stickArt)
                            }
                        } else {
                            tube.drawBody(this)
                            tube.drawMouth(this)
                            clipPath(tube.stickClip) { drawSticks(palette, tube.inner, tube.rim, tube.e, tilt.value, stickW, stickBrushes, stickArt) }
                            tube.drawFrontLip(this)
                        }
                    }
                },
            )
            // The render carries its own 籤.
            if (cylinderArt == null) TubeLabel(Modifier.padding(bottom = TUBE_H * 0.5f))
        }
    }
}

/** The fallen stick: its number large in cinnabar above the tipped cylinder, with the stick lying in front. */
@Composable
fun FallenStage(number: Int, modifier: Modifier = Modifier) {
    val palette = ZenColors.current
    val strings = LocalStrings.current.siamsi
    val common = LocalStrings.current.common
    val cylinderArt = rememberArt(ArtPaths.SIAMSI_CYLINDER)
    val stickArt = rememberArt(ArtPaths.SIAMSI_STICK)
    val drop = remember(number) { Animatable(0f) }
    LaunchedEffect(number) { drop.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SectionLabel(strings.stickDrawn)
        Text(
            common.number(number),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.Bold),
            color = palette.cinnabarRed,
            modifier = Modifier.semantics { contentDescription = strings.stickDrawnDescription(number) },
        )
        Box(Modifier.fillMaxWidth().height(TUBE_H + 40.dp), contentAlignment = Alignment.BottomCenter) {
            ShadowRing(Modifier.padding(bottom = 30.dp))
            Box(
                Modifier
                    .padding(bottom = 58.dp)
                    .size(TUBE_W, TUBE_H)
                    .graphicsLayer {
                        rotationZ = -14f
                        scaleX = 0.82f
                        scaleY = 0.82f
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Spacer(
                    Modifier.matchParentSize().drawWithCache {
                        val tube = TubeGeometry(0f, 0f, size.width, size.height, this, palette)
                        // No taller than the tube's box, so the tipped render stays clear of the title above.
                        val render = cylinderArt?.let {
                            fitBottom(it, minOf(size.width * 1.1f, size.height * it.width / it.height.toFloat()), Rect(Offset.Zero, size))
                        }
                        onDrawBehind {
                            if (cylinderArt != null && render != null) {
                                drawArt(cylinderArt, render)
                            } else {
                                tube.drawBody(this)
                                tube.drawMouth(this)
                                tube.drawFrontLip(this)
                            }
                        }
                    },
                )
                if (cylinderArt == null) TubeLabel(Modifier.padding(bottom = TUBE_H * 0.4f))
            }
            Canvas(
                Modifier
                    .padding(bottom = 46.dp)
                    .offset(x = 26.dp)
                    .size(width = 196.dp, height = 12.dp)
                    .graphicsLayer {
                        rotationZ = -12f
                        alpha = drop.value
                        translationY = (1f - drop.value) * -80f
                    },
            ) {
                if (stickArt != null) {
                    val h = size.width * stickArt.height / stickArt.width.toFloat()
                    drawArt(stickArt, Rect(0f, (size.height - h) / 2, size.width, (size.height + h) / 2))
                    return@Canvas
                }
                val r = CornerRadius(size.height / 2)
                drawRoundRect(Brush.verticalGradient(listOf(palette.stickLight, palette.stickDeep)), cornerRadius = r)
                drawRoundRect(palette.cinnabarRed, Offset(size.width - 28.dp.toPx(), 0f), Size(28.dp.toPx(), size.height), r)
                drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(6.dp.toPx(), size.height * 0.15f), Size(size.width - 40.dp.toPx(), size.height * 0.22f), r)
            }
        }
    }
}

@Composable
private fun TubeLabel(modifier: Modifier) {
    Text(
        "籤",
        color = ZenColors.current.woodLabel.copy(alpha = 0.9f),
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}

@Composable
private fun ShadowRing(modifier: Modifier) {
    val shade = ZenColors.current.cardShadow
    Canvas(modifier.size(width = 200.dp, height = 30.dp)) {
        // A flattened radial fade, as wide as the oval: the gradient is drawn round and squashed vertically.
        val strong = shade.copy(alpha = (shade.alpha * 4f).coerceAtMost(0.5f))
        scale(scaleX = 1f, scaleY = size.height / size.width, pivot = center) {
            drawCircle(Brush.radialGradient(0f to strong, 0.7f to Color.Transparent, center = center, radius = size.width / 2), radius = size.width / 2, center = center)
        }
    }
}

/**
 * A wooden tube seen from slightly above, its top (the mouth) at [rim], [width] wide and [height] tall
 * including its rounded foot. Every path is built once; drawing only fills them.
 */
private class TubeGeometry(
    left: Float,
    val rim: Float,
    width: Float,
    height: Float,
    density: androidx.compose.ui.unit.Density,
    private val palette: ZenPalette,
) {
    val e = width * ELLIPSE
    private val lip = with(density) { 6.dp.toPx() }
    private val right = left + width
    private val outer = Rect(left, rim - e, right, rim + e)
    private val innerHalfW = width / 2 - lip
    private val innerHalfH = e * innerHalfW / (width / 2)
    val inner = Rect(left + lip, rim - innerHalfH, right - lip, rim + innerHalfH)
    private val footY = rim + height - e

    private val body = Path().apply {
        moveTo(left, rim)
        lineTo(left, footY)
        arcTo(Rect(left, footY - e, right, footY + e), 180f, -180f, false)
        lineTo(right, rim)
        close()
    }
    private val bodyBrush = Brush.horizontalGradient(
        0f to palette.woodDeep, 0.25f to palette.wood, 0.42f to palette.woodLight, 0.7f to palette.wood, 1f to palette.woodDeep,
        startX = left, endX = right,
    )
    private val sheen = Brush.horizontalGradient(
        0.22f to Color.Transparent, 0.33f to Color.White.copy(alpha = 0.32f), 0.42f to Color.Transparent,
        startX = left, endX = right,
    )
    // Shade where the body turns under at the foot.
    private val foot = Brush.verticalGradient(
        0f to Color.Transparent, 1f to palette.woodDeep.copy(alpha = 0.55f),
        startY = footY - e * 2, endY = footY + e,
    )
    private val bands = listOf(0.2f, 0.8f).map { f ->
        val bandH = with(density) { 10.dp.toPx() }
        val grow = with(density) { 2.dp.toPx() }
        val y = rim + (height - e) * f
        Path().apply {
            moveTo(right + grow, y)
            arcTo(Rect(left - grow, y - e, right + grow, y + e), 0f, 180f, false)
            lineTo(left - grow, y + bandH)
            arcTo(Rect(left - grow, y + bandH - e, right + grow, y + bandH + e), 180f, -180f, false)
            close()
        }
    }
    private val bandBrush = Brush.horizontalGradient(
        0f to palette.woodDeep.darken(0.35f), 0.4f to palette.woodDeep, 0.55f to palette.wood, 1f to palette.woodDeep.darken(0.35f),
        startX = left, endX = right,
    )
    private val lipBrush = Brush.horizontalGradient(
        listOf(palette.wood, palette.woodLight, palette.stickLight, palette.woodLight, palette.wood),
        startX = left, endX = right,
    )
    // The inside: the far wall catches a little light, the near side falls into shadow.
    private val hollow = Brush.verticalGradient(
        0f to Color(0xFF1E130A), 0.55f to Color(0xFF3A2614), 1f to palette.woodDeep.darken(0.25f),
        startY = inner.top, endY = inner.bottom,
    )
    private val frontLip = Path().apply {
        moveTo(outer.right, rim)
        arcTo(outer, 0f, 180f, false)
        lineTo(inner.left, rim)
        arcTo(inner, 180f, -180f, false)
        close()
    }

    /** Sticks show only above the rim or inside the mouth; the front lip then covers their feet. */
    val stickClip = Path().apply {
        addRect(Rect(-10_000f, -10_000f, 10_000f, rim))
        addOval(inner)
    }

    fun drawBody(scope: DrawScope) = with(scope) {
        drawPath(body, bodyBrush)
        drawPath(body, sheen)
        drawPath(body, foot)
        bands.forEach { drawPath(it, bandBrush) }
    }

    fun drawMouth(scope: DrawScope) = with(scope) {
        drawOval(lipBrush, outer.topLeft, outer.size)
        drawOval(hollow, inner.topLeft, inner.size)
    }

    fun drawFrontLip(scope: DrawScope) = with(scope) { drawPath(frontLip, lipBrush) }
}

private fun Color.darken(by: Float) = Color(red * (1 - by), green * (1 - by), blue * (1 - by), alpha)

/**
 * Each stick stands in the mouth at its depth (back ones higher and dimmer), leans from its foot, and while
 * shaking jostles sideways and hops: the sticks on one side jump on each knock, the others on the next.
 */
private fun DrawScope.drawSticks(
    p: ZenPalette,
    inner: Rect,
    rim: Float,
    e: Float,
    sway: Float,
    w: Float,
    brushes: List<Pair<Brush, Float>>,
    art: ImageBitmap?,
) {
    val knock = sway / KNOCK_TILT
    val tipH = 13.dp.toPx()
    STICKS.forEachIndexed { i, s ->
        val (brush, height) = brushes[i]
        val left = inner.left + inner.width * s.x - w / 2
        // Deeper in the mouth sits higher on screen; feet go below the rim so the lip hides them.
        val foot = rim + s.depth * e * 0.6f + 30.dp.toPx()
        val hop = max(0f, if (i % 2 == 0) knock else -knock) * (6f + i % 3 * 2f) * density
        val jostle = if (i % 2 == 0) sway * 0.6f else -sway * 0.4f
        rotate(s.lean + jostle, pivot = Offset(left + w / 2, foot)) {
            val top = foot - height - hop
            if (art != null) {
                // The render lies with its red tip to the right: turned a quarter left, the tip points up.
                translate(left = left, top = top + height) {
                    rotate(-90f, pivot = Offset.Zero) {
                        // Back sticks sit in the tube's shadow; the tint touches only the stick's own pixels.
                        val shade = if (s.depth < 0f) ColorFilter.tint(Color.Black.copy(alpha = -s.depth * 0.25f), BlendMode.SrcAtop) else null
                        drawImage(art, dstSize = IntSize(height.roundToInt(), w.roundToInt()), filterQuality = FilterQuality.High, colorFilter = shade)
                    }
                }
                return@rotate
            }
            translate(left = left, top = top) {
                drawRoundRect(brush, Offset.Zero, Size(w, height), CornerRadius(w / 2))
                drawRoundRect(p.cinnabarRed.copy(alpha = 0.9f), Offset.Zero, Size(w, tipH), CornerRadius(w / 2))
                drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(w * 0.25f, w * 0.3f), Size(w * 0.22f, height * 0.7f), CornerRadius(w * 0.11f))
                // Back sticks sit in the tube's shadow.
                if (s.depth < 0f) {
                    drawRoundRect(Color.Black.copy(alpha = -s.depth * 0.22f), Offset.Zero, Size(w, height), CornerRadius(w / 2))
                }
            }
        }
    }
}

/** [art] [width] wide (its own proportions), centred and standing on the bottom of [box]. */
private fun fitBottom(art: ImageBitmap, width: Float, box: Rect): Rect {
    val h = width * art.height / art.width.toFloat()
    val left = box.left + (box.width - width) / 2
    return Rect(left, box.bottom - h, left + width, box.bottom)
}

private fun DrawScope.drawArt(art: ImageBitmap, at: Rect) = drawImage(
    art,
    dstOffset = IntOffset(at.left.roundToInt(), at.top.roundToInt()),
    dstSize = IntSize(at.width.roundToInt(), at.height.roundToInt()),
    filterQuality = FilterQuality.High,
)

/** The Siam Si screen's cylinder drawn small and still, standing in for the 3D cylinder until it ships. */
@Composable
internal fun SmallCylinder(height: Dp, modifier: Modifier = Modifier) {
    // The cylinder lays itself out at its full size; it is scaled down to [height] here.
    val full = 370.dp
    val scale = height / full
    Box(modifier.size(width = height * 0.62f, height = height), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .requiredSize(width = 240.dp, height = full)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clearAndSetSemantics { },
        ) {
            SiamSiCylinder(shaking = false, onHoldChange = {})
        }
    }
}
