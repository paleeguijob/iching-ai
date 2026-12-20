package com.iching.ai.domain.siamsi

import com.iching.ai.domain.model.QuestionCategory
import kotlin.random.Random

/** How good a Siam Si slip is. [wire] is the value in the set files. */
enum class SiamSiLevel(val wire: String, val labelTh: String) {
    EXCELLENT("excellent", "ดีมาก"),
    GOOD("good", "ดี"),
    FAIR("fair", "ปานกลาง"),
    CAUTION("caution", "ควรระวัง"),
}

/** The seven matters every slip speaks to, in display order. */
enum class SiamSiTopic(val wire: String, val labelTh: String) {
    WORK("work", "การงาน"),
    MONEY("money", "การเงิน"),
    LOVE("love", "ความรัก"),
    HEALTH("health", "สุขภาพ"),
    TRAVEL("travel", "การเดินทาง"),
    LOST("lost", "ของหาย"),
    DEALINGS("dealings", "คดีความ/การติดต่อ"),
}

data class SiamSiStick(
    val number: Int,
    /** The grade printed in the source text, e.g. 中吉; null for sets without one. */
    val gradeOrig: String?,
    val level: SiamSiLevel,
    /** Extra label from the source, e.g. the stem-branch pair 甲子 of the sixty-stick set. */
    val labelOrig: String?,
    val poemOrig: List<String>,
    /** The poem in the language the seeker chose: Thai, or the English translation when the app is in English. */
    val poemTh: List<String>,
    /** In the chosen language; empty for every slip so far. */
    val story: String,
    /** In the chosen language. */
    val summary: String,
    /** In the chosen language. */
    val topics: Map<SiamSiTopic, String>,
    /** In the chosen language. */
    val keywords: List<String>,
)

data class SiamSiSet(
    val id: String,
    /** In the chosen language. */
    val name: String,
    val count: Int,
    val sourceTitle: String,
    /** In the chosen language. */
    val sourceNote: String,
    val sticks: List<SiamSiStick>,
    /** The file's version; the server lists the current one, and a newer one replaces a bundled copy. */
    val version: Int = 1,
    /** What the set is, in a sentence or two, in the chosen language; empty when the file has none. */
    val about: String = "",
    /** The Chinese characters on the set's tile, e.g. 觀音; empty when the file has none. */
    val emblem: String = "",
    /** The day the set came to the app, as days since 1970-01-01; null when the file does not say. */
    val addedOn: Long? = null,
) {
    fun stick(number: Int): SiamSiStick = sticks.first { it.number == number }

    /** Marked new for [NEW_SET_DAYS] days after it came, until the seeker has drawn from it once. */
    fun isNew(today: Long, drawnSetIds: Collection<String>): Boolean {
        val added = addedOn ?: return false
        return today - added in 0 until NEW_SET_DAYS && id !in drawnSetIds
    }

    companion object {
        const val NEW_SET_DAYS = 30L
    }
}

/** Days since 1970-01-01 for an ISO date such as "2026-11-21", or null when [iso] is not one. */
fun epochDayOf(iso: String): Long? {
    val parts = iso.split('-')
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val d = parts[2].toIntOrNull()?.takeIf { it in 1..31 } ?: return null
    // Howard Hinnant's days-from-civil.
    val yy = if (m <= 2) y - 1 else y
    val era = (if (yy >= 0) yy else yy - 399) / 400
    val yoe = yy - era * 400
    val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
    val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
    return era * 146097L + doe - 719468L
}

/** One stick drawn from one set. */
data class SiamSiPick(val setId: String, val number: Int)

/** A set the server has switched on, with the version of its file. */
data class SiamSiSetRef(val id: String, val version: Int, val enVersion: Int = 1)

/** The two crescent blocks: ศักดิ์ (one up, one down) confirms; หัวเราะ and ไม่ ask for a new stick. */
enum class PuaResult { SAK, LAUGH, NO }

/** Draws a stick number 1..[count]; decided before any animation plays. */
fun drawStick(count: Int, random: Random): Int = random.nextInt(1, count + 1)

/** ศักดิ์ 1/2, หัวเราะ 1/4, ไม่ 1/4 — like two real blocks landing. */
fun tossPua(random: Random): PuaResult = when (random.nextInt(4)) {
    0, 1 -> PuaResult.SAK
    2 -> PuaResult.LAUGH
    else -> PuaResult.NO
}

/** Saks in a row the moon-block rite needs before the gods' yes counts, as at the temple. */
const val PUA_SAKS_NEEDED = 3

/** How a question is put to the blocks: one toss answers it, or a big matter that needs three saks in a row. */
enum class PuaMode(val saksNeeded: Int) {
    QUICK(1),
    BIG(PUA_SAKS_NEEDED),
    ;

    companion object {
        /** A journal row's mode. Rows from before there was a choice have none, and were all asked the big way. */
        fun fromName(name: String?): PuaMode = entries.firstOrNull { it.name == name } ?: BIG
    }
}

/** What a finished rite says. */
enum class PuaOutcome { YES, NO, LAUGH }

/**
 * One question put to the moon blocks on their own: tossed until the saks its [mode] needs, or until a laugh or a no
 * ends it. Every toss but the last is a sak.
 */
data class PuaRite(val tosses: List<PuaResult> = emptyList(), val mode: PuaMode = PuaMode.BIG) {
    val last: PuaResult? get() = tosses.lastOrNull()
    val saks: Int get() = tosses.count { it == PuaResult.SAK }
    val confirmed: Boolean get() = saks >= mode.saksNeeded
    val done: Boolean get() = outcome != null

    /** Null until the rite is over. */
    val outcome: PuaOutcome?
        get() = when (last) {
            null -> null
            PuaResult.SAK -> if (confirmed) PuaOutcome.YES else null
            PuaResult.NO -> PuaOutcome.NO
            PuaResult.LAUGH -> PuaOutcome.LAUGH
        }

    operator fun plus(result: PuaResult): PuaRite {
        check(!done) { "the rite is over" }
        return copy(tosses = tosses + result)
    }

    companion object {
        /** The rite a journal row kept: its last toss, how many saks it had, and how it was asked. */
        fun of(last: PuaResult, saks: Int, mode: PuaMode = PuaMode.BIG): PuaRite {
            val run = List(saks.coerceIn(0, mode.saksNeeded)) { PuaResult.SAK }
            return PuaRite(if (last == PuaResult.SAK) run.ifEmpty { listOf(PuaResult.SAK) } else run + last, mode)
        }
    }
}

private val GRADE_LEVELS = mapOf(
    "上上" to SiamSiLevel.EXCELLENT,
    "上" to SiamSiLevel.GOOD, "上吉" to SiamSiLevel.GOOD, "大吉" to SiamSiLevel.GOOD,
    "中" to SiamSiLevel.FAIR, "中吉" to SiamSiLevel.FAIR, "中平" to SiamSiLevel.FAIR,
    "下" to SiamSiLevel.CAUTION, "下下" to SiamSiLevel.CAUTION,
)

fun gradeToLevel(grade: String): SiamSiLevel? = GRADE_LEVELS[grade.trim()]

/** One stick and how its pua toss came out (null = not tossed yet). */
data class PuaRound(val stick: Int, val result: PuaResult?)

const val MAX_PUA_ROUNDS = 3

/** The pua rounds for one draw. The third round confirms its stick whatever the blocks say. */
data class PuaProgress(val rounds: List<PuaRound>) {
    private val last get() = rounds.lastOrNull()

    val confirmedStick: Int?
        get() {
            val l = last ?: return null
            return when {
                l.result == PuaResult.SAK -> l.stick
                l.result != null && rounds.size >= MAX_PUA_ROUNDS -> l.stick
                else -> null
            }
        }

    val autoConfirmed: Boolean
        get() = confirmedStick != null && last?.result != PuaResult.SAK

    val needsReshake: Boolean
        get() = last?.result != null && confirmedStick == null
}

/** The slip's topics, with the one matching the seeker's category first. */
fun topicOrder(category: QuestionCategory?): List<SiamSiTopic> {
    val first = when (category) {
        QuestionCategory.WORK -> SiamSiTopic.WORK
        QuestionCategory.MONEY -> SiamSiTopic.MONEY
        QuestionCategory.LOVE -> SiamSiTopic.LOVE
        QuestionCategory.MIND -> SiamSiTopic.HEALTH
        else -> null
    } ?: return SiamSiTopic.entries
    return listOf(first) + SiamSiTopic.entries.filter { it != first }
}
