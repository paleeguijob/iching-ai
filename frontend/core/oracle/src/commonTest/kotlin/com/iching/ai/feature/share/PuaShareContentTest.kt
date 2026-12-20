package com.iching.ai.feature.share

import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.ui.strings.TH_STRINGS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PuaShareContentTest {
    @Test
    fun theCardSaysHowTheRiteEndedAndWhatItMeans() {
        val card = puaShareContent(PuaRite.of(PuaResult.SAK, 3), TH_STRINGS.pua)
        assertEquals(PuaResult.SAK, card.result)
        assertTrue(card.confirmed)
        assertEquals("ศักดิ์ครบสาม · เทพตอบรับ", card.headline)
        assertEquals("ใช่ หรือทำได้", card.meaning)
        assertEquals("หงายหนึ่ง คว่ำหนึ่ง", card.faces)
        assertEquals("หัวเราะ · ยังไม่ตอบ", puaShareContent(PuaRite.of(PuaResult.LAUGH, 2), TH_STRINGS.pua).headline)
    }

    @Test
    fun theQuestionIsNotAnInputSoItCannotReachTheCard() {
        // Built from the rite alone: every field is fixed text for that rite, the same for every seeker.
        PuaResult.entries.forEach { r ->
            assertEquals(puaShareContent(PuaRite.of(r, 0), TH_STRINGS.pua), puaShareContent(PuaRite.of(r, 0), TH_STRINGS.pua))
        }
        // And it has no field a question could ride in.
        assertEquals(
            setOf("result", "confirmed", "headline", "meaning", "faces", "brand"),
            fieldsOf(puaShareContent(PuaRite.of(PuaResult.NO, 0), TH_STRINGS.pua)),
        )
    }

    private fun fieldsOf(c: PuaShareContent): Set<String> =
        Regex("(\\w+)=").findAll(c.toString()).map { it.groupValues[1] }.toSet()
}
