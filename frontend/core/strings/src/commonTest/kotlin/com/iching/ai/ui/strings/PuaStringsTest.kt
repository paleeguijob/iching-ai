package com.iching.ai.ui.strings

import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PuaStringsTest {
    private val s = TH_STRINGS.pua

    @Test
    fun anAnswerStaysTheSameForTheSameRite() {
        assertEquals("สิ่งที่ตั้งใจไว้ทำได้ ลงมือด้วยใจที่มั่นคง", s.answer(PuaOutcome.YES, null, false, 1_000L))
        assertEquals("ทางนี้เปิดอยู่ ก้าวไปทีละก้าวอย่างมีสติ", s.answer(PuaOutcome.YES, null, false, 1_001L))
    }

    @Test
    fun aTopicHasItsOwnTwoAnswers() {
        listOf(TH_STRINGS.pua, EnPuaStrings).forEach { s ->
            QuestionCategory.entries.filter { it.pickable }.forEach { t ->
                listOf(PuaOutcome.YES, PuaOutcome.NO).forEach { o ->
                    assertEquals(2, s.answers(o, t).size)
                    assertTrue(s.answers(o, t).none { it in s.answers(o, null) })
                }
            }
            assertEquals(s.answers(PuaOutcome.NO, null), s.answers(PuaOutcome.NO, QuestionCategory.NEWYEAR))
        }
    }

    @Test
    fun aSilentLaughIsAboutTheHeartNotTheWords() = (0L..2L).forEach {
        assertEquals("ใจอาจยังไม่นิ่ง หายใจลึก ๆ ตั้งจิตถึงเรื่องเดียว แล้วโยนใหม่", s.answer(PuaOutcome.LAUGH, null, true, it))
    }

    @Test
    fun theRowSaysTheAnswerAndTheWay() {
        assertEquals("ใช่ · ถามเร็ว", s.rowTitle(PuaRite.of(PuaResult.SAK, 1, PuaMode.QUICK)))
        assertEquals("ยังไม่ควร · เรื่องใหญ่", s.rowTitle(PuaRite.of(PuaResult.NO, 2)))
        assertEquals("โยนไม่ครบสามครั้ง", s.rowTitle(PuaRite.of(PuaResult.SAK, 2)))
        assertEquals("ศักดิ์ครบสาม · หงายหนึ่ง คว่ำหนึ่ง", s.answerLine(PuaRite.of(PuaResult.SAK, 3)))
        assertEquals("ศักดิ์ · หงายหนึ่ง คว่ำหนึ่ง", s.answerLine(PuaRite.of(PuaResult.SAK, 1, PuaMode.QUICK)))
    }
}
