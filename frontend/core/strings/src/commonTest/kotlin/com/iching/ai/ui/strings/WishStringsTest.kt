package com.iching.ai.ui.strings

import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Offering
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishVow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Every string the wish rite's screens 2–7 can show, called with sample values. */
internal fun wishSamples(s: WishStrings): List<String> = listOf(
    s.title, s.cardTagline, s.newBadge, s.chooseTitle, s.chooseBody, s.chooseDuration, s.steps, s.priceFree, s.priceCoins(2),
    s.start, s.stepOf(1, 5), s.leaveTitle, s.leaveBody, s.leaveStay, s.leaveGo, s.offeringsTitle, s.offeringsBody, s.festivalOfferings("ตรุษจีน"), s.skipOfferings,
    s.incenseTitle, s.incenseBody, s.incenseNext(3), s.plant, s.wishTitle, s.wishBody, s.wishHint, s.count(42, 300),
    s.vowTitle, s.vowOptional, s.vowOtherHint, s.vowBlankNote, s.silentWish, s.offerWish, s.puaTitle, s.puaPrompt,
    s.puaToss, s.editWish, s.tossAgain, s.goOn, s.acceptedTitle, s.acceptedBody, s.castSix, s.casting, s.castFailed,
    s.smokeLabel, s.altarLabel, s.tossPrompt, s.castLead(WishCategory.WORK), s.castHeading(37, WishCategory.FAMILY), s.castChanging(listOf(3)), s.castChanging(listOf(3, 5)),
    s.judgment, s.readMore, s.readLess, s.payTitle, s.premiumOption,
    s.leaveUnpaid, s.readingMeta(WishCategory.MONEY, 37, "DATE"), s.reading, s.readFailed, s.retry, s.sectionPath,
    s.sectionTiming, s.sectionActions, s.actionNumber(3), s.tasksHint, s.tasksQuestion, s.tasksAllDone(3), s.waitingProgress(1, 3), s.waitingDay(7, 30), s.waitingDay(7, null), s.readAgain, s.sectionCaution, s.referencePrefix, s.aiNote, s.remindTitle, s.remindMonths(1),
    s.remindMonths(3), s.remindNone, s.reminderSet(1), s.reminderSet(null), s.weekNote, s.keepSlip, s.share, s.shareLabel, s.shareBlessing,
    s.shareBrand, s.filterWish, s.silentWishTitle, s.statusUnpaid, s.statusExpired, s.statusWaiting, s.statusAsk,
    s.statusFulfilled, s.statusThanked, s.statusWithdrawn, s.actionHearSage, s.actionAnswer, s.outcomeTitle, s.cameTrue, s.notYet,
    s.notYetDone, s.withdraw, s.withdrawTitle, s.withdrawBody, s.giveThanks, s.thanksTitle, s.thanksDays(1), s.thanksDays(45),
    s.vowPromise("VOW"), s.noVow, s.lightThanks, s.thanksDone, s.shareFulfilled, s.backToJournal, s.fulfilledShareLabel,
    s.fulfilledShareDays(1), s.fulfilledShareDays(45), s.reminderTitle, s.remindersSetting, s.weekTitle(WishCategory.STUDY), s.weekBody(3), s.remindersSettingSubtitle, s.remindBlocked,
) + s.payIncludes + WishCategory.entries.flatMap { listOf(s.reminderBody(it, 1), s.reminderBody(it, 3)) } + listOf(WishPayState.PremiumDaily(3), WishPayState.PremiumMixed, WishPayState.Coins(7), WishPayState.NeedCoins(1), WishPayState.AiOff).flatMap {
    listOf(s.choosePrice(it, 2), s.payButton(it, 2, "PRICE"), s.payButton(it, 2, null), s.payNote(it, 2))
} + WishCategory.entries.map(s::category) + WishVow.entries.map(s::vow) + Offering.entries.flatMap {
    listOf(s.offering(it), s.offeringState(it, placed = true), s.offeringState(it, placed = false))
} + (1..3).flatMap { listOf(s.incenseStick(it, lit = true), s.incenseStick(it, lit = false)) } +
    PuaResult.entries.flatMap { listOf(s.puaHeadline(it), s.puaMeaning(it), s.puaTerm(it)) }

class WishStringsTest {
    @Test
    fun theCardTaglineFitsTwoLines() {
        // Two lines of Home's full-row card at font scale 1.3 hold about this many characters.
        assertTrue(ThWishStrings.cardTagline.length <= 50, ThWishStrings.cardTagline)
        assertTrue(EnWishStrings.cardTagline.length <= 60, EnWishStrings.cardTagline)
    }

    @Test
    fun theThaiRitePromisesNothingAndCallsNothingEntertainment() {
        val banned = listOf("บันเทิง", "แน่นอน", "รับประกัน")
        wishSamples(ThWishStrings).forEach { text -> banned.forEach { assertFalse(it in text, "\"$it\" in: $text") } }
    }

    @Test
    fun theThaiRiteUsesThaiDigits() {
        wishSamples(ThWishStrings).forEach { assertFalse(Regex("[0-9]").containsMatchIn(it), "Arabic digit in: $it") }
    }

    @Test
    fun everyLanguageHasTheSection() {
        assertTrue(stringsFor(com.iching.ai.domain.model.AppLanguage.TH).wish === ThWishStrings)
        assertTrue(stringsFor(com.iching.ai.domain.model.AppLanguage.EN).wish === EnWishStrings)
    }

    @Test
    fun theWeekNudgeNamesTheTopicAndHowManyTasks() {
        assertEquals("ครบ ๗ วันของคำขอเรื่องการงาน", ThWishStrings.weekTitle(WishCategory.WORK))
        assertEquals("นักพรตฝากสิ่งที่ควรทำไว้ ๓ ข้อ ท่านได้ลงมือข้อไหนแล้วบ้าง", ThWishStrings.weekBody(3))
        assertEquals("7 days since your wish about work", EnWishStrings.weekTitle(WishCategory.WORK))
        assertEquals("The sage left you 3 things to do. Which have you started?", EnWishStrings.weekBody(3))
    }

    @Test
    fun theBlocksSayWhatTheyMeanBeforeWhatTheyAreCalled() {
        fun card(s: WishStrings, r: PuaResult) = listOf(s.puaHeadline(r), s.puaMeaning(r), s.puaTerm(r))
        assertEquals(listOf("เทพตอบรับ", "เทพรับคำขอของท่านไว้แล้ว", "หงายหนึ่ง คว่ำหนึ่ง เรียกว่า ศักดิ์"), card(ThWishStrings, PuaResult.SAK))
        assertEquals(listOf("เทพยังไม่ตอบ", "ลองกล่าวคำขอให้ชัดขึ้น แล้วโยนใหม่ได้", "หงายทั้งคู่ เรียกว่า หัวเราะ"), card(ThWishStrings, PuaResult.LAUGH))
        assertEquals(listOf("เทพยังไม่รับคำขอนี้", "ลองทบทวนสิ่งที่ขอ แล้วโยนใหม่ได้", "คว่ำทั้งคู่ เรียกว่า ไม่"), card(ThWishStrings, PuaResult.NO))
        assertEquals(listOf("The gods accept", "Your wish is in their hands", "One up, one down: sak"), card(EnWishStrings, PuaResult.SAK))
        assertEquals(listOf("No answer yet", "Say your wish more clearly, then toss again", "Both up: a laugh"), card(EnWishStrings, PuaResult.LAUGH))
        assertEquals(listOf("The gods do not accept this wish yet", "Think over what you ask, then toss again", "Both down: no"), card(EnWishStrings, PuaResult.NO))
    }
}
