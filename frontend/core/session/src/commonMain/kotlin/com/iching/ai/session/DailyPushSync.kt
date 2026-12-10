package com.iching.ai.session

import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.platform.NativeBridges
import com.iching.ai.platform.NativeException
import com.iching.ai.platform.awaitNative
import com.iching.ai.platform.dailyTopicFor
import com.iching.ai.platform.otherTopic
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** The daily push: asking for permission, and keeping the device's FCM topic on the setting and the language in force. */
internal class DailyPushSync(
    private val bridges: NativeBridges,
    private val settings: SettingsRepository,
    private val scope: CoroutineScope,
    private val log: (String, Map<String, String>) -> Unit,
) {
    suspend fun set(enabled: Boolean): DailyPushResult {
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
        scope.launch { sync() }
        return if (enabled) DailyPushResult.ENABLED else DailyPushResult.DISABLED
    }

    /** The language whose daily topic the device should hold; follows the language in force. */
    private var pushLanguage = AppLanguage.TH
    private val pushSyncLock = Mutex()

    /** The language in force when the app starts: what the topic was last synced to, so nothing is resubscribed. */
    fun initLanguage(lang: AppLanguage) {
        pushLanguage = lang
    }

    /** The language in force changed: move a seeker who has the daily push on over to that language's topic. */
    suspend fun onLanguageChanged(lang: AppLanguage) {
        if (lang == pushLanguage) return
        pushLanguage = lang
        if (settings.settings.firstOrNull()?.dailyPushEnabled != true) return
        settings.update { it.copy(dailyPushSynced = false) }
        sync()
    }

    /**
     * Brings the FCM topic in line with the setting. One sync runs at a time, and it repeats until the
     * setting and language it applied are still the current ones. A failure (offline) is retried on the next launch.
     */
    suspend fun sync() {
        try {
            pushSyncLock.withLock {
                while (true) {
                    val current = settings.settings.firstOrNull() ?: return
                    if (current.dailyPushSynced || !bridges.notifications.isSupported()) return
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
}
