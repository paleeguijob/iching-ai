package com.iching.ai.feature.share

import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.ui.strings.EnWishStrings
import com.iching.ai.ui.strings.ThWishStrings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class WishShareContentTest {
    @Test
    fun shareCardNeverHasTheWish() {
        val c = wishShareContent(
            wish = "ลับมาก",
            category = WishCategory.MONEY,
            hexagramNumber = 37,
            hexagramName = "เจียเหริน",
            hexagramCn = "家人",
            summary = "ทางเปิดจากคนใกล้ตัว",
            strings = ThWishStrings,
        )
        assertFalse(c.texts().any { "ลับมาก" in it }, c.toString())
        assertEquals("การเงิน", c.category)
        assertEquals("ทางเปิดจากคนใกล้ตัว", c.blessing)
    }

    @Test
    fun aSummaryThatRepeatsTheWishIsReplacedByTheBlessing() {
        val c = wishShareContent("ได้งานใหม่", WishCategory.WORK, 1, "เฉียน", "乾", summary = "เรื่องได้งานใหม่จะสำเร็จ", strings = ThWishStrings)
        assertEquals(ThWishStrings.shareBlessing, c.blessing)
    }

    @Test
    fun noSummaryUsesTheBlessing() {
        val c = wishShareContent("", WishCategory.LOVE, 1, "Qian", "乾", summary = null, strings = EnWishStrings)
        assertEquals(EnWishStrings.shareBlessing, c.blessing)
    }
}

class WishFulfilledShareContentTest {
    @Test
    fun saysTheCategoryAndTheDays() {
        val c = wishFulfilledShareContent(WishCategory.STUDY, days = 45, strings = ThWishStrings)
        assertEquals("การเรียน · สอบ", c.category)
        assertEquals("ขอ–สมหวัง ๔๕ วัน", c.days)
        assertEquals(listOf(ThWishStrings.fulfilledShareLabel, "การเรียน · สอบ", "ขอ–สมหวัง ๔๕ วัน", ThWishStrings.shareBrand), c.texts())
    }
}
