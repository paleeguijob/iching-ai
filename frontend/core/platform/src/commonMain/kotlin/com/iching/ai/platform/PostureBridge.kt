package com.iching.ai.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The fold and the side bar as iOS reports them: Swift writes here, the app's layout reads. Plain types only, so
 * Swift can call it; lengths are points in the window. Nothing is ever written before iOS 27.1 or on Android.
 */
object PostureBridge {
    /** [foldVertical] is null when the screen has no fold in this window. [barEdge] is "left", "right" or null. */
    data class Reading(
        val foldVertical: Boolean?,
        val foldStart: Double,
        val foldEnd: Double,
        val halfOpen: Boolean,
        val barEdge: String?,
        val barTop: Double,
    )

    private val _reading = MutableStateFlow<Reading?>(null)
    val reading: StateFlow<Reading?> = _reading.asStateFlow()

    fun update(foldVertical: Boolean, foldStart: Double, foldEnd: Double, halfOpen: Boolean, barEdge: String?, barTop: Double) {
        _reading.value = Reading(foldVertical, foldStart, foldEnd, halfOpen, barEdge, barTop)
    }

    fun updateWithoutFold(barEdge: String?, barTop: Double) {
        _reading.value = Reading(foldVertical = null, foldStart = 0.0, foldEnd = 0.0, halfOpen = false, barEdge = barEdge, barTop = barTop)
    }

    internal fun reset() {
        _reading.value = null
    }
}
