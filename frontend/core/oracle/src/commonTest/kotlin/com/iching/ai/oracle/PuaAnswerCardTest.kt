package com.iching.ai.oracle

import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.ui.theme.paletteFor
import kotlin.math.max
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

class PuaAnswerCardTest {
    @Test
    fun smallTextIsReadableOnEveryEndingInEveryTheme() = AppTheme.entries.forEach { theme ->
        val palette = paletteFor(theme)
        PuaOutcome.entries.forEach { outcome ->
            val wash = puaWash(outcome, palette).compositeOver(palette.card).luminance()
            val text = palette.inkSoft.luminance()
            val ratio = (max(wash, text) + 0.05f) / (min(wash, text) + 0.05f)
            assertTrue(ratio >= 4.5f, "$theme $outcome is only $ratio:1")
        }
    }
}
