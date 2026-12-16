package com.iching.ai.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iching.ai.domain.model.CoinFace
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private val Bronze get() = ZenColors.current.bronze
private val BronzeDark get() = ZenColors.current.bronzeDark
private val BronzeLight get() = ZenColors.current.bronzeLight
private val TAILS_MARKS = listOf(Offset(0f, -1f), Offset(1f, 0f), Offset(0f, 1f), Offset(-1f, 0f))

/** Half the square hole's width as a share of the radius (the renders' hole, and close to the drawn one). */
private const val HOLE_HALF = 0.19f

/** Coin thickness as a share of its radius. */
private const val THICKNESS = 0.17f
private const val DEG = (PI / 180.0).toFloat()

/** The antique brass of the rendered coins (docs/design/3d-hexagram-pieces.md), for the rim drawn around them. */
private val BRASS_LIGHT = Color(0xFFE2C27A)
private val BRASS = Color(0xFFB8913F)
private val BRASS_DARK = Color(0xFF7A5A22)

/**
 * A square-holed bronze coin drawn as a solid disc with a visible rim. [face] is the
 * side to land on; changing [tossKey] replays the toss: the coin is thrown up, tumbles
 * end over end while it twists, lands, and rocks on its edge before settling.
 *
 * The 3D is projected by hand (orthographic, flip about the horizontal axis): the face
 * is squashed by cos θ and shifted by half the thickness × sin θ, and the rim fills the
 * band between the front and back face ellipses, so the coin keeps its depth edge-on.
 */
@Composable
fun AncientCoin(
    face: CoinFace?,
    tossKey: Int,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    delayMillis: Int = 0,
    /** Already landed when first drawn (the page was rebuilt, e.g. by folding the phone): it lies on [face] without another toss. */
    landed: Boolean = false,
) {
    val landedKey = remember { if (landed) tossKey else 0 }
    val flip = remember { Animatable(if (landed && face == CoinFace.TAILS) 180f else 0f) }   // degrees about the horizontal axis
    val twist = remember { Animatable(0f) }  // degrees about the view axis
    val lift = remember { Animatable(0f) }   // 0 on the ground, 1 at the top of the hop
    LaunchedEffect(tossKey) {
        if (tossKey == 0 || tossKey == landedKey || face == null) return@LaunchedEffect
        val seed = tossKey * 31 + delayMillis
        val spins = 5 + seed % 3
        // Ends on 0° (heads) or 180° (tails) after several full turns.
        val target = spins * 360f + if (face == CoinFace.TAILS) 180f else 0f
        val twistFrom = (if (seed % 2 == 0) 1f else -1f) * (28f + seed % 23)
        flip.snapTo(0f)
        twist.snapTo(twistFrom)
        launch {
            lift.snapTo(0f)
            lift.animateTo(1f, tween(500, delayMillis, LinearOutSlowInEasing))
            lift.animateTo(0f, tween(480, easing = FastOutSlowInEasing))
        }
        launch { twist.animateTo(0f, tween(1100, delayMillis, FastOutSlowInEasing)) }
        flip.animateTo(target, tween(1060, delayMillis, FastOutSlowInEasing))
        // Lands on a slant and rocks flat.
        flip.animateTo(target + 16f, tween(70))
        flip.animateTo(target, spring(dampingRatio = 0.3f, stiffness = 700f))
    }
    // Read only in the layer and draw phases, so a spinning coin never recomposes.
    val showingTails by remember { computedStateOf { cos(flip.value * DEG) < 0f } }
    // The rendered faces (docs/design/3d-hexagram-pieces.md), once both ship; until then the coin is drawn here.
    val headsArt = rememberArt(ArtPaths.COIN_HEADS)
    val tailsArt = rememberArt(ArtPaths.COIN_TAILS)
    val art = if (headsArt != null && tailsArt != null) headsArt to tailsArt else null
    // The renders are antique brass, so their rim is too.
    val rimDark = if (art != null) BRASS_DARK else BronzeDark
    val rimMid = if (art != null) BRASS else Bronze
    val rimLight = if (art != null) BRASS_LIGHT else BronzeLight
    Box(
        modifier
            .size(size)
            // Ground shadow, outside the coin's layer so it stays on the floor and fades as the coin hops.
            .drawBehind {
                val l = lift.value
                val w = this.size.width * 0.82f * (1f - l * 0.35f)
                val h = this.size.height * 0.14f * (1f - l * 0.35f)
                drawOval(
                    Color.Black.copy(alpha = 0.22f * (1f - l * 0.6f)),
                    topLeft = Offset((this.size.width - w) / 2, this.size.height * 0.94f - h / 2),
                    size = Size(w, h),
                )
            }
            .graphicsLayer {
                rotationZ = twist.value
                translationY = -lift.value * this.size.height * 0.9f
                val s = 1f + lift.value * 0.18f
                scaleX = s
                scaleY = s
            },
        contentAlignment = Alignment.Center,
    ) {
        // Rim: the band swept between the front and back faces.
        Spacer(
            Modifier.fillMaxSize().drawWithCache {
                val r = this.size.minDimension / 2
                val c = Offset(this.size.width / 2, this.size.height / 2)
                val half = r * THICKNESS / 2
                val rimBrush = Brush.horizontalGradient(
                    0f to rimDark,
                    0.3f to rimMid,
                    0.45f to rimLight,
                    0.7f to rimMid,
                    1f to rimDark,
                    startX = c.x - r,
                    endX = c.x + r,
                )
                val path = Path()
                onDrawBehind {
                    val a = flip.value * DEG
                    val ry = r * abs(cos(a))
                    val dy = half * sin(a)
                    if (abs(dy) < 0.5f) return@onDrawBehind
                    val top = c.y - abs(dy)
                    val bottom = c.y + abs(dy)
                    path.rewind()
                    path.addOval(Rect(c.x - r, top - ry, c.x + r, top + ry))
                    path.addRect(Rect(c.x - r, top, c.x + r, bottom))
                    path.addOval(Rect(c.x - r, bottom - ry, c.x + r, bottom + ry))
                    // The square hole goes right through: keep the rim out of the tunnel between the two faces.
                    val hole = r * HOLE_HALF
                    val holeH = hole * abs(cos(a))
                    clipRect(c.x - hole, top - holeH, c.x + hole, bottom + holeH, clipOp = ClipOp.Difference) {
                        drawPath(path, rimBrush)
                    }
                    // Milled grooves along the edge.
                    val grooves = 22
                    for (i in 1 until grooves) {
                        val x = c.x - r + 2 * r * i / grooves
                        val nx = (x - c.x) / r
                        val yOff = ry * kotlin.math.sqrt(max(0f, 1f - nx * nx))
                        drawLine(
                            rimDark.copy(alpha = 0.35f),
                            Offset(x, top + yOff),
                            Offset(x, bottom + yOff),
                            strokeWidth = r * 0.018f,
                        )
                    }
                }
            }
        )
        // Face: squashed and shifted onto the side of the disc that faces the viewer.
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                val a = flip.value * DEG
                val ca = cos(a)
                val r = this.size.minDimension / 2
                scaleY = ca
                translationY = -r * THICKNESS / 2 * sin(a) * (if (ca >= 0f) 1f else -1f)
                // Offscreen, so the light falling on a rendered face tints only the coin, not its hole.
                if (art != null) compositingStrategy = CompositingStrategy.Offscreen
            },
            contentAlignment = Alignment.Center,
        ) {
            if (art != null) {
                Spacer(
                    Modifier.fillMaxSize().drawWithCache {
                        val dstSize = IntSize(this.size.width.roundToInt(), this.size.height.roundToInt())
                        val sheenBrush = Brush.radialGradient(
                            listOf(Color.White, Color.Transparent),
                            center = Offset.Zero,
                            radius = this.size.minDimension * 0.45f,
                        )
                        val sheenX = this.size.width * 0.38f
                        val halfH = this.size.height / 2f
                        onDrawBehind {
                            val a = flip.value * DEG
                            val ny = -sin(a) * (if (cos(a) >= 0f) 1f else -1f)
                            val lit = max(0f, -ny * 0.55f + abs(cos(a)) * 0.83f)
                            drawImage(
                                if (showingTails) art.second else art.first,
                                dstSize = dstSize,
                                filterQuality = FilterQuality.High,
                            )
                            // Turned away from the light, the face darkens; turned toward it, a sheen slides across.
                            drawRect(Color.Black.copy(alpha = (1f - lit) * 0.45f), blendMode = BlendMode.SrcAtop)
                            val sheenY = halfH + this.size.height * 0.45f * ny
                            translate(left = sheenX, top = sheenY) {
                                drawRect(
                                    brush = sheenBrush,
                                    topLeft = Offset(-sheenX, -sheenY),
                                    size = this.size,
                                    alpha = 0.3f * lit,
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        }
                    },
                )
                return@Box
            }
            Spacer(
                Modifier.fillMaxSize().drawWithCache {
                    val r = this.size.minDimension / 2
                    val c = Offset(this.size.width / 2, this.size.height / 2)
                    val body = Brush.radialGradient(
                        listOf(BronzeLight, Bronze, BronzeDark),
                        center = c - Offset(r * 0.3f, r * 0.3f),
                        radius = r * 1.5f,
                    )
                    val sheenBrush = Brush.radialGradient(
                        listOf(Color.White, Color.Transparent),
                        center = Offset.Zero,
                        radius = r * 0.9f,
                    )
                    val outerStroke = Stroke(r * 0.05f)
                    val innerStroke = Stroke(r * 0.025f)
                    val holeStroke = Stroke(r * 0.04f)
                    val hole = r * 0.42f
                    val holeTopLeft = c - Offset(hole / 2, hole / 2)
                    val holeSize = Size(hole, hole)
                    val holeCorner = CornerRadius(hole * 0.08f)
                    val holeFrameTopLeft = c - Offset(hole / 2 + r * 0.06f, hole / 2 + r * 0.06f)
                    val holeFrameSize = Size(hole + r * 0.12f, hole + r * 0.12f)
                    val holeFrameCorner = CornerRadius(hole * 0.1f)
                    val sheenX = c.x - r * 0.25f
                    onDrawBehind {
                        val a = flip.value * DEG
                        // Light from above and in front; the visible face's normal tips up or down as it turns.
                        val ny = -sin(a) * (if (cos(a) >= 0f) 1f else -1f)
                        val nz = abs(cos(a))
                        val lit = max(0f, -ny * 0.55f + nz * 0.83f)
                        drawCircle(body, r, c, alpha = 0.55f + 0.45f * lit)
                        // Sheen that slides across the face as it turns toward the light.
                        val sheenY = c.y + r * 0.9f * ny
                        translate(left = sheenX, top = sheenY) {
                            drawCircle(
                                brush = sheenBrush,
                                radius = r,
                                center = Offset(c.x - sheenX, c.y - sheenY),
                                alpha = 0.32f * lit,
                            )
                        }
                        drawCircle(BronzeDark.copy(alpha = 0.7f), r * 0.93f, c, style = outerStroke)
                        drawCircle(BronzeDark.copy(alpha = 0.35f), r * 0.82f, c, style = innerStroke)
                        drawRoundRect(
                            Color(0xFFF3EEE2),
                            topLeft = holeTopLeft,
                            size = holeSize,
                            cornerRadius = holeCorner,
                        )
                        drawRoundRect(
                            BronzeDark.copy(alpha = 0.8f),
                            topLeft = holeFrameTopLeft,
                            size = holeFrameSize,
                            cornerRadius = holeFrameCorner,
                            style = holeStroke,
                        )
                        if (showingTails) {
                            // Yin side: four crescent marks instead of characters.
                            TAILS_MARKS.forEach { d ->
                                drawCircle(BronzeDark.copy(alpha = 0.55f), r * 0.09f, c + d * (r * 0.6f))
                            }
                        }
                    }
                }
            )
            // Yang side: 通寶 (top/bottom) and 乾坤 (right/left) around the hole.
            val glyph = (size.value * 0.2f).sp
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (showingTails) 0f else 1f }) {
                CoinGlyph("通", Alignment.TopCenter, glyph, Modifier.padding(top = size * 0.12f))
                CoinGlyph("寶", Alignment.BottomCenter, glyph, Modifier.padding(bottom = size * 0.12f))
                CoinGlyph("乾", Alignment.CenterEnd, glyph, Modifier.padding(end = size * 0.13f))
                CoinGlyph("坤", Alignment.CenterStart, glyph, Modifier.padding(start = size * 0.13f))
            }
        }
    }
}

@Composable
private fun BoxScope.CoinGlyph(text: String, alignment: Alignment, fontSize: TextUnit, inset: Modifier) {
    Text(
        text,
        modifier = Modifier.align(alignment).then(inset),
        color = BronzeDark,
        fontSize = fontSize,
        lineHeight = fontSize,
        fontWeight = FontWeight.Bold,
    )
}
