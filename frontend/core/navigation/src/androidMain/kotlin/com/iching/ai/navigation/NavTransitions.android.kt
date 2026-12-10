package com.iching.ai.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import com.iching.ai.ui.theme.ZenMotion

// Navigation's Android default is a 700 ms crossfade, which leaves the old screen on show for most of it.
// A push instead, as ZenMotion describes, the same as every other change of page in the app.
actual val platformNavTransitions = NavTransitions(
    enter = { slideIntoContainer(SlideDirection.Start, ZenMotion.push()) },
    exit = { slideOutOfContainer(SlideDirection.Start, ZenMotion.push(), targetOffset = { it / ZenMotion.PARALLAX }) },
    popEnter = { slideIntoContainer(SlideDirection.End, ZenMotion.push(), initialOffset = { it / ZenMotion.PARALLAX }) },
    popExit = { slideOutOfContainer(SlideDirection.End, ZenMotion.push()) },
    predictivePopEnter = { slideIntoContainer(SlideDirection.End, ZenMotion.push(), initialOffset = { it / ZenMotion.PARALLAX }) },
    predictivePopExit = { slideOutOfContainer(SlideDirection.End, ZenMotion.push()) },
)
