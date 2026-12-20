package com.iching.ai.feature.share

import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.ui.strings.TH_STRINGS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PuaShareContentTest {
    @Test
    fun theCardGivesTheAnswerWithoutSayingHowItWasAsked() {
        val quick = puaShareContent(PuaRite.of(PuaResult.SAK, 1, PuaMode.QUICK), 0L, TH_STRINGS.pua)
        assertEquals(listOf("ใช่", "ศักดิ์", "สิ่งที่ตั้งใจไว้ทำได้ ลงมือด้วยใจที่มั่นคง"), listOf(quick.title, quick.toss, quick.meaning))
        assertEquals(quick, puaShareContent(PuaRite.of(PuaResult.SAK, 3), 0L, TH_STRINGS.pua))
    }

    @Test
    fun theCardHasNoFieldForTheQuestionOrItsTopic() = assertEquals(
        setOf("result", "confirmed", "title", "toss", "meaning", "faces", "brand"),
        fieldsOf(puaShareContent(PuaRite.of(PuaResult.NO, 0), 0L, TH_STRINGS.pua)),
    )

    @Test
    fun onlyAnAnswerCanBeShared() {
        // A laugh answers nothing, and neither does a rite left halfway.
        listOf(PuaRite.of(PuaResult.LAUGH, 0), PuaRite.of(PuaResult.SAK, 2), PuaRite()).forEach {
            assertFailsWith<IllegalStateException> { puaShareContent(it, 0L, TH_STRINGS.pua) }
        }
    }

    private fun fieldsOf(c: PuaShareContent): Set<String> =
        Regex("(\\w+)=").findAll(c.toString()).map { it.groupValues[1] }.toSet()
}
