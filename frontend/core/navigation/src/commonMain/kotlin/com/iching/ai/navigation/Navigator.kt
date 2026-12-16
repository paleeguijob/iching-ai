package com.iching.ai.navigation

import androidx.compose.runtime.Stable
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * Handles navigation events against a multi-back-stack [NavigationState].
 */
@Stable
class Navigator(val state: NavigationState) {
    private val currentStack: NavBackStack<NavKey>
        get() = state.backStacks[state.topLevelRoute]
            ?: error("Back stack for ${state.topLevelRoute} does not exist")

    /** The visible route on top of the active tab's back stack. */
    val currentRoute: NavKey
        get() = currentStack.last()

    /** Navigates to [route]. Top-level routes switch tabs; others push onto the active tab's stack. */
    fun navigate(route: NavKey, singleTop: Boolean = false) {
        if (route in state.backStacks.keys) {
            state.topLevelRoute = route
            return
        }
        val stack = currentStack
        if (singleTop && stack.lastOrNull()?.let { it::class == route::class } == true) {
            if (stack.last() != route) stack[stack.lastIndex] = route
            return
        }
        stack.add(route)
    }

    /** Switches to a top-level tab, preserving each tab's back stack. */
    fun openTab(tab: NavKey) {
        require(tab in state.backStacks.keys) { "$tab is not a top-level route" }
        state.topLevelRoute = tab
    }

    /** Returns to the start (Home) tab at its root screen. */
    fun openHomeTab() {
        val homeStack = state.backStacks[state.startRoute]
        if (homeStack != null) {
            while (homeStack.size > 1) homeStack.removeLastOrNull()
        }
        state.topLevelRoute = state.startRoute
    }

    /**
     * Replaces the current top screen with [route] (used when e.g. [YearAskRoute] or
     * [JournalEntryRoute] hands off to a reading so back skips the intermediate page).
     */
    fun replaceTop(route: NavKey) {
        val stack = currentStack
        if (stack.size > 1) {
            stack[stack.lastIndex] = route
        } else {
            stack.add(route)
        }
    }

    /** Opens [route] from the current tab's list, in place of whatever was open from it. */
    fun openDetail(route: NavKey) {
        if (state.openDetail == route) return
        clearDetail()
        currentStack.add(route)
    }

    /** Closes the detail opened from the current tab's list, if that is what is in view. */
    fun clearDetail() {
        if (state.openDetail != null) currentStack.removeLastOrNull()
    }

    /**
     * System back / Up action: pops the active tab's stack, or returns to the start tab from another tab's root.
     * With [twoPanes] the list is in view beside its detail, so back leaves the tab and keeps the detail for later.
     */
    fun goBack(twoPanes: Boolean = false) {
        val stack = currentStack
        if (stack.size > 1 && !(twoPanes && state.openDetail != null)) {
            stack.removeLastOrNull()
        } else if (state.topLevelRoute != state.startRoute) {
            state.topLevelRoute = state.startRoute
        }
    }

    /**
     * Pops [expectedTop] only while it is still the top screen. A second tap on a back button that
     * lands during the exit transition becomes a no-op instead of popping the screen underneath.
     */
    fun pop(expectedTop: NavKey) {
        val stack = currentStack
        if (stack.size > 1 && stack.lastOrNull() == expectedTop) {
            stack.removeLastOrNull()
        }
    }

    /**
     * "Back to home" at the end of a reading: clears pushed pages above the current tab root,
     * trims Home back to its root, and switches to Home. Guarded against double taps on exit.
     */
    fun homeFrom(expectedTop: NavKey) {
        if (currentRoute != expectedTop) return
        val stack = currentStack
        while (stack.size > 1) stack.removeLastOrNull()
        val homeStack = state.backStacks[state.startRoute]
        if (homeStack != null) {
            while (homeStack.size > 1) homeStack.removeLastOrNull()
        }
        state.topLevelRoute = state.startRoute
    }
}
