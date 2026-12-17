package com.iching.ai.domain.wish

import com.iching.ai.domain.siamsi.PuaResult

/** What can go on the altar; the last two only during a festival. */
enum class Offering { CANDLE, ORANGES, FLOWERS, TEA, SWEETS, GOLDPAPER }

/** The tray: four offerings on an ordinary day, six while a festival runs. */
fun offeringsFor(festival: Festival?): List<Offering> =
    if (festival == null) Offering.entries.take(4) else Offering.entries

/** The rite's screens in order; the sage's reading (paid) follows [PAY]. */
enum class RiteStep { CHOOSE, OFFERINGS, INCENSE, WISH, PUA, ACCEPTED, CAST, PAY }

/** Sticks of incense the rite lights before they are planted. */
const val INCENSE_STICKS = 3

/** Most characters of a wish, as the server keeps them. */
const val MAX_WISH_CHARS = 300

/** Most characters of a vow the seeker writes themselves. */
const val MAX_VOW_CHARS = 60

/**
 * Where one wish rite stands. Every step returns the next state, and a step taken out of turn returns this one
 * unchanged, so a double tap or a late animation callback cannot skip the rite ahead.
 */
data class WishRite(
    val step: RiteStep = RiteStep.CHOOSE,
    val category: WishCategory? = null,
    val placed: Set<Offering> = emptySet(),
    val incenseLit: Int = 0,
    val wish: String = "",
    val vow: WishVow? = null,
    val vowText: String? = null,
    val tosses: List<PuaResult> = emptyList(),
) {
    private inline fun on(at: RiteStep, next: () -> WishRite) = if (step == at) next() else this

    fun choose(c: WishCategory) = on(RiteStep.CHOOSE) { copy(category = c, step = RiteStep.OFFERINGS) }

    fun place(o: Offering, all: List<Offering>) = on(RiteStep.OFFERINGS) {
        val now = placed + o
        copy(placed = now, step = if (now.containsAll(all)) RiteStep.INCENSE else RiteStep.OFFERINGS)
    }

    fun skipOfferings() = on(RiteStep.OFFERINGS) { copy(step = RiteStep.INCENSE) }

    fun light() = on(RiteStep.INCENSE) { copy(incenseLit = (incenseLit + 1).coerceAtMost(INCENSE_STICKS)) }

    fun plant() = on(RiteStep.INCENSE) { if (incenseLit < INCENSE_STICKS) this else copy(step = RiteStep.WISH) }

    fun submitWish(text: String, vow: WishVow?, vowText: String?) = on(RiteStep.WISH) {
        copy(
            wish = text.trim().take(MAX_WISH_CHARS),
            vow = vow,
            vowText = if (vow == WishVow.OTHER) vowText?.trim()?.take(MAX_VOW_CHARS)?.ifEmpty { null } else null,
            step = RiteStep.PUA,
        )
    }

    fun toss(result: PuaResult) = on(RiteStep.PUA) {
        copy(tosses = tosses + result, step = if (result == PuaResult.SAK) RiteStep.ACCEPTED else RiteStep.PUA)
    }

    /** Back to the wish after a laugh or a no; the tosses so far are kept, since the server is told them all. */
    fun editWish() = on(RiteStep.PUA) { copy(step = RiteStep.WISH) }

    fun startCast() = on(RiteStep.ACCEPTED) { copy(step = RiteStep.CAST) }
}
