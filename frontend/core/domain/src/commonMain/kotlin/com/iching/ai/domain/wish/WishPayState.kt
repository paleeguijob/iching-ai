package com.iching.ai.domain.wish

import com.iching.ai.domain.model.AccountStatus

/** How the sage's reading would be paid for right now (spec 5.3); the server decides for real when it is asked. */
sealed interface WishPayState {
    /** Premium with at least the reading's units left today. */
    data class PremiumDaily(val left: Int) : WishPayState
    /** Premium with one left today: that one and a coin. */
    data object PremiumMixed : WishPayState
    data class Coins(val have: Int) : WishPayState
    /** Not enough: the screen offers coins (and Premium); never an ad, a welcome or a free daily reading. */
    data class NeedCoins(val have: Int) : WishPayState
    data object AiOff : WishPayState
}

fun wishPayState(status: AccountStatus): WishPayState {
    val units = status.wish.unitsNeeded
    if (!status.aiEnabled) return WishPayState.AiOff
    val daily = if (status.premium) status.includedLeft else 0
    return when {
        daily >= units -> WishPayState.PremiumDaily(daily)
        daily > 0 && daily + status.coins >= units -> WishPayState.PremiumMixed
        daily == 0 && status.coins >= units -> WishPayState.Coins(status.coins)
        else -> WishPayState.NeedCoins(status.coins)
    }
}

/** The analytics name of a state. */
val WishPayState.wire: String
    get() = when (this) {
        is WishPayState.PremiumDaily -> "premium_daily"
        WishPayState.PremiumMixed -> "premium_mixed"
        is WishPayState.Coins -> "coins"
        is WishPayState.NeedCoins -> "need_coins"
        WishPayState.AiOff -> "ai_off"
    }
