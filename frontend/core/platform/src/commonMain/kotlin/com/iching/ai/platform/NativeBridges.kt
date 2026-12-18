package com.iching.ai.platform

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Native SDKs (Firebase, RevenueCat, AdMob) are called from platform code — Kotlin in
 * androidApp, Swift in iosApp — and handed to shared code through these interfaces.
 * Callbacks use a plain interface (not a Kotlin lambda) so Swift can implement them cleanly.
 *
 * Android: androidApp/src/main/kotlin/com/iching/ai/platform/
 * iOS:     iosApp/iosApp/Bridges/
 */
interface ResultCallback {
    /** Exactly one of [value] / [error] is non-null. */
    fun onResult(value: String?, error: String?)
}

interface NativeAuth {
    fun currentUserId(): String?

    /** "anonymous", "apple.com" or "google.com". */
    fun currentProvider(): String?
    fun currentEmail(): String?
    fun signInAnonymously(callback: ResultCallback)

    /** value = Firebase ID token. */
    fun idToken(forceRefresh: Boolean, callback: ResultCallback)

    /** value = App Check token (Play Integrity / App Attest). */
    fun appCheckToken(callback: ResultCallback)

    /** Shows the provider sheet and links it to the current anonymous user; if that Apple/Google
     *  account already has a user here, signs into it instead. value = resulting uid. */
    fun linkApple(callback: ResultCallback)
    fun linkGoogle(callback: ResultCallback)

    /** Asks Apple once more for consent, then revokes this app's Sign in with Apple tokens — required
     *  by the App Store when the account is deleted. value = "ok"; error "cancelled" if the sheet was closed.
     *  Platforms without Sign in with Apple answer "ok". */
    fun revokeAppleAccess(callback: ResultCallback)
    fun supportsApple(): Boolean
    fun supportsGoogle(): Boolean
    fun signOut()

    /** Stable per-install id (Android: ANDROID_ID, iOS: identifierForVendor). */
    fun deviceId(): String
    fun appVersion(): String
}

interface NativePurchases {
    /** Identifies the RevenueCat customer with the Firebase uid. value = "ok". */
    fun logIn(uid: String, callback: ResultCallback)

    /**
     * value = JSON array of
     * {"packageId","productId","kind":"monthly|yearly|coins","title","price","period","trial","trialDays","priceMicros"} (trial is Thai text; trialDays is the same trial as a number, or null;
     * priceMicros is the price as a number in millionths of its currency, for comparing plans)
     */
    fun offerings(callback: ResultCallback)

    /** value = "purchased", "cancelled" or "pending" (the store is still waiting for the payment). */
    fun purchase(packageId: String, callback: ResultCallback)

    /** value = "ok". */
    fun restore(callback: ResultCallback)
    fun manageSubscriptionsUrl(): String
    fun logOut()
}

interface NativeAds {
    /** Shows a rewarded ad. value = "rewarded" when the reward was earned, "dismissed" otherwise. */
    fun showRewarded(callback: ResultCallback)
    fun preload()
}

interface NativeAnalytics {
    fun logEvent(name: String, params: Map<String, String>)
    fun setUserId(uid: String?)
    fun setUserProperty(name: String, value: String)
    fun recordError(message: String)
}

interface NativeNotifications {
    /** False where push isn't set up yet (iOS until APNs is configured); the app then hides the feature. */
    fun isSupported(): Boolean
    fun permissionGranted(): Boolean

    /** value = "granted" or "denied". */
    fun requestPermission(callback: ResultCallback)

    /**
     * Subscribes to the FCM topic [topic] (the daily hexagram in the seeker's language) and always leaves
     * [otherTopic], or leaves both when [enabled] is false. value = "ok". Plain strings, so Swift sees them.
     */
    fun setDailySubscribed(enabled: Boolean, topic: String, otherTopic: String, callback: ResultCallback)
    fun openSystemSettings()

    /**
     * A local notification at [atMillis] for one wish, replacing any set before under the same [readingId]
     * ("wish-{readingId}"). Tapping it opens journal entry [journalId]. Nothing of the wish is in [title] or [body].
     */
    fun scheduleWishReminder(readingId: String, journalId: Long, atMillis: Long, title: String, body: String)
    fun cancelWishReminder(readingId: String)
}

interface NativeReview {
    /** Asks the store's own rating sheet; value = "ok". The store may decide not to show it, and never says. */
    fun requestReview(callback: ResultCallback)

    /**
     * Store page links for the rate-app row, best first (Android: the Play app, then the web page). Empty where there
     * is none yet (iOS until the App Store id exists), which hides the row.
     */
    fun storeUrls(): List<String>

    /** "android" or "ios", sent with feedback. */
    fun platform(): String
}

/** No store to ask; used where a platform has no review bridge (and in tests). */
object NoReview : NativeReview {
    override fun requestReview(callback: ResultCallback) = callback.onResult("ok", null)
    override fun storeUrls(): List<String> = emptyList()
    override fun platform() = "unknown"
}

class NativeBridges(
    val auth: NativeAuth,
    val purchases: NativePurchases,
    val ads: NativeAds,
    val analytics: NativeAnalytics,
    val notifications: NativeNotifications,
    val review: NativeReview = NoReview,
)

class NativeException(message: String) : Exception(message)

/** Bridges a callback-style native call into a suspend function. */
suspend fun awaitNative(block: (ResultCallback) -> Unit): String = suspendCancellableCoroutine { cont ->
    block(object : ResultCallback {
        override fun onResult(value: String?, error: String?) {
            if (!cont.isActive) return
            if (value != null) cont.resume(value) else cont.resumeWith(Result.failure(NativeException(error ?: "Unknown native error")))
        }
    })
}
