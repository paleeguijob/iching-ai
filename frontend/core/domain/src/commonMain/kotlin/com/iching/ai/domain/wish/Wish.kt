package com.iching.ai.domain.wish

import com.iching.ai.domain.model.CoinFace
import com.iching.ai.domain.model.LineType

/** What a wish is about; [wire] is the API value. */
enum class WishCategory(val wire: String) {
    WORK("work"), MONEY("money"), LOVE("love"), HEALTH("health"), FAMILY("family"), STUDY("study");

    companion object {
        fun fromWire(s: String?): WishCategory? = entries.firstOrNull { it.wire == s }
    }
}

/** What the seeker promises back when the wish comes true; [OTHER] carries the seeker's own words. */
enum class WishVow(val wire: String) {
    MERIT("merit"), RELEASE("release"), ORANGES("oranges"), HELP("help"), OTHER("other");

    companion object {
        fun fromWire(s: String?): WishVow? = entries.firstOrNull { it.wire == s }
    }
}

/** Where a wish stands: cast (not read yet), read, came true, thanked (vow kept) or let go. */
enum class WishStatus(val wire: String) {
    CAST("cast"), READ("read"), FULFILLED("fulfilled"), THANKED("thanked"), WITHDRAWN("withdrawn");

    companion object {
        fun fromWire(s: String?): WishStatus? = entries.firstOrNull { it.wire == s }
    }
}

/** What a wish-rite reading carries beyond its cast; the wish itself is the reading's question. */
data class WishInfo(
    val category: WishCategory,
    val vow: WishVow?,
    val vowText: String?,
    val puaTosses: Int,
    val festivalId: String?,
    val status: WishStatus,
    val remindAtMillis: Long?,
    val readAtMillis: Long?,
    val fulfilledAtMillis: Long?,
    val thankedAtMillis: Long?,
    /** Which of the sage's things to do the seeker has ticked, counted from 0. */
    val tasksDone: Set<Int> = emptySet(),
)

/** The vow as it was really made: a wish kept before blank vows were dropped may hold an empty one of the seeker's own. */
val WishInfo.keptVow: WishVow? get() = vow.takeUnless { it == WishVow.OTHER && vowText.isNullOrBlank() }

/** The free cast of a wish rite, before the sage reads it. */
data class WishCast(
    val readingId: String,
    val lines: List<LineType>,
    val primaryId: Int,
    val relatingId: Int?,
    val festivalId: String?,
    /** The coins of each toss as the server threw them, so the app animates exactly these; empty from an older server. */
    val coins: List<List<CoinFace>> = emptyList(),
)

sealed interface WishCastResult {
    data class Cast(val cast: WishCast) : WishCastResult
    /** A crisis wish: show this caring message instead of a cast. */
    data class Safety(val topic: String, val message: String) : WishCastResult
}

data class Festival(val id: String, val nameTh: String)

/** The server's switch and price for the rite; [festival] is set while one runs. */
data class WishStatusInfo(val enabled: Boolean = false, val festival: Festival? = null, val unitsNeeded: Int = 2)
