package com.iching.ai.feature.siamsi

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.siamsi.drawsLeft
import com.iching.ai.domain.siamsi.grant
import com.iching.ai.platform.NativeAds
import com.iching.ai.platform.NativeException
import com.iching.ai.platform.awaitNative
import com.iching.ai.platform.quotaUnlimited
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface DrawOutcome {
    data object Ready : DrawOutcome
    data object LimitReached : DrawOutcome
}

/** What came of the ad that opens a confirmed slip. */
enum class SlipAdOutcome {
    /** Watched to the end, or none was needed (Premium) or could be shown: the slip opens. */
    OPEN,

    /** Closed before the end: the slip stays shut until the seeker watches one through. */
    DISMISSED,
}

private const val PLACEMENT = "siamsi_slip"

/**
 * The Siam Si daily draws, counted on the device apart from the I Ching ad credits (it never calls claimAdReward).
 * Starting a draw is free; a free user pays with a rewarded ad once the pua has confirmed the stick, before the
 * slip opens. A started draw stays pending until its slip opens, so leaving midway never spends a second one.
 */
class SiamSiDrawGate(
    private val settings: SettingsRepository,
    private val ads: NativeAds,
    private val status: StateFlow<AccountStatus>,
    private val log: (String, Map<String, String>) -> Unit,
    private val today: () -> Long,
) {
    private val mutex = Mutex()

    /** Today as the quota counts it, in days since 1970-01-01. */
    fun currentDay(): Long = today()

    /** Counts a draw for today, or says today's are used up. A draw already pending is handed back as is. */
    suspend fun requestDraw(): DrawOutcome = mutex.withLock {
        val day = today()
        val current = settings.settings.first()
        val usage = current.siamsiUsage.on(day)
        if (usage.pendingDraw) return DrawOutcome.Ready
        val st = status.value
        if (!current.quotaUnlimited && drawsLeft(usage, day, st.siamsi.drawsPerDay) <= 0) {
            log("siamsi_limit_reached", mapOf("tier" to if (st.premium) "premium" else "free"))
            return DrawOutcome.LimitReached
        }
        settings.update { it.copy(siamsiUsage = it.siamsiUsage.grant(day)) }
        DrawOutcome.Ready
    }

    /** True when opening the slip asks for an ad first. */
    fun slipNeedsAd(): Boolean = !status.value.premium

    /** The ad before the slip opens; Premium skips it, and an ad that cannot load lets the slip open anyway. */
    suspend fun watchSlipAd(): SlipAdOutcome {
        if (!slipNeedsAd()) return SlipAdOutcome.OPEN
        log("siamsi_ad_start", mapOf("ad_placement" to PLACEMENT))
        return try {
            val rewarded = awaitNative { ads.showRewarded(it) } == "rewarded"
            log("siamsi_ad_result", mapOf("ad_placement" to PLACEMENT, "result" to if (rewarded) "rewarded" else "dismissed"))
            if (rewarded) SlipAdOutcome.OPEN else SlipAdOutcome.DISMISSED
        } catch (e: NativeException) {
            log("siamsi_ad_unavailable", mapOf("ad_placement" to PLACEMENT, "result" to "unavailable"))
            SlipAdOutcome.OPEN
        } finally {
            ads.preload()
        }
    }
}
