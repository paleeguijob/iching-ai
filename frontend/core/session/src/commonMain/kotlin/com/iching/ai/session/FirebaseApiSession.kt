package com.iching.ai.session

import com.iching.ai.data.api.ApiSession
import com.iching.ai.domain.repository.ApiException
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.platform.NativeAuth
import com.iching.ai.platform.NativeException
import com.iching.ai.platform.awaitNative
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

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
