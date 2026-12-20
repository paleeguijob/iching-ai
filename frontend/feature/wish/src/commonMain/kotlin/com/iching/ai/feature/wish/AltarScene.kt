package com.iching.ai.feature.wish

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.wish.INCENSE_STICKS
import com.iching.ai.domain.wish.Offering
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors

/**
 * The altar, as approved in the mockup: the red lacquer table, the burner on its runner with three sticks in the ash,
 * the candle pair once offered, and each offering dropping onto its own place with its own soft shadow. Every piece
 * is a real-size picture laid out in [AltarLayout]; the flames, the glowing tips and the smoke are drawn here.
 */
@Composable
fun AltarScene(
    placed: Set<Offering>,
    incenseLit: Int,
    modifier: Modifier = Modifier,
    /** Set on the incense step: tapping a stick lights it. */
    onLight: ((stick: Int) -> Unit)? = null,
) {
    val strings = LocalStrings.current.wish
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(ALTAR_ASPECT).semantics { contentDescription = strings.altarLabel }) {
        val w = maxWidth
        // A warm light behind the table, so it stands in a room rather than on the page.
        Canvas(Modifier.fillMaxSize()) {
            // Squashed to the scene's shape, so it fades to nothing at its own edge (a cut edge shows on dark pages).
            val middle = Offset(size.width / 2, size.height / 2)
            scale(scaleX = 1f, scaleY = size.height / size.width, pivot = middle) {
                drawCircle(
                    Brush.radialGradient(listOf(WARM_LIGHT.copy(alpha = 0.5f), WARM_LIGHT.copy(alpha = 0f)), center = middle, radius = size.width / 2),
                    radius = size.width / 2,
                    center = middle,
                )
            }
        }
        // One soft shadow on the floor under the four feet; the table picture carries none of its own.
        Canvas(Modifier.fillMaxSize()) {
            val t = AltarLayout.table
            val cy = size.width * (t.top + t.height) - size.width * 0.018f
            val rx = size.width * 0.47f
            val center = Offset(size.width / 2, cy)
            // A round soft spot squashed flat, so it fades out on every side.
            scale(scaleX = 1f, scaleY = 0.06f, pivot = center) {
                drawCircle(
                    Brush.radialGradient(listOf(FLOOR_SHADOW.copy(alpha = 0.22f), FLOOR_SHADOW.copy(alpha = 0f)), center = center, radius = rx),
                    radius = rx,
                    center = center,
                )
            }
        }
        Piece(ArtPaths.ALTAR_TABLE, AltarLayout.table, w, shadow = false)
        if (Offering.CANDLE in placed) {
            Dropped { Piece(ArtPaths.ALTAR_CANDLE, AltarLayout.candleLeft, w) }
            Dropped { Piece(ArtPaths.ALTAR_CANDLE, AltarLayout.candleRight, w, mirror = true) }
        }
        // Back row first, so the front row stands before it.
        AltarLayout.offerings.entries.sortedBy { it.value.top + it.value.height }.forEach { (o, at) ->
            if (o in placed && at.top + at.height < AltarLayout.burner.top + AltarLayout.burner.height) {
                Dropped { Piece(ArtPaths.altarOffering(o), at, w) }
            }
        }
        Piece(ArtPaths.ALTAR_BURNER, AltarLayout.burner, w)
        IncenseSticks(incenseLit, onLight, w)
        AltarLayout.offerings.entries.sortedBy { it.value.top + it.value.height }.forEach { (o, at) ->
            if (o in placed && at.top + at.height >= AltarLayout.burner.top + AltarLayout.burner.height) {
                Dropped { Piece(ArtPaths.altarOffering(o), at, w) }
            }
        }
        if (Offering.CANDLE in placed) {
            listOf(AltarLayout.wickLeft, AltarLayout.wickRight).forEach { (x, y) ->
                CandleGlow(Modifier.offset(w * x - w * 0.18f, w * y - w * 0.02f).width(w * 0.36f).height(w * 0.26f))
                Flame(Modifier.offset(w * x - FLAME_W / 2, w * y - FLAME_H + 2.dp).size(FLAME_W, FLAME_H))
            }
        }
        // The smoke has the room above the tips to rise in, past the top of the scene if it likes.
        AltarLayout.sticks.take(incenseLit.coerceIn(0, INCENSE_STICKS)).forEach { s ->
            val (tx, ty) = stickTip(s)
            IncenseSmoke(Modifier.offset(w * tx - SMOKE_WIDTH / 2, w * ty - SMOKE_RISE).size(SMOKE_WIDTH, SMOKE_RISE))
        }
    }
}

private val SMOKE_WIDTH = 110.dp
private val SMOKE_RISE = 130.dp
private val FLAME_W = 9.dp
private val FLAME_H = 15.dp
private val STICK_SLOT = 48.dp
private val WARM_LIGHT = androidx.compose.ui.graphics.Color(0xFFFFE0B0)
private val CONTACT = androidx.compose.ui.graphics.Color(0xFF2D0C06)
private val FLAME_CORE = androidx.compose.ui.graphics.Color(0xFFFFF8DA)
private val FLAME_GOLD = androidx.compose.ui.graphics.Color(0xFFFFC65E)
private val FLAME_ORANGE = androidx.compose.ui.graphics.Color(0xFFE8642C)
/** Candlelight on the table: a warm amber, kept faint so the lacquer reads lit rather than washed. */
private val CANDLELIGHT = androidx.compose.ui.graphics.Color(0xFFFFB45A)

/** A picture laid on the altar at [at] (fractions of the scene's width [w]), over its soft contact shadow. */
@Composable
internal fun Piece(path: String, at: AltarPiece, w: Dp, shadow: Boolean = true, mirror: Boolean = false) {
    if (shadow) {
        val s = at.shadow
        Canvas(Modifier.offset(w * s.left, w * s.top).width(w * s.width).height(w * s.height)) {
            drawOval(Brush.radialGradient(listOf(CONTACT.copy(alpha = 0.55f), CONTACT.copy(alpha = 0f))))
        }
    }
    Illustration(
        path,
        contentDescription = null,
        modifier = Modifier
            .offset(w * at.left, w * at.top)
            .width(w * at.width)
            .height(w * at.height)
            .then(if (mirror) Modifier.graphicsLayer { scaleX = -1f } else Modifier),
    ) {}
}

/** Something offered: it falls a little onto the table and settles, the moment it is placed. */
@Composable
private fun Dropped(content: @Composable () -> Unit) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessLow)) }
    Box(
        Modifier.graphicsLayer {
            alpha = drop.value.coerceIn(0f, 1f)
            translationY = (1f - drop.value) * -26.dp.toPx()
        },
    ) { content() }
}

/** The warm pool of light a lit candle throws on the table. */
@Composable
private fun CandleGlow(modifier: Modifier) {
    val t = rememberInfiniteTransition()
    val breath by t.animateFloat(0.85f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse))
    Canvas(modifier) {
        drawOval(Brush.radialGradient(listOf(CANDLELIGHT.copy(alpha = 0.22f * breath), CANDLELIGHT.copy(alpha = 0f))))
    }
}

/** A small flame swaying and breathing; used on the candles and the lit incense tips. */
@Composable
fun Flame(modifier: Modifier) {
    val t = rememberInfiniteTransition()
    val sway by t.animateFloat(-1f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse))
    val breath by t.animateFloat(0.85f, 1.05f, infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse))
    Canvas(modifier) {
        val cx = size.width / 2
        val top = size.height * (1f - breath)
        val tip = Offset(cx + sway * size.width * 0.12f, top)
        val flame = Path().apply {
            moveTo(tip.x, tip.y)
            cubicTo(size.width, size.height * 0.45f, size.width * 0.85f, size.height, cx, size.height)
            cubicTo(size.width * 0.15f, size.height, 0f, size.height * 0.45f, tip.x, tip.y)
        }
        // A bright core low in the flame, warm gold above, fading to orange at the tip and the edges.
        drawPath(
            flame,
            Brush.radialGradient(
                0f to FLAME_CORE,
                0.35f to FLAME_GOLD,
                0.8f to FLAME_ORANGE,
                1f to FLAME_ORANGE.copy(alpha = 0f),
                center = Offset(cx, size.height * 0.72f),
                radius = size.height * 0.75f,
            ),
        )
    }
}

/**
 * Three sticks standing in the ash of the burner. Each lit stick glows at its tip; on the incense step each is a
 * 48 dp target read aloud as lit or not, and only the next one can be lit, so they are lit in order.
 */
@Composable
internal fun IncenseSticks(lit: Int, onLight: ((Int) -> Unit)?, w: Dp) {
    val strings = LocalStrings.current.wish
    val t = rememberInfiniteTransition()
    val ember by t.animateFloat(0.75f, 1f, infiniteRepeatable(tween(800, easing = LinearEasing), RepeatMode.Reverse))
    AltarLayout.sticks.forEachIndexed { i, s ->
        val n = i + 1
        val isLit = n <= lit
        val tap = onLight?.takeIf { n == lit + 1 }
        val len = w * s.length
        val thick = len * STICK_PICTURE_RATIO
        // The picture stands on its foot and leans about it.
        Illustration(
            ArtPaths.ALTAR_STICK,
            contentDescription = null,
            modifier = Modifier
                .offset(w * s.x - thick / 2, w * s.y - len)
                .width(thick)
                .height(len)
                .graphicsLayer {
                    rotationZ = s.angle
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                },
        ) {}
        val (tx, ty) = stickTip(s)
        if (isLit) {
            Canvas(Modifier.offset(w * tx - 7.dp, w * ty - 7.dp).size(14.dp)) {
                drawCircle(Brush.radialGradient(listOf(EMBER_CORE, EMBER.copy(alpha = 0.8f * ember), EMBER.copy(alpha = 0f))))
            }
        }
        // The tap target runs along the upper part of the stick, where a finger finds it.
        Box(
            Modifier
                .offset(w * (s.x + tx) / 2 - STICK_SLOT / 2, w * ty)
                .width(STICK_SLOT)
                .height(len * 0.8f)
                .semantics {
                    contentDescription = strings.incenseStick(n, isLit)
                    if (tap != null) role = Role.Button
                }
                .then(if (tap != null) Modifier.clickable { tap(n) } else Modifier),
        )
    }
    // Only the next stick takes a tap, so a finger anywhere over the three lights it: the sticks stand too close for
    // a slot each. A screen reader keeps the per-stick buttons above.
    if (onLight != null && lit < AltarLayout.sticks.size) {
        val tips = AltarLayout.sticks.map { stickTip(it) }
        val left = minOf(AltarLayout.sticks.minOf { it.x }, tips.minOf { it.first })
        val right = maxOf(AltarLayout.sticks.maxOf { it.x }, tips.maxOf { it.first })
        val top = tips.minOf { it.second }
        val bottom = AltarLayout.sticks.minOf { it.y }
        Box(
            Modifier
                .offset(w * left - STICK_SLOT / 2, w * top)
                .width(w * (right - left) + STICK_SLOT)
                .height(w * (bottom - top) * 0.85f)
                .clearAndSetSemantics {}
                .clickable(interactionSource = null, indication = null) { onLight(lit + 1) },
        )
    }
}

/** The stick picture's width over its height (files/art/altar_stick.png, 13 x 328). */
private const val STICK_PICTURE_RATIO = 13f / 328f
private val EMBER = androidx.compose.ui.graphics.Color(0xFFFF8A3C)
private val FLOOR_SHADOW = androidx.compose.ui.graphics.Color(0xFF3A2A20)
private val EMBER_CORE = androidx.compose.ui.graphics.Color(0xFFFFF1C0)

/**
 * Smoke rising from a stick's tip at the bottom centre of [modifier]: soft puffs that leave the tip faint, swell and
 * sway as they rise, drift a little with the air and thin away. From the wish on, a small one stays by the step count,
 * so the seeker still stands before the altar. [puffs] sets how thick it is.
 */
@Composable
fun IncenseSmoke(modifier: Modifier, puffs: Int = 30) {
    val time by produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1_000_000_000f }
    }
    Canvas(modifier) {
        repeat(puffs) { i ->
            val age = smokeAge(i, puffs, time)
            val seed = (i * 0.618034f) % 1f
            val p = smokePuff(age, seed, size.width, size.height)
            if (p.alpha <= 0.002f) return@repeat
            val center = Offset(p.x, p.y)
            drawCircle(
                Brush.radialGradient(
                    0f to SMOKE.copy(alpha = p.alpha),
                    0.6f to SMOKE.copy(alpha = p.alpha * 0.55f),
                    1f to SMOKE.copy(alpha = 0f),
                    center = center,
                    radius = p.radius,
                ),
                radius = p.radius,
                center = center,
            )
        }
    }
}

/** Warm grey, so the smoke shows on the pale paper without reading as dirt. */
private val SMOKE = androidx.compose.ui.graphics.Color(0xFFA9A39A)
