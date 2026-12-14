package com.iching.ai

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.iching.ai.ui.layout.Fold
import com.iching.ai.ui.layout.Posture
import kotlinx.coroutines.flow.map

internal actual val stripInBook: Boolean = true

@Composable
internal actual fun rememberDevicePosture(): Posture {
    val activity = LocalActivity.current ?: return Posture()
    val density = LocalDensity.current
    val folds = remember(activity) {
        WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity)
            .map { info -> info.displayFeatures.filterIsInstance<FoldingFeature>().firstOrNull() }
    }
    val fold by folds.collectAsState(initial = null)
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
