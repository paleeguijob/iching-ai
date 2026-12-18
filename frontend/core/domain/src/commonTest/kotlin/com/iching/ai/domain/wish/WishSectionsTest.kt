package com.iching.ai.domain.wish

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WishSectionsTest {
    private val sample = """
        [ทางของคำขอ] คำขอนี้มีทาง คนใกล้ตัวจะเปิดประตูให้
        [จังหวะเวลา] ครึ่งแรกของปีให้เตรียมตัว
        [สิ่งที่ควรทำ] ๑ บอกคนใกล้ตัว ๒ ปรับประวัติงาน ๓ อย่ารับข้อเสนอแรกเพียงเพราะเงิน
        [สิ่งที่ต้องระวัง] เส้นแปรที่ ๕ เตือนเรื่องคำพูด
        [อ้างอิง] กวาที่ ๓๗ 家人 ตัวบทและเส้นที่ ๕
    """.trimIndent()

    @Test
    fun parsesFiveSections() {
        val s = parseWishSections(sample)!!
        assertEquals("คำขอนี้มีทาง คนใกล้ตัวจะเปิดประตูให้", s.path)
        assertEquals("ครึ่งแรกของปีให้เตรียมตัว", s.timing)
        assertEquals(listOf("บอกคนใกล้ตัว", "ปรับประวัติงาน", "อย่ารับข้อเสนอแรกเพียงเพราะเงิน"), s.actions)
        assertEquals("เส้นแปรที่ ๕ เตือนเรื่องคำพูด", s.caution)
        assertEquals("กวาที่ ๓๗ 家人 ตัวบทและเส้นที่ ๕", s.reference)
    }

    @Test
    fun actionsOnTheirOwnLinesWithArabicDigits() {
        val s = parseWishSections(sample.replace("๑ บอกคนใกล้ตัว ๒ ปรับประวัติงาน ๓ ", "\n1. บอกคนใกล้ตัว\n2. ปรับประวัติงาน\n3. "))!!
        assertEquals(3, s.actions.size)
        assertEquals("บอกคนใกล้ตัว", s.actions[0])
    }

    @Test
    fun actionsWithoutNumbersStayOneItem() {
        val s = parseWishSections(sample.replace("๑ บอกคนใกล้ตัว ๒ ปรับประวัติงาน ๓ อย่ารับข้อเสนอแรกเพียงเพราะเงิน", "ทำดีต่อไป"))!!
        assertEquals(listOf("ทำดีต่อไป"), s.actions)
    }

    @Test
    fun missingMarkerFallsBack() {
        assertNull(parseWishSections("ไม่มีป้าย"))
        assertNull(parseWishSections(sample.replace("[จังหวะเวลา]", "")))
    }

    @Test
    fun markersOutOfOrderFallBack() {
        assertNull(parseWishSections(sample.replace("[ทางของคำขอ]", "[x]").replace("[อ้างอิง]", "[ทางของคำขอ]")))
    }

    @Test
    fun anEmptySectionFallsBack() {
        assertNull(parseWishSections(sample.replace("ครึ่งแรกของปีให้เตรียมตัว", " ")))
    }
}
