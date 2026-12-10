package com.iching.ai.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.togetherWith
import com.iching.ai.ui.theme.ZenMotion

// Navigation's Android default is a fade, which leaves the old screen on show too long.
// A push instead, as ZenMotion describes, the same as every other change of page in the app.
actual val platformNavTransitions = NavTransitions(
    transitionSpec = {
        slideIntoContainer(SlideDirection.Start, ZenMotion.push()) togetherWith
            slideOutOfContainer(SlideDirection.Start, ZenMotion.push(), targetOffset = { it / ZenMotion.PARALLAX })
    },
    popTransitionSpec = {
        slideIntoContainer(SlideDirection.End, ZenMotion.push(), initialOffset = { it / ZenMotion.PARALLAX }) togetherWith
            slideOutOfContainer(SlideDirection.End, ZenMotion.push())
    },
    predictivePopTransitionSpec = {
        slideIntoContainer(SlideDirection.End, ZenMotion.push(), initialOffset = { it / ZenMotion.PARALLAX }) togetherWith
            slideOutOfContainer(SlideDirection.End, ZenMotion.push())
    },
)
