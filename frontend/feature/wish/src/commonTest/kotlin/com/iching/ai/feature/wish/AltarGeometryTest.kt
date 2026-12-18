package com.iching.ai.feature.wish

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AltarGeometryTest {
    private val w = 100f
    private val h = 200f

    @Test
    fun smokeIsInvisibleAtTheTipAndGoneAtTheTop() {
        assertEquals(0f, smokePuff(age = 0f, seed = 0.3f, width = w, height = h).alpha, 0.001f)
        assertTrue(smokePuff(age = 0.999f, seed = 0.3f, width = w, height = h).alpha < 0.01f)
        assertTrue(smokePuff(age = 0.2f, seed = 0.3f, width = w, height = h).alpha > 0.2f)
    }

    @Test
    fun smokeRisesFromTheTipAndBillowsOutAsItGoes() {
        val young = smokePuff(age = 0.05f, seed = 0.7f, width = w, height = h)
        val old = smokePuff(age = 0.8f, seed = 0.7f, width = w, height = h)
        assertTrue(abs(young.x - w / 2) < w * 0.05f, "starts at the stick's tip")
        assertTrue(young.y > h * 0.9f, "starts at the bottom, where the tip is")
        assertTrue(old.y < h * 0.4f, "rises")
        assertTrue(old.radius > young.radius * 4, "swells as it rises")
    }

    @Test
    fun puffsOfOneStickAreSpreadOverTheirLife() {
        val ages = (0 until 8).map { smokeAge(index = it, count = 8, timeSeconds = 1.3f) }
        assertTrue(ages.all { it in 0f..1f })
        assertEquals(8, ages.map { (it * 8).toInt() }.toSet().size, "one puff in each eighth of the life")
    }

    @Test
    fun theSlipStretchesOnlyItsPlainMiddle() {
        val k = 0.5f
        val slices = slipSlices(width = 340f, height = 400f, scale = k)
        assertEquals(9, slices.size)
        // The pieces tile the whole slip with no gap or overlap.
        assertEquals(340f * 400f, slices.sumOf { (it.dst.width * it.dst.height).toDouble() }.toFloat(), 1f)
        // Corners keep the art's own proportions (seal, rod ends and tassel are not stretched).
        slices.filter { it.corner }.forEach { s ->
            assertEquals(s.src.width * k, s.dst.width, 0.01f)
            assertEquals(s.src.height * k, s.dst.height, 0.01f)
        }
    }

    @Test
    fun theWishIsWrittenOnThePaperOnly() {
        val k = 0.5f
        val p = slipPaper(width = 340f, height = 400f, scale = k)
        assertTrue(p.left >= (SLIP_PAPER_LEFT - SLIP_CROP_LEFT) * k)
        assertTrue(p.right <= 340f - (SLIP_CROP_RIGHT - SLIP_PAPER_RIGHT) * k)
        assertTrue(p.bottom <= 400f - (SLIP_CROP_BOTTOM - SLIP_SEAL_TOP) * k, "stays above the seal")
    }
}
