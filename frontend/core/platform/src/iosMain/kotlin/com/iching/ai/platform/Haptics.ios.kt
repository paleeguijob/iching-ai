package com.iching.ai.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIImpactFeedbackGenerator
import platform.UIKit.UIImpactFeedbackStyle

/** The Taptic Engine; it follows the system's own haptics setting. */
private class IosHaptics : Haptics {
    private val light = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleMedium).apply { prepare() }
    private val heavy = UIImpactFeedbackGenerator(style = UIImpactFeedbackStyle.UIImpactFeedbackStyleHeavy).apply { prepare() }

    override fun tick() {
        light.impactOccurred()
        light.prepare()
    }

    override fun thud() {
        heavy.impactOccurred()
        heavy.prepare()
    }
}

@Composable
actual fun rememberHaptics(): Haptics = remember { IosHaptics() }
