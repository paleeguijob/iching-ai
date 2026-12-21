package com.iching.ai.domain.wish

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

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

    @Test
    fun noCutOfTheStreamEverShowsAMarker() {
        for (cut in 0..sample.length) {
            val s = assertNotNull(streamWishSections(sample.take(cut)), "cut at $cut")
            assertTrue(s.parts.none { '[' in it || ']' in it }, "cut at $cut: ${s.parts}")
        }
        assertEquals(5, streamWishSections(sample)!!.parts.size)
    }

    @Test
    fun theStreamFillsTheSectionBeingRead() {
        assertEquals(listOf("คำขอนี้มีทาง"), streamWishSections("[ทางของคำขอ] คำขอนี้มีทาง [จังห")!!.parts)
        assertEquals(listOf("มีทาง", ""), streamWishSections("[ทางของคำขอ] มีทาง\n[จังหวะเวลา]")!!.parts)
    }

    @Test
    fun aStreamWithoutTheFormatIsShownWhole() {
        assertNull(streamWishSections("คำขอนี้มีทาง"))
        assertNull(streamWishSections("[ทางของคำขอ] ก [สิ่งที่ควรทำ] ข"))
        assertEquals("ทางของคำขอ\nก สิ่งที่ควรทำ\nข", wishTextWithoutMarkers("[ทางของคำขอ] ก [สิ่งที่ควรทำ] ข [อ้าง"))
    }

    @Test
    fun aNumberInsideATaskDoesNotStartANewOne() {
        assertEquals(
            listOf("ทบทวนงาน ๓ เดือน", "คุยกับหัวหน้า ๒ ครั้ง", "พัก"),
            splitWishActions("๑ ทบทวนงาน ๓ เดือน\n๒ คุยกับหัวหน้า ๒ ครั้ง\n๓ พัก"),
        )
        assertEquals(listOf("ทบทวนงาน ๓ เดือน", "พัก"), splitWishActions("๑ ทบทวนงาน ๓ เดือน ๒ พัก"))
    }

    @Test
    fun aNumberInsideATaskEqualToTheNextOneDoesNotStartIt() {
        assertEquals(listOf("เขียนแผน", "ทบทวน ๓ เดือน", "พัก"), splitWishActions("๑ เขียนแผน ๒ ทบทวน ๓ เดือน ๓ พัก"))
        assertEquals(listOf("ติดต่อ ๒ บริษัท", "โทรหาเพื่อน", "พัก"), splitWishActions("๑ ติดต่อ ๒ บริษัท ๒ โทรหาเพื่อน ๓ พัก"))
        assertEquals(listOf("เขียนแผน", "ทบทวน ๓ เดือน"), splitWishActions("๑ เขียนแผน ๒ ทบทวน ๓ เดือน"))
    }

    @Test
    fun aTaskThatBeginsLikeACountIsStillATask() {
        assertEquals(listOf("เขียน", "วันนี้โทรหาเพื่อน", "ทบทวน ๒ ครั้ง"), splitWishActions("๑ เขียน ๒ วันนี้โทรหาเพื่อน ๓ ทบทวน ๒ ครั้ง"))
        assertEquals(listOf("เขียน", "คุย", "ทบทวน ๓ เดือน"), splitWishActions("๑ เขียน ๒ คุย ๓ ทบทวน ๓ เดือน"))
    }
}
