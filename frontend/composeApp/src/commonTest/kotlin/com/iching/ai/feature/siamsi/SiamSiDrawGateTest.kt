package com.iching.ai.feature.siamsi

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.model.SiamSiStatus
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.siamsi.SiamSiUsage
import com.iching.ai.platform.NativeAds
import com.iching.ai.platform.ResultCallback
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class MemorySettings(initial: AppSettings = AppSettings()) : SettingsRepository {
    val flow = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = flow
    override suspend fun update(transform: (AppSettings) -> AppSettings) = flow.update(transform)
    override suspend fun clear() {
        flow.value = AppSettings()
    }
}

/** An ad that ends with [answer] ("rewarded" / "dismissed"); null fails to load. */
private class ScriptedAds(var answer: String? = "rewarded") : NativeAds {
    var shown = 0
    var preloads = 0
    override fun showRewarded(callback: ResultCallback) {
        shown++
        answer?.let { callback.onResult(it, null) } ?: callback.onResult(null, "no fill")
    }
    override fun preload() {
        preloads++
    }
}

class SiamSiDrawGateTest {
    private val today = 20_400L
    private val events = mutableListOf<Pair<String, Map<String, String>>>()

    private fun status(premium: Boolean) = AccountStatus.UNKNOWN_FREE.copy(
        premium = premium,
        adCreditsLeft = 0,
        siamsi = SiamSiStatus(enabled = true, drawsPerDay = if (premium) 10 else 1),
    )

    private fun gate(settings: MemorySettings, ads: NativeAds = ScriptedAds(), premium: Boolean = false) = SiamSiDrawGate(
        settings = settings,
        ads = ads,
        status = MutableStateFlow(status(premium)),
        log = { name, params -> events += name to params },
        today = { today },
    )

    private fun usage(settings: MemorySettings) = settings.flow.value.siamsiUsage

    @Test
    fun startingADrawCountsItAndKeepsItPending() = runTest {
        val settings = MemorySettings()
        val ads = ScriptedAds()
        assertEquals(DrawOutcome.Ready, gate(settings, ads).requestDraw())
        assertEquals(SiamSiUsage(today, used = 1, pendingDraw = true), usage(settings))
        // The ad comes later, before the slip opens, never when the draw starts.
        assertEquals(0, ads.shown)
        assertTrue(events.isEmpty())
    }

    @Test
    fun noDrawsLeftIsLimitReached() = runTest {
        val settings = MemorySettings(AppSettings(siamsiUsage = SiamSiUsage(today, used = 1)))
        assertEquals(DrawOutcome.LimitReached, gate(settings).requestDraw())
        assertEquals(1, usage(settings).used)
        assertEquals("siamsi_limit_reached" to mapOf("tier" to "free"), events.single())
    }

    @Test
    fun pendingDrawIsHandedBackWithoutSpendingAnother() = runTest {
        val settings = MemorySettings(AppSettings(siamsiUsage = SiamSiUsage(today, used = 1, pendingDraw = true)))
        assertEquals(DrawOutcome.Ready, gate(settings).requestDraw())
        assertEquals(SiamSiUsage(today, used = 1, pendingDraw = true), usage(settings))
    }

    @Test
    fun yesterdaysUseDoesNotCountToday() = runTest {
        val settings = MemorySettings(AppSettings(siamsiUsage = SiamSiUsage(today - 1, used = 1, pendingDraw = true)))
        assertEquals(DrawOutcome.Ready, gate(settings).requestDraw())
        assertEquals(SiamSiUsage(today, used = 1, pendingDraw = true), usage(settings))
    }

    @Test
    fun premiumGetsItsLargerDailyAllowance() = runTest {
        val settings = MemorySettings(AppSettings(siamsiUsage = SiamSiUsage(today, used = 9)))
        assertEquals(DrawOutcome.Ready, gate(settings, premium = true).requestDraw())
        assertEquals(10, usage(settings).used)
        settings.flow.update { it.copy(siamsiUsage = it.siamsiUsage.copy(pendingDraw = false)) }
        assertEquals(DrawOutcome.LimitReached, gate(settings, premium = true).requestDraw())
        assertEquals("premium", events.single().second["tier"])
    }

    @Test
    fun doubleTapCountsOneDraw() = runTest {
        val settings = MemorySettings()
        val gate = gate(settings)
        val first = async { gate.requestDraw() }
        val second = async { gate.requestDraw() }
        assertEquals(DrawOutcome.Ready, first.await())
        assertEquals(DrawOutcome.Ready, second.await())
        assertEquals(1, usage(settings).used)
    }

    @Test
    fun onlyFreeUsersWatchAnAdBeforeTheSlip() {
        assertTrue(gate(MemorySettings()).slipNeedsAd())
        assertFalse(gate(MemorySettings(), premium = true).slipNeedsAd())
    }

    @Test
    fun watchedAdOpensTheSlip() = runTest {
        val ads = ScriptedAds("rewarded")
        assertEquals(SlipAdOutcome.OPEN, gate(MemorySettings(), ads).watchSlipAd())
        assertEquals(1, ads.shown)
        assertEquals(1, ads.preloads)
        assertEquals(listOf("siamsi_ad_start", "siamsi_ad_result"), events.map { it.first })
        assertEquals("siamsi_slip", events.first().second["ad_placement"])
        assertEquals("rewarded", events.last().second["result"])
    }

    @Test
    fun dismissedAdKeepsTheSlipShut() = runTest {
        val ads = ScriptedAds("dismissed")
        assertEquals(SlipAdOutcome.DISMISSED, gate(MemorySettings(), ads).watchSlipAd())
        assertEquals("dismissed", events.last().second["result"])
        assertEquals(1, ads.preloads)
    }

    @Test
    fun adThatCannotLoadStillOpensTheSlip() = runTest {
        val ads = ScriptedAds(answer = null)
        assertEquals(SlipAdOutcome.OPEN, gate(MemorySettings(), ads).watchSlipAd())
        assertEquals("siamsi_ad_unavailable", events.last().first)
        assertEquals(1, ads.preloads)
    }

    @Test
    fun premiumOpensTheSlipWithoutAnAd() = runTest {
        val ads = ScriptedAds()
        assertEquals(SlipAdOutcome.OPEN, gate(MemorySettings(), ads, premium = true).watchSlipAd())
        assertEquals(0, ads.shown)
        assertTrue(events.isEmpty())
    }
}
