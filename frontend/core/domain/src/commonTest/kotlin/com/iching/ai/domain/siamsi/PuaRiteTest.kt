package com.iching.ai.domain.siamsi

import com.iching.ai.domain.siamsi.PuaResult.LAUGH
import com.iching.ai.domain.siamsi.PuaResult.NO
import com.iching.ai.domain.siamsi.PuaResult.SAK
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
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
}
