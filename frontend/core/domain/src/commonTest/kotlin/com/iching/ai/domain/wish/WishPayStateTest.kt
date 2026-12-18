package com.iching.ai.domain.wish

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.wish.WishPayState.AiOff
import com.iching.ai.domain.wish.WishPayState.Coins
import com.iching.ai.domain.wish.WishPayState.NeedCoins
import com.iching.ai.domain.wish.WishPayState.PremiumDaily
import com.iching.ai.domain.wish.WishPayState.PremiumMixed
import kotlin.test.Test
import kotlin.test.assertEquals

class WishPayStateTest {
    private fun premium(included: Int, coins: Int) = AccountStatus.UNKNOWN_FREE.copy(premium = true, includedLeft = included, coins = coins)
    private fun free(coins: Int, ads: Int = 0, aiEnabled: Boolean = true) =
        AccountStatus.UNKNOWN_FREE.copy(coins = coins, adCreditsLeft = ads, adsWatchableLeft = ads, includedLeft = 1, aiEnabled = aiEnabled)

    @Test fun premiumWithTwoLeftUsesDaily() = assertEquals(PremiumDaily(3), wishPayState(premium(included = 3, coins = 0)))
    @Test fun premiumWithExactlyTwoLeft() = assertEquals(PremiumDaily(2), wishPayState(premium(included = 2, coins = 5)))
    @Test fun premiumWithOneLeftAndCoinMixes() = assertEquals(PremiumMixed, wishPayState(premium(included = 1, coins = 1)))
    @Test fun premiumWithOneLeftNoCoinNeedsCoins() = assertEquals(NeedCoins(0), wishPayState(premium(included = 1, coins = 0)))
    @Test fun premiumWithNoneLeftPaysTwoCoins() = assertEquals(Coins(4), wishPayState(premium(included = 0, coins = 4)))
    @Test fun premiumWithNoneLeftAndOneCoin() = assertEquals(NeedCoins(1), wishPayState(premium(included = 0, coins = 1)))
    @Test fun freeWithTwoCoins() = assertEquals(Coins(2), wishPayState(free(coins = 2, ads = 3)))
    @Test fun freeWithOneCoinIgnoresAdsAndTheFreeDaily() = assertEquals(NeedCoins(1), wishPayState(free(coins = 1, ads = 3)))
    @Test fun aiOff() = assertEquals(AiOff, wishPayState(free(coins = 9, aiEnabled = false)))
}
