package com.iching.ai.session

import com.iching.ai.domain.model.Account
import com.iching.ai.domain.model.AccountStatus

sealed interface PurchaseResult {
    /** [coinsAdded] is how far the balance rose, as far as the balance beforehand was known. */
    data class Success(val status: AccountStatus, val coinsAdded: Int = 0) : PurchaseResult
    data object Cancelled : PurchaseResult

    /** The store took the payment but the server has not confirmed it yet; restoring picks it up. */
    data object Pending : PurchaseResult

    /** The store is still waiting for the money (e.g. a slower payment method); nothing to do but wait. */
    data object AwaitingPayment : PurchaseResult
    data class Error(val message: String) : PurchaseResult
}

/** How connecting an account went; [carriedOver] is false when something bought here still has to follow. */
data class LinkOutcome(val account: Account, val carriedOver: Boolean)

sealed interface AdResult {
    data class Granted(val status: AccountStatus) : AdResult
    data object NotCompleted : AdResult
    data object LimitReached : AdResult
    data class Error(val message: String) : AdResult
}

enum class DailyPushResult { ENABLED, DISABLED, PERMISSION_DENIED }
