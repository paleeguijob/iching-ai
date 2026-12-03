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

/** The pieces, straight from the cache when Home's preload already read them, so lists never redraw on first show. */
@Composable
internal fun rememberHexPieces(): HexPieces? {
    val cached = PIECE_PATHS.takeIf { paths -> paths.all { isIllustrationCached(it) } }?.let { paths ->
        piecesOf(paths.map { cachedIllustration(it) })
    }
    val pieces by produceState(cached) {
        if (value == null) value = piecesOf(PIECE_PATHS.map { loadIllustration(it) })
    }
    return pieces
}

/**
 * Draws [image] across [width], centred on the line at [top]..[top]+[height], keeping its proportions
 * (never taller than 1.8 lines, so a chunky render cannot crowd its neighbours), over a soft contact shadow.
 * [progress] fades it in and grows it from 70 % for the cast animation.
 */
internal fun DrawScope.drawPiece(image: ImageBitmap, left: Float, top: Float, width: Float, height: Float, progress: Float = 1f) {
    if (progress <= 0f) return
    val aspect = image.width.toFloat() / image.height
    var w = width
    var h = w / aspect
    if (h > height * 1.8f) {
        h = height * 1.8f
        w = h * aspect
    }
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
