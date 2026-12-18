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
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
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

/** Where each offering stands on the table, as fractions of the table's width and height (its top edge is ~0.3). */
private val SPOTS = mapOf(
    Offering.ORANGES to Offset(0.24f, 0.30f),
    Offering.FLOWERS to Offset(0.76f, 0.26f),
    Offering.TEA to Offset(0.40f, 0.38f),
    Offering.SWEETS to Offset(0.60f, 0.38f),
    Offering.GOLDPAPER to Offset(0.84f, 0.42f),
)

/**
 * The altar: the table with the burner in its middle, each offering placed so far dropping into its spot, a pair of
 * candles with live flames once lit, and the incense in the burner. The smoke and flames are drawn here, not art.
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
    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(1.1f).semantics { contentDescription = strings.altarLabel }) {
        val w = maxWidth
        val h = maxHeight
        Illustration(ArtPaths.ALTAR_TABLE, contentDescription = null, modifier = Modifier.fillMaxSize()) {}
        if (Offering.CANDLE in placed) {
            Candle(Modifier.offset(w * 0.06f, h * 0.10f))
            Candle(Modifier.offset(w * 0.86f, h * 0.10f))
        }
        SPOTS.forEach { (o, at) ->
            if (o in placed) {
                DroppedOffering(o, size = w * 0.22f, modifier = Modifier.offset(w * at.x - w * 0.11f, h * at.y - w * 0.16f))
            }
        }
        val burner = w * 0.34f
        Box(Modifier.offset(w * 0.5f - burner / 2, h * 0.34f).size(burner)) {
            Illustration(ArtPaths.ALTAR_BURNER, contentDescription = null, modifier = Modifier.fillMaxSize()) {}
        }
        IncenseSticks(
            lit = incenseLit,
            onLight = onLight,
            modifier = Modifier.offset(w * 0.5f - burner / 2, h * 0.02f).width(burner).height(h * 0.40f),
        )
        // The smoke has the room above the tips to rise in, past the top of the scene if it likes.
        val tipY = h * 0.02f + h * 0.40f * STICK_TIP
        val gap = (burner - STICK_SLOT * INCENSE_STICKS) / (INCENSE_STICKS + 1)
        repeat(minOf(incenseLit, INCENSE_STICKS)) { i ->
            val tipX = w * 0.5f - burner / 2 + gap * (i + 1) + STICK_SLOT * i + STICK_SLOT / 2
            IncenseSmoke(Modifier.offset(tipX - SMOKE_WIDTH / 2, tipY - SMOKE_RISE).size(SMOKE_WIDTH, SMOKE_RISE))
        }
    }
}

/** Each stick's tap target, and where its glowing tip stands within the sticks' box (from the top). */
private val STICK_SLOT = 48.dp
private const val STICK_TIP = 0.45f
private val SMOKE_WIDTH = 120.dp
private val SMOKE_RISE = 150.dp

/** An offering that drops onto the table with a small bounce the moment it is placed. */
@Composable
private fun DroppedOffering(o: Offering, size: Dp, modifier: Modifier) {
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)) }
    Box(modifier.size(size).scale(drop.value)) {
        Illustration(ArtPaths.offering(o), contentDescription = null, modifier = Modifier.fillMaxSize()) {}
    }
}

/** A plain red candle with a flame that flickers. */
@Composable
private fun Candle(modifier: Modifier) {
    val red = ZenColors.CinnabarRed
    Box(modifier.width(18.dp).height(64.dp)) {
        Flame(Modifier.align(Alignment.TopCenter).width(14.dp).height(22.dp))
        Canvas(Modifier.align(Alignment.BottomCenter).width(12.dp).height(42.dp)) {
            drawRoundRect(red, cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
        }
    }
}

/** A small flame swaying and breathing; used on the candles and the lit incense tips. */
@Composable
fun Flame(modifier: Modifier) {
    val palette = ZenColors.current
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
        drawPath(flame, Brush.verticalGradient(listOf(palette.bronzeLight, palette.cinnabarRed), startY = top, endY = size.height))
    }
}

/**
 * Three sticks standing in the burner. Each lit stick glows at its tip and smokes; on the incense step each is a
 * 48 dp target read aloud as lit or not.
 */
@Composable
private fun IncenseSticks(lit: Int, onLight: ((Int) -> Unit)?, modifier: Modifier) {
    val strings = LocalStrings.current.wish
    val palette = ZenColors.current
    Row(modifier, horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        repeat(INCENSE_STICKS) { i ->
            val n = i + 1
            val isLit = n <= lit
            // Only the next stick can be lit, so the three are lit in order.
            val tap = onLight?.takeIf { n == lit + 1 }
            Box(
                Modifier
                    .width(STICK_SLOT)
                    .fillMaxSize()
                    .semantics {
                        contentDescription = strings.incenseStick(n, isLit)
                        if (tap != null) role = Role.Button
                    }
                    .then(if (tap != null) Modifier.clickable { tap(n) } else Modifier),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val x = size.width / 2
                    val top = size.height * STICK_TIP
                    drawLine(palette.bronzeDark, Offset(x, size.height * 0.98f), Offset(x, top), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(palette.cinnabarRed, Offset(x, top + 10.dp.toPx()), Offset(x, top), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    if (isLit) drawCircle(palette.bronzeLight, radius = 3.dp.toPx(), center = Offset(x, top))
                }
            }
        }
    }
}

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
