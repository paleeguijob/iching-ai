package com.iching.ai.feature.year

import com.iching.ai.domain.model.AppLanguage.TH
import com.iching.ai.ui.strings.zodiacYearLabel
import kotlin.test.Test
import kotlin.test.assertEquals

class CampaignYearLabelTest {
    @Test
    fun matchesTheThaiZodiacLabel() {
        for (y in listOf(2024, 2026, 2027, 2031)) assertEquals(zodiacYearLabel(y, TH), campaignYearLabel(y))
    }
}
