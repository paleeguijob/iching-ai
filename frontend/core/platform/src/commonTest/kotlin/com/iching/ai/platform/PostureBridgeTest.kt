package com.iching.ai.platform

import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PostureBridgeTest {
    @BeforeTest
    @AfterTest
    fun forget() = PostureBridge.reset()

    @Test
    fun startsUnknown() = assertNull(PostureBridge.reading.value)

    @Test
    fun updateReplacesTheWholeReading() {
        PostureBridge.update(foldVertical = true, foldStart = 475.5, foldEnd = 475.5, halfOpen = true, barEdge = "right", barTop = 124.0)
        PostureBridge.update(foldVertical = false, foldStart = 480.0, foldEnd = 482.0, halfOpen = false, barEdge = null, barTop = 0.0)
        val reading = assertNotNull(PostureBridge.reading.value)
        assertEquals(false, reading.foldVertical)
        assertEquals(480.0, reading.foldStart)
        assertEquals(482.0, reading.foldEnd)
        assertEquals(false, reading.halfOpen)
        assertNull(reading.barEdge)
        assertEquals(0.0, reading.barTop)
    }

    @Test
    fun updateWithoutFoldClearsAnEarlierFold() {
        PostureBridge.update(foldVertical = true, foldStart = 475.5, foldEnd = 475.5, halfOpen = true, barEdge = "right", barTop = 124.0)
        PostureBridge.updateWithoutFold(barEdge = "right", barTop = 174.0)
        val reading = assertNotNull(PostureBridge.reading.value)
        assertNull(reading.foldVertical)
        assertEquals(false, reading.halfOpen)
        assertEquals("right", reading.barEdge)
        assertEquals(174.0, reading.barTop)
    }

    /** iOS reports on every layout pass; the same reading again must not redraw the app. */
    @Test
    fun theSameReadingTwiceIsOneValue() {
        PostureBridge.updateWithoutFold(barEdge = "right", barTop = 174.0)
        val first = PostureBridge.reading.value
        PostureBridge.updateWithoutFold(barEdge = "right", barTop = 174.0)
        assertEquals(first, PostureBridge.reading.value)
    }
}
