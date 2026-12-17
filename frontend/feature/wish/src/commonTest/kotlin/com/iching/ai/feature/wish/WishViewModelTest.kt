package com.iching.ai.feature.wish

import com.iching.ai.domain.model.LineType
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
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
}
