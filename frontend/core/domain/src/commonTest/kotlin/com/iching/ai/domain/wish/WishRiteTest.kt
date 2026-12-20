package com.iching.ai.domain.wish

import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Offering.CANDLE
import com.iching.ai.domain.wish.Offering.FLOWERS
import com.iching.ai.domain.wish.Offering.GOLDPAPER
import com.iching.ai.domain.wish.Offering.ORANGES
import com.iching.ai.domain.wish.Offering.SWEETS
import com.iching.ai.domain.wish.Offering.TEA
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertEquals

class WishRiteTest {
    private val tray = offeringsFor(null)
    private fun atIncense() = WishRite().choose(WishCategory.WORK).skipOfferings()
    private fun atPua() = atIncense().light().light().light().plant().submitWish("ขอให้ได้งาน", WishVow.MERIT, null)

    @Test fun normalTrayHasFour() = assertEquals(listOf(CANDLE, ORANGES, FLOWERS, TEA), tray)

    @Test fun festivalTrayHasSix() =
        assertEquals(listOf(CANDLE, ORANGES, FLOWERS, TEA, SWEETS, GOLDPAPER), offeringsFor(Festival("cny2570", "ตรุษจีน")))

    @Test fun choosingACategoryOpensTheTray() {
        val r = WishRite().choose(WishCategory.LOVE)
        assertEquals(RiteStep.OFFERINGS, r.step)
        assertEquals(WishCategory.LOVE, r.category)
    }

    @Test fun placingAllMovesToIncense() {
        var r = WishRite().choose(WishCategory.WORK)
        tray.dropLast(1).forEach { r = r.place(it, tray) }
        assertEquals(RiteStep.OFFERINGS, r.step)
        r = r.place(tray.last(), tray)
        assertEquals(RiteStep.INCENSE, r.step)
        assertEquals(tray.toSet(), r.placed)
    }

    @Test fun placingTheSameOfferingTwiceCountsOnce() {
        val r = WishRite().choose(WishCategory.WORK).place(CANDLE, tray).place(CANDLE, tray)
        assertEquals(setOf(CANDLE), r.placed)
        assertEquals(RiteStep.OFFERINGS, r.step)
    }

    @Test fun skipOfferingsAlwaysWorks() {
        val r = WishRite().choose(WishCategory.WORK).skipOfferings()
        assertEquals(RiteStep.INCENSE, r.step)
        assertEquals(emptySet(), r.placed)
    }

    @Test fun plantNeedsThreeSticks() {
        val two = atIncense().light().light().plant()
        assertEquals(RiteStep.INCENSE, two.step)
        val three = two.light()
        assertEquals(3, three.incenseLit)
        assertEquals(RiteStep.INCENSE, three.step)
        assertEquals(RiteStep.WISH, three.plant().step)
        assertEquals(3, three.light().incenseLit, "a fourth stick is not lit")
    }

    @Test fun wishIsClipped() {
        val r = atIncense().light().light().light().plant().submitWish("ก".repeat(400), WishVow.OTHER, "ข".repeat(80))
        assertEquals(300, r.wish.length)
        assertEquals(60, r.vowText!!.length)
        assertEquals(RiteStep.PUA, r.step)
    }

    @Test fun aVowOtherThanOtherKeepsNoText() {
        assertEquals(null, atIncense().light().light().light().plant().submitWish("x", WishVow.MERIT, "ทิ้ง").vowText)
    }

    @Test fun laughStaysOnPuaAndCountsToss() {
        val laugh = atPua().toss(PuaResult.LAUGH)
        assertEquals(RiteStep.PUA, laugh.step)
        assertEquals(1, laugh.tosses.size)
        val sak = laugh.toss(PuaResult.SAK)
        assertEquals(RiteStep.ACCEPTED, sak.step)
        assertEquals(listOf(PuaResult.LAUGH, PuaResult.SAK), sak.tosses)
    }

    @Test fun editWishKeepsTosses() {
        val r = atPua().toss(PuaResult.NO).editWish()
        assertEquals(RiteStep.WISH, r.step)
        assertEquals(listOf(PuaResult.NO), r.tosses)
        assertEquals("ขอให้ได้งาน", r.wish)
    }

    @Test fun castStartsOnlyOnceTheGodsAccept() {
        assertEquals(RiteStep.PUA, atPua().startCast().step)
        assertEquals(RiteStep.CAST, atPua().toss(PuaResult.SAK).startCast().step)
    }

    @Test fun stepsOutOfTurnChangeNothing() {
        val r = WishRite()
        assertEquals(r, r.light().plant().toss(PuaResult.SAK).place(CANDLE, tray).submitWish("x", null, null))
    }

    @Test fun anEmptyOtherVowIsNoVow() {
        val r = WishRite(step = RiteStep.WISH).submitWish("ขอ", WishVow.OTHER, "  ")
        assertNull(r.vow)
        assertNull(r.vowText)
    }

    @Test fun everySakIsShownBeforeTheBlessing() {
        val first = WishRite(step = RiteStep.PUA).toss(PuaResult.SAK)
        assertEquals(RiteStep.PUA, first.page)
        assertEquals(RiteStep.ACCEPTED, first.receiveBlessing().page)
        val again = first.receiveBlessing().startCast().backToWish().submitWish("ขอใหม่", null, null).toss(PuaResult.SAK)
        assertEquals(RiteStep.PUA, again.page)
    }

    @Test fun aRiteSurvivesBeingSaved() {
        val r = WishRite(
            RiteStep.PUA, WishCategory.LOVE, setOf(TEA, CANDLE), 3, "ขอ\nสองบรรทัด, มีจุลภาค", WishVow.OTHER, "ถวายส้ม", listOf(PuaResult.LAUGH, PuaResult.NO),
        )
        assertEquals(r, wishRiteFromSaved(r.toSaved()))
        assertEquals(WishRite(), wishRiteFromSaved(WishRite().toSaved()))
        assertNull(wishRiteFromSaved(listOf("x")))
        assertNull(wishRiteFromSaved(r.toSaved().map { "x" }))
    }

    @Test fun aCastCutShortGoesBackToTheBlessing() {
        val r = WishRite(step = RiteStep.ACCEPTED).receiveBlessing().startCast()
        val back = wishRiteFromSaved(r.toSaved())!!
        assertEquals(RiteStep.ACCEPTED, back.step)
        assertEquals(RiteStep.ACCEPTED, back.page)
    }
}
