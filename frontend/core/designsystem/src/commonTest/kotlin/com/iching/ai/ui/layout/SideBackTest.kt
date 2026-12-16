package com.iching.ai.ui.layout

import com.iching.ai.ui.icons.AppIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Which page's back button the side strip shows while pages come and go. */
class SideBackTest {
    private val state = SideBackState()
    private val a = SideBack(AppIcons.ArrowBack, "a") {}
    private val b = SideBack(AppIcons.Close, "b") {}

    @Test
    fun newestPageOwnsTheButton() {
        state.push(a)
        state.push(b)
        assertEquals(b, state.current)
    }

    @Test
    fun leavingPageDoesNotTakeItWithIt() {
        state.push(a)
        state.push(b)
        state.remove(a)
        assertEquals(b, state.current)
        state.remove(b)
        assertNull(state.current)
    }

    @Test
    fun goingBackRestoresTheEarlierButton() {
        state.push(a)
        state.push(b)
        state.remove(b)
        assertEquals(a, state.current)
    }
}
