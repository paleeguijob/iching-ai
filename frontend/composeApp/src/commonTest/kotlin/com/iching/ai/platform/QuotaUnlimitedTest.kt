package com.iching.ai.platform

import com.iching.ai.domain.model.AppSettings
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuotaUnlimitedTest {
    @AfterTest
    fun reset() {
        BuildFlags.isDebug = false
    }

    @Test
    fun theSwitchLiftsLimitsOnlyInADebugBuild() {
        val switchedOn = AppSettings(debugUnlimitedQuota = true)
        BuildFlags.isDebug = false
        assertFalse(switchedOn.quotaUnlimited, "a release build ignores a switch left on")
        BuildFlags.isDebug = true
        assertTrue(switchedOn.quotaUnlimited)
    }
}
