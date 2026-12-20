package com.iching.ai.data.api

import com.iching.ai.domain.wish.Festival
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishStatusInfo
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.CampaignStatus
import com.iching.ai.domain.model.HomeBanner
import com.iching.ai.domain.model.PosterCardText
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.model.PosterStatus
import com.iching.ai.domain.model.SiamSiStatus
import com.iching.ai.domain.model.YearHexagram
import com.iching.ai.domain.siamsi.SiamSiSetRef
import kotlinx.serialization.Serializable

// The JSON the server sends and takes (see functions/src/core/api.ts).

@Serializable
internal data class StatusDto(
    val premium: Boolean = false,
    val premiumUntil: Long? = null,
    val coins: Int = 0,
    val includedLeft: Int = 0,
    val adCreditsLeft: Int = 0,
    val adsWatchableLeft: Int = 0,
    val readingsLeft: Int = 0,
    val followUpsPerReading: Int = 0,
    val journalDays: Int? = null,
    val aiEnabled: Boolean = true,
    val campaign: CampaignDto? = null,
    val siamsi: SiamSiStatusDto? = null,
    val puaEnabled: Boolean = false,
    val poster: PosterDto? = null,
    val banners: List<BannerDto> = emptyList(),
    val bannerAfterRow: Int = 2,
    val englishEnabled: Boolean = true,
    val hexagramsEnVersion: Int = 1,
    val wish: WishStatusDto? = null,
) {
    fun toDomain(webBaseUrl: String) = AccountStatus(
        premium = premium, premiumUntilMillis = premiumUntil, coins = coins, includedLeft = includedLeft,
        adCreditsLeft = adCreditsLeft, adsWatchableLeft = adsWatchableLeft, readingsLeft = readingsLeft,
        followUpsPerReading = followUpsPerReading, journalDays = journalDays, aiEnabled = aiEnabled,
        campaign = campaign?.let { CampaignStatus(it.id, it.year, it.active, it.endsAt) },
        siamsi = siamsi?.let { s -> SiamSiStatus(s.enabled, s.sets.map { SiamSiSetRef(it.id, it.version, it.enVersion) }, s.drawsPerDay) } ?: SiamSiStatus(),
        puaEnabled = puaEnabled,
        poster = poster?.toDomain(webBaseUrl),
        banners = banners.mapNotNull { it.toDomain(webBaseUrl) }.distinctBy { it.id },
        bannerAfterRow = bannerAfterRow.coerceAtLeast(0),
        englishEnabled = englishEnabled, hexagramsEnVersion = hexagramsEnVersion,
        wish = wish?.toDomain() ?: WishStatusInfo(),
    )
}

@Serializable internal data class FestivalDto(val id: String? = null, val nameTh: String? = null)

@Serializable
internal data class WishStatusDto(val enabled: Boolean = false, val festival: FestivalDto? = null, val unitsNeeded: Int = 2) {
    fun toDomain() = WishStatusInfo(
        enabled = enabled,
        festival = festival?.let { f -> if (f.id.isNullOrEmpty() || f.nameTh.isNullOrEmpty()) null else Festival(f.id, f.nameTh) },
        unitsNeeded = unitsNeeded,
    )
}

// Every field is optional, so a wish shape from a newer server drops just the wish, not the reading.
@Serializable
internal data class WishInfoDto(
    val category: String? = null,
    val vow: String? = null,
    val vowText: String? = null,
    val puaTosses: Int = 1,
    val festivalId: String? = null,
    val status: String? = null,
    val remindAt: Long? = null,
    val readAt: Long? = null,
    val fulfilledAt: Long? = null,
    val thankedAt: Long? = null,
    val tasksDone: List<Int>? = null,
) {
    fun toDomain(): WishInfo? {
        val c = WishCategory.fromWire(category) ?: return null
        val st = WishStatus.fromWire(status) ?: return null
        return WishInfo(c, WishVow.fromWire(vow), vowText, puaTosses, festivalId, st, remindAt, readAt, fulfilledAt, thankedAt, tasksDone.orEmpty().toSet())
    }
}

@Serializable internal data class WishSafetyDto(val topic: String = "", val message: String = "")

@Serializable
internal data class WishCastDto(
    val readingId: String? = null,
    val lines: List<Int> = emptyList(),
    val coins: List<List<Int>> = emptyList(),
    val primaryId: Int = 0,
    val relatingId: Int? = null,
    val festivalId: String? = null,
    val safety: WishSafetyDto? = null,
)

@Serializable internal data class SiamSiSetRefDto(val id: String, val version: Int, val enVersion: Int = 1)

@Serializable internal data class SiamSiStatusDto(val enabled: Boolean = false, val sets: List<SiamSiSetRefDto> = emptyList(), val drawsPerDay: Int = 1)

@Serializable internal data class SiamSiPickDto(val set: String, val stick: Int)

@Serializable internal data class CreatedDto(val readingId: String)

// Every field is optional, so a poster shape from a newer server drops just the poster, not the whole status.
@Serializable
internal data class PosterDto(
    val id: String? = null,
    val image: String? = null,
    val alt: String? = null,
    val audience: String? = null,
    val link: String? = null,
    val card: PosterCardDto? = null,
    val endsAt: Long? = null,
) {
    /** Null when anything is missing or unknown; the server checks the same, this guards an older or newer one. */
    fun toDomain(webBaseUrl: String): PosterStatus? {
        if (id.isNullOrEmpty() || alt.isNullOrEmpty() || endsAt == null) return null
        if (image == null || !POSTER_IMAGE.matches(image)) return null
        val freeOnly = when (audience) {
            "free" -> true
            "all" -> false
            else -> return null
        }
        val target = link?.let { PosterLink.fromWire(it) ?: return null }
        val words = card?.let { c ->
            if (c.label.isNullOrEmpty() || c.title.isNullOrEmpty() || c.cta.isNullOrEmpty() || target == null) return null
            PosterCardText(c.label, c.title, c.cta, c.showEndDate)
        }
        return PosterStatus(id, "${webBaseUrl.trimEnd('/')}/content/posters/$image", alt, freeOnly, target, words, endsAt)
    }
}

// Every field is optional, so a banner shape from a newer server drops just that banner.
@Serializable
internal data class BannerDto(
    val id: String? = null,
    val image: String? = null,
    val alt: String? = null,
    val link: String? = null,
    val endsAt: Long? = null,
) {
    /** Null when anything is missing or unknown, as for the poster; images live under content/banners/. */
    fun toDomain(webBaseUrl: String): HomeBanner? {
        if (id.isNullOrEmpty() || alt.isNullOrEmpty() || endsAt == null) return null
        if (image == null || !POSTER_IMAGE.matches(image)) return null
        val target = link?.let { PosterLink.fromWire(it) ?: return null }
        return HomeBanner(id, "${webBaseUrl.trimEnd('/')}/content/banners/$image", alt, target, endsAt)
    }
}

@Serializable
internal data class PosterCardDto(val label: String? = null, val title: String? = null, val cta: String? = null, val showEndDate: Boolean = false)

/** A bare file name, as the server enforces: nothing that could point outside content/posters/. */
private val POSTER_IMAGE = Regex("^[A-Za-z0-9][A-Za-z0-9._-]*\\.(webp|png|jpg|jpeg)$")

@Serializable internal data class CampaignDto(val id: String, val year: Int, val active: Boolean, val endsAt: Long)

@Serializable
internal data class YearHexagramDto(val year: Int, val primaryId: Int, val lines: List<Int>, val coins: List<List<Int>> = emptyList()) {
    fun toDomain() = YearHexagram(year, primaryId, lines, coins)
}

@Serializable internal data class CastDto(val readingId: String, val lines: List<Int>, val coins: List<List<Int>> = emptyList())

@Serializable internal data class DeltaDto(val text: String)

@Serializable internal data class DoneDto(val status: StatusDto? = null, val shareSummary: String? = null)

@Serializable internal data class LimitedDto(val reason: String, val retryAfterSeconds: Int? = null, val status: StatusDto? = null)

@Serializable internal data class SafetyDto(val message: String)

@Serializable internal data class ErrorDto(val code: String = "internal", val error: String? = null)

@Serializable internal data class AdRewardDto(val granted: Boolean, val status: StatusDto)

@Serializable internal data class StreakDto(val current: Int, val best: Int, val lastEpochDay: Long? = null, val unlocked: List<String> = emptyList())

@Serializable internal data class StreakResponseDto(val streak: StreakDto)

@Serializable internal data class TurnDto(val q: String, val a: String)

@Serializable
internal data class ReadingDto(
    val id: String,
    val question: String = "",
    val category: String? = null,
    val lines: List<Int>,
    val primaryId: Int,
    val relatingId: Int? = null,
    val aiText: String? = null,
    val followUps: List<TurnDto> = emptyList(),
    val outcome: String? = null,
    val outcomeNote: String? = null,
    val createdAt: Long,
    val yearOf: Int? = null,
    val siamsi: SiamSiPickDto? = null,
    val wish: WishInfoDto? = null,
)

@Serializable internal data class ReadingsDto(val readings: List<ReadingDto>)
