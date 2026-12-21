package com.iching.ai

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.iching.ai.platform.WishReminderWorker
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** A wish that is deleted takes its notification with it, as iOS already does. */
@RunWith(AndroidJUnit4::class)
class WishReminderCancelTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val key = "cancel-test"
    private val tag = WishReminderWorker.workName(key)

    @Before
    fun allowNotifications() =
        instrumentation.uiAutomation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)

    @After
    fun clear() = manager.cancel(tag, 0)

    private fun shown() = manager.activeNotifications.any { it.tag == tag }

    private fun waitUntilShown(expected: Boolean) {
        val end = System.currentTimeMillis() + 15_000
        while (shown() != expected && System.currentTimeMillis() < end) Thread.sleep(200)
        assertEquals(expected, shown())
    }

    @Test
    fun cancellingAReminderTakesItsNotificationAway() {
        WishReminderWorker.schedule(context, key, journalId = -1, atMillis = 0, title = "t", body = "b")
        waitUntilShown(true)
        WishReminderWorker.cancel(context, key)
        waitUntilShown(false)
    }
}
