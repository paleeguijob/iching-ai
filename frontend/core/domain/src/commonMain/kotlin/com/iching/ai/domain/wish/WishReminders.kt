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

/** [months] of thirty days after [fromMillis], at nine in the morning of that day in Thailand. */
fun wishRemindAt(fromMillis: Long, months: Int): Long {
    val target = fromMillis + months * WISH_MONTH_MILLIS
    return bangkokDay(target) * DAY_MILLIS - BANGKOK_OFFSET_MILLIS + REMIND_HOUR * HOUR_MILLIS
}

/**
 * Keeps the device's reminders in step with the wishes: one alarm for each wish that is read and has a
 * reminder still ahead, none for any other, and none at all while the seeker has switched them off.
 * [text] words the title and body from the category and the months alone, so the wish never reaches a notification.
 */
class WishReminders(
    private val alarms: WishAlarms,
    private val enabled: suspend () -> Boolean,
    private val text: (WishCategory, Int) -> Pair<String, String>,
    private val now: () -> Long,
) {
    /** Sets or clears the alarm of [reading] to match it; a reading that is no wish is left alone. */
    suspend fun schedule(reading: Reading) {
        val wish = reading.wish ?: return
        val key = reading.serverId ?: return
        val at = wish.remindAtMillis
        if (!enabled() || wish.status != WishStatus.READ || at == null || at <= now()) {
            alarms.cancel(key)
            return
        }
        val from = wish.readAtMillis ?: reading.createdAtMillis
        val months = ((at - from + WISH_MONTH_MILLIS / 2) / WISH_MONTH_MILLIS).toInt().coerceAtLeast(1)
        val (title, body) = text(wish.category, months)
        alarms.schedule(key, reading.id, at, title, body)
    }

    fun cancel(key: String) = alarms.cancel(key)

    /** After the journal came back from the server (a new device) or the switch changed: every wish again. */
    suspend fun resync(all: List<Reading>) = all.forEach { schedule(it) }
}
