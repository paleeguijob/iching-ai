package com.iching.ai.session

import com.iching.ai.data.api.ApiSession
import com.iching.ai.domain.model.Account
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.SignInProvider
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.domain.model.mergedWith
import com.iching.ai.domain.model.withReadingCompleted
import com.iching.ai.domain.repository.ApiException
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.JournalRepository
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.platform.NativeAuth
import com.iching.ai.platform.NativeBridges
import com.iching.ai.platform.NativeException
import com.iching.ai.platform.awaitNative
import com.iching.ai.platform.dailyTopicFor
import com.iching.ai.platform.otherTopic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Supplies Firebase credentials to the HTTP client, signing in anonymously on first use. */
class FirebaseApiSession(
    private val auth: NativeAuth,
    /** The wire code of the language in force, looked up per request. */
    private val languageCode: () -> String = { "th" },
) : ApiSession {
    private val signInLock = Mutex()

    suspend fun ensureSignedIn(): String = signInLock.withLock {
        auth.currentUserId() ?: try {
            awaitNative { auth.signInAnonymously(it) }
        } catch (e: NativeException) {
            throw ApiException(FailureReason.UNAUTHENTICATED, e.message ?: "Sign-in failed")
        }
    }

    override suspend fun idToken(forceRefresh: Boolean): String {
        ensureSignedIn()
        return try {
            awaitNative { auth.idToken(forceRefresh, it) }
        } catch (e: NativeException) {
            throw ApiException(FailureReason.UNAUTHENTICATED, e.message ?: "No ID token")
        }
    }

    // A missing App Check token is not fatal here: the server decides whether to enforce it.
    override suspend fun appCheckToken(): String? =
        runCatching { awaitNative { auth.appCheckToken(it) } }.getOrNull()

    override val deviceId: String get() = auth.deviceId()
    override val appVersion: String get() = auth.appVersion()
    override val language: String get() = languageCode()
}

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

@Serializable
private data class ProductJson(
    val packageId: String,
    val productId: String,
    val kind: String,
    val title: String = "",
    val price: String,
    val period: String? = null,
    val trial: String? = null,
    val trialDays: Int? = null,
    val priceMicros: Long? = null,
)

enum class DailyPushResult { ENABLED, DISABLED, PERMISSION_DENIED }

/**
 * App-wide account state: who is signed in, what they may do today, and the actions that change
 * it (ads, purchases, linking Apple/Google, deleting the account). Screens observe [status].
 */
/** How long after a reading finishes a return to Home still counts as coming back from it. */
const val READING_FRESH_MILLIS = 30 * 60 * 1000L

class AppSession(
    private val bridges: NativeBridges,
    private val apiSession: FirebaseApiSession,
    private val api: OracleApi,
    private val journal: JournalRepository,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) {
    private val _status = MutableStateFlow(AccountStatus.UNKNOWN_FREE)
    val status: StateFlow<AccountStatus> = _status.asStateFlow()

    private val _account = MutableStateFlow<Account?>(null)
    val account: StateFlow<Account?> = _account.asStateFlow()

    /** True once the server answered at least once this session. */
    private val _online = MutableStateFlow(false)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    private val json = Json { ignoreUnknownKeys = true }
    private var started = false

    /** The uid RevenueCat knows this customer by; purchases made before logIn would land elsewhere. */
    private var purchaserUid: String? = null

    /** ID token of an anonymous account signed out of by linking, until its contents have moved. */
    private var unmergedToken: String? = null

    val supportsApple: Boolean get() = bridges.auth.supportsApple()
    val supportsGoogle: Boolean get() = bridges.auth.supportsGoogle()
    val manageSubscriptionsUrl: String get() = bridges.purchases.manageSubscriptionsUrl()
    val storeUrls: List<String> get() = bridges.review.storeUrls()

    /** When the last reading finished; Home takes it on its next resume to decide whether to ask for a rating. */
    private var readingFinishedAt: Long? = null

    /**
     * A reading's interpretation finished: counts it, and lets Home consider asking for a rating. Called from the
     * middle of a reading's stream, so a failed settings write is only recorded: a rating counter must never stop a
     * reading from finishing.
     */
    suspend fun onReadingCompleted() {
        try {
            settings.update { it.withReadingCompleted() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            bridges.analytics.recordError("reading_count: ${e.message}")
        }
        readingFinishedAt = nowMillis()
    }

    /**
     * True once after each finished reading, and only within [READING_FRESH_MILLIS] of it: a seeker who went from the
     * reading to the Journal and only came Home much later is not asked out of the blue.
     */
    fun takeReadingFinished(): Boolean {
        val at = readingFinishedAt ?: return false
        readingFinishedAt = null
        return nowMillis() - at <= READING_FRESH_MILLIS
    }

    /** Asks the store's rating sheet; true when the store took the request. A failure is only recorded. */
    suspend fun requestReview(): Boolean = try {
        awaitNative(bridges.review::requestReview)
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        bridges.analytics.recordError("review_request: ${e.message}")
        false
    }

    suspend fun sendFeedback(message: String) =
        api.sendFeedback(message, bridges.auth.appVersion(), bridges.review.platform())

    fun start() {
        if (started) return
        started = true
        scope.launch {
            try {
                val uid = apiSession.ensureSignedIn()
                onSignedIn(uid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                bridges.analytics.recordError("session_start: ${e.message}")
            }
            bridges.ads.preload()
        }
        scope.launch { syncDailyPush() }
    }

    val appVersion: String get() = bridges.auth.appVersion()
    val dailyPushSupported: Boolean get() = bridges.notifications.isSupported()
    fun notificationsGranted(): Boolean = bridges.notifications.permissionGranted()
    fun openNotificationSettings() = bridges.notifications.openSystemSettings()

    suspend fun setDailyPush(enabled: Boolean): DailyPushResult {
        if (enabled && !bridges.notifications.permissionGranted()) {
            val answer = try {
                awaitNative { bridges.notifications.requestPermission(it) }
            } catch (e: NativeException) {
                "denied"
            }
            if (answer != "granted") return DailyPushResult.PERMISSION_DENIED
        }
        settings.update { it.copy(dailyPushEnabled = enabled, dailyPushSynced = false) }
        log("push_toggle", mapOf("enabled" to enabled.toString()))
        // Not awaited: an FCM topic change can wait a long time for connectivity.
        scope.launch { syncDailyPush() }
        return if (enabled) DailyPushResult.ENABLED else DailyPushResult.DISABLED
    }

    /** The language whose daily topic the device should hold; follows the language in force. */
    private var pushLanguage = AppLanguage.TH
    private val pushSyncLock = Mutex()

    /** The language in force when the app starts: what the topic was last synced to, so nothing is resubscribed. */
    fun initPushLanguage(lang: AppLanguage) {
        pushLanguage = lang
    }

    /** The language in force changed: move a seeker who has the daily push on over to that language's topic. */
    suspend fun onLanguageChanged(lang: AppLanguage) {
        if (lang == pushLanguage) return
        pushLanguage = lang
        if (settings.settings.firstOrNull()?.dailyPushEnabled != true) return
        settings.update { it.copy(dailyPushSynced = false) }
        syncDailyPush()
    }

    /**
     * Brings the FCM topic in line with the setting. One sync runs at a time, and it repeats until the
     * setting and language it applied are still the current ones. A failure (offline) is retried on the next launch.
     */
    private suspend fun syncDailyPush() {
        try {
            pushSyncLock.withLock {
                while (true) {
                    val current = settings.settings.firstOrNull() ?: return
                    if (current.dailyPushSynced || !dailyPushSupported) return
                    val enabled = current.dailyPushEnabled
                    val lang = pushLanguage
                    awaitNative { bridges.notifications.setDailySubscribed(enabled, dailyTopicFor(lang), otherTopic(lang), it) }
                    var done = false
                    settings.update {
                        done = it.dailyPushEnabled == enabled && pushLanguage == lang
                        if (done) it.copy(dailyPushSynced = true) else it
                    }
                    if (done) return
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            bridges.analytics.recordError("daily_push_sync: ${e.message}")
        }
    }

    private suspend fun onSignedIn(uid: String) {
        _account.value = currentAccount()
        bridges.analytics.setUserId(uid)
        try {
            identifyPurchaser(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // purchase() and restorePurchases() try again before touching the store.
            bridges.analytics.recordError("purchases_login: ${e.message}")
        }
        refreshStatus()
        // Free accounts get back their recent days (the server decides how many), Premium everything.
        syncJournal()
        syncStreak()
    }

    /** Keeps the streak and unlocked themes on the account, so a reinstall or a new device gets them back. */
    suspend fun syncStreak() {
        try {
            val local = settings.settings.firstOrNull()?.streak ?: return
            val account = api.syncStreak(local)
            // Merged again: the daily screen may have counted today while the call was out.
            settings.update { it.copy(streak = it.streak.mergedWith(account)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            bridges.analytics.recordError("streak_sync: ${e.message}")
        }
    }

    private suspend fun identifyPurchaser(uid: String) {
        if (purchaserUid == uid) return
        awaitNative { bridges.purchases.logIn(uid, it) }
        purchaserUid = uid
    }

    /** Sends the server what changed here while offline. */
    private suspend fun syncPending() {
        syncDeletions()
        syncOutcomes()
    }

    private suspend fun syncOutcomes() {
        for (reading in journal.unsyncedOutcomes()) {
            val serverId = reading.serverId ?: continue
            try {
                api.saveOutcome(serverId, reading.outcome, reading.outcomeNote)
                journal.outcomeSynced(serverId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e !is ApiException || e.reason != FailureReason.NOT_FOUND) return
                journal.outcomeSynced(serverId)
            }
        }
    }

    private suspend fun syncDeletions() {
        for (serverId in journal.pendingDeletions()) {
            try {
                api.deleteReading(serverId)
                journal.deletionSynced(serverId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return
            }
        }
    }

    private fun currentAccount(): Account? {
        val uid = bridges.auth.currentUserId() ?: return null
        val provider = when (bridges.auth.currentProvider()) {
            "apple.com" -> SignInProvider.APPLE
            "google.com" -> SignInProvider.GOOGLE
            else -> SignInProvider.ANONYMOUS
        }
        return Account(uid, provider, bridges.auth.currentEmail())
    }

    fun updateStatus(status: AccountStatus?) {
        if (status != null) {
            _status.value = status
            _online.value = true
            rememberEnglishEnabled(status.englishEnabled)
        }
    }

    /** Kept for the next launch, which starts offline: the language must not flip before a status arrives. */
    private fun rememberEnglishEnabled(enabled: Boolean) {
        scope.launch {
            try {
                settings.update { if (it.lastEnglishEnabled == enabled) it else it.copy(lastEnglishEnabled = enabled) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                bridges.analytics.recordError("english_enabled_save: ${e.message}")
            }
        }
    }

    suspend fun refreshStatus(): AccountStatus? = try {
        api.status().also(::updateStatus)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** Copies server readings that are missing on this device (e.g. after reinstalling or signing in on a new one). */
    suspend fun syncJournal(): Result<Int> = try {
        syncPending()
        Result.success(journal.mergeFromServer(api.readings()))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        bridges.analytics.recordError("journal_sync: ${e.message}")
        if (e is ApiException && e.reason == FailureReason.PREMIUM_REQUIRED) refreshStatus()
        Result.failure(e)
    }

    suspend fun watchAdForReading(): AdResult {
        if (_status.value.adsWatchableLeft <= 0) return AdResult.LimitReached
        return try {
            val outcome = awaitNative { bridges.ads.showRewarded(it) }
            if (outcome != "rewarded") return AdResult.NotCompleted
            val (granted, status) = api.claimAdReward()
            updateStatus(status)
            log("ad_rewarded", mapOf("granted" to granted.toString()))
            if (granted) AdResult.Granted(status) else AdResult.LimitReached
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AdResult.Error(e.message ?: "")
        } finally {
            bridges.ads.preload()
        }
    }

    suspend fun products(): List<StoreProduct> {
        val raw = awaitNative { bridges.purchases.offerings(it) }
        return json.decodeFromString(ListSerializer(ProductJson.serializer()), raw).mapNotNull { p ->
            val kind = when (p.kind) {
                "monthly" -> ProductKind.MONTHLY
                "yearly" -> ProductKind.YEARLY
                "coins" -> ProductKind.COINS
                else -> return@mapNotNull null
            }
            StoreProduct(p.packageId, p.productId, kind, p.title, p.price, p.period, p.trial, p.trialDays, p.priceMicros)
        }.sortedBy { it.kind.ordinal }
    }

    /** The balance on the server, or null when it cannot be told from the assumed starting status. */
    private suspend fun knownCoins(): Int? {
        if (!_online.value) refreshStatus()
        return if (_online.value) _status.value.coins else null
    }

    suspend fun purchase(product: StoreProduct): PurchaseResult = try {
        identifyPurchaser(apiSession.ensureSignedIn())
        val coinsBefore = knownCoins()
        when (awaitNative { bridges.purchases.purchase(product.packageId, it) }) {
            "purchased" -> confirmPurchase(product, coinsBefore)
            "pending" -> PurchaseResult.AwaitingPayment
            else -> PurchaseResult.Cancelled
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        PurchaseResult.Error(e.message ?: "")
    }

    /** The store has the money by now, so a failure here must not read as a failed payment. */
    private suspend fun confirmPurchase(product: StoreProduct, coinsBefore: Int?): PurchaseResult {
        val status = try {
            // The webhook updates the server too; syncing now makes the change instant.
            api.syncPurchases()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            bridges.analytics.recordError("purchase_sync: ${e.message}")
            return PurchaseResult.Pending
        }
        updateStatus(status)
        val coinsAdded = coinsBefore?.let { (status.coins - it).coerceAtLeast(0) } ?: 0
        val applied = if (product.kind == ProductKind.COINS) coinsAdded > 0 else status.premium
        if (!applied) {
            bridges.analytics.recordError("purchase_not_applied: ${product.productId}")
            return PurchaseResult.Pending
        }
        log("purchase_completed", mapOf("product" to product.productId))
        if (status.premium) syncJournal()
        return PurchaseResult.Success(status, coinsAdded)
    }

    suspend fun restorePurchases(): PurchaseResult = try {
        identifyPurchaser(apiSession.ensureSignedIn())
        val coinsBefore = knownCoins()
        mergeLeftBehind()
        awaitNative { bridges.purchases.restore(it) }
        val status = api.syncPurchases()
        updateStatus(status)
        if (status.premium) syncJournal()
        PurchaseResult.Success(status, coinsBefore?.let { (status.coins - it).coerceAtLeast(0) } ?: 0)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        PurchaseResult.Error(e.message ?: "")
    }

    /** Links Apple/Google so purchases and the journal follow the seeker to a new device. */
    suspend fun link(provider: SignInProvider): Result<LinkOutcome> = try {
        val before = bridges.auth.currentUserId()
        // Taken now: if this Google/Apple account already exists, the sheet signs out of this one.
        val fromToken = if (bridges.auth.currentProvider() == "anonymous") anonymousToken() else null
        val uid = when (provider) {
            SignInProvider.APPLE -> awaitNative { bridges.auth.linkApple(it) }
            SignInProvider.GOOGLE -> awaitNative { bridges.auth.linkGoogle(it) }
            SignInProvider.ANONYMOUS -> error("Nothing to link")
        }
        val carriedOver = if (before != null && uid != before) carryOver(uid, fromToken) else true
        onSignedIn(uid)
        log("account_linked", mapOf("provider" to provider.name.lowercase()))
        Result.success(LinkOutcome(currentAccount()!!, carriedOver))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private suspend fun anonymousToken(): String? = try {
        apiSession.idToken(forceRefresh = false)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        bridges.analytics.recordError("link_token: ${e.message}")
        null
    }

    /**
     * Signed into an existing account: brings along what was bought on the account just left.
     * The store purchase moves by restoring under the new customer; coins and readings live on our
     * server. Whatever fails is retried by the seeker's next restore.
     */
    private suspend fun carryOver(uid: String, fromToken: String?): Boolean {
        unmergedToken = fromToken
        val restored = attempt("link_restore") {
            identifyPurchaser(uid)
            awaitNative { bridges.purchases.restore(it) }
        }
        val merged = mergeLeftBehind()
        val synced = attempt("link_sync") { updateStatus(api.syncPurchases()) }
        return fromToken != null && restored && merged && synced
    }

    private suspend fun mergeLeftBehind(): Boolean {
        val token = unmergedToken ?: return true
        return attempt("account_merge") {
            updateStatus(api.mergeAccount(token))
            unmergedToken = null
        }
    }

    private suspend fun attempt(label: String, block: suspend () -> Unit): Boolean = try {
        block()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        bridges.analytics.recordError("$label: ${e.message}")
        false
    }

    /**
     * Leaves the Apple/Google account and starts a fresh anonymous session. The journal on this device
     * belongs to that account (the server keeps it), so it is cleared here and comes back on the next sign-in;
     * settings such as theme and language stay.
     */
    suspend fun signOut(): Result<Unit> = try {
        attempt("sign_out_purchases") { bridges.purchases.logOut() }
        purchaserUid = null
        unmergedToken = null
        bridges.auth.signOut()
        journal.clear()
        _account.value = null
        _status.value = AccountStatus.UNKNOWN_FREE
        _online.value = false
        log("signed_out")
        attempt("restart_after_sign_out") { onSignedIn(apiSession.ensureSignedIn()) }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    /** Deletes server data and the auth user, wipes this device, then starts a fresh anonymous session. */
    suspend fun deleteAccount(): Result<Unit> = try {
        val pushWasOn = settings.settings.firstOrNull()?.let { it.dailyPushEnabled || !it.dailyPushSynced } == true
        // Before the server deletes the user: Firebase revokes with the current user's token.
        if (bridges.auth.currentProvider() == "apple.com") awaitNative { bridges.auth.revokeAppleAccess(it) }
        api.deleteAccount()
        bridges.purchases.logOut()
        purchaserUid = null
        unmergedToken = null
        bridges.auth.signOut()
        journal.clear()
        settings.clear()
        if (pushWasOn) {
            settings.update { it.copy(dailyPushEnabled = false, dailyPushSynced = false) }
            scope.launch { syncDailyPush() }
        }
        _account.value = null
        _status.value = AccountStatus.UNKNOWN_FREE
        _online.value = false
        // The account is gone by now: being offline for the fresh session must not read as a failed delete.
        attempt("restart_after_delete") { onSignedIn(apiSession.ensureSignedIn()) }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun setUserProperty(name: String, value: String) = bridges.analytics.setUserProperty(name, value)

    fun log(event: String, params: Map<String, String> = emptyMap()) = bridges.analytics.logEvent(event, params)
}

/**
 * Keeps the daily push topic on the language in force. The first language seen is what the topic was last
 * synced to, so only a later change resubscribes.
 */
fun AppSession.followLanguage(scope: CoroutineScope, languages: kotlinx.coroutines.flow.Flow<AppLanguage>) {
    scope.launch {
        var first = true
        languages.collect {
            if (first) initPushLanguage(it) else onLanguageChanged(it)
            first = false
        }
    }
}
