package com.iching.ai.domain.wish

import com.iching.ai.domain.model.Reading

/** The sage's things to do with the ones the seeker has ticked, counted from 0. */
data class WishTasks(val actions: List<String>, val done: Set<Int>) {
    val count: Int get() = done.size
    val allDone: Boolean get() = count == actions.size
}

/** The tasks of [reading]; null when it is no wish, or its words could not be split into their parts. */
fun wishTasks(reading: Reading): WishTasks? {
    val wish = reading.wish ?: return null
    val actions = parseWishSections(reading.interpretation)?.actions ?: return null
    return WishTasks(actions, wish.tasksDone.filter { it in actions.indices }.toSet())
}

/** Ticks or unticks one task; a wish that is over keeps its ticks as they are. */
fun WishInfo.toggleTask(index: Int): WishInfo =
    if (status != WishStatus.READ) this else copy(tasksDone = if (index in tasksDone) tasksDone - index else tasksDone + index)

/** Calendar days in Thailand from one moment to another, never less than none. */
fun wishDay(fromMillis: Long, toMillis: Long): Int = (bangkokDay(toMillis) - bangkokDay(fromMillis)).coerceAtLeast(0).toInt()

/** What analytics hear of a tick: how many of how many and how long after the reading, never the task's words. */
fun wishTaskEvent(saved: Reading, index: Int, now: Long): Pair<String, Map<String, String>> {
    val wish = saved.wish
    val tasks = wishTasks(saved)
    return "wish_task" to mapOf(
        "done" to (index in wish?.tasksDone.orEmpty()).toString(),
        "count" to (tasks?.count ?: 0).toString(),
        "total" to (tasks?.actions?.size ?: 0).toString(),
        "days" to wishDay(wish?.readAtMillis ?: now, now).toString(),
    )
}
