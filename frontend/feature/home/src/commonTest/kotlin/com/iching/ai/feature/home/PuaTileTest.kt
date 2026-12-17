package com.iching.ai.feature.home

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppLanguage
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PuaTileTest {
    private val on = AccountStatus.UNKNOWN_FREE.copy(puaEnabled = true)
    private val off = AccountStatus.UNKNOWN_FREE.copy(puaEnabled = false)

    @Test
    fun followsTheServerOnceItAnswers() {
        assertTrue(puaTileShown(on, online = true, lastEnabled = false, language = AppLanguage.TH))
        assertFalse(puaTileShown(off, online = true, lastEnabled = true, language = AppLanguage.TH))
    }

    @Test
    fun offlineUsesWhatTheServerSaidLastTime() {
        assertTrue(puaTileShown(off, online = false, lastEnabled = true, language = AppLanguage.TH))
        assertFalse(puaTileShown(on, online = false, lastEnabled = false, language = AppLanguage.TH))
    }

    @Test
    fun hiddenInEnglishUntilItsTextIsReviewed() {
        assertFalse(puaTileShown(on, online = true, lastEnabled = true, language = AppLanguage.EN))
    }
}
