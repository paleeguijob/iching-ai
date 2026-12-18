package com.iching.ai.feature.wish

import com.iching.ai.domain.wish.Offering
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AltarLayoutTest {
    private val sceneHeight = 1f / ALTAR_ASPECT

    @Test
    fun everyOfferingButTheCandlesHasItsPlaceOnTheTable() {
        assertEquals(Offering.entries.toSet() - Offering.CANDLE, AltarLayout.offerings.keys)
    }

    @Test
    fun everyPieceStaysInsideTheScene() {
        val pieces = AltarLayout.offerings.values + listOf(AltarLayout.burner, AltarLayout.candleLeft, AltarLayout.candleRight)
        pieces.forEach { p ->
            assertTrue(p.left >= 0f && p.left + p.width <= 1f, "inside left and right: $p")
            assertTrue(p.top >= 0f && p.top + p.height <= sceneHeight, "inside top and bottom: $p")
        }
    }

    @Test
    fun theSticksRiseFromTheBurnerAndTheirTipsStayInTheScene() {
        val b = AltarLayout.burner
        AltarLayout.sticks.forEach { s ->
            assertTrue(s.x in b.left..(b.left + b.width), "foot inside the burner")
            val (tx, ty) = stickTip(s)
            assertTrue(ty < s.y && ty > 0f, "tip above the foot, inside the scene")
            assertTrue(tx in 0f..1f)
        }
        // the outer sticks lean away from the middle one
        val tips = AltarLayout.sticks.map { stickTip(it).first }
        assertTrue(tips[0] < tips[1] && tips[1] < tips[2])
    }
}
