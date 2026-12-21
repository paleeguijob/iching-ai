package com.iching.ai.feature.siamsi

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Answers each nextInt with the next scripted value (0, 1 = ศักดิ์; 2 = หัวเราะ; 3 = ไม่). */
private class Scripted(vararg values: Int) : Random() {
    private val queue = ArrayDeque(values.toList())
    override fun nextBits(bitCount: Int): Int = error("not scripted")
    override fun nextInt(until: Int): Int = queue.removeFirst()
}

@OptIn(ExperimentalCoroutinesApi::class)
class PuaViewModelTest {
    private val scheduler = TestCoroutineScheduler()

    /** The journal as rows by id, like Room's insert-or-replace. */
    private val rows = linkedMapOf<Long, Reading>()
    private val logged = mutableListOf<Pair<String, Map<String, String>>>()

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher(scheduler))

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(vararg tosses: Int, mode: PuaMode = PuaMode.BIG) = PuaViewModel(
        save = { r ->
            val id = if (r.id == 0L) rows.size + 1L else r.id
            rows[id] = r.copy(id = id)
            id
        },
        log = { name, params -> logged += name to params },
        soundEnabled = flowOf(true),
        mode = mode,
        random = Scripted(*tosses),
        nowMillis = { 1_000L },
    )

    /** Tosses and lets the blocks land, as the page does. */
    private fun PuaViewModel.tossAndLand(question: String = "q") {
        onToss(question)
        scheduler.advanceUntilIdle()
        onLanded()
    }

    @Test
    fun threeSaksInARowConfirmAndTheRiteIsOneJournalRow() {
        val vm = viewModel(0, 1, 0)
        vm.tossAndLand("  ไปสัมภาษณ์พรุ่งนี้ดีไหม  ")
        assertFalse(vm.state.value.rite.done)
        vm.tossAndLand("changed after the first toss")
        vm.tossAndLand()
        val rite = vm.state.value.rite
        assertTrue(rite.confirmed)
        val reading = rows.values.single()
        assertEquals("ไปสัมภาษณ์พรุ่งนี้ดีไหม", reading.question)
        assertEquals(PuaResult.SAK, reading.pua)
        assertEquals(3, reading.puaSaks)
        assertEquals(emptyList(), reading.lines)
        assertEquals("", reading.interpretation)
        assertEquals(InterpretationSource.SCRIPTURE, reading.source)
        assertNull(reading.siamsi)
        assertEquals(1_000L, reading.createdAtMillis)
        assertEquals(1L, vm.state.value.savedId)
    }

    @Test
    fun aLaughOrANoEndsTheRite() {
        val vm = viewModel(0, 2)
        vm.tossAndLand()
        vm.tossAndLand()
        assertTrue(vm.state.value.rite.done)
        assertEquals(PuaResult.LAUGH to 1, rows.values.single().let { it.pua to it.puaSaks })
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        assertEquals(2, vm.state.value.rite.tosses.size)
    }

    @Test
    fun theBlocksCannotBeThrownAgainWhileInTheAir() {
        val vm = viewModel(0, 3)
        vm.onToss("q")
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        assertEquals(1, vm.state.value.rite.tosses.size)
    }

    @Test
    fun aRiteLeftHalfwayStaysInTheJournal() {
        val vm = viewModel(0, 3)
        vm.tossAndLand()
        vm.onNewQuestion()
        assertEquals(PuaUi(rite = PuaRite(mode = PuaMode.BIG)), vm.state.value)
        vm.tossAndLand("other")
        assertEquals(listOf(PuaResult.SAK to 1, PuaResult.NO to 0), rows.values.map { it.pua to it.puaSaks })
    }

    @Test
    fun startingOverBeforeASaveFinishesKeepsBothRites() {
        val vm = viewModel(3, 0)
        vm.onToss("q")
        vm.onLanded()
        vm.onNewQuestion()
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        assertEquals(listOf(PuaResult.NO, PuaResult.SAK), rows.values.map { it.pua })
        assertEquals(2L, vm.state.value.savedId)
    }

    @Test
    fun eachTossAndEachRiteIsCounted() {
        val vm = viewModel(2, 0, 0, 0)
        vm.tossAndLand("ถามใหม่")
        vm.onNewQuestion()
        repeat(3) { vm.tossAndLand("ถามใหม่") }
        vm.onAskIChing()
        assertEquals(
            listOf(
                "pua_toss" to mapOf("result" to "laugh", "toss" to "1", "has_question" to "true", "repeat" to "false", "mode" to "big", "category" to "none"),
                "pua_rite" to mapOf("outcome" to "laugh", "saks" to "0", "repeat" to "false", "mode" to "big", "category" to "none"),
                "pua_toss" to mapOf("result" to "sak", "toss" to "1", "has_question" to "true", "repeat" to "true", "mode" to "big", "category" to "none"),
                "pua_toss" to mapOf("result" to "sak", "toss" to "2", "has_question" to "true", "repeat" to "true", "mode" to "big", "category" to "none"),
                "pua_toss" to mapOf("result" to "sak", "toss" to "3", "has_question" to "true", "repeat" to "true", "mode" to "big", "category" to "none"),
                "pua_rite" to mapOf("outcome" to "confirmed", "saks" to "3", "repeat" to "true", "mode" to "big", "category" to "none"),
                "pua_to_iching" to mapOf("outcome" to "confirmed", "has_question" to "true", "mode" to "big"),
            ),
            logged,
        )
    }

    @Test
    fun aNewQuestionStartsFresh() {
        val vm = viewModel(3, 0)
        vm.tossAndLand()
        vm.onNewQuestion()
        vm.onToss("other")
        scheduler.advanceUntilIdle()
        assertEquals("false", logged.last().second["repeat"])
    }

    @Test
    fun silentPrayersAreNeverCountedAsRepeats() {
        val vm = viewModel(3, 3)
        vm.tossAndLand("")
        vm.onNewQuestion()
        vm.tossAndLand("")
        assertEquals(listOf("false", "false"), logged.filter { it.first == "pua_toss" }.map { it.second["repeat"] })
    }

    @Test
    fun aQuickQuestionIsAnsweredByOneToss() {
        val vm = viewModel(0, mode = PuaMode.QUICK)
        vm.onTopic(QuestionCategory.WORK)
        vm.tossAndLand("ย้ายงานดีไหม")
        assertEquals(PuaOutcome.YES, vm.state.value.rite.outcome)
        assertEquals(PuaMode.QUICK to QuestionCategory.WORK, rows.values.single().let { it.puaMode to it.category })
    }

    @Test
    fun theWayAndTheTopicAreSettledByTheFirstToss() {
        val vm = viewModel(0)
        vm.tossAndLand()
        vm.onMode(PuaMode.QUICK)
        vm.onTopic(QuestionCategory.LOVE)
        assertEquals(PuaMode.BIG to null, vm.state.value.let { it.rite.mode to it.topic })
    }

    @Test
    fun rewordingAfterALaughKeepsOneRow() {
        val vm = viewModel(2, 3, mode = PuaMode.QUICK)
        vm.onToss("ดีไหม")
        vm.onLanded()
        // Before the first save has finished.
        vm.onReword()
        vm.tossAndLand("ย้ายงานเดือนนี้ดีไหม")
        assertEquals(listOf("ย้ายงานเดือนนี้ดีไหม" to PuaResult.NO), rows.values.map { it.question to it.pua })
        assertEquals(mapOf("mode" to "quick", "has_question" to "true"), logged.single { it.first == "pua_reword" }.second)
    }

    @Test
    fun rewordingToSilenceClearsTheOldWords() {
        val vm = viewModel(2, 0, mode = PuaMode.QUICK)
        vm.tossAndLand("ดีไหม")
        vm.onReword()
        vm.tossAndLand("")
        assertEquals("", rows.values.single().question)
    }

    @Test
    fun rewordingKeepsTheWayAndTheTopic() {
        val vm = viewModel(0, 2, mode = PuaMode.BIG)
        vm.onTopic(QuestionCategory.LOVE)
        vm.tossAndLand()
        vm.tossAndLand()
        vm.onReword()
        assertEquals(PuaUi(rite = PuaRite(mode = PuaMode.BIG), topic = QuestionCategory.LOVE), vm.state.value)
    }

    @Test
    fun onlyALaughCanBeReworded() {
        val vm = viewModel(3, mode = PuaMode.QUICK)
        vm.tossAndLand()
        vm.onReword()
        assertEquals(PuaOutcome.NO, vm.state.value.rite.outcome)
    }

    @Test
    fun anotherQuestionKeepsTheWayButNotTheTopic() {
        val vm = viewModel(3, mode = PuaMode.BIG)
        vm.onTopic(QuestionCategory.MONEY)
        vm.tossAndLand()
        vm.onNewQuestion()
        assertEquals(PuaUi(rite = PuaRite(mode = PuaMode.BIG)), vm.state.value)
    }
}
