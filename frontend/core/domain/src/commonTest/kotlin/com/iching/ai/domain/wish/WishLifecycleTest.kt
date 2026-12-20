package com.iching.ai.domain.wish

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.usecase.FilterJournalUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch

private const val DAY = 86_400_000L

private fun info(status: WishStatus, remindAt: Long? = null, fulfilledAt: Long? = null) = WishInfo(
    category = WishCategory.WORK, vow = WishVow.MERIT, vowText = null, puaTosses = 1, festivalId = null,
    status = status, remindAtMillis = remindAt, readAtMillis = null, fulfilledAtMillis = fulfilledAt, thankedAtMillis = null,
)

class WishLifecycleTest {
    @Test fun castIsUnpaid() = assertEquals(WishBadge.UNPAID, wishBadge(info(WishStatus.CAST), now = 0))
    @Test fun readWithoutReminderWaits() = assertEquals(WishBadge.WAITING, wishBadge(info(WishStatus.READ), now = 99 * DAY))
    @Test fun readBeforeTheReminderWaits() = assertEquals(WishBadge.WAITING, wishBadge(info(WishStatus.READ, remindAt = 30 * DAY), now = 29 * DAY))
    @Test fun readOnTheReminderAsks() = assertEquals(WishBadge.ASK, wishBadge(info(WishStatus.READ, remindAt = 30 * DAY), now = 30 * DAY))
    @Test fun fulfilledAsksForThanks() = assertEquals(WishBadge.ASK, wishBadge(info(WishStatus.FULFILLED), now = 0))
    @Test fun thanked() = assertEquals(WishBadge.THANKED, wishBadge(info(WishStatus.THANKED), now = 0))
    @Test fun withdrawn() = assertEquals(WishBadge.WITHDRAWN, wishBadge(info(WishStatus.WITHDRAWN), now = 0))

    @Test
    fun daysCountTheDayOfTheWish() {
        assertEquals(1, daysBetween(0, DAY / 2))
        assertEquals(1, daysBetween(0, DAY))
        assertEquals(45, daysBetween(0, 45 * DAY + 5))
        assertEquals(1, daysBetween(10 * DAY, 0))
    }

    @Test
    fun theSageCanBeHeardForSevenDays() {
        assertFalse(wishReadExpired(castAtMillis = 0, now = 7 * DAY))
        assertTrue(wishReadExpired(castAtMillis = 0, now = 7 * DAY + 1))
    }

    @Test
    fun fulfilledStopsTheReminder() {
        val next = info(WishStatus.READ, remindAt = 30 * DAY).fulfilled(now = 40 * DAY)
        assertEquals(WishStatus.FULFILLED, next.status)
        assertEquals(40 * DAY, next.fulfilledAtMillis)
        assertNull(next.remindAtMillis)
    }

    @Test
    fun notYetPutsTheReminderAMonthOn() {
        val next = info(WishStatus.READ, remindAt = 30 * DAY).notYet(now = 31 * DAY)
        assertEquals(WishStatus.READ, next.status)
        assertEquals(wishRemindAt(31 * DAY, 1), next.remindAtMillis)
    }

    @Test
    fun withdrawnStopsTheReminder() {
        val next = info(WishStatus.READ, remindAt = 30 * DAY).withdrawn()
        assertEquals(WishStatus.WITHDRAWN, next.status)
        assertNull(next.remindAtMillis)
    }

    @Test
    fun thankedKeepsWhenItCameTrue() {
        val next = info(WishStatus.FULFILLED, fulfilledAt = 40 * DAY).thanked(now = 41 * DAY)
        assertEquals(WishStatus.THANKED, next.status)
        assertEquals(41 * DAY, next.thankedAtMillis)
        assertEquals(40 * DAY, next.fulfilledAtMillis)
        assertEquals(41 * DAY, info(WishStatus.READ).thanked(now = 41 * DAY).fulfilledAtMillis)
    }

    @Test
    fun aFreeJournalStillShowsOldWishes() {
        fun row(id: Long, at: Long, wish: WishInfo?) = Reading(
            id = id, question = "", createdAtMillis = at, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
            interpretation = "", source = InterpretationSource.SCRIPTURE, wish = wish,
        )
        val now = 100 * DAY
        val all = listOf(row(1, now, null), row(2, now - 8 * DAY, null), row(3, now - 8 * DAY, info(WishStatus.READ)))
        val (visible, hidden) = FilterJournalUseCase()(all, 7, now)
        assertEquals(listOf(1L, 3), visible.map { it.id })
        assertEquals(1, hidden)
    }
}

class SaveWishStatusTest {
    private val read = com.iching.ai.domain.fakeReading(1, "w1").copy(interpretation = "", wish = info(WishStatus.READ, remindAt = 30 * DAY))

    @Test
    fun savesOnTheDeviceThenTheServer() = kotlinx.coroutines.test.runTest {
        val journal = com.iching.ai.domain.FakeJournal(read)
        val sent = mutableListOf<Triple<String, WishStatus, Long?>>()
        val saved = SaveWishStatusUseCase(journal) { id, w -> sent += Triple(id, w.status, w.remindAtMillis) }(1) { it.notYet(now = 31 * DAY) }
        val at = wishRemindAt(31 * DAY, 1)
        assertEquals(at, journal.get(1)?.wish?.remindAtMillis)
        assertEquals(listOf(Triple<String, WishStatus, Long?>("w1", WishStatus.READ, at)), sent)
        assertEquals(at, saved?.wish?.remindAtMillis)
        // The row as stored, not as shown: a blank interpretation stays blank.
        assertEquals("", journal.get(1)?.interpretation)
    }

    @Test
    fun offlineKeepsTheChangeOnTheDevice() = kotlinx.coroutines.test.runTest {
        val journal = com.iching.ai.domain.FakeJournal(read)
        SaveWishStatusUseCase(journal) { _, _ -> throw com.iching.ai.domain.repository.ApiException(com.iching.ai.domain.repository.FailureReason.NETWORK, "off") }(1) { it.withdrawn() }
        assertEquals(WishStatus.WITHDRAWN, journal.get(1)?.wish?.status)
    }

    @Test
    fun aReadingThatIsNoWishIsLeftAlone() = kotlinx.coroutines.test.runTest {
        val journal = com.iching.ai.domain.FakeJournal(com.iching.ai.domain.fakeReading(1, "s1"))
        assertNull(SaveWishStatusUseCase(journal) { _, _ -> error("not a wish") }(1) { it.withdrawn() })
    }

    /** A device slow enough for a second tick to come before the first is written. */
    private class SlowJournal(private val journal: com.iching.ai.domain.repository.JournalRepository) :
        com.iching.ai.domain.repository.JournalRepository by journal {
        override suspend fun get(id: Long): Reading? = journal.get(id).also { kotlinx.coroutines.delay(10) }
    }

    @Test
    fun twoQuickTicksAreBothKept() = kotlinx.coroutines.test.runTest {
        val journal = SlowJournal(com.iching.ai.domain.FakeJournal(read))
        val sent = mutableListOf<Set<Int>>()
        val save = SaveWishStatusUseCase(journal) { _, w ->
            kotlinx.coroutines.delay(if (sent.isEmpty()) 100 else 1)
            sent += w.tasksDone
        }
        listOf(0, 2).map { i -> launch { save(1) { it.toggleTask(i) } } }.joinAll()
        assertEquals(setOf(0, 2), journal.get(1)!!.wish!!.tasksDone)
        assertEquals(setOf(0, 2), sent.last())
    }

    @Test
    fun theMonthsOfAReminderAreReadBackFromItsDay() {
        val read = info(WishStatus.READ).copy(readAtMillis = 5 * DAY)
        assertEquals(3, read.copy(remindAtMillis = wishRemindAt(5 * DAY, 3)).reminderMonths(createdAtMillis = 0))
        assertEquals(1, read.copy(remindAtMillis = wishRemindAt(5 * DAY, 1)).reminderMonths(createdAtMillis = 0))
        assertNull(read.reminderMonths(createdAtMillis = 0))
    }

    @Test fun anOldBlankOtherVowReadsAsNone() {
        val old = info(WishStatus.READ).copy(vow = WishVow.OTHER, vowText = null)
        assertNull(old.keptVow)
        assertEquals(WishVow.OTHER, old.copy(vowText = "สร้างศาลา").keptVow)
        assertEquals(WishVow.MERIT, info(WishStatus.READ).keptVow)
    }

    /** The alarms as the device holds them, and the use cases that change them. */
    private class Device(val journal: com.iching.ai.domain.repository.JournalRepository, server: suspend (WishInfo) -> Unit) {
        val rows = WishRows()
        val alarms = mutableMapOf<String, Long?>()
        val save = SaveWishStatusUseCase(journal, rows, remind = { alarms[it.serverId!!] = it.wish!!.remindAtMillis }) { _, w -> server(w) }
        val delete = com.iching.ai.domain.usecase.DeleteReadingUseCase(journal, forgetWish = { alarms -= it }, rows = rows) {}
    }

    @Test
    fun leavingThePageWhileTheServerIsSlowLosesNothing() = kotlinx.coroutines.test.runTest {
        val answer = kotlinx.coroutines.CompletableDeferred<Unit>()
        val sent = mutableListOf<WishInfo>()
        val device = Device(com.iching.ai.domain.FakeJournal(read)) { answer.await(); sent += it }
        val page = launch { device.save(1) { it.copy(remindAtMillis = null) } }
        testScheduler.runCurrent()
        assertEquals(mapOf<String, Long?>("w1" to null), device.alarms, "set before the server is asked")
        page.cancel()
        answer.complete(Unit)
        testScheduler.advanceUntilIdle()
        assertEquals(listOf<Long?>(null), sent.map { it.remindAtMillis }, "and the server still hears of it")
    }

    @Test
    fun aWishDeletedWhileTheServerIsSlowStaysSilent() = kotlinx.coroutines.test.runTest {
        val answer = kotlinx.coroutines.CompletableDeferred<Unit>()
        val device = Device(com.iching.ai.domain.FakeJournal(read)) { answer.await() }
        launch { device.save(1) { it.toggleTask(0) } }
        testScheduler.runCurrent()
        device.delete(1)
        answer.complete(Unit)
        testScheduler.advanceUntilIdle()
        assertTrue(device.alarms.isEmpty())
    }

    @Test
    fun aWishDeletedWhileATickIsBeingWrittenDoesNotComeBack() = kotlinx.coroutines.test.runTest {
        val kept = com.iching.ai.domain.FakeJournal(read)
        val device = Device(SlowJournal(kept)) {}
        launch { device.save(1) { it.toggleTask(0) } }
        kotlinx.coroutines.delay(5)
        device.delete(1)
        testScheduler.advanceUntilIdle()
        assertTrue(kept.readings.isEmpty())
        assertTrue(device.alarms.isEmpty())
    }
}
