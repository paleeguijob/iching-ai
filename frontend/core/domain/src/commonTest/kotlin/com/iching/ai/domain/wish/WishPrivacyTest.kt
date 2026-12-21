package com.iching.ai.domain.wish

import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.runTest

/** What the seeker asked, promised and was told to do stays in the journal: not on the lock screen, not in analytics. */
class WishPrivacyTest {
    private val readAt = 1_000L
    private val secret = Reading(
        id = 4, question = "ลับคำขอ", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
        interpretation = "[ทางของคำขอ] ลับทาง [จังหวะเวลา] ลับเวลา [สิ่งที่ควรทำ] ๑ ลับงานแรก ๒ ลับงานสอง ๓ ลับงานสาม [สิ่งที่ต้องระวัง] ลับระวัง [อ้างอิง] กวาที่ ๑",
        source = InterpretationSource.AI, serverId = "w4",
        wish = WishInfo(
            WishCategory.WORK, WishVow.OTHER, "ลับคำมั่น", 1, null, WishStatus.READ,
            remindAtMillis = wishRemindAt(readAt, 1), readAtMillis = readAt, fulfilledAtMillis = null, thankedAtMillis = null, tasksDone = setOf(1),
        ),
    )

    @Test
    fun neitherNotificationCarriesTheWish() = runTest {
        val shown = mutableListOf<String>()
        val alarms = object : WishAlarms {
            override fun schedule(key: String, journalId: Long, atMillis: Long, title: String, body: String) {
                shown += listOf(key, title, body)
            }
            override fun cancel(key: String) = Unit
        }
        WishReminders(
            alarms, enabled = { true }, text = { category, months -> "${category.wire} $months" to "BODY" },
            weekText = { category, tasks -> "${category.wire} $tasks" to "WEEK" }, now = { readAt },
        ).schedule(secret)
        assertEquals(6, shown.size, "both alarms are set: $shown")
        shown.forEach { assertFalse("ลับ" in it, it) }
    }

    @Test
    fun aTickIsCountedWithoutItsWords() {
        val (name, params) = wishTaskEvent(secret, 1, readAt)
        assertEquals(mapOf("done" to "true", "count" to "1", "total" to "3", "days" to "0"), params)
        (params.values + params.keys + name).forEach { assertFalse("ลับ" in it, it) }
    }
}
