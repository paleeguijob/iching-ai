package com.iching.ai

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.platform.PostureBridge
import com.iching.ai.ui.layout.Fold
import com.iching.ai.ui.layout.Posture
import com.iching.ai.ui.layout.SideEdge

internal actual val stripInBook: Boolean = false

@Composable
internal actual fun rememberDevicePosture(): Posture {
    val reading by PostureBridge.reading.collectAsStateWithLifecycle()
    return remember(reading) { reading?.toPosture() ?: Posture() }
}

private fun PostureBridge.Reading.toPosture() = Posture(
    fold = foldVertical?.let { Fold(it, foldStart.dp, foldEnd.dp, halfOpen) },
    barEdge = when (barEdge) {
        "left" -> SideEdge.LEFT
        "right" -> SideEdge.RIGHT
        else -> null
    },
    barTop = barTop.dp,
)
