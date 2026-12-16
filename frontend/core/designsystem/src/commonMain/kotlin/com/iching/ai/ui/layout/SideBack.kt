package com.iching.ai.ui.layout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.iching.ai.ui.components.WarmCircleButton
import com.iching.ai.ui.theme.ZenMotion

/** A page's back or close button while the side strip shows it. */
class SideBack(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * The buttons of the pages on screen, oldest first. While one page slides over another both are here, and the
 * one that came last owns the strip: the new page on a push, the page returned to on the way back.
 */
@Stable
class SideBackState {
    private val buttons = mutableStateListOf<SideBack>()
    val current: SideBack? get() = buttons.lastOrNull()

    fun push(button: SideBack) {
        buttons.add(button)
    }

    fun remove(button: SideBack) {
        buttons.remove(button)
    }
}

/** Where a page's leading button goes when the strip is there; null keeps it on the page. */
val LocalSideBack = compositionLocalOf<SideBackState?> { null }

/**
 * A page's back or close button: drawn by [inPlace], or handed to the side strip where iOS puts one at the edge
 * of every page.
 */
@Composable
fun LeadingButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    inPlace: @Composable () -> Unit = { WarmCircleButton(icon, label, onClick) },
) {
    val side = LocalSideBack.current
    if (side == null || LocalWindowLayout.current.strip?.onEveryPage != true) {
        inPlace()
        return
    }
    val latest by rememberUpdatedState(onClick)
    DisposableEffect(side, icon, label) {
        val button = SideBack(icon, label) { latest() }
        side.push(button)
        onDispose { side.remove(button) }
    }
}

/** The button the strip shows right now; nothing on a tab's main page. */
@Composable
fun SideBackButton(state: SideBackState, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = state.current?.let { it.icon to it.label },
        transitionSpec = { fadeIn(ZenMotion.fadeIn()) togetherWith fadeOut(ZenMotion.fadeOut()) },
        label = "side back",
        modifier = modifier,
    ) { shown ->
        if (shown != null) WarmCircleButton(shown.first, shown.second, onClick = { state.current?.onClick?.invoke() })
    }
}
