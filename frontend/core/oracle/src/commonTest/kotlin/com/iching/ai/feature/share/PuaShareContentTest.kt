package com.iching.ai.feature.share

import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.ui.strings.TH_STRINGS
import kotlin.test.Test
import kotlin.test.assertEquals

class PuaShareContentTest {
    @Test
    fun theCardSaysHowTheBlocksFellAndWhatItMeans() {
        val card = puaShareContent(PuaResult.SAK, TH_STRINGS.pua)
        assertEquals(PuaResult.SAK, card.result)
        assertEquals("ศักดิ์ · เทพตอบรับ", card.headline)
        assertEquals("ใช่ หรือทำได้", card.meaning)
        assertEquals("คว่ำหนึ่ง หงายหนึ่ง", card.faces)
    }

    @Test
    fun theQuestionIsNotAnInputSoItCannotReachTheCard() {
        // Built from the result alone: every field is fixed text for that result, the same for every seeker.
        PuaResult.entries.forEach { r ->
            assertEquals(puaShareContent(r, TH_STRINGS.pua), puaShareContent(r, TH_STRINGS.pua))
        }
        // And it has no field a question could ride in.
        assertEquals(setOf("result", "headline", "meaning", "faces", "brand"), fieldsOf(puaShareContent(PuaResult.NO, TH_STRINGS.pua)))
    }

    private fun fieldsOf(c: PuaShareContent): Set<String> =
        Regex("(\\w+)=").findAll(c.toString()).map { it.groupValues[1] }.toSet()
}
