package com.iching.ai

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether the first screen has everything it needs to draw whole. The platform keeps its launch logo up until
 * then (Android holds the first frame), so the seeker never watches Home fill in piece by piece.
 */
object StartupGate {
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    fun markReady() {
        _ready.value = true
    }
}
