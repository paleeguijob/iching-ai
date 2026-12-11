package com.iching.ai.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreMotion.CMMotionManager
import platform.Foundation.NSOperationQueue
import kotlin.math.sqrt

/**
 * Reads the accelerometer through CoreMotion, already in g (gravity included, as on Android). The simulator has
 * no accelerometer, so there the cylinder only shakes when tapped.
 */
@OptIn(ExperimentalForeignApi::class)
private class IosShakeDetector : ShakeDetector {
    private val manager = CMMotionManager()

    override fun start(onSample: (magnitudeG: Float) -> Unit) {
        stop()
        if (!manager.accelerometerAvailable) return
        manager.accelerometerUpdateInterval = 1.0 / 50.0
        manager.startAccelerometerUpdatesToQueue(NSOperationQueue.mainQueue) { data, _ ->
            data?.acceleration?.useContents { onSample(sqrt(x * x + y * y + z * z).toFloat()) }
        }
    }

    override fun stop() {
        if (manager.accelerometerActive) manager.stopAccelerometerUpdates()
    }
}

@Composable
actual fun rememberShakeDetector(): ShakeDetector {
    val detector = remember { IosShakeDetector() }
    DisposableEffect(detector) { onDispose { detector.stop() } }
    return detector
}
