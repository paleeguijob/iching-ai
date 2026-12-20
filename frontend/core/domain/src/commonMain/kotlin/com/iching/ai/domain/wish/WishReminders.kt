package com.iching.ai.domain.wish

import com.iching.ai.domain.model.Reading

private const val HOUR_MILLIS = 3_600_000L
private const val DAY_MILLIS = 24 * HOUR_MILLIS

/** Thailand has no daylight saving: always UTC+7. */
private const val BANGKOK_OFFSET_MILLIS = 7 * HOUR_MILLIS
private const val REMIND_HOUR = 9

/** The device's own alarm for one wish, keyed by its server id ("wish-{key}" on each platform). */
interface WishAlarms {
    fun schedule(key: String, journalId: Long, atMillis: Long, title: String, body: String)
    fun cancel(key: String)
}

internal fun bangkokDay(millis: Long): Long = (millis + BANGKOK_OFFSET_MILLIS).floorDiv(DAY_MILLIS)

/** Nine in the morning, in Thailand, of the day [millis] falls on there. */
private fun nineOn(millis: Long): Long = bangkokDay(millis) * DAY_MILLIS - BANGKOK_OFFSET_MILLIS + REMIND_HOUR * HOUR_MILLIS

/** [months] of thirty days after [fromMillis], at nine in the morning of that day in Thailand. */
fun wishRemindAt(fromMillis: Long, months: Int): Long = nineOn(fromMillis + months * WISH_MONTH_MILLIS)

/** How many months after the reading the reminder comes, or null without one; the row keeps only its day. */
fun WishInfo.reminderMonths(createdAtMillis: Long): Int? {
    val at = remindAtMillis ?: return null
    val from = readAtMillis ?: createdAtMillis
    return ((at - from + WISH_MONTH_MILLIS / 2) / WISH_MONTH_MILLIS).toInt().coerceAtLeast(1)
}

/** Days after the reading that the seeker is asked, once, which tasks they have started. */
const val WISH_WEEK_DAYS = 7

fun wishWeekAt(readAtMillis: Long): Long = nineOn(readAtMillis + WISH_WEEK_DAYS * DAY_MILLIS)

/**
 * When to ask about the tasks of [reading], or null when there is nothing to ask: the wish is over, the seeker wants
 * no reminder, every task is ticked, or its words hold no tasks. Counted from the reading, so nothing moves it.
 */
fun wishWeekNudge(reading: Reading): Long? {
    val wish = reading.wish ?: return null
    if (wish.status != WishStatus.READ || wish.remindAtMillis == null || wish.readAtMillis == null) return null
    if (wishTasks(reading)?.allDone != false) return null
    return wishWeekAt(wish.readAtMillis)
}

/**
 * Keeps the device's reminders in step with the wishes: for each wish that is read, one when its month comes round
 * and one about its tasks after a week, while they are still ahead; none for any other, and none at all while the
 * seeker has switched them off. [text] words the month's from the category and the months, [weekText] the week's from
 * the category and how many tasks there are, so neither the wish nor the sage's words reach a notification.
 */
class WishReminders(
    private val alarms: WishAlarms,
    private val enabled: suspend () -> Boolean,
    private val text: (WishCategory, Int) -> Pair<String, String>,
    private val weekText: (WishCategory, Int) -> Pair<String, String>,
    private val now: () -> Long,
) {
    /** Sets or clears the alarms of [reading] to match it; a reading that is no wish is left alone. */
    suspend fun schedule(reading: Reading) {
        val wish = reading.wish ?: return
        val key = reading.serverId ?: return
        scheduleMonth(reading, wish, key)
        scheduleWeek(reading, wish, key)
    }

    private suspend fun scheduleWeek(reading: Reading, wish: WishInfo, key: String) {
        val at = wishWeekNudge(reading)
        if (!enabled() || at == null || at <= now()) {
            alarms.cancel(weekKey(key))
            return
        }
        val (title, body) = weekText(wish.category, wishTasks(reading)!!.actions.size)
        alarms.schedule(weekKey(key), reading.id, at, title, body)
    }

    private suspend fun scheduleMonth(reading: Reading, wish: WishInfo, key: String) {
        val at = wish.remindAtMillis
        if (!enabled() || wish.status != WishStatus.READ || at == null || at <= now()) {
            alarms.cancel(key)
            return
        }
        val (title, body) = text(wish.category, wish.reminderMonths(reading.createdAtMillis) ?: 1)
        alarms.schedule(key, reading.id, at, title, body)
    }

    fun cancel(key: String) {
        alarms.cancel(key)
        alarms.cancel(weekKey(key))
    }

    /** Before the journal is wiped: its wishes must not speak up for whoever uses the app next. */
    fun cancelAll(all: List<Reading>) = all.forEach { r -> if (r.wish != null) r.serverId?.let(::cancel) }

    private fun weekKey(key: String) = "$key-week"

    /** After the journal came back from the server (a new device) or the switch changed: every wish again. */
    suspend fun resync(all: List<Reading>) = all.forEach { schedule(it) }
}
