package com.iching.ai.platform

import androidx.compose.runtime.Composable

/** Short vibrations: a light [tick] for each rattle while shaking, a firm [thud] when something lands. */
interface Haptics {
    fun tick()
    fun thud()
}

/** Remembers the platform's vibrator for the current composition. Devices without one do nothing. */
@Composable
expect fun rememberHaptics(): Haptics
