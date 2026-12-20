package com.iching.ai.feature.journal

import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.SiamSiSetRef
import com.iching.ai.domain.repository.HexagramRepository
import com.iching.ai.domain.repository.JournalRepository
import com.iching.ai.domain.repository.SiamSiRepository
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.domain.usecase.DeleteReadingUseCase
import com.iching.ai.domain.usecase.GetHexagramsUseCase
import com.iching.ai.domain.usecase.GetReadingUseCase
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.ResolveCastUseCase
import com.iching.ai.domain.usecase.SaveOutcomeUseCase
import com.iching.ai.domain.wish.SaveWishStatusUseCase
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.session.FakeJournal
import com.iching.ai.session.NoSettings
import com.iching.ai.ui.strings.AppLanguageHolder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private const val DAY = 86_400_000L

/** A wish's page in the journal: its ticks and what is counted of it. */
@OptIn(ExperimentalCoroutinesApi::class)
class WishEntryViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private val logged = mutableListOf<Pair<String, Map<String, String>>>()
    private val reminded = mutableListOf<Reading>()

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher(scheduler))
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    /** The server's answer to a change, held back when a test wants it slow. */
    private var answer = CompletableDeferred(Unit)
    private var deleted = false

    private var row = Reading(
        id = 4, question = "คำขอลับ", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
        interpretation = "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๑",
        source = InterpretationSource.AI, serverId = "w4",
        wish = WishInfo(WishCategory.WORK, null, null, 1, null, WishStatus.READ, 30 * DAY, 0, null, null, tasksDone = setOf(0)),
    )

    private fun viewModel(): JournalEntryViewModel {
        val journal = object : JournalRepository by FakeJournal() {
            override suspend fun get(id: Long): Reading? = row.takeIf { it.id == id && !deleted }
            override suspend fun save(reading: Reading): Long = reading.id.also { row = reading }
        }
        val hexagrams = object : HexagramRepository {
            private val one = Hexagram(1, "乾", "", "เฉียน", "111111", emptyList(), "", "", "", List(6) { "" })
            override suspend fun all() = listOf(one)
            override suspend fun byId(id: Int) = one
            override suspend fun byPattern(pattern: String) = one
        }
        val noSets = object : SiamSiRepository {
            override suspend fun available(refs: List<SiamSiSetRef>): List<SiamSiSet> = emptyList()
            override suspend fun set(id: String): SiamSiSet? = null
        }
        return JournalEntryViewModel(
            4, GetReadingUseCase(journal, ResolveCastUseCase(hexagrams)), GetHexagramsUseCase(hexagrams), DeleteReadingUseCase(journal) {},
            SaveOutcomeUseCase(journal) { _, _, _ -> }, noSets,
            AppLanguageHolder(ObserveSettingsUseCase(NoSettings), flowOf(false), TestScope(scheduler).backgroundScope),
            log = { n, p -> logged += n to p },
            saveWishStatus = SaveWishStatusUseCase(journal, remind = { reminded += it }) { _, _ -> answer.await() },
            now = { 7 * DAY },
        )
    }

    private fun JournalEntryViewModel.open() {
        load()
        scheduler.advanceUntilIdle()
    }

    @Test
    fun aTickIsKeptRemindsAnewAndIsCounted() {
        val vm = viewModel()
        vm.open()
        vm.toggleTask(2)
        assertEquals(setOf(0, 2), vm.entry.value!!.wish!!.tasksDone, "shown before it is saved")
        scheduler.advanceUntilIdle()
        assertEquals(setOf(0, 2), vm.entry.value!!.wish!!.tasksDone)
        assertEquals(setOf(0, 2), row.wish!!.tasksDone)
        assertEquals(setOf(0, 2), reminded.single().wish!!.tasksDone)
        assertEquals("wish_task" to mapOf("done" to "true", "count" to "2", "total" to "3", "days" to "7"), logged.last())
    }

    @Test
    fun openingAWaitingWishIsCountedOnce() {
        val vm = viewModel()
        vm.open()
        vm.open()
        assertEquals(listOf("wish_waiting_open" to mapOf("days" to "7", "count" to "1")), logged)
    }

    @Test
    fun aWishThatIsOverIsNotCountedAsWaiting() {
        row = row.copy(wish = row.wish!!.copy(status = WishStatus.THANKED))
        val vm = viewModel()
        vm.open()
        vm.toggleTask(1)
        scheduler.advanceUntilIdle()
        assertTrue(logged.isEmpty())
        assertEquals(setOf(0), row.wish!!.tasksDone)
    }

    @Test
    fun aTickRightAfterNotYetStays() {
        val vm = viewModel()
        vm.open()
        answer = CompletableDeferred()
        vm.wishNotYet()
        scheduler.advanceUntilIdle()
        vm.toggleTask(2)
        answer.complete(Unit)
        scheduler.advanceUntilIdle()
        assertEquals(setOf(0, 2), vm.entry.value!!.wish!!.tasksDone)
        assertEquals(row.wish, vm.entry.value!!.wish)
        assertTrue(vm.snoozed.value)
    }

    @Test
    fun aReadingThatIsGoneSaysSo() {
        val vm = viewModel()
        vm.open()
        assertEquals(false, vm.missing.value)
        deleted = true
        vm.open()
        assertTrue(vm.missing.value)
    }
}
