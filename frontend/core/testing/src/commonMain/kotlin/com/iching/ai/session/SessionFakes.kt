package com.iching.ai.session

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StreakState
import com.iching.ai.domain.model.YearHexagram
import com.iching.ai.domain.model.mergedWith
import com.iching.ai.domain.repository.ApiException
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.JournalRepository
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.siamsi.SiamSiPick
import com.iching.ai.platform.NativeAds
import com.iching.ai.platform.NativeAnalytics
import com.iching.ai.platform.NativeAuth
import com.iching.ai.platform.NativeNotifications
import com.iching.ai.platform.NativePurchases
import com.iching.ai.platform.NativeReview
import com.iching.ai.platform.ResultCallback
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.update

class FakeAuth : NativeAuth {
    override fun currentUserId() = "uid1"
    override fun currentProvider() = "anonymous"
    override fun currentEmail(): String? = null
    override fun signInAnonymously(callback: ResultCallback) = callback.onResult("uid1", null)
    override fun idToken(forceRefresh: Boolean, callback: ResultCallback) = callback.onResult("token", null)
    override fun appCheckToken(callback: ResultCallback) = callback.onResult("ac", null)
    override fun linkApple(callback: ResultCallback) = callback.onResult(null, "unused")
    override fun revokeAppleAccess(callback: ResultCallback) = callback.onResult("ok", null)
    override fun linkGoogle(callback: ResultCallback) = callback.onResult(null, "unused")
    override fun supportsApple() = false
    override fun supportsGoogle() = false
    override fun signOut() = Unit
    override fun deviceId() = "device-123456"
    override fun appVersion() = "1.0"
}

class FakePurchases : NativePurchases {
    var logInWorks = true
    val logIns = mutableListOf<String>()
    var identifiedAs: String? = null
    /** The RevenueCat id each purchase was made under. */
    val purchasesUnder = mutableListOf<String?>()
    var restores = 0
    var logOuts = 0
    /** What the store answers: value or error. Null holds the answer back until [answerHeld]. */
    var purchaseAnswer: Pair<String?, String?>? = "purchased" to null
    var restoreError: String? = null
    private var held: ResultCallback? = null
    fun answerHeld() = held?.onResult("purchased", null)
    override fun logIn(uid: String, callback: ResultCallback) {
        logIns += uid
        if (logInWorks) {
            identifiedAs = uid
            callback.onResult("ok", null)
        } else {
            callback.onResult(null, "offline")
        }
    }
    /** The store's packages, as the native bridge reports them. */
    var offeringsJson = "[]"
    override fun offerings(callback: ResultCallback) = callback.onResult(offeringsJson, null)
    override fun purchase(packageId: String, callback: ResultCallback) {
        purchasesUnder += identifiedAs
        val answer = purchaseAnswer
        if (answer == null) held = callback else callback.onResult(answer.first, answer.second)
    }
    override fun restore(callback: ResultCallback) {
        purchasesUnder += identifiedAs
        restores++
        restoreError?.let { callback.onResult(null, it) } ?: callback.onResult("ok", null)
    }
    override fun manageSubscriptionsUrl() = ""
    override fun logOut() {
        logOuts++
        identifiedAs = null
    }
}

object NoAds : NativeAds {
    override fun showRewarded(callback: ResultCallback) = callback.onResult("dismissed", null)
    override fun preload() = Unit
}

/** A rewarded ad that ends with [answer] ("rewarded" when watched to the end); null fails to show. */
class FakeAds(var answer: String? = "rewarded") : NativeAds {
    override fun showRewarded(callback: ResultCallback) = answer?.let { callback.onResult(it, null) } ?: callback.onResult(null, "no fill")
    override fun preload() = Unit
}

class LoggedAnalytics : NativeAnalytics {
    val events = mutableListOf<Pair<String, Map<String, String>>>()
    val userProperties = mutableMapOf<String, String>()
    override fun logEvent(name: String, params: Map<String, String>) {
        events += name to params
    }
    override fun setUserId(uid: String?) = Unit
    override fun setUserProperty(name: String, value: String) {
        userProperties[name] = value
    }
    override fun recordError(message: String) = Unit
}

object NoAnalytics : NativeAnalytics {
    override fun logEvent(name: String, params: Map<String, String>) = Unit
    override fun setUserId(uid: String?) = Unit
    override fun setUserProperty(name: String, value: String) = Unit
    override fun recordError(message: String) = Unit
}

class FakeApi : OracleApi {
    var statusAfterSync = AccountStatus.UNKNOWN_FREE
    var syncFails = false
    var deleteFails = false
    val deleted = mutableListOf<String>()
    var serverReadings = emptyList<Reading>()
    /** GET /status; null answers as if the server cannot be reached. */
    var statusNow: AccountStatus? = AccountStatus.UNKNOWN_FREE
    var syncCalls = 0
    var deleteAccountFails = false
    var deleteAccountCalls = 0
    override fun divine(question: String, category: QuestionCategory?): Flow<DivinationEvent> = emptyFlow()
    override fun interpretAgain(readingId: String): Flow<DivinationEvent> = emptyFlow()
    override fun followUp(readingId: String, message: String): Flow<DivinationEvent> = emptyFlow()
    /** Events the next Siam Si interpretation streams, and the requests made. */
    var siamsiEvents: List<DivinationEvent> = emptyList()
    val siamsiCalls = mutableListOf<Pair<SiamSiPick, String?>>()
    override fun interpretSiamSi(pick: SiamSiPick, question: String, category: QuestionCategory?, readingId: String?): Flow<DivinationEvent> {
        siamsiCalls += pick to readingId
        return siamsiEvents.asFlow()
    }
    var yearHexagramNow: YearHexagram? = null
    var yearFailure: FailureReason? = null
    /** What POST /year-hexagram answers; falls back to [yearHexagramNow]. */
    var castYearResult: YearHexagram? = null
    var castYearFailure: FailureReason? = null
    var castYearCalls = 0
    var yearHexagramCalls = 0
    override suspend fun yearHexagram(): YearHexagram? {
        yearHexagramCalls++
        yearFailure?.let { throw ApiException(it, "failed") }
        return yearHexagramNow
    }
    override suspend fun castYearHexagram(): YearHexagram {
        castYearCalls++
        castYearFailure?.let { throw ApiException(it, "failed") }
        val result = castYearResult ?: yearHexagramNow ?: throw ApiException(FailureReason.CAMPAIGN_INACTIVE, "inactive")
        yearHexagramNow = result
        return result
    }
    override fun divineYear(question: String): Flow<DivinationEvent> = emptyFlow()
    /** How long GET /status takes to answer. */
    var statusDelayMillis = 0L
    override suspend fun status(): AccountStatus {
        if (statusDelayMillis > 0) delay(statusDelayMillis)
        return statusNow ?: throw ApiException(FailureReason.NETWORK, "offline")
    }
    /** What POST /ad-reward answers: granted, and the status after it. */
    var adGrant: Pair<Boolean, AccountStatus> = false to AccountStatus.UNKNOWN_FREE
    override suspend fun claimAdReward() = adGrant
    val reports = mutableListOf<Pair<String, String>>()
    override suspend fun report(readingId: String, reason: String, note: String) {
        reports += readingId to reason
    }
    /** Each sent message with its app version and platform. */
    val feedbackSent = mutableListOf<Triple<String, String, String>>()
    var feedbackFailure: FailureReason? = null
    override suspend fun sendFeedback(message: String, appVersion: String, platform: String) {
        feedbackFailure?.let { throw ApiException(it, "failed") }
        feedbackSent += Triple(message, appVersion, platform)
    }
    var saveOutcomeFailure: FailureReason? = null
    val outcomesSaved = mutableListOf<String>()
    override suspend fun saveOutcome(readingId: String, outcome: Outcome?, note: String?) {
        saveOutcomeFailure?.let { throw ApiException(it, "failed") }
        outcomesSaved += readingId
    }
    var serverStreak = StreakState()
    var streakFails = false
    val streaksSent = mutableListOf<StreakState>()
    override suspend fun syncStreak(streak: StreakState): StreakState {
        if (streakFails) throw ApiException(FailureReason.NETWORK, "offline")
        streaksSent += streak
        return serverStreak.mergedWith(streak).also { serverStreak = it }
    }
    /** What POST /wish/cast answers; null fails with [wishCastFailure] or NETWORK. */
    var wishCastResult: com.iching.ai.domain.wish.WishCastResult? = null
    var wishCastFailure: FailureReason? = null
    val wishCasts = mutableListOf<Pair<com.iching.ai.domain.wish.WishCategory, String>>()
    override suspend fun castWish(
        category: com.iching.ai.domain.wish.WishCategory,
        wish: String,
        vow: com.iching.ai.domain.wish.WishVow?,
        vowText: String?,
        puaTosses: Int,
    ): com.iching.ai.domain.wish.WishCastResult {
        wishCasts += category to wish
        wishCastFailure?.let { throw ApiException(it, "failed") }
        return wishCastResult ?: throw ApiException(FailureReason.NETWORK, "offline")
    }
    /** Events the next wish reading streams, and the readings asked for. */
    var wishReadEvents: List<DivinationEvent> = emptyList()
    val wishReads = mutableListOf<String>()
    val wishReadsPaidOnly = mutableListOf<Boolean>()
    override fun readWish(readingId: String, paidOnly: Boolean): Flow<DivinationEvent> {
        wishReads += readingId
        wishReadsPaidOnly += paidOnly
        return wishReadEvents.asFlow()
    }
    var wishStatusFailure: FailureReason? = null
    val wishStatuses = mutableListOf<Triple<String, com.iching.ai.domain.wish.WishStatus, Long?>>()
    /** The ticks sent with each of [wishStatuses]; null when none were. */
    val wishTasks = mutableListOf<Set<Int>?>()
    override suspend fun saveWishStatus(readingId: String, status: com.iching.ai.domain.wish.WishStatus, remindAtMillis: Long?, tasksDone: Set<Int>?) {
        wishStatusFailure?.let { throw ApiException(it, "failed") }
        wishStatuses += Triple(readingId, status, remindAtMillis)
        wishTasks += tasksDone
    }
    var readingsFailure: FailureReason? = null
    override suspend fun readings(): List<Reading> {
        readingsFailure?.let { throw ApiException(it, "failed") }
        return serverReadings
    }
    override suspend fun deleteReading(readingId: String) {
        if (deleteFails) throw ApiException(FailureReason.NETWORK, "offline")
        deleted += readingId
    }
    override suspend fun syncPurchases(): AccountStatus {
        syncCalls++
        if (syncFails) throw ApiException(FailureReason.NETWORK, "offline")
        return statusAfterSync
    }
    var mergeFails = false
    val merged = mutableListOf<String>()
    override suspend fun mergeAccount(fromIdToken: String): AccountStatus {
        if (mergeFails) throw ApiException(FailureReason.NETWORK, "offline")
        merged += fromIdToken
        return statusAfterSync
    }
    override suspend fun deleteAccount() {
        deleteAccountCalls++
        if (deleteAccountFails) throw ApiException(FailureReason.NETWORK, "offline")
    }
}

class FakeJournal : JournalRepository {
    val pending = mutableListOf<String>()
    var cleared = false
    override fun observeAll(): Flow<List<Reading>> = emptyFlow()
    override suspend fun get(id: Long): Reading? = null
    override suspend fun save(reading: Reading) = 0L
    override suspend fun delete(id: Long) = Unit
    override suspend fun markDeleted(serverId: String) {
        pending += serverId
    }
    override suspend fun pendingDeletions() = pending.toList()
    override suspend fun deletionSynced(serverId: String) {
        pending -= serverId
    }
    val unsynced = mutableListOf<Reading>()
    override suspend fun markOutcomeUnsynced(serverId: String) = Unit
    override suspend fun unsyncedOutcomes() = unsynced.toList()
    override suspend fun outcomeSynced(serverId: String) {
        unsynced.removeAll { it.serverId == serverId }
    }
    val merged = mutableListOf<Reading>()
    override suspend fun mergeFromServer(readings: List<Reading>): Int {
        merged += readings
        return readings.size
    }
    override suspend fun clear() {
        cleared = true
    }
}

object NoSettings : SettingsRepository {
    override val settings: Flow<AppSettings> = emptyFlow()
    override suspend fun update(transform: (AppSettings) -> AppSettings) = Unit
    override suspend fun clear() = Unit
}

object NoNotifications : NativeNotifications {
    override fun isSupported() = false
    override fun permissionGranted() = false
    override fun requestPermission(callback: ResultCallback) = callback.onResult("denied", null)
    override fun setDailySubscribed(enabled: Boolean, topic: String, otherTopic: String, callback: ResultCallback) = callback.onResult("ok", null)
    override fun openSystemSettings() = Unit
    override fun scheduleWishReminder(readingId: String, journalId: Long, atMillis: Long, title: String, body: String) = Unit
    override fun cancelWishReminder(readingId: String) = Unit
}

class CountingSettings(initial: AppSettings = AppSettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = state
    override suspend fun update(transform: (AppSettings) -> AppSettings) = state.update(transform)
    override suspend fun clear() {
        state.value = AppSettings()
    }
}

/** Records review requests; [error] makes the store's call fail. */
class FakeReview(var error: String? = null, private val urls: List<String> = listOf("market://app", "https://play/app")) : NativeReview {
    var requests = 0
    override fun requestReview(callback: ResultCallback) {
        requests++
        callback.onResult(if (error == null) "ok" else null, error)
    }
    override fun storeUrls(): List<String> = urls
    override fun platform() = "android"
}
