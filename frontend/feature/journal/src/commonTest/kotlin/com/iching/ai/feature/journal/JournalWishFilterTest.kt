package com.iching.ai.feature.journal

import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.feature.journal.WishDetailBlock.CAST
import com.iching.ai.feature.journal.WishDetailBlock.HEAR_SAGE
import com.iching.ai.feature.journal.WishDetailBlock.OUTCOME
import com.iching.ai.feature.journal.WishDetailBlock.READING
import com.iching.ai.feature.journal.WishDetailBlock.READ_AGAIN
import com.iching.ai.feature.journal.WishDetailBlock.STATUS
import com.iching.ai.feature.journal.WishDetailBlock.THANKS
import com.iching.ai.feature.journal.WishDetailBlock.WAITING
import com.iching.ai.feature.journal.WishDetailBlock.WISH
import com.iching.ai.navigation.WishRoute
import com.iching.ai.navigation.JournalEntryRoute
import com.iching.ai.navigation.WishFulfilledRoute
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.strings.TH_STRINGS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val DAY = 86_400_000L
private val EN = stringsFor(AppLanguage.EN)

private val HEX1 = Hexagram(
    id = 1, nameCn = "乾", pinyin = "", nameTh = "เฉียน", pattern = "111111",
    keywords = emptyList(), judgment = "", image = "", description = "", lines = List(6) { "" },
)

private fun cast(id: Long) = Reading(
    id = id, question = "q", createdAtMillis = id, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
    interpretation = "", source = InterpretationSource.SCRIPTURE,
)

private fun wish(id: Long, status: WishStatus = WishStatus.READ, words: String = "ขอให้ได้งานลับมาก", castAt: Long = id, remindAt: Long? = null) = Reading(
    id = id, question = words, createdAtMillis = castAt, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
    interpretation = if (status == WishStatus.CAST) "" else "คำอ่าน", source = InterpretationSource.AI, serverId = "w$id",
    wish = WishInfo(WishCategory.WORK, null, null, 1, null, status, remindAt, null, null, null),
)

class JournalWishFilterTest {
    private val all = listOf(cast(1), wish(2), cast(3), wish(4))
    private val hexagrams = mapOf(1 to HEX1)

    private fun entry(r: Reading) = journalEntry(r, hexagrams, emptyMap(), TH_STRINGS.journal, TH_STRINGS.common)!!

    @Test
    fun wishesHaveTheirOwnTabAndShowUnderAll() {
        assertEquals(listOf(1L, 2, 3, 4), filterJournal(all, JournalFilter.ALL).map { it.id })
        assertEquals(listOf(1L, 3), filterJournal(all, JournalFilter.ICHING).map { it.id })
        assertEquals(listOf(2L, 4), filterJournal(all, JournalFilter.WISH).map { it.id })
        assertEquals(listOf(), filterJournal(all, JournalFilter.SIAMSI).map { it.id })
        val months = journalMonths(all.map(::entry), JournalFilter.WISH, com.iching.ai.domain.model.AppLanguage.TH)
        assertEquals(listOf(2L, 4), months.flatMap { it.entries }.map { it.reading.id })
    }

    @Test
    fun aWishRowCarriesItsWish() {
        val e = entry(wish(2))
        assertEquals(WishStatus.READ, e.wish?.status)
        assertEquals(JournalStatus.WISH, journalStatus(e))
    }

    @Test
    fun anUnpaidWishGoesBackToTheSageOnTheSameCast() {
        val e = entry(wish(2, WishStatus.CAST, castAt = 10 * DAY))
        assertEquals(JournalAction.HearSage(WishRoute(journalId = 2)), journalAction(e, now = 12 * DAY))
    }

    @Test
    fun anUnpaidWishPastSevenDaysHasNoAction() {
        val e = entry(wish(2, WishStatus.CAST, castAt = 10 * DAY))
        assertNull(journalAction(e, now = 18 * DAY))
        assertEquals(TH_STRINGS.wish.statusExpired, wishStatusLabel(e, now = 18 * DAY, TH_STRINGS.wish))
    }

    @Test
    fun aReadWishHasNoPill() = assertNull(journalAction(entry(wish(2)), now = 3 * DAY))

    @Test
    fun aWishWhoseReminderCameRoundAsksForTheAnswer() {
        val e = entry(wish(2, remindAt = 5 * DAY))
        assertEquals(JournalAction.AnswerWish(JournalEntryRoute(2)), journalAction(e, now = 6 * DAY))
    }

    @Test
    fun aWishThatCameTrueAsksForThanks() {
        val e = entry(wish(2, WishStatus.FULFILLED))
        assertEquals(JournalAction.GiveThanks(WishFulfilledRoute(2)), journalAction(e, now = 6 * DAY))
    }

    @Test
    fun aThankedOrWithdrawnWishHasNoPill() {
        assertNull(journalAction(entry(wish(2, WishStatus.THANKED)), now = 6 * DAY))
        assertNull(journalAction(entry(wish(2, WishStatus.WITHDRAWN)), now = 6 * DAY))
    }

    @Test
    fun theStatusNeverSaysTheWish() {
        listOf(WishStatus.CAST, WishStatus.READ, WishStatus.FULFILLED, WishStatus.THANKED, WishStatus.WITHDRAWN).forEach { s ->
            listOf(TH_STRINGS.wish, EN.wish).forEach { strings ->
                val label = wishStatusLabel(entry(wish(2, s, remindAt = DAY)), now = 2 * DAY, strings)
                assertFalse("ลับมาก" in label, label)
                assertTrue(label.isNotBlank())
            }
        }
    }

    @Test
    fun aSilentWishIsTitledAsOne() {
        assertEquals(TH_STRINGS.wish.silentWishTitle, wishRowTitle(entry(wish(2, words = "")), TH_STRINGS.wish))
        assertEquals("ขอให้ได้งานลับมาก", wishRowTitle(entry(wish(2)), TH_STRINGS.wish))
    }

    @Test
    fun aWishIsFoundByItsCategory() {
        assertTrue(journalMatches(entry(wish(2)), "การงาน", com.iching.ai.domain.model.AppLanguage.TH, TH_STRINGS.common))
    }

    private val threeTasks =
        "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๑"

    @Test
    fun aWaitingRowSaysHowManyTasksWereStarted() {
        fun label(done: Set<Int>, remindAt: Long? = null): String {
            val r = wish(2, remindAt = remindAt).copy(interpretation = threeTasks)
            return wishStatusLabel(entry(r.copy(wish = r.wish!!.copy(tasksDone = done))), now = 2 * DAY, TH_STRINGS.wish)
        }
        assertEquals("รอสมหวัง · ลงมือแล้ว ๑ จาก ๓", label(setOf(0)))
        assertEquals("รอสมหวัง", label(emptySet()))
        assertEquals(TH_STRINGS.wish.statusAsk, label(setOf(0), remindAt = DAY))
    }

    @Test
    fun thePageFollowsTheWish() {
        fun blocks(status: WishStatus, remindAt: Long? = null) = wishDetailBlocks(wish(2, status, remindAt = remindAt).wish!!, now = 5 * DAY)
        val waiting = listOf(WISH, WAITING, CAST, READ_AGAIN, OUTCOME)
        assertEquals(waiting, blocks(WishStatus.READ))
        assertEquals(waiting, blocks(WishStatus.READ, remindAt = 6 * DAY))
        assertEquals(listOf(WISH, OUTCOME, WAITING, CAST, READ_AGAIN), blocks(WishStatus.READ, remindAt = 5 * DAY))
        assertEquals(listOf(WISH, STATUS, CAST, HEAR_SAGE), blocks(WishStatus.CAST))
        assertEquals(listOf(WISH, STATUS, CAST, READING, THANKS), blocks(WishStatus.FULFILLED))
        assertEquals(listOf(WISH, STATUS, CAST, READING), blocks(WishStatus.THANKED))
        assertEquals(listOf(WISH, STATUS, CAST, READING), blocks(WishStatus.WITHDRAWN))
    }
}
