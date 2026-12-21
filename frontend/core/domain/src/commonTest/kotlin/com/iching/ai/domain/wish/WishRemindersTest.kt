package com.iching.ai.domain.wish

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.coroutines.test.runTest

private const val DAY = 86_400_000L

private class FakeAlarms : WishAlarms {
    val scheduled = mutableListOf<List<Any>>()
    val cancelled = mutableListOf<String>()
    override fun schedule(key: String, journalId: Long, atMillis: Long, title: String, body: String) {
        scheduled += listOf(key, journalId, atMillis, title, body)
    }
    override fun cancel(key: String) {
        cancelled += key
    }
}

private fun wishRow(id: Long, status: WishStatus, remindAt: Long?, readAt: Long? = 0) = Reading(
    id = id, question = "ขอให้ได้งานลับมาก", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
    interpretation = "ก", source = InterpretationSource.AI, serverId = "w$id",
    wish = WishInfo(WishCategory.WORK, null, null, 1, null, status, remindAt, readAt, null, null),
)

/** A wish read with its three things to do. */
private fun taskRow(id: Long) = wishRow(id, WishStatus.READ, remindAt = 30 * DAY).copy(
    interpretation = "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๑",
)

class WishRemindersTest {
    private val alarms = FakeAlarms()
    private var enabled = true
    private val texts = mutableListOf<Pair<WishCategory, Int>>()
    private fun reminders(now: Long = 1L) = WishReminders(
        alarms,
        enabled = { enabled },
        text = { category, months -> texts += category to months; "คำขอของท่าน" to "BODY $months" },
        weekText = { category, tasks -> "WEEK $category" to "TASKS $tasks" },
        now = { now },
    )

    @Test
    fun aMonthOnAtNineInTheMorningInThailand() {
        val read = Instant.parse("2027-01-28T15:00:00Z").toEpochMilliseconds() // 22:00 in Bangkok
        assertEquals(Instant.parse("2027-02-27T02:00:00Z").toEpochMilliseconds(), wishRemindAt(read, 1))
        assertEquals(Instant.parse("2027-04-28T02:00:00Z").toEpochMilliseconds(), wishRemindAt(read, 3))
        // Just after midnight in Bangkok is already the next day there.
        val late = Instant.parse("2027-01-28T17:30:00Z").toEpochMilliseconds()
        assertEquals(Instant.parse("2027-02-28T02:00:00Z").toEpochMilliseconds(), wishRemindAt(late, 1))
    }

    @Test
    fun aReadWishWithAReminderIsScheduledByItsServerId() = runTest {
        reminders().schedule(wishRow(4, WishStatus.READ, remindAt = 30 * DAY))
        assertEquals(listOf(listOf<Any>("w4", 4L, 30 * DAY, "คำขอของท่าน", "BODY 1")), alarms.scheduled)
        // The text is made from the category and the months only: the wish never reaches it.
        assertEquals(listOf(WishCategory.WORK to 1), texts)
    }

    @Test
    fun monthsCountFromTheReading() = runTest {
        reminders().schedule(wishRow(4, WishStatus.READ, remindAt = 91 * DAY, readAt = DAY))
        assertEquals(listOf(WishCategory.WORK to 3), texts)
    }

    @Test
    fun switchedOffSchedulesNothing() = runTest {
        enabled = false
        reminders().schedule(wishRow(4, WishStatus.READ, remindAt = 30 * DAY))
        assertTrue(alarms.scheduled.isEmpty())
        assertEquals(listOf("w4", "w4-week"), alarms.cancelled)
    }

    @Test
    fun aClosedOrPastReminderIsCancelled() = runTest {
        val r = reminders(now = 40 * DAY)
        r.schedule(wishRow(1, WishStatus.THANKED, remindAt = 50 * DAY))
        r.schedule(wishRow(2, WishStatus.WITHDRAWN, remindAt = null))
        r.schedule(wishRow(3, WishStatus.READ, remindAt = 30 * DAY))
        r.schedule(wishRow(5, WishStatus.READ, remindAt = null))
        assertTrue(alarms.scheduled.isEmpty())
        assertEquals(listOf("w1", "w2", "w3", "w5"), alarms.cancelled.filterNot { it.endsWith("-week") })
    }

    @Test
    fun resyncSetsOnlyReadWishesStillAhead() = runTest {
        val all = listOf(
            wishRow(1, WishStatus.READ, remindAt = 50 * DAY),
            wishRow(2, WishStatus.READ, remindAt = 10 * DAY),
            wishRow(3, WishStatus.THANKED, remindAt = 60 * DAY),
            wishRow(4, WishStatus.WITHDRAWN, remindAt = null),
            wishRow(5, WishStatus.CAST, remindAt = null),
            wishRow(6, WishStatus.READ, remindAt = 70 * DAY).copy(wish = null),
        )
        reminders(now = 20 * DAY).resync(all)
        assertEquals(listOf("w1"), alarms.scheduled.map { it[0] })
    }

    @Test
    fun theSeventhDayAtNineInThailand() = assertEquals(
        Instant.parse("2027-02-04T02:00:00Z").toEpochMilliseconds(),
        wishWeekAt(Instant.parse("2027-01-28T15:00:00Z").toEpochMilliseconds()),
    )

    @Test
    fun aReadWishGetsBothReminders() = runTest {
        reminders().schedule(taskRow(4))
        assertEquals(listOf("w4", "w4-week"), alarms.scheduled.map { it[0] })
        assertEquals(listOf<Any>("w4-week", 4L, wishWeekAt(0), "WEEK WORK", "TASKS 3"), alarms.scheduled[1])
    }

    @Test
    fun theWeekNudgeNeedsEveryCondition() = runTest {
        val w = taskRow(4).wish!!
        val none = listOf(
            taskRow(4).copy(wish = w.copy(remindAtMillis = null)),
            taskRow(4).copy(wish = w.copy(tasksDone = setOf(0, 1, 2))),
            taskRow(4).copy(wish = w.copy(status = WishStatus.FULFILLED)),
            taskRow(4).copy(wish = w.copy(readAtMillis = null)),
            taskRow(4).copy(interpretation = "ไม่มีป้าย"),
        )
        none.forEach { reminders().schedule(it) }
        reminders(now = wishWeekAt(0)).schedule(taskRow(4))
        enabled = false
        reminders().schedule(taskRow(4))
        assertTrue(alarms.scheduled.none { it[0] == "w4-week" })
        assertEquals(none.size + 2, alarms.cancelled.count { it == "w4-week" })
    }

    @Test
    fun notYetDoesNotMoveTheWeekNudge() =
        assertEquals(wishWeekAt(0), wishWeekNudge(taskRow(4).let { it.copy(wish = it.wish!!.notYet(20 * DAY)) }))

    @Test
    fun aForgottenWishLosesBothReminders() = runTest {
        reminders().cancel("w4")
        reminders().cancelAll(listOf(taskRow(5), wishRow(6, WishStatus.READ, null).copy(wish = null), taskRow(7).copy(serverId = null)))
        assertEquals(listOf("w4", "w4-week", "w5", "w5-week"), alarms.cancelled)
    }
}
