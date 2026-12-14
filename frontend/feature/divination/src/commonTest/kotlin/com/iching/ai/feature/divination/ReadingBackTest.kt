package com.iching.ai.feature.divination

import kotlin.test.Test
import kotlin.test.assertEquals

class ReadingBackTest {

    @Test
    fun onAPhoneBackFromTheFullTextShowsTheCard() {
        for (interrupts in listOf(false, true)) {
            assertEquals(ReadingBack.SHOW_CARD, readingBack(hasCard = true, cardOpen = false, sideBySide = false, leavingInterrupts = interrupts))
        }
    }

    @Test
    fun onAPhoneBackFromTheCardAsks() {
        assertEquals(ReadingBack.CONFIRM, readingBack(hasCard = true, cardOpen = true, sideBySide = false, leavingInterrupts = false))
    }

    @Test
    fun onTwoPagesBackAlwaysAsksToClose() {
        for (open in listOf(false, true)) {
            assertEquals(ReadingBack.CONFIRM, readingBack(hasCard = true, cardOpen = open, sideBySide = true, leavingInterrupts = false))
        }
    }

    @Test
    fun interruptingAWritingHermitAsks() {
        assertEquals(ReadingBack.CONFIRM, readingBack(hasCard = false, cardOpen = false, sideBySide = false, leavingInterrupts = true))
    }

    @Test
    fun nothingToLoseLeaves() {
        assertEquals(ReadingBack.LEAVE, readingBack(hasCard = false, cardOpen = false, sideBySide = false, leavingInterrupts = false))
    }
}
