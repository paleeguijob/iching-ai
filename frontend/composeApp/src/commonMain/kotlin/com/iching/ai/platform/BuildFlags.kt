package com.iching.ai.platform

import com.iching.ai.domain.model.AppSettings

/** Facts about the build, set once by each platform at launch before anything reads them. */
object BuildFlags {
    /** A debug build: Android's BuildConfig.DEBUG, iOS's debug binary. Unlocks the testing switches in Settings. */
    var isDebug: Boolean = false
}

/** The daily limits are lifted: only ever in a debug build, and only while its Settings switch is on. */
val AppSettings.quotaUnlimited: Boolean get() = BuildFlags.isDebug && debugUnlimitedQuota
