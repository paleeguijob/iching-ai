package com.iching.ai.feature.divination

/** What going back from a reading does: uncover its card, ask before leaving, or just leave. */
enum class ReadingBack { SHOW_CARD, CONFIRM, LEAVE }

/**
 * Back, whether from the system or the page's own button. On a phone the full text lies over its card, so back
 * uncovers the card first; [sideBySide] shows both already, so there back closes the reading.
 */
fun readingBack(hasCard: Boolean, cardOpen: Boolean, sideBySide: Boolean, leavingInterrupts: Boolean): ReadingBack = when {
    hasCard -> if (sideBySide || cardOpen) ReadingBack.CONFIRM else ReadingBack.SHOW_CARD
    leavingInterrupts -> ReadingBack.CONFIRM
    else -> ReadingBack.LEAVE
}
