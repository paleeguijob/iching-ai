package com.iching.ai.domain.wish

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val DAY_MILLIS = 86_400_000L

/** A month as the reminders count it. */
const val WISH_MONTH_MILLIS = 30L * DAY_MILLIS

/** How long after the cast the sage can still be heard (the server answers `expired` after it). */
const val WISH_PAY_DAYS = 7

/** What a wish's journal row says about it. */
enum class WishBadge { UNPAID, WAITING, ASK, THANKED, WITHDRAWN }

fun wishBadge(info: WishInfo, now: Long): WishBadge = when (info.status) {
    WishStatus.CAST -> WishBadge.UNPAID
    WishStatus.READ -> if (info.remindAtMillis != null && now >= info.remindAtMillis) WishBadge.ASK else WishBadge.WAITING
    // Came true, and the thanks are still to be given.
    WishStatus.FULFILLED -> WishBadge.ASK
    WishStatus.THANKED -> WishBadge.THANKED
    WishStatus.WITHDRAWN -> WishBadge.WITHDRAWN
}

/** Days from the wish to its coming true, counting the day of the wish: never less than one. */
fun daysBetween(fromMillis: Long, toMillis: Long): Int =
    ((toMillis - fromMillis).coerceAtLeast(0) / DAY_MILLIS).toInt().coerceAtLeast(1)

fun wishReadExpired(castAtMillis: Long, now: Long): Boolean = now - castAtMillis > WISH_PAY_DAYS * DAY_MILLIS

fun WishInfo.fulfilled(now: Long) = copy(status = WishStatus.FULFILLED, fulfilledAtMillis = now, remindAtMillis = null)

/** "ยังไม่สมหวัง": asked again a month from now. */
fun WishInfo.notYet(now: Long) = copy(remindAtMillis = wishRemindAt(now, 1))

fun WishInfo.withdrawn() = copy(status = WishStatus.WITHDRAWN, remindAtMillis = null)

fun WishInfo.thanked(now: Long) =
    copy(status = WishStatus.THANKED, thankedAtMillis = now, fulfilledAtMillis = fulfilledAtMillis ?: now, remindAtMillis = null)

/**
 * Held while a wish's row and its alarms change together, so a wish deleted or wiped meanwhile neither comes back nor
 * speaks up later. One instance serves the whole app. What it runs is finished even if its page closes.
 */
class WishRows {
    private val lock = Mutex()

    suspend fun <T> hold(block: suspend () -> T): T = withContext(NonCancellable) { lock.withLock { block() } }
}

/**
 * Changes a wish's state from the journal or screen 11: on the device first, from the row as stored and with its
 * alarms, then on the server. Offline, the device keeps the change and the server copy catches up the next time it is
 * changed. Leaving the page stops none of it. One instance serves the whole app, so quick changes never write over
 * each other and the server hears the last one last.
 */
class SaveWishStatusUseCase(
    private val journal: com.iching.ai.domain.repository.JournalRepository,
    private val rows: WishRows = WishRows(),
    /** Sets the device's alarms to match the changed wish. */
    private val remind: suspend (com.iching.ai.domain.model.Reading) -> Unit = {},
    private val saveOnServer: suspend (String, WishInfo) -> Unit,
) {
    private val toServer = Mutex()

    suspend operator fun invoke(id: Long, change: (WishInfo) -> WishInfo): com.iching.ai.domain.model.Reading? =
        withContext(NonCancellable) {
            val next = rows.hold { saveOnDevice(id, change) }
            next?.serverId?.let { send(id, it) }
            next
        }

    private suspend fun saveOnDevice(id: Long, change: (WishInfo) -> WishInfo): com.iching.ai.domain.model.Reading? {
        val stored = journal.get(id) ?: return null
        val wish = stored.wish ?: return null
        val next = stored.copy(wish = change(wish))
        journal.save(next)
        remind(next)
        return next
    }

    private suspend fun send(id: Long, serverId: String) = try {
        toServer.withLock {
            // As it stands now: another change may have come while this one waited its turn.
            journal.get(id)?.wish?.let { saveOnServer(serverId, it) }
            Unit
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        // Kept on the device; see above.
    }
}
