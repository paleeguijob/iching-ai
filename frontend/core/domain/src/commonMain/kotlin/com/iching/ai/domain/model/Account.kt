package com.iching.ai.domain.model

import com.iching.ai.domain.siamsi.SiamSiSetRef

enum class SignInProvider { ANONYMOUS, APPLE, GOOGLE }

data class Account(
    val uid: String,
    val provider: SignInProvider,
    val email: String? = null,
)

/** Where tapping a poster goes; only screens the app knows. A link this version does not know means no poster. */
enum class PosterLink {
    PAYWALL, DAILY, YEAR, LIBRARY, JOURNAL, WISH;

    companion object {
        fun fromWire(s: String): PosterLink? = entries.firstOrNull { it.name.lowercase() == s }
    }
}

/** The small card's words, shown at the end of the daily hexagram page. */
data class PosterCardText(val label: String, val title: String, val cta: String, val showEndDate: Boolean)

/** The one poster the server runs: an artwork popup on home, optionally with a card; [endsAtMillis] is exclusive. */
data class PosterStatus(
    val id: String,
    val imageUrl: String,
    /** Read aloud by TalkBack in place of the artwork. */
    val alt: String,
    /** Hidden from Premium (a discount); false = everyone (news, a festival). */
    val freeOnly: Boolean,
    val link: PosterLink?,
    val card: PosterCardText?,
    val endsAtMillis: Long,
)

/** One artwork in home's banner carousel; tapping goes to [link], or nowhere when null. [endsAtMillis] is exclusive. */
data class HomeBanner(
    val id: String,
    val imageUrl: String,
    /** Read aloud by TalkBack in place of the artwork. */
    val alt: String,
    val link: PosterLink?,
    val endsAtMillis: Long,
)

/** A seasonal campaign as the server reports it. */
data class CampaignStatus(val id: String, val year: Int, val active: Boolean, val endsAtMillis: Long)

/** The campaign id analytics events carry: the server's, or the year's own when the server reports none. */
fun campaignIdFor(campaign: CampaignStatus?, year: Int): String = campaign?.id ?: "cny-$year"

/** The hexagram cast once per account for the year; [lines] hold values 6-9, [coins] the three coin values of each toss. */
data class YearHexagram(val year: Int, val primaryId: Int, val lines: List<Int>, val coins: List<List<Int>>)

/** Siam Si as the server offers it; off until the server says otherwise. [drawsPerDay] already reflects Premium. */
data class SiamSiStatus(
    val enabled: Boolean = false,
    val sets: List<SiamSiSetRef> = emptyList(),
    val drawsPerDay: Int = 1,
)

/** Quota and entitlements as reported by the server (GET /status). */
data class AccountStatus(
    val premium: Boolean,
    val premiumUntilMillis: Long?,
    val coins: Int,
    /** Readings left today without an ad or a coin. */
    val includedLeft: Int,
    val adCreditsLeft: Int,
    val adsWatchableLeft: Int,
    val readingsLeft: Int,
    val followUpsPerReading: Int,
    /** Days of journal history visible; null = unlimited (Premium). */
    val journalDays: Int?,
    val aiEnabled: Boolean,
    /** The Chinese New Year campaign; null when the server runs none. */
    val campaign: CampaignStatus? = null,
    val siamsi: SiamSiStatus = SiamSiStatus(),
    /** The server's switch for the moon blocks on Home (no AI, no quota). */
    val puaEnabled: Boolean = false,
    /** The poster while one runs; the server leaves it out outside its window, and a free-only one for Premium. */
    val poster: PosterStatus? = null,
    /** Home's banner carousel in display order, already filtered by the server for this seeker and language. */
    val banners: List<HomeBanner> = emptyList(),
    /** Rows of home's feature tiles above the carousel: 0 = above them all; past the last row = under them all. */
    val bannerAfterRow: Int = 2,
    /** The server's switch for English; off sends everyone back to Thai. */
    val englishEnabled: Boolean = true,
    /** Version of the English hexagram texts the server serves. */
    val hexagramsEnVersion: Int = 1,
    /** The wish rite: the server's switch, the festival running and its price. */
    val wish: com.iching.ai.domain.wish.WishStatusInfo = com.iching.ai.domain.wish.WishStatusInfo(),
) {
    /** Readings that reset tomorrow; [coins] are kept apart because they never expire. */
    val readingsLeftToday: Int get() = (readingsLeft - coins).coerceAtLeast(0)

    companion object {
        /** Assumed before the first server answer arrives (or while offline). */
        val UNKNOWN_FREE = AccountStatus(
            premium = false, premiumUntilMillis = null, coins = 0, includedLeft = 0, adCreditsLeft = 0,
            adsWatchableLeft = 2, readingsLeft = 0, followUpsPerReading = 0, journalDays = 7, aiEnabled = true,
        )
    }
}

enum class ProductKind { MONTHLY, YEARLY, COINS }

/** A purchasable package as the store reports it (localized price and period). */
data class StoreProduct(
    val packageId: String,
    val productId: String,
    val kind: ProductKind,
    val title: String,
    val price: String,
    /** e.g. "เดือน" / "ปี"; null for coins. */
    val periodTh: String?,
    /** Free-trial description, e.g. "ทดลองฟรี 7 วัน"; null when none. */
    val trialTh: String?,
    /** The free trial's length in days, for wording it in a language other than Thai; null when none. */
    val trialDays: Int? = null,
    /** The price in millionths of its currency, for comparing plans; null when the store did not say. */
    val priceMicros: Long? = null,
)

/**
 * How much less [yearly] costs than twelve months of [monthly], in whole percent rounded down; null when
 * either price is unknown, they are in different currencies, or the saving is too small to be worth saying.
 */
fun yearlySavingPercent(monthly: StoreProduct?, yearly: StoreProduct?): Int? {
    val month = monthly?.priceMicros ?: return null
    val year = yearly?.priceMicros ?: return null
    if (month <= 0 || year <= 0) return null
    val percent = ((1.0 - year.toDouble() / (month * 12.0)) * 100).toInt()
    return percent.takeIf { it >= 5 }
}
