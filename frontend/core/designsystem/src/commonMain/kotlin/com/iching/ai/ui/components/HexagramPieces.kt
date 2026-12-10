package com.iching.ai.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt

/**
 * The 3D renders a hexagram is built from (docs/design/3d-hexagram-pieces.md): one yang bar, one yin half
 * (drawn twice), and brass versions of both for changing lines. Any piece whose file has not shipped is null,
 * and that line falls back to the bar drawn in code.
 */
internal class HexPieces(
    val yang: ImageBitmap?,
    val yin: ImageBitmap?,
    val yangMoving: ImageBitmap?,
    val yinMoving: ImageBitmap?,
) {
    fun piece(isYang: Boolean, moving: Boolean): ImageBitmap? = when {
        moving && isYang -> yangMoving
        moving -> yinMoving
        isYang -> yang
        else -> yin
    }
}

private val PIECE_PATHS = listOf(ArtPaths.HEX_YANG, ArtPaths.HEX_YIN, ArtPaths.HEX_YANG_MOVING, ArtPaths.HEX_YIN_MOVING)

private fun piecesOf(bitmaps: List<ImageBitmap?>) = HexPieces(bitmaps[0], bitmaps[1], bitmaps[2], bitmaps[3])

private var cachedPieces: HexPieces? = null

/** The pieces, straight from the cache when Home's preload already read them, so lists never redraw on first show. */
@Composable
internal fun rememberHexPieces(): HexPieces? {
    cachedPieces?.let { return it }
    val cached = PIECE_PATHS.takeIf { paths -> paths.all { isIllustrationCached(it) } }?.let { paths ->
        piecesOf(paths.map { cachedIllustration(it) }).also { cachedPieces = it }
    }
    if (cached != null) return cached
    val pieces by produceState<HexPieces?>(null) {
        val loaded = piecesOf(PIECE_PATHS.map { loadIllustration(it) })
        cachedPieces = loaded
        value = loaded
    }
    return pieces
}

/**
 * How thick a drawn line is for its length: the red yang render's own proportions (764 × 128 once trimmed to
 * the bar). Every piece is drawn to this, so brass and red, whole and half, come out the same size.
 */
internal const val PIECE_THICKNESS = 128f / 764f

/**
 * Draws [image] exactly across [width] and [pieceHeight], centred on the line at [top]..[top]+[height], over a
 * soft contact shadow. The renders are trimmed to the bar, so this box is the bar itself.
 * [progress] fades it in and grows it from 70 % for the cast animation.
 */
internal fun DrawScope.drawPiece(
    image: ImageBitmap,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    pieceHeight: Float,
    progress: Float = 1f,
) {
    if (progress <= 0f) return
    var w = width
    var h = pieceHeight
    val grow = 0.7f + 0.3f * progress
    w *= grow
    h *= grow
    val cx = left + width / 2
    val cy = top + height / 2
    val shadowW = w * 0.92f
    val shadowH = h * 0.5f
    drawRoundRect(
        Color.Black.copy(alpha = 0.10f * progress),
        Offset(cx - shadowW / 2, cy + h / 2 - shadowH * 0.55f),
        Size(shadowW, shadowH),
        CornerRadius(shadowH / 2),
    )
    drawImage(
        image,
        dstOffset = IntOffset((cx - w / 2).roundToInt(), (cy - h / 2).roundToInt()),
        dstSize = IntSize(w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)),
        alpha = progress,
        filterQuality = FilterQuality.High,
    )
}
