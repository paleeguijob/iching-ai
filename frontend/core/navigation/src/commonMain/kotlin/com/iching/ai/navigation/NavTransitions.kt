package com.iching.ai.navigation

import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigationevent.NavigationEvent

typealias NavScope = AnimatedContentTransitionScope<Scene<NavKey>>

/** Screen transitions for [androidx.navigation3.ui.NavDisplay], which differ per platform. */
class NavTransitions(
    val transitionSpec: NavScope.() -> ContentTransform,
    val popTransitionSpec: NavScope.() -> ContentTransform,
    val predictivePopTransitionSpec: NavScope.(@NavigationEvent.SwipeEdge Int) -> ContentTransform,
)

expect val platformNavTransitions: NavTransitions

/**
 * Keeps a screen in a texture while it slides. Two full screens of gradients and text otherwise
 * take a mid-range GPU more than twice the frame budget to redraw on every frame of the transition.
 */
@OptIn(ExperimentalAnimationApi::class)
fun Modifier.cachedWhileTransitioning(scope: AnimatedContentScope): Modifier = graphicsLayer {
    compositingStrategy = if (scope.transition.isRunning) CompositingStrategy.Offscreen else CompositingStrategy.Auto
}
