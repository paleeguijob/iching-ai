package com.iching.ai.feature.wish

import com.iching.ai.domain.wish.Offering

// Generated from the approved altar mockup (.superpowers/brainstorm/altar2): every piece rendered by Gemini on white,
// cut out, and sized from its real size in cm against a 100 cm table, back row smaller than the front.
// All numbers are fractions of the scene's WIDTH, measured from its top-left; the scene is 819 x 723 units.

/** The scene's width over its height. */
internal const val ALTAR_ASPECT = 819f / 723f

/** The soft contact shadow under a piece: an ellipse box. */
internal data class Shadow(val left: Float, val top: Float, val width: Float, val height: Float)

/** Where a piece's picture goes, and its shadow on the table. */
internal data class AltarPiece(val left: Float, val top: Float, val width: Float, val height: Float, val shadow: Shadow)

/** A stick standing in the ash: its foot ([x], [y]), its visible [length] and its lean in degrees. */
internal data class Stick(val x: Float, val y: Float, val length: Float, val angle: Float)

internal object AltarLayout {
    /** The table, filling the scene's width below the room left above it for flowers, candles and incense. */
    val table = AltarPiece(0f, 0.3175f, 1f, 0.5653f, Shadow(0f, 0f, 0f, 0f))
    val burner = AltarPiece(left = 0.4245f, top = 0.3029f, width = 0.1697f, height = 0.1368f, shadow = Shadow(0.4226f, 0.4066f, 0.1676f, 0.0347f))
    val candleLeft = AltarPiece(left = 0.3134f, top = 0.1865f, width = 0.1270f, height = 0.1770f, shadow = Shadow(0.3125f, 0.3494f, 0.0912f, 0.0189f))
    val candleRight = AltarPiece(left = 0.5608f, top = 0.1865f, width = 0.1270f, height = 0.1770f, shadow = Shadow(0.6039f, 0.3494f, 0.0912f, 0.0189f))
    /** The wicks, where the flames stand. */
    val wickLeft = 0.3549f to 0.1914f
    val wickRight = 0.6463f to 0.1914f
    val sticks = listOf(
        Stick(x = 0.4793f, y = 0.3295f, length = 0.2503f, angle = -9f),
        Stick(x = 0.5006f, y = 0.3270f, length = 0.2503f, angle = 0f),
        Stick(x = 0.5219f, y = 0.3295f, length = 0.2503f, angle = 9f),
    )
    /** Each offering's place; the candle pair is [candleLeft] and [candleRight]. */
    val offerings: Map<Offering, AltarPiece> = mapOf(
        Offering.FLOWERS to AltarPiece(left = 0.0748f, top = 0.0617f, width = 0.2564f, height = 0.2991f, shadow = Shadow(0.0719f, 0.3238f, 0.2820f, 0.0583f)),
        Offering.ORANGES to AltarPiece(left = 0.7147f, top = 0.2399f, width = 0.2088f, height = 0.1477f, shadow = Shadow(0.7124f, 0.3381f, 0.2078f, 0.0430f)),
        Offering.TEA to AltarPiece(left = 0.1265f, top = 0.3730f, width = 0.2063f, height = 0.0781f, shadow = Shadow(0.1242f, 0.4172f, 0.2061f, 0.0426f)),
        Offering.SWEETS to AltarPiece(left = 0.6168f, top = 0.3541f, width = 0.1514f, height = 0.0965f, shadow = Shadow(0.6152f, 0.4187f, 0.1540f, 0.0319f)),
        Offering.GOLDPAPER to AltarPiece(left = 0.7924f, top = 0.3769f, width = 0.1429f, height = 0.0781f, shadow = Shadow(0.7909f, 0.4303f, 0.1453f, 0.0301f)),
    )
}

/** Where [s]'s tip is: up its length from the foot, leaning by its angle. */
internal fun stickTip(s: Stick): Pair<Float, Float> {
    val rad = s.angle * kotlin.math.PI.toFloat() / 180f
    return (s.x + kotlin.math.sin(rad) * s.length) to (s.y - kotlin.math.cos(rad) * s.length)
}
