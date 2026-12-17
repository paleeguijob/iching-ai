package com.iching.ai.data.api

import com.iching.ai.domain.model.CoinFace
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.LimitReason
import kotlinx.serialization.json.Json

internal fun coinFace(value: Int) = if (value == 3) CoinFace.HEADS else CoinFace.TAILS

internal fun limitReason(code: String) = when (code) {
    "rate_limited" -> LimitReason.RATE_LIMITED
    "ai_disabled" -> LimitReason.AI_DISABLED
    "follow_up_limit" -> LimitReason.FOLLOW_UP_LIMIT
    else -> LimitReason.QUOTA
}

internal fun failureReason(code: String) = when (code) {
    "rate_limited" -> FailureReason.RATE_LIMITED
    "bad_response", "empty", "auth" -> FailureReason.MODEL_BUSY
    "blocked" -> FailureReason.BLOCKED
    "network" -> FailureReason.NETWORK
    "unauthenticated", "app_check_missing", "app_check_invalid" -> FailureReason.UNAUTHENTICATED
    "premium_required" -> FailureReason.PREMIUM_REQUIRED
    "reading_not_found", "year_hexagram_not_found" -> FailureReason.NOT_FOUND
    "campaign_inactive" -> FailureReason.CAMPAIGN_INACTIVE
    "no_year_hexagram" -> FailureReason.NO_YEAR_HEXAGRAM
    "feedback_limit" -> FailureReason.FEEDBACK_LIMIT
    "expired" -> FailureReason.EXPIRED
    "wish_disabled" -> FailureReason.WISH_DISABLED
    else -> FailureReason.UNKNOWN
}

/** Parses one server-sent event into a domain event; unknown events are ignored. */
internal fun parseEvent(json: Json, event: String, data: String, webBaseUrl: String): DivinationEvent? = when (event) {
    "cast" -> json.decodeFromString(CastDto.serializer(), data).let { dto ->
        DivinationEvent.Cast(
            readingId = dto.readingId,
            lines = dto.lines.map(LineType::fromValue),
            coins = dto.coins.map { toss -> toss.map(::coinFace) },
        )
    }
    "reading" -> DivinationEvent.Created(json.decodeFromString(CreatedDto.serializer(), data).readingId)
    "delta" -> DivinationEvent.Delta(json.decodeFromString(DeltaDto.serializer(), data).text)
    "done" -> json.decodeFromString(DoneDto.serializer(), data).let { DivinationEvent.Done(it.status?.toDomain(webBaseUrl), it.shareSummary) }
    "limited" -> json.decodeFromString(LimitedDto.serializer(), data).let {
        DivinationEvent.Limited(limitReason(it.reason), it.retryAfterSeconds, it.status?.toDomain(webBaseUrl))
    }
    "safety" -> DivinationEvent.Safety(json.decodeFromString(SafetyDto.serializer(), data).message)
    "error" -> DivinationEvent.Failed(failureReason(json.decodeFromString(ErrorDto.serializer(), data).code))
    else -> null
}
