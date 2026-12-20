package com.iching.ai.data.api

import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCastResult
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.domain.model.FollowUpTurn
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StreakState
import com.iching.ai.domain.model.YearHexagram
import com.iching.ai.domain.repository.ApiException
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.siamsi.SiamSiPick
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.prepareRequest
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.utils.io.readLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.io.IOException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Credentials for each request. Implemented by the app on top of the native Firebase SDKs
 * (see core/platform/.../platform/NativeBridges.kt).
 */
interface ApiSession {
    /** Firebase ID token; [forceRefresh] after a 401. */
    suspend fun idToken(forceRefresh: Boolean): String

    /** Firebase App Check token, or null when App Check could not produce one. */
    suspend fun appCheckToken(): String?

    /** Stable per-install id (hashed on the server) for the per-device free limit. */
    val deviceId: String
    val appVersion: String

    /** The effective app language on the wire ("th" or "en"); read on every request, so a switch shows on the next one. */
    val language: String
}

/** Tells the server this app splits I Ching readings into cards; older apps send nothing and get paragraphs. */
private const val READING_FORMAT = "cards"

class HttpOracleApi(
    private val client: HttpClient,
    private val session: ApiSession,
    private val baseUrl: String,
    /** Hosting root; poster images live under its content/posters/. */
    private val webBaseUrl: String,
) : OracleApi {

    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    override fun divine(question: String, category: QuestionCategory?): Flow<DivinationEvent> =
        stream("/divine", buildJsonObject {
            put("question", question)
            category?.let { put("category", it.wire) }
            put("format", READING_FORMAT)
        })

    override fun interpretAgain(readingId: String): Flow<DivinationEvent> =
        stream("/divine", buildJsonObject {
            put("readingId", readingId)
            put("format", READING_FORMAT)
        })

    override fun followUp(readingId: String, message: String): Flow<DivinationEvent> =
        stream("/follow-up", buildJsonObject {
            put("readingId", readingId)
            put("message", message)
        })

    override fun interpretSiamSi(pick: SiamSiPick, question: String, category: QuestionCategory?, readingId: String?): Flow<DivinationEvent> =
        stream("/siamsi/interpret", buildJsonObject {
            put("set", pick.setId)
            put("stick", pick.number)
            put("question", question)
            category?.let { put("category", it.wire) }
            readingId?.let { put("readingId", it) }
        })

    override suspend fun status(): AccountStatus =
        json.decodeFromString(StatusDto.serializer(), call(HttpMethod.Get, "/status")).toDomain(webBaseUrl)

    override suspend fun yearHexagram(): YearHexagram? =
        try {
            json.decodeFromString(YearHexagramDto.serializer(), call(HttpMethod.Get, "/year-hexagram")).toDomain()
        } catch (e: ApiException) {
            if (e.reason == FailureReason.NOT_FOUND) null else throw e
        }

    override suspend fun castYearHexagram(): YearHexagram =
        json.decodeFromString(YearHexagramDto.serializer(), call(HttpMethod.Post, "/year-hexagram", JsonObject(emptyMap()))).toDomain()

    override fun divineYear(question: String): Flow<DivinationEvent> =
        stream("/divine", buildJsonObject {
            put("mode", "year")
            put("question", question)
            put("format", READING_FORMAT)
        })

    override suspend fun claimAdReward(): Pair<Boolean, AccountStatus> =
        json.decodeFromString(AdRewardDto.serializer(), call(HttpMethod.Post, "/ad-reward", JsonObject(emptyMap())))
            .let { it.granted to it.status.toDomain(webBaseUrl) }

    override suspend fun report(readingId: String, reason: String, note: String) {
        call(HttpMethod.Post, "/report", buildJsonObject {
            put("readingId", readingId)
            put("reason", reason)
            put("note", note)
        })
    }

    override suspend fun sendFeedback(message: String, appVersion: String, platform: String) {
        call(HttpMethod.Post, "/feedback", buildJsonObject {
            put("message", message)
            put("appVersion", appVersion)
            put("platform", platform)
        })
    }

    override suspend fun saveOutcome(readingId: String, outcome: Outcome?, note: String?) {
        call(HttpMethod.Post, "/readings/$readingId/outcome", buildJsonObject {
            put("outcome", outcome?.name?.lowercase()?.let { JsonPrimitive(it) } ?: JsonNull)
            note?.let { put("note", it) }
        })
    }

    override suspend fun readings(): List<Reading> =
        json.decodeFromString(ReadingsDto.serializer(), call(HttpMethod.Get, "/readings?limit=500&format=$READING_FORMAT")).readings.map { dto ->
            Reading(
                question = dto.question,
                createdAtMillis = dto.createdAt,
                lines = dto.lines.map(LineType::fromValue),
                primaryId = dto.primaryId,
                relatingId = dto.relatingId,
                interpretation = dto.aiText.orEmpty(),
                source = if (dto.aiText.isNullOrBlank()) InterpretationSource.SCRIPTURE else InterpretationSource.AI,
                serverId = dto.id,
                category = QuestionCategory.fromWire(dto.category),
                outcome = dto.outcome?.let { o -> Outcome.entries.firstOrNull { it.name.equals(o, ignoreCase = true) } },
                outcomeNote = dto.outcomeNote,
                followUps = dto.followUps.map { FollowUpTurn(it.q, it.a) },
                yearOf = dto.yearOf,
                siamsi = dto.siamsi?.let { SiamSiPick(it.set, it.stick) },
                wish = dto.wish?.toDomain(),
            )
        }

    override suspend fun deleteReading(readingId: String) {
        call(HttpMethod.Delete, "/readings/$readingId")
    }

    override suspend fun syncPurchases(): AccountStatus =
        json.decodeFromString(StatusDto.serializer(), call(HttpMethod.Post, "/purchases/sync", JsonObject(emptyMap()))).toDomain(webBaseUrl)

    override suspend fun mergeAccount(fromIdToken: String): AccountStatus =
        json.decodeFromString(
            StatusDto.serializer(),
            call(HttpMethod.Post, "/account/merge", buildJsonObject { put("fromIdToken", fromIdToken) }),
        ).toDomain(webBaseUrl)

    override suspend fun deleteAccount() {
        call(HttpMethod.Delete, "/account")
    }

    override suspend fun syncStreak(streak: StreakState): StreakState {
        val body = buildJsonObject {
            put("current", streak.current)
            put("best", streak.best)
            put("lastEpochDay", streak.lastEpochDay?.let { JsonPrimitive(it) } ?: JsonNull)
            putJsonArray("unlocked") { streak.unlocked.forEach { add(it.wire) } }
        }
        val dto = json.decodeFromString(StreakResponseDto.serializer(), call(HttpMethod.Post, "/streak", body)).streak
        return StreakState(
            current = dto.current,
            best = dto.best,
            lastEpochDay = dto.lastEpochDay,
            unlocked = dto.unlocked.mapNotNull(AppTheme::fromWire).toSet() + AppTheme.INK_PAPER,
        )
    }

    override suspend fun castWish(category: WishCategory, wish: String, vow: WishVow?, vowText: String?, puaTosses: Int): WishCastResult {
        val body = buildJsonObject {
            put("category", category.wire)
            put("wish", wish)
            put("vow", vow?.wire?.let { JsonPrimitive(it) } ?: JsonNull)
            put("vowText", vowText?.let { JsonPrimitive(it) } ?: JsonNull)
            put("puaTosses", puaTosses)
        }
        val dto = json.decodeFromString(WishCastDto.serializer(), call(HttpMethod.Post, "/wish/cast", body))
        dto.safety?.let { return WishCastResult.Safety(it.topic, it.message) }
        val id = dto.readingId ?: throw ApiException(FailureReason.UNKNOWN, "wish cast without a reading")
        return WishCastResult.Cast(WishCast(id, dto.lines.map(LineType::fromValue), dto.primaryId, dto.relatingId, dto.festivalId, dto.coins.map { toss -> toss.map(::coinFace) }))
    }

    override fun readWish(readingId: String, paidOnly: Boolean): Flow<DivinationEvent> =
        stream("/wish/read", buildJsonObject {
            put("readingId", readingId)
            if (paidOnly) put("paidOnly", true)
        })

    override suspend fun saveWishStatus(readingId: String, status: WishStatus, remindAtMillis: Long?, tasksDone: Set<Int>?) {
        call(HttpMethod.Post, "/readings/$readingId/outcome", buildJsonObject {
            put("wishStatus", status.wire)
            put("remindAt", remindAtMillis?.let { JsonPrimitive(it) } ?: JsonNull)
            if (tasksDone != null) put("tasksDone", JsonArray(tasksDone.sorted().map { JsonPrimitive(it) }))
        })
    }

    // ---------- plumbing ----------

    private class Credentials(val idToken: String, val appCheck: String?)

    // Fetched before building the request: Ktor's request builder block is not suspending.
    private suspend fun credentials(forceRefresh: Boolean) =
        Credentials(session.idToken(forceRefresh), session.appCheckToken())

    private fun HttpRequestBuilder.authorize(c: Credentials) {
        header("Authorization", "Bearer ${c.idToken}")
        c.appCheck?.let { header("X-Firebase-AppCheck", it) }
        header("X-Device-Id", session.deviceId)
        header("X-App-Version", session.appVersion)
        header("X-App-Lang", session.language)
    }

    private suspend fun errorOf(response: HttpResponse): ApiException {
        val code = runCatching { json.decodeFromString(ErrorDto.serializer(), response.bodyAsText()).error }.getOrNull() ?: "http_${response.status.value}"
        return ApiException(failureReason(code), "HTTP ${response.status.value}: $code")
    }

    /** A plain JSON call; retries once with a fresh ID token after a 401. */
    private suspend fun call(method: HttpMethod, path: String, body: JsonElement? = null): String {
        try {
            for (attempt in 0..1) {
                val creds = credentials(forceRefresh = attempt > 0)
                val result = client.prepareRequest("$baseUrl$path") {
                    this.method = method
                    authorize(creds)
                    if (body != null) {
                        contentType(ContentType.Application.Json)
                        setBody(body.toString())
                    }
                }.execute { response ->
                    when {
                        response.status.isSuccess() -> response.bodyAsText()
                        response.status.value == 401 && attempt == 0 -> null
                        else -> throw errorOf(response)
                    }
                }
                if (result != null) return result
            }
            throw ApiException(FailureReason.UNAUTHENTICATED, "Unauthenticated")
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException(FailureReason.NETWORK, e.message ?: "Network error")
        } catch (e: Exception) {
            throw ApiException(FailureReason.UNKNOWN, e.message ?: "Unexpected error")
        }
    }

    /**
     * POSTs and relays the server-sent events. Transport problems become a final
     * [DivinationEvent.Failed] instead of an exception, so the screen can fall back gracefully.
     * channelFlow, not flow: Ktor's Darwin engine runs the execute block on another dispatcher.
     */
    private fun stream(path: String, body: JsonElement): Flow<DivinationEvent> = channelFlow {
        try {
            for (attempt in 0..1) {
                val creds = credentials(forceRefresh = attempt > 0)
                val retry = client.prepareRequest("$baseUrl$path") {
                    method = HttpMethod.Post
                    authorize(creds)
                    header("Accept", "text/event-stream")
                    contentType(ContentType.Application.Json)
                    setBody(body.toString())
                }.execute { response ->
                    when {
                        response.status.isSuccess() -> {
                            relay(response)
                            false
                        }
                        response.status.value == 401 && attempt == 0 -> true
                        else -> {
                            send(DivinationEvent.Failed(errorOf(response).reason))
                            false
                        }
                    }
                }
                if (!retry) return@channelFlow
            }
            send(DivinationEvent.Failed(FailureReason.UNAUTHENTICATED))
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            send(DivinationEvent.Failed(e.reason))
        } catch (e: IOException) {
            send(DivinationEvent.Failed(FailureReason.NETWORK))
        } catch (e: Exception) {
            send(DivinationEvent.Failed(FailureReason.UNKNOWN))
        }
    }

    private suspend fun ProducerScope<DivinationEvent>.relay(response: HttpResponse) {
        val channel = response.bodyAsChannel()
        var event = "message"
        while (true) {
            val line = channel.readLine() ?: break
            when {
                line.startsWith("event:") -> event = line.removePrefix("event:").trim()
                line.startsWith("data:") -> parseEvent(json, event, line.removePrefix("data:").trim(), webBaseUrl)?.let { send(it) }
                line.isBlank() -> event = "message"
            }
        }
    }
}
