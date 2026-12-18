package com.iching.ai.feature.wish

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntRect
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** One puff of incense smoke, in the space of the canvas it rises in (the stick's tip is at the bottom centre). */
internal data class Puff(val x: Float, val y: Float, val radius: Float, val alpha: Float)

/** How long a puff takes from the tip to fading away. */
internal const val SMOKE_LIFE_SECONDS = 4.8f

/** Where in its life (0 at the tip, 1 gone) puff [index] of [count] is at [timeSeconds]; the puffs are spread evenly. */
internal fun smokeAge(index: Int, count: Int, timeSeconds: Float): Float {
    val a = timeSeconds / SMOKE_LIFE_SECONDS + index.toFloat() / count
    return a - floor(a)
}

/**
 * A puff at [age]: it leaves the tip small and faint, swells and sways as it rises, drifts a little with the air, and
 * thins away near the top. [seed] (0..1) gives each puff its own sway.
 */
internal fun smokePuff(age: Float, seed: Float, width: Float, height: Float): Puff {
    val k = age.coerceIn(0f, 1f)
    val sway = sin((k * 2.2f + seed) * 2 * PI).toFloat() * width * 0.16f * k
    val breeze = width * 0.12f * k * k
    return Puff(
        x = width / 2 + sway + breeze,
        y = height * (1f - k),
        radius = width * (0.05f + 0.38f * k.pow(1.3f)),
        alpha = min(1f, k * 20f) * (1f - k).pow(2.2f) * 0.42f,
    )
}

// The wish slip art (files/art/wish_slip.png, 768 px): the scroll itself, the plain strips that may stretch, and the
// paper inside its gold frame. The seal sits in the paper's lower right; the tassel hangs at x 365..405.
internal const val SLIP_CROP_LEFT = 179
internal const val SLIP_CROP_TOP = 48
internal const val SLIP_CROP_RIGHT = 589
internal const val SLIP_CROP_BOTTOM = 720
private const val SLIP_STRETCH_LEFT = 290
private const val SLIP_STRETCH_RIGHT = 355
private const val SLIP_STRETCH_TOP = 200
private const val SLIP_STRETCH_BOTTOM = 400
internal const val SLIP_PAPER_LEFT = 262
internal const val SLIP_PAPER_TOP = 145
internal const val SLIP_PAPER_RIGHT = 505
internal const val SLIP_SEAL_TOP = 430

/** A piece of the slip art ([src], art pixels) and where it is drawn ([dst]); a [corner] is never stretched. */
internal data class SlipSlice(val src: IntRect, val dst: Rect, val corner: Boolean)

/**
 * The slip cut in nine so it can hold any length of wish: only a plain strip of rods and paper stretches, so the frame
 * corners, the seal and the tassel keep their shape. [scale] is drawn pixels per art pixel.
 */
internal fun slipSlices(width: Float, height: Float, scale: Float): List<SlipSlice> {
    val xs = intArrayOf(SLIP_CROP_LEFT, SLIP_STRETCH_LEFT, SLIP_STRETCH_RIGHT, SLIP_CROP_RIGHT)
    val ys = intArrayOf(SLIP_CROP_TOP, SLIP_STRETCH_TOP, SLIP_STRETCH_BOTTOM, SLIP_CROP_BOTTOM)
    val colW = floatArrayOf((xs[1] - xs[0]) * scale, 0f, (xs[3] - xs[2]) * scale).also { it[1] = max(0f, width - it[0] - it[2]) }
    val rowH = floatArrayOf((ys[1] - ys[0]) * scale, 0f, (ys[3] - ys[2]) * scale).also { it[1] = max(0f, height - it[0] - it[2]) }
    return buildList {
        var top = 0f
        for (r in 0..2) {
            var left = 0f
            for (c in 0..2) {
                add(
                    SlipSlice(
                        src = IntRect(xs[c], ys[r], xs[c + 1], ys[r + 1]),
                        dst = Rect(left, top, left + colW[c], top + rowH[r]),
                        corner = c != 1 && r != 1,
                    ),
                )
                left += colW[c]
            }
            top += rowH[r]
        }
    }
}

/** Where the wish is written: on the paper, inside its frame and above the seal. */
internal fun slipPaper(width: Float, height: Float, scale: Float): Rect = Rect(
    left = (SLIP_PAPER_LEFT - SLIP_CROP_LEFT) * scale,
    top = (SLIP_PAPER_TOP - SLIP_CROP_TOP) * scale,
    right = width - (SLIP_CROP_RIGHT - SLIP_PAPER_RIGHT) * scale,
    bottom = height - (SLIP_CROP_BOTTOM - SLIP_SEAL_TOP) * scale,
)
