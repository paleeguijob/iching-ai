package com.iching.ai.feature.journal

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.siamsi.SiamSiLevel
import com.iching.ai.domain.siamsi.SiamSiPick
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.domain.siamsi.SiamSiStick
import com.iching.ai.navigation.DivinationRoute
import com.iching.ai.navigation.IChingRoute
import com.iching.ai.navigation.PuaRoute
import com.iching.ai.navigation.SiamSiPickRoute
import com.iching.ai.ui.strings.TH_STRINGS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val HEX = Hexagram(
    id = 1, nameCn = "乾", pinyin = "", nameTh = "เฉียน", pattern = "111111",
    keywords = emptyList(), judgment = "", image = "", description = "", lines = List(6) { "" },
)

private fun iching(id: Long) = Reading(
    id = id, question = "q", createdAtMillis = id, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
    interpretation = "", source = InterpretationSource.SCRIPTURE,
)

private fun siamsi(id: Long, set: String = "guanyin100", number: Int = 17, words: String = "") = Reading(
    id = id, question = "q", createdAtMillis = id, lines = emptyList(), primaryId = 0, relatingId = null,
    interpretation = words, source = if (words.isEmpty()) InterpretationSource.SCRIPTURE else InterpretationSource.AI,
    siamsi = SiamSiPick(set, number),
)

private fun pua(
    id: Long,
    result: PuaResult = PuaResult.SAK,
    question: String = "ไปดีไหม",
    saks: Int = 3,
    mode: PuaMode = PuaMode.BIG,
    category: QuestionCategory? = null,
) = Reading(
    id = id, question = question, createdAtMillis = id, lines = emptyList(), primaryId = 0, relatingId = null,
    interpretation = "", source = InterpretationSource.SCRIPTURE, pua = result, puaSaks = saks, puaMode = mode, category = category,
)

private fun stick(n: Int, level: SiamSiLevel, label: String? = null) =
    SiamSiStick(n, null, level, label, emptyList(), emptyList(), "", "", emptyMap(), emptyList())

private val GUANYIN = SiamSiSet("guanyin100", "เซียมซีเจ้าแม่กวนอิม", 100, "觀音靈籤", "", listOf(stick(17, SiamSiLevel.GOOD)))

class JournalFilterTest {
    private val all = listOf(iching(1), siamsi(2), iching(3), siamsi(4))

    @Test
    fun theThreeFilters() {
        assertEquals(listOf(1L, 2, 3, 4), filterJournal(all, JournalFilter.ALL).map { it.id })
        assertEquals(listOf(1L, 3), filterJournal(all, JournalFilter.ICHING).map { it.id })
        assertEquals(listOf(2L, 4), filterJournal(all, JournalFilter.SIAMSI).map { it.id })
    }

    @Test
    fun rowLabels() {
        assertEquals("กวนอิม ใบที่ ๑๗ · ดี · มีคำแปล", siamsiRowLabel(TH_STRINGS.journal, TH_STRINGS.common, "เซียมซีเจ้าแม่กวนอิม", 17, SiamSiLevel.GOOD, null, hasInterpretation = true))
        assertEquals("หกสิบกะจื๊อ ใบที่ ๓ 丙寅 · ดีมาก", siamsiRowLabel(TH_STRINGS.journal, TH_STRINGS.common, "เซียมซีหกสิบกะจื๊อ", 3, SiamSiLevel.EXCELLENT, "丙寅", hasInterpretation = false))
    }

    @Test
    fun aSiamSiReadingBecomesAnEntry() {
        val entry = assertNotNull(journalEntry(siamsi(2, words = "คำแปล"), mapOf(1 to HEX), mapOf("guanyin100" to GUANYIN), TH_STRINGS.journal, TH_STRINGS.common))
        assertNull(entry.primary)
        assertEquals("กวนอิม ใบที่ ๑๗ · ดี · มีคำแปล", entry.siamsi?.label)
        assertEquals(GUANYIN.stick(17), entry.siamsi?.stick)
    }

    @Test
    fun aSetNoLongerOnTheDeviceFallsBackToItsId() {
        val entry = assertNotNull(journalEntry(siamsi(2, set = "thai28", number = 5), mapOf(1 to HEX), emptyMap(), TH_STRINGS.journal, TH_STRINGS.common))
        assertEquals("thai28 ใบที่ ๕", entry.siamsi?.label)
        assertNull(entry.siamsi?.stick)
        assertNull(entry.siamsi?.set)
    }

    @Test
    fun aStickMissingFromItsSetStillShowsItsNumber() {
        val entry = assertNotNull(journalEntry(siamsi(2, number = 99), emptyMap(), mapOf("guanyin100" to GUANYIN), TH_STRINGS.journal, TH_STRINGS.common))
        assertEquals("กวนอิม ใบที่ ๙๙", entry.siamsi?.label)
    }

    @Test
    fun anIChingReadingKeepsItsHexagram() {
        assertEquals(HEX, journalEntry(iching(1), mapOf(1 to HEX), emptyMap(), TH_STRINGS.journal, TH_STRINGS.common)?.primary)
        assertNull(journalEntry(iching(1), emptyMap(), emptyMap(), TH_STRINGS.journal, TH_STRINGS.common))
    }

    @Test
    fun aSlipWithoutAnInterpretationCanBeInterpretedFromTheJournal() {
        val route = assertNotNull(siamsiInterpretRoute(siamsi(4)))
        assertEquals(com.iching.ai.navigation.SiamSiRoute("guanyin100", siamsi(4).question, siamsi(4).category?.wire, journalId = 4), route)
        assertNull(siamsiInterpretRoute(siamsi(4, words = "แปลแล้ว")))
        assertNull(siamsiInterpretRoute(iching(5)))
    }

    private fun entryOf(r: Reading) = assertNotNull(journalEntry(r, mapOf(1 to HEX), mapOf("guanyin100" to GUANYIN), TH_STRINGS.journal, TH_STRINGS.common))

    @Test
    fun eachRowSaysHowFarItsReadingCame() {
        assertEquals(JournalStatus.SCRIPTURE, journalStatus(entryOf(iching(1))))
        assertEquals(JournalStatus.HERMIT_WAITING, journalStatus(entryOf(iching(1).copy(serverId = "s1"))))
        assertEquals(JournalStatus.GUIDED, journalStatus(entryOf(iching(1).copy(source = InterpretationSource.AI, interpretation = "x"))))
        assertEquals(JournalStatus.SLIP_WAITING, journalStatus(entryOf(siamsi(2))))
        assertEquals(JournalStatus.SLIP_INTERPRETED, journalStatus(entryOf(siamsi(2, words = "คำแปล"))))
    }

    @Test
    fun eachRowOffersTheNextStep() {
        val asked = iching(1).copy(question = "งาน", category = QuestionCategory.WORK)
        assertEquals(JournalAction.AskAgain(IChingRoute("งาน", "work")), journalAction(entryOf(asked)))
        assertEquals(JournalAction.AskAgain(IChingRoute("q", null)), journalAction(entryOf(iching(1).copy(category = QuestionCategory.NEWYEAR))))
        assertEquals(JournalAction.HearHermit(DivinationRoute("q", null, resumeId = 1)), journalAction(entryOf(iching(1).copy(serverId = "s1"))))
        assertNull(journalAction(entryOf(iching(1).copy(yearOf = 2027))))
        assertEquals(JournalAction.Interpret(assertNotNull(siamsiInterpretRoute(siamsi(4)))), journalAction(entryOf(siamsi(4))))
        assertEquals(JournalAction.DrawAgain(SiamSiPickRoute("guanyin100")), journalAction(entryOf(siamsi(4, words = "แปลแล้ว"))))
        assertNull(journalAction(assertNotNull(journalEntry(siamsi(4, set = "thai28"), emptyMap(), emptyMap(), TH_STRINGS.journal, TH_STRINGS.common))))
    }

    @Test
    fun searchFindsQuestionsHexagramsSlipsAndTopics() {
        val c = TH_STRINGS.common
        val asked = entryOf(iching(1).copy(question = "เรื่องงานใหม่", category = QuestionCategory.LOVE))
        assertTrue(journalMatches(asked, "", AppLanguage.TH, c))
        assertTrue(journalMatches(asked, "งาน", AppLanguage.TH, c))
        assertTrue(journalMatches(asked, "乾", AppLanguage.TH, c))
        assertTrue(journalMatches(asked, "ความรัก", AppLanguage.TH, c))
        assertTrue(journalMatches(asked, "งาน  乾", AppLanguage.TH, c))
        assertFalse(journalMatches(asked, "งาน zzz", AppLanguage.TH, c))
        val slip = entryOf(siamsi(2))
        assertTrue(journalMatches(slip, "17", AppLanguage.TH, c))
        assertTrue(journalMatches(slip, "๑๗", AppLanguage.TH, c))
        assertTrue(journalMatches(slip, "กวนอิม", AppLanguage.TH, c))
        assertFalse(journalMatches(slip, "乾", AppLanguage.TH, c))
    }

    @Test
    fun monthsKeepTheTabsReadings() {
        val entries = listOf(entryOf(iching(1)), entryOf(siamsi(2)))
        assertEquals(listOf(1L, 2), journalMonths(entries, JournalFilter.ALL, AppLanguage.TH).flatMap { m -> m.entries.map { it.reading.id } })
        assertEquals(listOf(1L), journalMonths(entries, JournalFilter.ICHING, AppLanguage.TH).flatMap { m -> m.entries.map { it.reading.id } })
        assertEquals(listOf(2L), journalMonths(entries, JournalFilter.SIAMSI, AppLanguage.TH).flatMap { m -> m.entries.map { it.reading.id } })
        assertTrue(journalMonths(emptyList(), JournalFilter.ALL, AppLanguage.TH).isEmpty())
    }

    @Test
    fun aTossShowsUnderNeitherTheIChingNorTheSiamSiTab() {
        val mixed = listOf(iching(1), siamsi(2), pua(3))
        assertEquals(listOf(1L, 2, 3), filterJournal(mixed, JournalFilter.ALL).map { it.id })
        assertEquals(listOf(1L), filterJournal(mixed, JournalFilter.ICHING).map { it.id })
        assertEquals(listOf(2L), filterJournal(mixed, JournalFilter.SIAMSI).map { it.id })
        val entries = mixed.map(::entryOf)
        assertEquals(listOf(1L), journalMonths(entries, JournalFilter.ICHING, AppLanguage.TH).flatMap { it.entries }.map { it.reading.id })
        assertEquals(listOf(3L), journalMonths(entries, JournalFilter.ALL, AppLanguage.TH).flatMap { it.entries }.filter { it.pua != null }.map { it.reading.id })
    }

    @Test
    fun aTossBecomesAnEntryWithItsAnswer() {
        val entry = entryOf(pua(3, PuaResult.NO, saks = 2))
        assertEquals(PuaRite(listOf(PuaResult.SAK, PuaResult.SAK, PuaResult.NO)), entry.pua)
        assertNull(entry.primary)
        assertNull(entry.siamsi)
        assertEquals(JournalStatus.PUA, journalStatus(entry))
        assertEquals(JournalAction.TossAgain(PuaRoute("ไปดีไหม", null, "BIG")), journalAction(entry))
    }

    @Test
    fun searchFindsATossByItsQuestionOrItsAnswer() {
        val entry = entryOf(pua(3, PuaResult.LAUGH, question = "ย้ายงานดีไหม", saks = 0))
        assertTrue(journalMatches(entry, "ย้ายงาน", AppLanguage.TH, TH_STRINGS.common))
        assertTrue(journalMatches(entry, "หัวเราะ", AppLanguage.TH, TH_STRINGS.common))
        assertTrue(journalMatches(entry, "ไม้ปัว", AppLanguage.TH, TH_STRINGS.common))
        assertFalse(journalMatches(entry, "ศักดิ์", AppLanguage.TH, TH_STRINGS.common))
        // A rite left halfway is found by what it reached.
        val halfway = entryOf(pua(4, PuaResult.SAK, saks = 2))
        assertTrue(journalMatches(halfway, "โยนไม่ครบ", AppLanguage.TH, TH_STRINGS.common))
        assertTrue(journalMatches(entryOf(pua(5)), "ศักดิ์ครบสาม", AppLanguage.TH, TH_STRINGS.common))
        // And by the way it was asked.
        val quick = entryOf(pua(6, saks = 1, mode = PuaMode.QUICK))
        assertTrue(journalMatches(quick, "ถามเร็ว", AppLanguage.TH, TH_STRINGS.common))
        assertFalse(journalMatches(quick, "เรื่องใหญ่", AppLanguage.TH, TH_STRINGS.common))
    }

    @Test
    fun theMoonBlockTabKeepsOnlyTosses() {
        val mixed = listOf(iching(1), siamsi(2), pua(3))
        assertEquals(listOf(3L), filterJournal(mixed, JournalFilter.PUA).map { it.id })
        assertEquals(listOf(3L), journalMonths(mixed.map(::entryOf), JournalFilter.PUA, AppLanguage.TH).flatMap { it.entries }.map { it.reading.id })
    }

    @Test
    fun tossingAgainBringsTheQuestionBack() = assertEquals(
        JournalAction.TossAgain(PuaRoute("ไปดีไหม", "work", "QUICK")),
        journalAction(entryOf(pua(3, saks = 1, mode = PuaMode.QUICK, category = QuestionCategory.WORK))),
    )

    @Test
    fun onlyAnAnswerCanComeTrue() = assertEquals(
        listOf(true, true, false, false),
        listOf(pua(1), pua(2, PuaResult.NO, saks = 0), pua(3, PuaResult.LAUGH, saks = 0), pua(4, saks = 2)).map { hasOutcomeQuestion(entryOf(it)) },
    )

    @Test
    fun everyOtherReadingIsStillAskedWhetherItCameTrue() =
        assertTrue(listOf(iching(1), siamsi(2)).all { hasOutcomeQuestion(entryOf(it)) })
}
