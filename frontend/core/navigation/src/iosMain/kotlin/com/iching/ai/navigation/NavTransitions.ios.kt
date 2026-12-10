package com.iching.ai.navigation

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.ui.defaultPopTransitionSpec
import androidx.navigation3.ui.defaultPredictivePopTransitionSpec
import androidx.navigation3.ui.defaultTransitionSpec

// The iOS Navigation 3 defaults already slide and follow the edge-swipe back gesture.
actual val platformNavTransitions = NavTransitions(
    transitionSpec = defaultTransitionSpec<NavKey>(),
    popTransitionSpec = defaultPopTransitionSpec<NavKey>(),
    predictivePopTransitionSpec = defaultPredictivePopTransitionSpec<NavKey>(),
)
