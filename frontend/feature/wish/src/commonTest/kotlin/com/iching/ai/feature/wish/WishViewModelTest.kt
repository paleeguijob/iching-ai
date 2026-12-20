package com.iching.ai.feature.wish

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.LimitReason
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.platform.ZenSound
import com.iching.ai.session.PurchaseResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Festival
import com.iching.ai.domain.wish.Offering
import com.iching.ai.domain.wish.RiteStep
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCastResult
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.session.FakeApi
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import com.iching.ai.domain.wish.page
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/** Answers each nextInt with the next scripted value (0, 1 = ศักดิ์; 2 = หัวเราะ; 3 = ไม่). */
private class Scripted(vararg values: Int) : Random() {
    private val queue = ArrayDeque(values.toList())
    override fun nextBits(bitCount: Int): Int = error("not scripted")
    override fun nextInt(until: Int): Int = queue.removeFirst()
}

@OptIn(ExperimentalCoroutinesApi::class)
class WishViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private val api = FakeApi()
    private val logged = mutableListOf<Pair<String, Map<String, String>>>()
    private val cast = WishCast("w1", List(6) { LineType.YOUNG_YANG }, 1, null, null)

    @BeforeTest fun setUp() = Dispatchers.setMain(StandardTestDispatcher(scheduler))
    @AfterTest fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(vararg tosses: Int, festival: Festival? = null) =
        WishViewModel(api, festival = { festival }, log = { n, p -> logged += n to p }, random = Scripted(*tosses))

    private fun WishViewModel.tossAndLand() {
        toss()
        onLanded()
    }

    /** Walks to the moon blocks with [wish]. */
    private fun WishViewModel.toPua(wish: String = "ขอให้ได้งานใหม่") {
        choose(WishCategory.MONEY)
        skipOfferings()
        repeat(3) { light() }
        plant()
        submitWish(wish, WishVow.MERIT, null)
    }

    @Test
    fun theTrayFollowsTheFestival() {
        assertEquals(4, viewModel().tray.size)
        assertEquals(6, viewModel(festival = Festival("cny2570", "ตรุษจีน")).tray.size)
    }

    @Test
    fun castSendsTossCountAndMovesToPay() {
        api.wishCastResult = WishCastResult.Cast(cast)
        val vm = viewModel(2, 0)
        vm.toPua()
        vm.tossAndLand()
        assertEquals(RiteStep.PUA, vm.rite.value.step)
        vm.tossAndLand()
        assertEquals(RiteStep.ACCEPTED, vm.rite.value.step)
        vm.castNow()
        scheduler.advanceUntilIdle()
        assertEquals(listOf(WishCategory.MONEY to "ขอให้ได้งานใหม่"), api.wishCasts)
        assertEquals(RiteStep.PAY, vm.rite.value.step)
        assertEquals(cast, vm.cast.value)
    }

    @Test
    fun aSecondTossWaitsForTheFirstToLand() {
        val vm = viewModel(2, 0)
        vm.toPua()
        vm.toss()
        vm.toss()
        assertEquals(PuaResult.LAUGH, vm.landing.value)
        vm.onLanded()
        assertEquals(listOf(PuaResult.LAUGH), vm.rite.value.tosses)
        assertNull(vm.landing.value)
    }

    @Test
    fun castingTwiceCallsTheServerOnce() {
        api.wishCastResult = WishCastResult.Cast(cast)
        val vm = viewModel(0)
        vm.toPua()
        vm.tossAndLand()
        vm.castNow()
        vm.castNow()
        scheduler.advanceUntilIdle()
        assertEquals(1, api.wishCasts.size)
    }

    @Test
    fun safetyReplyReturnsToWish() {
        api.wishCastResult = WishCastResult.Safety("self_harm", "โทร 1323")
        val vm = viewModel(0)
        vm.toPua()
        vm.tossAndLand()
        vm.castNow()
        scheduler.advanceUntilIdle()
        assertEquals(RiteStep.WISH, vm.rite.value.step)
        assertEquals("โทร 1323", vm.safety.value)
        assertNull(vm.cast.value)
    }

    @Test
    fun aFailedCastCanBeTriedAgain() {
        api.wishCastFailure = FailureReason.NETWORK
        val vm = viewModel(0)
        vm.toPua()
        vm.tossAndLand()
        vm.castNow()
        scheduler.advanceUntilIdle()
        assertEquals(FailureReason.NETWORK, vm.castError.value)
        assertEquals(RiteStep.ACCEPTED, vm.rite.value.step)
        api.wishCastFailure = null
        api.wishCastResult = WishCastResult.Cast(cast)
        vm.castNow()
        scheduler.advanceUntilIdle()
        assertNull(vm.castError.value)
        assertEquals(RiteStep.PAY, vm.rite.value.step)
    }

    @Test
    fun stepsAreLoggedWithoutWishText() {
        api.wishCastResult = WishCastResult.Cast(cast)
        val vm = viewModel(3, 0, festival = Festival("cny2570", "ตรุษจีน"))
        vm.choose(WishCategory.LOVE)
        vm.tray.forEach(vm::place)
        repeat(3) { vm.light() }
        vm.plant()
        vm.submitWish("ความลับของฉัน", WishVow.OTHER, "สร้างศาลาลับ")
        vm.tossAndLand()
        vm.tossAndLand()
        assertEquals(
            listOf(
                "wish_start" to mapOf("category" to "love", "festival" to "cny2570"),
                "wish_step" to mapOf("step" to "offerings", "skipped" to "false"),
                "wish_step" to mapOf("step" to "incense", "skipped" to "false"),
                "wish_step" to mapOf("step" to "wish", "skipped" to "false"),
                "wish_pua" to mapOf("result" to "no", "toss" to "1"),
                "wish_pua" to mapOf("result" to "sak", "toss" to "2"),
                "wish_step" to mapOf("step" to "pua", "skipped" to "false"),
            ),
            logged,
        )
        assertTrue(logged.none { (_, p) -> p.values.any { "ลับ" in it } })
    }

    @Test
    fun skippingTheTrayAndASilentWishAreLogged() {
        val vm = viewModel()
        vm.choose(WishCategory.WORK)
        vm.skipOfferings()
        repeat(3) { vm.light() }
        vm.plant()
        vm.submitWish("  ", null, null)
        assertEquals("wish_step" to mapOf("step" to "offerings", "skipped" to "true"), logged[1])
        assertEquals("wish_step" to mapOf("step" to "wish", "skipped" to "true"), logged[3])
        assertEquals(Offering.entries.take(4), vm.tray)
    }

    // ---------- screen 8–9: cast, pay, read ----------

    private val status = MutableStateFlow(AccountStatus.UNKNOWN_FREE.copy(coins = 5))
    private val saved = linkedMapOf<Long, Reading>()
    private var purchases = 0
    private val coinPack = StoreProduct("coins10", "coins10", ProductKind.COINS, "10 coins", "฿29", null, null, null, 29_000_000)

    private fun hex(id: Int) = com.iching.ai.domain.model.Hexagram(
        id = id, nameCn = "乾", pinyin = "qián", nameTh = "เฉียน", pattern = "111111", keywords = emptyList(),
        judgment = "ตัวบท", image = "", description = "", lines = List(6) { "" },
    )

    private fun paying(vararg tosses: Int = intArrayOf(0), sound: Boolean = true) = WishViewModel(
        api,
        soundEnabled = flowOf(sound),
        festival = { null },
        log = { n, p -> logged += n to p },
        random = Scripted(*tosses),
        status = status,
        updateStatus = { it?.let { s -> status.value = s } },
        products = { listOf(coinPack) },
        purchase = {
            purchases++
            status.value = status.value.copy(coins = status.value.coins + 10)
            PurchaseResult.Success(status.value, 10)
        },
        save = { r ->
            val id = if (r.id == 0L) saved.size + 1L else r.id
            saved[id] = r.copy(id = id)
            id
        },
        now = { 1_000L },
        hexagram = { id -> hex(id) },
        load = { id -> saved[id] },
        saveStatus = { id, change ->
            saved[id]?.let { r -> r.copy(wish = change(r.wish!!)) }?.also { r ->
                saved[id] = r
                api.saveWishStatus(r.serverId!!, r.wish!!.status, r.wish!!.remindAtMillis, r.wish!!.tasksDone)
            }
        },
        remind = { reminded += it },
        notificationsAllowed = { permissionAsks++; allowNotifications },
    )

    private var permissionAsks = 0
    private var allowNotifications = true

    private val reminded = mutableListOf<Reading>()

    private fun WishViewModel.toPay() {
        api.wishCastResult = WishCastResult.Cast(this@WishViewModelTest.cast)
        toPua()
        tossAndLand()
        castNow()
        scheduler.advanceUntilIdle()
    }

    @Test
    fun theCastIsKeptInTheJournalBeforeItIsPaidFor() {
        val vm = paying()
        vm.toPay()
        val row = saved.values.single()
        assertEquals("w1", row.serverId)
        assertEquals("ขอให้ได้งานใหม่", row.question)
        assertEquals(WishStatus.CAST, row.wish!!.status)
        assertEquals(WishCategory.MONEY, row.wish!!.category)
        assertEquals(1, row.wish!!.puaTosses)
        assertEquals(cast.lines, row.lines)
    }

    @Test
    fun tossingTheSixLinesShowsThePayCard() {
        val vm = paying()
        vm.toPay()
        repeat(6) {
            vm.tossLine()
            scheduler.advanceUntilIdle()
        }
        assertTrue(vm.toss.value.done)
        assertEquals(cast.lines, vm.toss.value.tosses.map { it.line })
        vm.tossLine()
        scheduler.advanceUntilIdle()
        assertEquals(6, vm.toss.value.tosses.size)
    }

    @Test
    fun readStreamsAndMarksTheWishRead() {
        api.wishReadEvents = listOf(
            DivinationEvent.Created("w1"),
            DivinationEvent.Delta("[ทางของคำขอ] ก"),
            DivinationEvent.Done(status.value.copy(coins = 3), "ทางเปิด"),
        )
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(listOf("w1"), api.wishReads)
        assertEquals("[ทางของคำขอ] ก", vm.reading.value.text)
        assertTrue(vm.reading.value.done)
        assertEquals("ทางเปิด", vm.reading.value.shareSummary)
        assertEquals(3, status.value.coins)
        val row = saved.values.single()
        assertEquals("[ทางของคำขอ] ก", row.interpretation)
        assertEquals(WishStatus.READ, row.wish!!.status)
        assertEquals(1_000L, row.wish!!.readAtMillis)
        // The default month is set on the device as soon as the sage has spoken.
        assertEquals(com.iching.ai.domain.wish.wishRemindAt(1_000L, 1), reminded.single().wish!!.remindAtMillis)
        assertEquals("wish_read" to mapOf("charge" to "coins", "festival" to "none", "silent" to "false"), logged.last { it.first == "wish_read" })
    }

    @Test
    fun aSecondReadWhileStreamingDoesNothing() {
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"))
        val vm = paying()
        vm.toPay()
        vm.read()
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(1, api.wishReads.size)
    }

    @Test
    fun quotaLimitedTakesNothingAndAsksForCoins() {
        status.value = status.value.copy(coins = 1)
        api.wishReadEvents = listOf(DivinationEvent.Limited(LimitReason.QUOTA, null, status.value))
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(WishPayState.NeedCoins(1), vm.payState.value)
        assertTrue(!vm.reading.value.done)
        assertEquals(WishStatus.CAST, saved.values.single().wish!!.status)
    }

    @Test
    fun purchaseThenReadUsesSameCast() {
        status.value = status.value.copy(coins = 1)
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.toPay()
        assertEquals(WishPayState.NeedCoins(1), vm.payState.value)
        vm.buyCoins()
        scheduler.advanceUntilIdle()
        assertEquals(1, purchases)
        assertEquals(1, api.wishCasts.size)
        assertEquals(listOf("w1"), api.wishReads)
        assertTrue(vm.reading.value.done)
        assertTrue(logged.any { it.first == "wish_coins_purchase" })
    }

    @Test
    fun aFailedReadSaysSoAndCanBeTriedAgain() {
        api.wishReadEvents = listOf(DivinationEvent.Failed(FailureReason.MODEL_BUSY))
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(FailureReason.MODEL_BUSY, vm.reading.value.failure)
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        vm.read()
        scheduler.advanceUntilIdle()
        assertTrue(vm.reading.value.done)
        assertNull(vm.reading.value.failure)
    }

    @Test
    fun aReminderIsSavedOnTheServerAndInTheJournal() {
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        vm.setReminder(1)
        scheduler.advanceUntilIdle()
        val at = com.iching.ai.domain.wish.wishRemindAt(1_000L, 1)
        assertEquals(Triple("w1", WishStatus.READ, at as Long?), api.wishStatuses.last())
        assertEquals(at, saved.values.single().wish!!.remindAtMillis)
        assertEquals(at, reminded.last().wish!!.remindAtMillis)
        assertEquals("wish_reminder_set" to mapOf("months" to "1"), logged.last())
        vm.setReminder(null)
        scheduler.advanceUntilIdle()
        assertNull(saved.values.single().wish!!.remindAtMillis)
        assertNull(reminded.last().wish!!.remindAtMillis)
        assertNull(api.wishStatuses.last().third)
    }

    @Test
    fun thePayCardShowsTheStorePriceAndTheHexagram() {
        val vm = paying()
        vm.toPay()
        assertEquals("฿29", vm.coinPrice.value)
        assertEquals(hex(1), vm.castHexagram.value)
    }

    @Test
    fun aReportGoesOnceForTheWish() {
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        vm.report("wrong")
        scheduler.advanceUntilIdle()
        vm.report("wrong")
        scheduler.advanceUntilIdle()
        assertEquals(listOf("w1" to "wrong"), api.reports)
        assertTrue(vm.reading.value.reported)
    }

    @Test
    fun anUnpaidWishFromTheJournalOpensOnThePayCardWithItsCast() {
        val row = Reading(
            id = 7, question = "ขอให้หายป่วย", createdAtMillis = 5, lines = cast.lines, primaryId = 1, relatingId = null,
            interpretation = "", source = com.iching.ai.domain.model.InterpretationSource.SCRIPTURE, serverId = "w9",
            wish = com.iching.ai.domain.wish.WishInfo(WishCategory.HEALTH, WishVow.MERIT, null, 2, null, WishStatus.CAST, null, null, null, null),
        )
        saved[7] = row
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertEquals(RiteStep.PAY, vm.rite.value.step)
        assertEquals(WishCategory.HEALTH, vm.rite.value.category)
        assertEquals("ขอให้หายป่วย", vm.rite.value.wish)
        assertEquals("w9", vm.cast.value?.readingId)
        assertTrue(vm.toss.value.done)
        assertEquals(hex(1), vm.castHexagram.value)
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(listOf("w9"), api.wishReads)
        assertTrue(api.wishCasts.isEmpty())
        assertEquals(WishStatus.READ, saved[7]!!.wish!!.status)
    }

    @Test
    fun aReadWishFromTheJournalOpensOnItsReading() {
        saved[3] = Reading(
            id = 3, question = "", createdAtMillis = 5, lines = cast.lines, primaryId = 1, relatingId = null,
            interpretation = "คำอ่าน", source = com.iching.ai.domain.model.InterpretationSource.AI, serverId = "w3",
            wish = com.iching.ai.domain.wish.WishInfo(WishCategory.LOVE, null, null, 1, null, WishStatus.READ, 9, 4, null, null),
        )
        val vm = paying()
        vm.resume(3)
        scheduler.advanceUntilIdle()
        assertTrue(vm.reading.value.done)
        assertEquals("คำอ่าน", vm.reading.value.text)
    }

    @Test
    fun theLastStepsAreCountedToo() {
        val vm = paying()
        vm.toPay()
        val steps = logged.filter { it.first == "wish_step" }.map { it.second["step"] }
        assertEquals(listOf("offerings", "incense", "wish", "pua", "accepted", "cast"), steps)
    }

    private fun unpaidRow() = Reading(
        id = 7, question = "ขอให้หายป่วย", createdAtMillis = 5, lines = cast.lines, primaryId = 1, relatingId = null,
        interpretation = "", source = com.iching.ai.domain.model.InterpretationSource.SCRIPTURE, serverId = "w9",
        wish = com.iching.ai.domain.wish.WishInfo(WishCategory.HEALTH, WishVow.MERIT, null, 2, null, WishStatus.CAST, null, null, null, null),
    )

    @Test
    fun aReopenedWishAlreadyPaidForIsReadWithoutBuyingCoins() {
        // Paid, then the stream dropped: the server holds the charge, while the balance now shows too few coins.
        status.value = AccountStatus.UNKNOWN_FREE.copy(coins = 0)
        saved[7] = unpaidRow()
        api.wishReadEvents = listOf(DivinationEvent.Delta("คำอ่าน"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertEquals(listOf("w9"), api.wishReads)
        assertTrue(vm.reading.value.done)
        assertEquals(WishStatus.READ, saved[7]!!.wish!!.status)
    }

    /** Reopened before the account is heard from, the balance looks empty whatever it is: asking must never pay. */
    @Test
    fun aReopenedWishNeverPaysByItself() {
        status.value = AccountStatus.UNKNOWN_FREE
        saved[7] = unpaidRow()
        api.wishReadEvents = listOf(DivinationEvent.Limited(LimitReason.QUOTA, null, AccountStatus.UNKNOWN_FREE.copy(coins = 6)))
        val vm = paying()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertEquals(listOf("w9" to true), api.wishReads.zip(api.wishReadsPaidOnly))
        assertEquals(WishPayState.Coins(6), vm.payState.value)
        assertFalse(vm.reading.value.streaming || vm.reading.value.done)
        // The seeker taps to pay: now it is asked for in earnest.
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(listOf(true, false), api.wishReadsPaidOnly)
    }

    @Test
    fun aReopenedUnpaidWishWithTooFewCoinsStaysOnThePayCardQuietly() {
        status.value = AccountStatus.UNKNOWN_FREE.copy(coins = 1)
        saved[7] = unpaidRow()
        api.wishReadEvents = listOf(DivinationEvent.Limited(LimitReason.QUOTA, null, AccountStatus.UNKNOWN_FREE.copy(coins = 1)))
        val vm = paying()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertEquals(listOf("w9"), api.wishReads)
        val r = vm.reading.value
        assertFalse(r.streaming || r.done || r.text.isNotEmpty())
        assertNull(r.failure)
    }

    @Test
    fun aReopenedWishWithEnoughCoinsWaitsForTheSeekerToPay() {
        saved[7] = unpaidRow()
        val vm = paying()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertTrue(api.wishReads.isEmpty(), "never charged without a tap")
    }

    @Test
    fun theReminderAsksForNotificationsWhenTheSageHasSpoken() {
        allowNotifications = false
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        assertEquals(1, permissionAsks)
        assertTrue(vm.reading.value.reminderBlocked, "the seeker is told reminders cannot reach them")
        vm.setReminder(null)
        scheduler.advanceUntilIdle()
        assertFalse(vm.reading.value.reminderBlocked, "no reminder, nothing to warn about")
    }

    @Test
    fun allowedNotificationsShowTheUsualConfirmation() {
        api.wishReadEvents = listOf(DivinationEvent.Delta("ก"), DivinationEvent.Done(null, null))
        val vm = paying()
        vm.toPay()
        vm.read()
        scheduler.advanceUntilIdle()
        assertFalse(vm.reading.value.reminderBlocked)
    }

    @Test
    fun aSafetyReplyMakesTheNextSakShowAgain() {
        api.wishCastResult = WishCastResult.Safety("self_harm", "โทร 1323")
        val vm = viewModel(0, 0)
        vm.toPua()
        vm.tossAndLand()
        vm.receiveBlessing()
        vm.castNow()
        scheduler.advanceUntilIdle()
        vm.submitWish("ขอใหม่", null, null)
        vm.tossAndLand()
        assertEquals(RiteStep.PUA, vm.rite.value.page)
    }

    private val threeTasks =
        "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๑"

    /** A rite walked until the sage has finished [words]. */
    private fun read(words: String): WishViewModel {
        api.wishReadEvents = listOf(DivinationEvent.Delta(words), DivinationEvent.Done(null, null))
        return paying().also {
            it.toPay()
            it.read()
            scheduler.advanceUntilIdle()
        }
    }

    @Test
    fun tickingATaskIsKeptSentAndCountedWithoutItsWords() {
        val vm = read(threeTasks)
        vm.toggleTask(1)
        scheduler.advanceUntilIdle()
        assertEquals(setOf(1), vm.reading.value.tasksDone)
        assertEquals(setOf(1), saved.values.single().wish!!.tasksDone)
        assertEquals(setOf(1), api.wishTasks.last())
        assertEquals(setOf(1), reminded.last().wish!!.tasksDone)
        assertEquals("wish_task" to mapOf("done" to "true", "count" to "1", "total" to "3", "days" to "0"), logged.last())
        vm.toggleTask(1)
        scheduler.advanceUntilIdle()
        assertEquals(emptySet(), vm.reading.value.tasksDone)
        assertEquals("wish_task" to mapOf("done" to "false", "count" to "0", "total" to "3", "days" to "0"), logged.last())
    }

    @Test
    fun changingTheReminderKeepsTheTicks() {
        val vm = read(threeTasks)
        vm.toggleTask(0)
        vm.setReminder(3)
        scheduler.advanceUntilIdle()
        val wish = saved.values.single().wish!!
        assertEquals(setOf(0), wish.tasksDone)
        assertEquals(com.iching.ai.domain.wish.wishRemindAt(1_000L, 3), wish.remindAtMillis)
        assertEquals(setOf(0), api.wishTasks.last())
    }

    @Test
    fun aRestoredRiteGoesOnFromItsStep() {
        api.wishCastResult = WishCastResult.Cast(cast)
        val vm = paying(0)
        vm.restore(com.iching.ai.domain.wish.WishRite(RiteStep.PUA, WishCategory.MONEY, incenseLit = 3, wish = "ขอให้ได้งานใหม่"))
        vm.tossAndLand()
        vm.castNow()
        scheduler.advanceUntilIdle()
        assertEquals(RiteStep.PAY, vm.rite.value.step)
        assertEquals(1L, vm.journalId.value)
    }

    @Test
    fun restoringNeverOverwritesARiteUnderWay() {
        val vm = viewModel()
        vm.choose(WishCategory.LOVE)
        vm.restore(com.iching.ai.domain.wish.WishRite(RiteStep.PUA, WishCategory.MONEY))
        assertEquals(RiteStep.OFFERINGS, vm.rite.value.step)
        assertEquals(WishCategory.LOVE, vm.rite.value.category)
    }

    @Test
    fun aReadWishReopensWithItsReminderAndTicks() {
        val at = com.iching.ai.domain.wish.wishRemindAt(4L, 3)
        saved[7] = unpaidRow().let { it.copy(interpretation = threeTasks, wish = it.wish!!.copy(status = WishStatus.READ, readAtMillis = 4, remindAtMillis = at, tasksDone = setOf(1))) }
        val vm = paying()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertEquals(3, vm.reading.value.reminderMonths)
        assertEquals(setOf(1), vm.reading.value.tasksDone)
        assertFalse(vm.missing.value)
    }

    @Test
    fun aDeletedWishIsMissing() {
        val vm = paying()
        vm.resume(404)
        scheduler.advanceUntilIdle()
        assertTrue(vm.missing.value)
    }

    @Test
    fun aRiteStillOpenIsNotReadBackFromTheJournal() {
        val vm = read(threeTasks)
        vm.toggleTask(1)
        scheduler.advanceUntilIdle()
        val before = vm.reading.value
        vm.resume(1)
        scheduler.advanceUntilIdle()
        assertEquals(before, vm.reading.value)
    }

    // ---------- sounds ----------

    private fun WishViewModel.heard(): List<ZenSound> {
        val heard = mutableListOf<ZenSound>()
        CoroutineScope(UnconfinedTestDispatcher(scheduler)).launch { sounds.collect { heard += it } }
        scheduler.advanceUntilIdle()
        return heard
    }

    /** The whole rite, with one offering tapped twice and a laugh before the sak. */
    private fun WishViewModel.wholeRite() {
        api.wishCastResult = WishCastResult.Cast(this@WishViewModelTest.cast)
        api.wishReadEvents = listOf(DivinationEvent.Delta(threeTasks), DivinationEvent.Done(null, null))
        choose(WishCategory.MONEY)
        place(tray[0])
        place(tray[0])
        place(tray[1])
        skipOfferings()
        repeat(3) { light() }
        plant()
        submitWish("ขอให้ได้งานใหม่", null, null)
        repeat(2) {
            toss()
            touchdown()
            onLanded()
        }
        receiveBlessing()
        receiveBlessing()
        castNow()
        scheduler.advanceUntilIdle()
        tossLine()
        tossLine()
        scheduler.advanceUntilIdle()
        tossRemaining()
        read()
        scheduler.advanceUntilIdle()
    }

    @Test
    fun theRiteSoundsAtItsMoments() {
        val vm = paying(2, 0)
        val heard = vm.heard()
        vm.wholeRite()
        assertTrue(vm.reading.value.done)
        assertEquals(
            listOf(
                ZenSound.OFFERING_SET, ZenSound.OFFERING_SET, ZenSound.PUA_DROP, ZenSound.PUA_DROP,
                ZenSound.WIND_CHIME, ZenSound.COIN_TOSS, ZenSound.WIND_CHIME,
            ),
            heard,
        )
    }

    @Test
    fun theRiteIsSilentWhenSoundIsOff() {
        val vm = paying(2, 0, sound = false)
        val heard = vm.heard()
        vm.wholeRite()
        assertTrue(vm.reading.value.done)
        assertEquals(emptyList(), heard)
    }

    @Test
    fun openingAReadWishAgainIsSilent() {
        saved[7] = unpaidRow().let { it.copy(interpretation = threeTasks, wish = it.wish!!.copy(status = WishStatus.READ, readAtMillis = 4)) }
        val vm = paying()
        val heard = vm.heard()
        vm.resume(7)
        scheduler.advanceUntilIdle()
        assertTrue(vm.reading.value.done)
        assertEquals(emptyList(), heard)
    }

    @Test
    fun aSoundIsNotPlayedAgainForAScreenThatComesBack() {
        val vm = paying()
        vm.heard()
        vm.choose(WishCategory.MONEY)
        vm.place(vm.tray[0])
        assertEquals(emptyList(), vm.heard())
    }
}
