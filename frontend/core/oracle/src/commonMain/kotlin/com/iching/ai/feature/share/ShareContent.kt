package com.iching.ai.feature.share

import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.oracle.stripMarkup
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.domain.siamsi.SiamSiStick
import com.iching.ai.ui.strings.CommonStrings
import com.iching.ai.ui.strings.PuaStrings
import com.iching.ai.ui.strings.ShareStrings

/** The look of a card: the sepia oracle card, or the cinnabar-and-gold one of the new-year campaign. */
enum class CardStyle { CLASSIC, NEW_YEAR }

/** What goes on a share card. There is deliberately no field for the seeker's question: it stays private. */
data class ShareCardContent(
    val hexagram: Hexagram,
    val body: String,
    val judgment: String?,
    /** Analytics value: "daily" or "reading". */
    val source: String,
    val style: CardStyle = CardStyle.CLASSIC,
    /** Header line of the year card; null on other cards. */
    val yearLabel: String? = null,
    /** The hermit is still writing: the card holds a waiting line where [body] will go. */
    val waiting: Boolean = false,
)

fun dailyShareContent(hexagram: Hexagram) = ShareCardContent(
    hexagram = hexagram,
    body = hexagram.dailyMessage,
    judgment = null,
    source = "daily",
)

/**
 * [summary] is the model's one-line summary. Without one the card carries the scripture alone: a reading is never
 * cut down to fit, because the cut-off text says nothing to a friend.
 */
fun readingShareContent(hexagram: Hexagram, summary: String?, newYear: Boolean = false): ShareCardContent {
    val cleaned = summary?.let(::stripMarkup).orEmpty()
    val style = if (newYear) CardStyle.NEW_YEAR else CardStyle.CLASSIC
    return if (cleaned.isEmpty()) {
        ShareCardContent(hexagram, hexagram.judgment, judgment = null, source = "reading", style = style)
    } else {
        ShareCardContent(
            hexagram = hexagram,
            body = cleaned,
            judgment = hexagram.judgment,
            source = "reading",
            style = style,
        )
    }
}

/** The reading card while the hermit is still writing: the hexagram and its trigrams, and a waiting line. */
fun waitingReadingContent(hexagram: Hexagram, newYear: Boolean = false) = ShareCardContent(
    hexagram = hexagram,
    body = "",
    judgment = null,
    source = "reading",
    style = if (newYear) CardStyle.NEW_YEAR else CardStyle.CLASSIC,
    waiting = true,
)

/** The new-year card: the year hexagram's blessing. Pre-written, and no question. */
fun yearShareContent(hexagram: Hexagram, yearLabel: String, strings: ShareStrings) = ShareCardContent(
    hexagram = hexagram,
    body = hexagram.yearMessage?.blessing.orEmpty(),
    judgment = null,
    source = "year",
    style = CardStyle.NEW_YEAR,
    yearLabel = strings.yearCardHeader(yearLabel),
)

/** What goes on a Siam Si share card: the slip and where it comes from. Like every card, never the question. */
data class SiamSiShareContent(
    val setId: String,
    val setName: String,
    val number: String,
    val level: String,
    /** The original Chinese poem; empty for a Thai set, whose poem is [poemTh] alone. */
    val poemOrig: List<String>,
    val poemTh: List<String>,
    val labelOrig: String?,
    val source: String,
)

fun siamsiShareContent(set: SiamSiSet, stick: SiamSiStick, strings: ShareStrings, common: CommonStrings) = SiamSiShareContent(
    setId = set.id,
    setName = set.name,
    number = strings.number(stick.number),
    level = listOfNotNull(common.level(stick.level), stick.gradeOrig).joinToString(" · "),
    poemOrig = if (stick.poemOrig == stick.poemTh) emptyList() else stick.poemOrig,
    poemTh = stick.poemTh,
    labelOrig = stick.labelOrig,
    source = strings.sourceLine(set.sourceTitle),
)

/** What goes on a moon-block card: how the blocks fell and what that says. Like every card, never the question. */
data class PuaShareContent(
    /** The toss that ended the rite. */
    val result: PuaResult,
    /** Three saks in a row: the gods agreed. */
    val confirmed: Boolean,
    val headline: String,
    val meaning: String,
    val faces: String,
    val brand: String,
)

/** For a rite that is over; one left unfinished has nothing to share. */
fun puaShareContent(rite: PuaRite, strings: PuaStrings) = PuaShareContent(
    result = checkNotNull(rite.last) { "no toss yet" },
    confirmed = rite.confirmed,
    headline = strings.headline(rite),
    meaning = strings.meaning(rite),
    faces = strings.faces(rite.last!!),
    brand = strings.shareBrand,
)

/** The wish card: the hexagram the gods gave the wish, its category and a blessing. Never the wish itself. */
data class WishShareContent(
    val label: String,
    val hexagram: String,
    val nameCn: String,
    val category: String,
    val blessing: String,
    val brand: String,
) {
    /** Every text the card draws. */
    fun texts(): List<String> = listOf(label, hexagram, nameCn, category, blessing, brand)
}

/**
 * The card for a read wish. The model's one line is used as the blessing only when it does not repeat the wish
 * (it is asked not to, but the card must never show it); otherwise, or with none, a fixed blessing.
 */
fun wishShareContent(
    wish: String,
    category: com.iching.ai.domain.wish.WishCategory,
    hexagramNumber: Int,
    hexagramName: String,
    hexagramCn: String,
    summary: String?,
    strings: com.iching.ai.ui.strings.WishStrings,
): WishShareContent {
    val words = wish.trim()
    val line = summary?.trim()?.takeIf { it.isNotEmpty() && (words.isEmpty() || !it.contains(words)) }
    return WishShareContent(
        label = strings.shareLabel,
        hexagram = "${strings.castHeading(hexagramNumber, category).substringBefore(" · ")} · $hexagramName",
        nameCn = hexagramCn,
        category = strings.category(category),
        blessing = line ?: strings.shareBlessing,
        brand = strings.shareBrand,
    )
}

/** The "came true" card of screen 11: the category and the days it took. Never the wish. */
data class WishFulfilledShareContent(val label: String, val category: String, val days: String, val brand: String) {
    fun texts(): List<String> = listOf(label, category, days, brand)
}

fun wishFulfilledShareContent(category: com.iching.ai.domain.wish.WishCategory, days: Int, strings: com.iching.ai.ui.strings.WishStrings) =
    WishFulfilledShareContent(strings.fulfilledShareLabel, strings.category(category), strings.fulfilledShareDays(days), strings.shareBrand)
