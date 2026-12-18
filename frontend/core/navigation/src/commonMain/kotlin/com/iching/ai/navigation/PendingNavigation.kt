package com.iching.ai.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A screen native code asked to open (tapping the daily or the campaign push). It stays pending until the navigation
 * graph exists, which is after a cold start and after the disclaimer has been accepted.
 */
object PendingNavigation {
    private val _daily = MutableStateFlow(false)
    val daily: StateFlow<Boolean> = _daily.asStateFlow()

    fun requestDaily() {
        _daily.value = true
    }

    fun consumeDaily() {
        _daily.value = false
    }

    private val _year = MutableStateFlow(false)
    val year: StateFlow<Boolean> = _year.asStateFlow()

    fun requestYear() {
        _year.value = true
    }

    fun consumeYear() {
        _year.value = false
    }

    /** A wish's reminder was tapped: its journal entry, by id on this device. */
    private val _wish = MutableStateFlow<Long?>(null)
    val wish: StateFlow<Long?> = _wish.asStateFlow()

    fun requestWish(journalId: Long) {
        _wish.value = journalId
    }

    fun consumeWish() {
        _wish.value = null
    }
}
