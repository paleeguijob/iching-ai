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
    /** The body is the hermit's (AI) words. The page says so beside the card; the image itself carries no label. */
    val aiLabel: Boolean,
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
    aiLabel = false,
    source = "daily",
)

/**
 * [summary] is the model's one-line summary. Without one the card carries the scripture alone, and no
 * AI label: a reading is never cut down to fit, because the cut-off text says nothing to a friend.
 */
fun readingShareContent(hexagram: Hexagram, summary: String?, newYear: Boolean = false): ShareCardContent {
    val cleaned = summary?.let(::stripMarkup).orEmpty()
    val style = if (newYear) CardStyle.NEW_YEAR else CardStyle.CLASSIC
    return if (cleaned.isEmpty()) {
        ShareCardContent(hexagram, hexagram.judgment, judgment = null, aiLabel = false, source = "reading", style = style)
    } else {
        ShareCardContent(
            hexagram = hexagram,
            body = cleaned,
            judgment = hexagram.judgment,
            aiLabel = true,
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
    aiLabel = false,
    source = "reading",
    style = if (newYear) CardStyle.NEW_YEAR else CardStyle.CLASSIC,
    waiting = true,
)

/** The new-year card: the year hexagram's blessing. Pre-written, so no AI label, and no question. */
fun yearShareContent(hexagram: Hexagram, yearLabel: String, strings: ShareStrings) = ShareCardContent(
    hexagram = hexagram,
    body = hexagram.yearMessage?.blessing.orEmpty(),
    judgment = null,
    aiLabel = false,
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
