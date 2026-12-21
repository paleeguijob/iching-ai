package com.iching.ai.domain.wish

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

private val row = Reading(
    id = 1, question = "ขอให้ได้งาน", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
    interpretation = "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๑",
    source = InterpretationSource.AI, serverId = "w1",
    wish = WishInfo(WishCategory.WORK, null, null, 1, null, WishStatus.READ, null, 0, null, null),
)

class WishTasksTest {
    @Test
    fun tickingAndUnticking() {
        val w = row.wish!!
        assertEquals(setOf(1), w.toggleTask(1).tasksDone)
        assertEquals(emptySet(), w.toggleTask(1).toggleTask(1).tasksDone)
        assertEquals(emptySet(), w.copy(status = WishStatus.THANKED).toggleTask(1).tasksDone)
    }

    @Test
    fun onlyTasksTheSageWroteAreCounted() {
        val t = wishTasks(row.copy(wish = row.wish!!.copy(tasksDone = setOf(0, 7))))!!
        assertEquals(3 to 1, t.actions.size to t.count)
        assertFalse(t.allDone)
        assertTrue(wishTasks(row.copy(wish = row.wish!!.copy(tasksDone = setOf(0, 1, 2))))!!.allDone)
        assertNull(wishTasks(row.copy(interpretation = "ไม่มีป้าย")))
        assertNull(wishTasks(row.copy(wish = null)))
    }

    @Test
    fun daysAreCountedByTheThaiCalendar() {
        val read = Instant.parse("2027-01-28T15:00:00Z").toEpochMilliseconds() // 22:00 in Bangkok
        assertEquals(0, wishDay(read, read + 3_600_000))
        assertEquals(1, wishDay(read, read + 3 * 3_600_000))
        assertEquals(0, wishDay(read, 0))
    }
}
