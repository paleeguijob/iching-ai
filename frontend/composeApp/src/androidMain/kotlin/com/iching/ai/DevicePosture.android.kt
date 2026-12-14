package com.iching.ai

import android.app.Activity
import android.os.SystemClock
import android.view.ViewTreeObserver
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.iching.ai.ui.layout.Fold
import com.iching.ai.ui.layout.Posture
import kotlinx.coroutines.flow.map

internal actual val stripInBook: Boolean = true

/** What the system has said about the fold: null inside for a screen without one. */
private class Reported(val fold: FoldingFeature?)

/**
 * The system tells where the fold is only a few frames after an unfolded phone's Activity could first draw, and
 * a window taller than it is wide would show one page in those frames, then jump to two. So a wide window waits
 * for it, briefly, with the previous picture still on screen. Ordinary phones never wait.
 */
@Composable
private fun HoldFirstFrame(activity: Activity, until: Boolean) {
    val known = rememberUpdatedState(until)
    val view = LocalView.current
    DisposableEffect(activity) {
        val giveUpAt = SystemClock.uptimeMillis() + FIRST_FRAME_WAIT_MILLIS
        val hold = object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                val ready = known.value || SystemClock.uptimeMillis() >= giveUpAt
                if (ready) view.viewTreeObserver.removeOnPreDrawListener(this)
                return ready
            }
        }
        if (!known.value && activity.resources.configuration.screenWidthDp >= 600) {
            view.viewTreeObserver.addOnPreDrawListener(hold)
        }
        onDispose { view.viewTreeObserver.removeOnPreDrawListener(hold) }
    }
}

private const val FIRST_FRAME_WAIT_MILLIS = 500L

@Composable
internal actual fun rememberDevicePosture(): Posture {
    val activity = LocalActivity.current ?: return Posture()
    val density = LocalDensity.current
    val folds = remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
            .map { info -> Reported(info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull()) }
    }
    val reported by folds.collectAsState(initial = null)
    HoldFirstFrame(activity, until = reported != null)
    val fold = reported?.fold
    return remember(fold, density) { Posture(fold = fold?.toFold(density)) }
}

/** The system gives the fold in pixels of this window. */
private fun FoldingFeature.toFold(density: Density): Fold = with(density) {
    val vertical = orientation == FoldingFeature.Orientation.VERTICAL
    Fold(
        vertical = vertical,
        start = (if (vertical) bounds.left else bounds.top).toDp(),
        end = (if (vertical) bounds.right else bounds.bottom).toDp(),
        halfOpen = state == FoldingFeature.State.HALF_OPENED,
    )
}
