package com.iching.ai.feature.wish

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.platform.ZenSound
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private const val DAY = 86_400_000L

@OptIn(ExperimentalCoroutinesApi::class)
class FulfilledViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private val logged = mutableListOf<Pair<String, Map<String, String>>>()
    private val rows = mutableMapOf<Long, Reading>()

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher(scheduler))
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun row(status: WishStatus = WishStatus.FULFILLED, vowText: String? = null) = Reading(
        id = 4, question = "ขอให้สอบติด", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YIN }, primaryId = 2, relatingId = null,
        interpretation = "คำอ่าน", source = InterpretationSource.AI, serverId = "w4",
        wish = WishInfo(WishCategory.STUDY, WishVow.ORANGES, vowText, 1, null, status, null, DAY, 45 * DAY, null),
    )

    private fun viewModel(sound: Boolean = true) = FulfilledViewModel(
        soundEnabled = flowOf(sound),
        journalId = 4,
        load = { rows[it] },
        saveStatus = { id, change -> rows[id]?.let { r -> r.copy(wish = change(r.wish!!)).also { rows[id] = it } } },
        log = { n, p -> logged += n to p },
        now = { 46 * DAY },
    )

    @Test
    fun showsTheVowAndHowLongItTook() {
        rows[4] = row()
        val vm = viewModel()
        scheduler.advanceUntilIdle()
        val ui = vm.state.value!!
        assertEquals(WishCategory.STUDY, ui.category)
        assertEquals(WishVow.ORANGES, ui.vow)
        assertEquals(45, ui.days)
        assertEquals(false, ui.thanked)
    }

    @Test
    fun lightingThanksClosesTheWishOnce() {
        rows[4] = row()
        val vm = viewModel()
        scheduler.advanceUntilIdle()
        vm.lightThanks()
        scheduler.advanceUntilIdle()
        vm.lightThanks()
        scheduler.advanceUntilIdle()
        assertEquals(WishStatus.THANKED, rows[4]!!.wish!!.status)
        assertEquals(46 * DAY, rows[4]!!.wish!!.thankedAtMillis)
        assertTrue(vm.state.value!!.thanked)
        assertEquals(listOf("wish_outcome" to mapOf("outcome" to "thanked", "days" to "45")), logged)
    }

    @Test
    fun aWishThankedBeforeOpensThanked() {
        rows[4] = row(WishStatus.THANKED)
        val vm = viewModel()
        scheduler.advanceUntilIdle()
        assertTrue(vm.state.value!!.thanked)
    }

    @Test
    fun anOldBlankOtherVowIsShownAsNoVow() {
        rows[4] = row().let { it.copy(wish = it.wish!!.copy(vow = WishVow.OTHER, vowText = null)) }
        val vm = viewModel()
        scheduler.advanceUntilIdle()
        assertEquals(null, vm.state.value!!.vow)
    }

    private fun heardWhileThanking(sound: Boolean): List<ZenSound> {
        rows[4] = row()
        val vm = viewModel(sound)
        val heard = mutableListOf<ZenSound>()
        CoroutineScope(UnconfinedTestDispatcher(scheduler)).launch { vm.sounds.collect { heard += it } }
        scheduler.advanceUntilIdle()
        assertEquals(emptyList(), heard)
        repeat(2) {
            vm.lightThanks()
            scheduler.advanceUntilIdle()
        }
        return heard
    }

    @Test
    fun theChimeRingsOnceWhenTheThanksAreKept() {
        assertEquals(listOf(ZenSound.WIND_CHIME), heardWhileThanking(sound = true))
        assertEquals(emptyList(), heardWhileThanking(sound = false))
    }

    @Test
    fun aWishThatIsGoneSaysSo() {
        val vm = viewModel()
        scheduler.advanceUntilIdle()
        assertTrue(vm.missing.value)
    }

    @Test
    fun aWishDeletedBeforeTheThanksSaysSo() {
        rows[4] = row()
        val vm = viewModel()
        scheduler.advanceUntilIdle()
        assertEquals(false, vm.missing.value)
        rows.clear()
        vm.lightThanks()
        scheduler.advanceUntilIdle()
        assertTrue(vm.missing.value)
    }
}
