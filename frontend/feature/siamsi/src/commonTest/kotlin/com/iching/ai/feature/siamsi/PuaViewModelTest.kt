package com.iching.ai.feature.siamsi

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaResult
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
    private val saved = mutableListOf<Reading>()
    private val logged = mutableListOf<Pair<String, Map<String, String>>>()

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher(scheduler))

    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(vararg tosses: Int) = PuaViewModel(
        save = { saved += it; saved.size.toLong() },
        log = { name, params -> logged += name to params },
        random = Scripted(*tosses),
        nowMillis = { 1_000L },
    )

    @Test
    fun aTossSavesTheQuestionAndTheAnswerToTheJournal() {
        val vm = viewModel(0)
        vm.onToss("  ไปสัมภาษณ์พรุ่งนี้ดีไหม  ")
        scheduler.advanceUntilIdle()
        assertEquals(PuaResult.SAK, vm.state.value.result)
        val reading = saved.single()
        assertEquals("ไปสัมภาษณ์พรุ่งนี้ดีไหม", reading.question)
        assertEquals(PuaResult.SAK, reading.pua)
        assertEquals(emptyList(), reading.lines)
        assertEquals(0, reading.primaryId)
        assertEquals("", reading.interpretation)
        assertEquals(InterpretationSource.SCRIPTURE, reading.source)
        assertNull(reading.siamsi)
        assertEquals(1_000L, reading.createdAtMillis)
        assertEquals(1L, vm.state.value.savedId)
    }

    @Test
    fun theOddsFollowTheRule() {
        val vm = viewModel(2, 3)
        vm.onToss("")
        scheduler.advanceUntilIdle()
        assertEquals(PuaResult.LAUGH, vm.state.value.result)
        vm.onTossAgain()
        vm.onToss("")
        scheduler.advanceUntilIdle()
        assertEquals(PuaResult.NO, vm.state.value.result)
    }

    @Test
    fun theBlocksCannotBeThrownAgainWhileAnAnswerIsShowing() {
        val vm = viewModel(0, 3)
        vm.onToss("q")
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        assertEquals(1, saved.size)
        assertEquals(PuaResult.SAK, vm.state.value.result)
    }

    @Test
    fun tossingAgainClearsTheAnswerAndKeepsEachTossInTheJournal() {
        val vm = viewModel(3, 0)
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        vm.onLanded()
        assertTrue(vm.state.value.landed)
        vm.onTossAgain()
        assertNull(vm.state.value.result)
        assertFalse(vm.state.value.landed)
        assertNull(vm.state.value.savedId)
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        assertEquals(listOf(PuaResult.NO, PuaResult.SAK), saved.map { it.pua })
    }

    @Test
    fun eachTossIsCountedWithItsAnswerAndWhetherItWasRepeated() {
        val vm = viewModel(2, 0)
        vm.onToss("")
        scheduler.advanceUntilIdle()
        vm.onTossAgain()
        vm.onToss("ถามใหม่")
        scheduler.advanceUntilIdle()
        assertEquals(
            listOf(
                "pua_toss" to mapOf("result" to "laugh", "has_question" to "false", "repeat" to "false"),
                "pua_toss" to mapOf("result" to "sak", "has_question" to "true", "repeat" to "true"),
            ),
            logged,
        )
    }

    @Test
    fun aNewQuestionStartsFresh() {
        val vm = viewModel(0, 0)
        vm.onToss("q")
        scheduler.advanceUntilIdle()
        vm.onNewQuestion()
        assertNull(vm.state.value.result)
        vm.onToss("other")
        scheduler.advanceUntilIdle()
        assertEquals("false", logged.last().second["repeat"])
    }
}
