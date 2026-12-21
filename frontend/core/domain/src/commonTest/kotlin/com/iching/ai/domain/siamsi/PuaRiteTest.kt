package com.iching.ai.domain.siamsi

import com.iching.ai.domain.siamsi.PuaResult.LAUGH
import com.iching.ai.domain.siamsi.PuaResult.NO
import com.iching.ai.domain.siamsi.PuaResult.SAK
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PuaRiteTest {
    @Test
    fun threeSaksInARowConfirm() {
        var rite = PuaRite()
        assertFalse(rite.done)
        rite += SAK
        rite += SAK
        assertFalse(rite.done)
        assertEquals(2, rite.saks)
        rite += SAK
        assertTrue(rite.done)
        assertTrue(rite.confirmed)
        assertFailsWith<IllegalStateException> { rite + SAK }
    }

    @Test
    fun aLaughOrANoEndsTheRite() {
        val laugh = PuaRite() + SAK + LAUGH
        assertTrue(laugh.done)
        assertFalse(laugh.confirmed)
        assertEquals(1, laugh.saks)
        assertTrue((PuaRite() + NO).done)
    }

    @Test
    fun aJournalRowRebuildsItsRite() {
        assertEquals(PuaRite(listOf(SAK, SAK, SAK)), PuaRite.of(SAK, 3))
        assertEquals(PuaRite(listOf(SAK, SAK, NO)), PuaRite.of(NO, 2))
        assertEquals(PuaRite(listOf(LAUGH)), PuaRite.of(LAUGH, 0))
        // A row from before the saks were kept still shows its one sak.
        assertEquals(PuaRite(listOf(SAK)), PuaRite.of(SAK, 0))
    }

    @Test
    fun aQuickRiteEndsWithItsFirstToss() {
        assertEquals(
            listOf(PuaOutcome.YES, PuaOutcome.NO, PuaOutcome.LAUGH),
            listOf(SAK, NO, LAUGH).map { (PuaRite(mode = PuaMode.QUICK) + it).outcome },
        )
        assertFailsWith<IllegalStateException> { PuaRite(mode = PuaMode.QUICK) + SAK + SAK }
    }

    @Test
    fun aBigRiteHasNoOutcomeUntilItsThirdSak() {
        assertNull((PuaRite() + SAK + SAK).outcome)
        assertEquals(PuaOutcome.YES, (PuaRite() + SAK + SAK + SAK).outcome)
        assertEquals(PuaOutcome.LAUGH, (PuaRite() + SAK + LAUGH).outcome)
    }

    @Test
    fun aRowRebuildsItsRiteByItsMode() {
        assertEquals(PuaOutcome.YES, PuaRite.of(SAK, 1, PuaMode.QUICK).outcome)
        assertNull(PuaRite.of(SAK, 1).outcome)
        assertEquals(PuaRite(listOf(NO), PuaMode.QUICK), PuaRite.of(NO, 0, PuaMode.QUICK))
    }

    @Test
    fun anUnknownModeIsTheBigOne() {
        assertEquals(listOf(PuaMode.BIG, PuaMode.BIG, PuaMode.QUICK), listOf(null, "SPIN", "QUICK").map(PuaMode::fromName))
    }
}
