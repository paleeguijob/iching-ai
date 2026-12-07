package com.iching.ai.domain.siamsi

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SiamSiNewSetTest {
    private fun set(addedOn: Long?) = SiamSiSet("jiazi60", "Jiazi", 60, "t", "n", emptyList(), addedOn = addedOn)

    @Test
    fun readsIsoDates() {
        assertEquals(0L, epochDayOf("1970-01-01"))
        assertEquals(20_413L, epochDayOf("2025-11-21"))
        assertEquals(20_778L, epochDayOf("2026-11-21"))
        assertNull(epochDayOf("21/11/2026"))
        assertNull(epochDayOf("2026-13-01"))
    }

    @Test
    fun newForThirtyDaysAfterItCame() {
        val added = 20_778L
        assertTrue(set(added).isNew(today = added, drawnSetIds = emptyList()))
        assertTrue(set(added).isNew(today = added + 29, drawnSetIds = emptyList()))
        assertFalse(set(added).isNew(today = added + 30, drawnSetIds = emptyList()))
        assertFalse(set(added).isNew(today = added - 1, drawnSetIds = emptyList()))
    }

    @Test
    fun notNewOnceDrawnFromOrWithoutADate() {
        assertFalse(set(20_778L).isNew(today = 20_780L, drawnSetIds = listOf("jiazi60")))
        assertFalse(set(null).isNew(today = 20_780L, drawnSetIds = emptyList()))
    }
}
