package com.iching.ai.domain.model

import com.iching.ai.domain.siamsi.DivinationMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.SiamSiPick
import com.iching.ai.domain.siamsi.SiamSiUsage

/**
 * One of the 64 hexagrams with its classical text.
 * [nameTh], [keywords], [judgment], [image], [description], [lines], [allLines], [dailyMessage] and [yearMessage]
 * hold the text of the language the repository was asked for: Thai, or English once the English overlay is
 * applied (then [nameTh] is "Name — meaning", so [shortNameTh] and [meaningTh] keep working).
 * [pattern] has six characters read bottom to top (index 0 = line 1), '1' = yang, '0' = yin.
 * [lines] holds the six line statements, bottom to top.
 */
data class Hexagram(
    val id: Int,
    val nameCn: String,
    val pinyin: String,
    val nameTh: String,
    val pattern: String,
    val keywords: List<String>,
    val judgment: String,
    val image: String,
    val description: String,
    val lines: List<String>,
    /** Extra statement used when all six lines change (only hexagrams 1 and 2). */
    val allLines: String? = null,
    /** Pre-written reflection for the day this hexagram is the daily one (≤ 120 chars, also the push body). */
    val dailyMessage: String = "",
    /** Pre-written new-year reading for the Chinese New Year campaign. */
    val yearMessage: YearMessage? = null,
    /** The English name, e.g. "Heaven"; empty while the text is Thai. */
    val nameEn: String = "",
) {
    val lowerTrigram: Trigram get() = Trigram.fromPattern(pattern.substring(0, 3))
    val upperTrigram: Trigram get() = Trigram.fromPattern(pattern.substring(3, 6))

    /** Thai name without the meaning part, e.g. "ขุน" from "ขุน — ความตีบตัน, ถูกล้อม". */
    val shortNameTh: String get() = nameTh.substringBefore(" —").trim()

    /** Meaning part of the Thai name, e.g. "ความตีบตัน, ถูกล้อม". */
    val meaningTh: String get() = nameTh.substringAfter("— ", nameTh).trim()
}

/** Year-ahead reflection for one hexagram (overview ≤ 200, work/love/money ≤ 80, blessing ≤ 60 characters). */
data class YearMessage(
    val overview: String,
    val work: String,
    val love: String,
    val money: String,
    val blessing: String,
)

/** Result of six tosses resolved against the scripture. */
data class CastResult(
    /** Six line values, bottom to top. */
    val lines: List<LineType>,
    val primary: Hexagram,
    /** The hexagram the situation is changing into; null when no line changes. */
    val relating: Hexagram?,
) {
    /** 1-based positions of changing lines, bottom to top. */
    val changingPositions: List<Int>
        get() = lines.mapIndexedNotNull { index, line -> if (line.isChanging) index + 1 else null }
}

enum class InterpretationSource { AI, SCRIPTURE }

/** The seeker's answer to "did it come true?" in the Destiny Journal. */
enum class Outcome { YES, PARTLY, NO }

data class FollowUpTurn(val question: String, val answer: String)

data class Reading(
    val id: Long = 0,
    val question: String,
    val createdAtMillis: Long,
    val lines: List<LineType>,
    val primaryId: Int,
    val relatingId: Int?,
    val interpretation: String,
    val source: InterpretationSource,
    /** Id of the reading on the server; null for offline casts that never reached it. */
    val serverId: String? = null,
    val category: QuestionCategory? = null,
    val outcome: Outcome? = null,
    val outcomeNote: String? = null,
    val followUps: List<FollowUpTurn> = emptyList(),
    /** The year of a new-year reading; null for every other reading. */
    val yearOf: Int? = null,
    /** The slip of a Siam Si reading, which has no cast: [lines] is empty and [primaryId] 0. */
    val siamsi: SiamSiPick? = null,
    /** The answer of a moon-block toss, which has no cast or slip: [lines] is empty, [primaryId] 0, no interpretation. */
    val pua: PuaResult? = null,
    /** Saks the moon-block rite had; with [pua] SAK, fewer than [puaMode] needs means it was left unfinished. */
    val puaSaks: Int = 0,
    /** How the moon blocks were asked; it means something only with [pua]. */
    val puaMode: com.iching.ai.domain.siamsi.PuaMode = com.iching.ai.domain.siamsi.PuaMode.BIG,
    /** Set on a wish-rite reading; its [question] is the wish, blank when it was made in silence. */
    val wish: com.iching.ai.domain.wish.WishInfo? = null,
) {
    val changingPositions: List<Int>
        get() = lines.mapIndexedNotNull { index, line -> if (line.isChanging) index + 1 else null }
}

/** Question categories (also sent to the server to steer the prompt). [wire] is the API value. */
enum class QuestionCategory(val wire: String, val labelTh: String, val sampleTh: String, val pickable: Boolean = true) {
    WORK("work", "การงาน", "การงานของข้าพเจ้าช่วงนี้ควรดำเนินไปอย่างไร"),
    LOVE("love", "ความรัก", "ความสัมพันธ์ของข้าพเจ้าจะเป็นไปในทิศทางใด"),
    MONEY("money", "การเงิน", "ข้าพเจ้าควรจัดการเรื่องเงินทองอย่างไรในยามนี้"),
    DECISION("decision", "การตัดสินใจ", "ข้าพเจ้าควรตัดสินใจเรื่องที่ค้างคาใจอย่างไร"),
    MIND("mind", "สุขภาพใจ", "ข้าพเจ้าจะหาความสงบในใจได้อย่างไร"),
    /** Set by the year reading itself; never offered in the category picker. */
    NEWYEAR("newyear", "ปีใหม่", "ปีนี้การงานของข้าพเจ้าควรมุ่งไปทางใด", pickable = false);

    companion object {
        fun fromWire(value: String?): QuestionCategory? = entries.firstOrNull { it.wire == value }
    }
}

data class AppSettings(
    val soundEnabled: Boolean = true,
    /** The seeker has read and accepted the disclaimer on first launch. */
    val onboardingAccepted: Boolean = false,
    /** The first cast has run with the plain-language notes on each line; later casts go without them. */
    val castGuideSeen: Boolean = false,
    /** The note explaining the primary and relating hexagrams has shown on a reading. */
    val readingGuideSeen: Boolean = false,
    val streak: StreakState = StreakState(),
    val selectedTheme: AppTheme = AppTheme.INK_PAPER,
    val dailyPushEnabled: Boolean = false,
    /** The device's reminders for wishes ("เตือนคำขอ"); off cancels every one set. */
    val wishRemindersEnabled: Boolean = true,
    /** False while the FCM topic subscription still has to catch up with [dailyPushEnabled]. */
    val dailyPushSynced: Boolean = true,
    val pushPromptShown: Boolean = false,
    val divinationMode: DivinationMode = DivinationMode.ICHING,
    /** The Siam Si set last drawn from; the set page starts on it. Null until a first draw. */
    val siamsiSetId: String? = null,
    /** Every Siam Si set drawn from at least once, so a new set loses its badge once tried. */
    val siamsiDrawnSetIds: List<String> = emptyList(),
    val siamsiUsage: SiamSiUsage = SiamSiUsage(),
    /** Whether the server last said Siam Si is on, so an offline launch can still offer it. */
    val siamsiLastEnabled: Boolean = false,
    /** Whether the server last said the moon blocks are on, so an offline launch still shows their tile. */
    val puaLastEnabled: Boolean = false,
    /** What the server last said of the wish rite, so an offline launch shows its tile as before. */
    val wishLastEnabled: Boolean = false,
    /** When Home first showed the wish tile (0 = not yet); it wears "ใหม่" for thirty days from then. */
    val wishTileFirstSeenMillis: Long = 0L,
    /** The seeker's chosen language; null until picked (or migrated for installs from before 2.0). */
    val language: AppLanguage? = null,
    /** Whether the server last said English is on, so an offline launch keeps the seeker's choice. */
    val lastEnglishEnabled: Boolean = true,
    /** Posters whose popup already showed, oldest first; at most [MAX_REMEMBERED_POSTERS]. */
    val seenPosterIds: List<String> = emptyList(),
    /** Posters whose daily-page card the seeker closed, oldest first; at most [MAX_REMEMBERED_POSTERS]. */
    val dismissedPosterCardIds: List<String> = emptyList(),
    /** The Bangkok epoch day this install first opened; no poster pops on that day. Null until recorded. */
    val firstOpenEpochDay: Long? = null,
    /** Readings (I Ching or Siam Si) whose interpretation finished; counts toward asking for a store rating. */
    val completedReadings: Int = 0,
    /** The Bangkok epoch day the store rating sheet was last asked for; null until it first is. */
    val lastReviewRequestEpochDay: Long? = null,
    /** Debug builds only: the daily limits are lifted while this is on. Release builds ignore it. */
    val debugUnlimitedQuota: Boolean = true,
)

const val MAX_REMEMBERED_POSTERS = 20

private fun List<String>.remember(id: String) = if (id in this) this else (this + id).takeLast(MAX_REMEMBERED_POSTERS)

/** Remembers a popup that showed so it never pops again. */
fun AppSettings.withPosterSeen(id: String): AppSettings = copy(seenPosterIds = seenPosterIds.remember(id))

/** Remembers a closed card so it never shows again. */
fun AppSettings.withPosterCardDismissed(id: String): AppSettings =
    copy(dismissedPosterCardIds = dismissedPosterCardIds.remember(id))

/** Records the first day the app opened; later calls keep the first. */
fun AppSettings.withFirstOpen(day: Long): AppSettings = if (firstOpenEpochDay != null) this else copy(firstOpenEpochDay = day)

/** One more reading finished. */
fun AppSettings.withReadingCompleted(): AppSettings = copy(completedReadings = completedReadings + 1)

/** Remembers the day the store rating sheet was asked for; the app can't tell whether it actually showed. */
fun AppSettings.withReviewRequested(day: Long): AppSettings = copy(lastReviewRequestEpochDay = day)
