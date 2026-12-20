package com.iching.ai.data

import com.iching.ai.data.api.ApiSession
import com.iching.ai.data.api.HttpOracleApi
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.wish.Festival
import com.iching.ai.domain.wish.WishCastResult
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishStatusInfo
import com.iching.ai.domain.wish.WishVow
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

private class WishSession : ApiSession {
    override suspend fun idToken(forceRefresh: Boolean) = "t"
    override suspend fun appCheckToken() = "ac"
    override val deviceId = "device-123456"
    override val appVersion = "1.0.0"
    override var language = "th"
}

class WishApiTest {
    private val seen = mutableListOf<HttpRequestData>()
    private fun api(status: HttpStatusCode = HttpStatusCode.OK, body: (HttpRequestData) -> String) =
        HttpOracleApi(
            HttpClient(MockEngine { r ->
                seen += r
                val sse = r.url.encodedPath.endsWith("/wish/read")
                respond(body(r), status, if (sse) headersOf(HttpHeaders.ContentType, "text/event-stream") else headersOf(HttpHeaders.ContentType, "application/json"))
            }),
            WishSession(), "https://x/api", "https://w/",
        )
    private fun sentBody(i: Int = 0): JsonObject = Json.parseToJsonElement((seen[i].body as TextContent).text).jsonObject

    @Test
    fun statusCarriesTheWishRite() = runTest {
        val s = api { """{"wish":{"enabled":true,"festival":{"id":"cny2570","nameTh":"ตรุษจีน"},"unitsNeeded":2}}""" }.status()
        assertEquals(WishStatusInfo(true, Festival("cny2570", "ตรุษจีน"), 2), s.wish)
    }

    @Test
    fun anOlderServerLeavesTheRiteClosed() = runTest {
        assertEquals(WishStatusInfo(false, null, 2), api { "{}" }.status().wish)
    }

    @Test
    fun theBannerCanOpenTheRite() {
        assertEquals(PosterLink.WISH, PosterLink.fromWire("wish"))
    }

    @Test
    fun aJournalWishKeepsEveryField() = runTest {
        val r = api {
            """{"readings":[{"id":"w1","question":"","lines":[7,8,9,6,7,8],"primaryId":3,"createdAt":5,
               "wish":{"category":"study","vow":"other","vowText":"สร้างศาลา","puaTosses":3,"festivalId":"cny2570","status":"fulfilled",
               "remindAt":10,"readAt":6,"fulfilledAt":20,"thankedAt":null}}]}"""
        }.readings().single()
        assertEquals(WishInfo(WishCategory.STUDY, WishVow.OTHER, "สร้างศาลา", 3, "cny2570", WishStatus.FULFILLED, 10, 6, 20, null), r.wish)
    }

    @Test
    fun aWishFromANewerServerWithAnUnknownCategoryIsDroppedNotTheReading() = runTest {
        val r = api {
            """{"readings":[{"id":"w1","lines":[7,7,7,7,7,7],"primaryId":1,"createdAt":5,"wish":{"category":"pets","status":"cast","puaTosses":1}}]}"""
        }.readings().single()
        assertNull(r.wish)
    }

    @Test
    fun castingSendsTheWishAndReturnsTheCast() = runTest {
        val res = api { """{"readingId":"w9","lines":[7,8,9,6,7,8],"coins":[[3,2,2],[2,2,2],[3,3,3],[2,2,2],[3,2,2],[3,3,2]],"primaryId":12,"relatingId":null,"festivalId":"cny2570"}""" }
            .castWish(WishCategory.MONEY, "ขอให้ได้งาน", WishVow.MERIT, null, 2)
        val cast = assertIs<WishCastResult.Cast>(res).cast
        assertEquals("w9", cast.readingId)
        assertEquals(12, cast.primaryId)
        assertEquals(LineType.fromValue(9), cast.lines[2])
        assertEquals("cny2570", cast.festivalId)
        assertEquals(6, cast.coins.size)
        assertEquals(com.iching.ai.domain.model.CoinFace.HEADS, cast.coins[2][0])
        assertEquals("/api/wish/cast", seen[0].url.encodedPath)
        val b = sentBody()
        assertEquals("money", b["category"]!!.jsonPrimitive.content)
        assertEquals("ขอให้ได้งาน", b["wish"]!!.jsonPrimitive.content)
        assertEquals("merit", b["vow"]!!.jsonPrimitive.content)
        assertEquals(2, b["puaTosses"]!!.jsonPrimitive.content.toInt())
    }

    @Test
    fun aCrisisWishComesBackAsSafety() = runTest {
        val res = api { """{"safety":{"topic":"self_harm","message":"โทร 1323"}}""" }.castWish(WishCategory.HEALTH, "x", null, null, 1)
        assertEquals(WishCastResult.Safety("self_harm", "โทร 1323"), res)
    }

    @Test
    fun readingStreamsFromTheWishRoute() = runTest {
        val events = api { "event: reading\ndata: {\"readingId\":\"w9\"}\n\nevent: delta\ndata: {\"text\":\"ก\"}\n\nevent: done\ndata: {}\n\n" }
            .readWish("w9").toList()
        assertEquals(listOf(DivinationEvent.Created("w9"), DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null)), events)
        assertEquals("w9", sentBody()["readingId"]!!.jsonPrimitive.content)
        assertEquals(null, sentBody()["paidOnly"])
    }

    @Test
    fun askingOnlyForWhatIsPaidSaysSo() = runTest {
        api { "event: done\ndata: {}\n\n" }.readWish("w9", paidOnly = true).toList()
        assertEquals("true", sentBody()["paidOnly"]!!.jsonPrimitive.content)
    }

    @Test
    fun anExpiredCastSaysSo() = runTest {
        val events = api(HttpStatusCode.Gone) { """{"error":"expired"}""" }.readWish("w9").toList()
        assertEquals(listOf<DivinationEvent>(DivinationEvent.Failed(FailureReason.EXPIRED)), events)
    }

    @Test
    fun savingAStatusPostsItWithTheReminder() = runTest {
        api { """{"ok":true}""" }.saveWishStatus("w9", WishStatus.READ, 1234L)
        assertEquals("/api/readings/w9/outcome", seen[0].url.encodedPath)
        assertEquals("read", sentBody()["wishStatus"]!!.jsonPrimitive.content)
        assertEquals(1234L, sentBody()["remindAt"]!!.jsonPrimitive.content.toLong())
    }

    @Test
    fun theTicksAreSentInOrderAndOnlyWhenGiven() = runTest {
        api { """{"ok":true}""" }.saveWishStatus("w9", WishStatus.READ, 1234L, setOf(2, 0))
        assertEquals("[0,2]", sentBody()["tasksDone"].toString())
        api { """{"ok":true}""" }.saveWishStatus("w9", WishStatus.READ, 1234L)
        assertEquals(false, "tasksDone" in sentBody(1))
    }

    @Test
    fun theTicksComeBackWithTheJournal() = runTest {
        fun body(extra: String) = """{"readings":[{"id":"w1","lines":[7,7,7,7,7,7],"primaryId":1,"createdAt":5,"wish":{"category":"work","status":"read","puaTosses":1$extra}}]}"""
        assertEquals(setOf(0, 2), api { body(""","tasksDone":[0,2]""") }.readings().single().wish!!.tasksDone)
        assertEquals(emptySet(), api { body("") }.readings().single().wish!!.tasksDone)
    }
}
