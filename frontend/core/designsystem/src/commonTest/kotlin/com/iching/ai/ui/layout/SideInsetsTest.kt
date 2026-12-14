package com.iching.ai.ui.layout

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** How far a page's content keeps from the window's left and right edges. */
class SideInsetsTest {
    private fun layout(strip: SideStrip?) = WindowLayout(LayoutMode.BOOK, 951.dp, 669.dp, 475.5.dp, 475.5.dp, halfOpen = false, strip = strip)
    private val ios = SideStrip(SideEdge.RIGHT, 84.dp, 124.dp, onEveryPage = true)
    private val android = SideStrip(SideEdge.LEFT, 84.dp, 0.dp, onEveryPage = false)

    @Test
    fun withoutAStripOnlyTheSafeAreaCounts() =
        assertEquals(0.dp to 12.dp, sideInsets(layout(null), onTabPage = true, safeLeft = 0.dp, safeRight = 12.dp))

    @Test
    fun theSystemsStripAlreadyCoversItsSafeArea() =
        assertEquals(0.dp to 84.dp, sideInsets(layout(ios), onTabPage = false, safeLeft = 0.dp, safeRight = 84.dp))

    @Test
    fun ourOwnStripStandsBesideTheSafeArea() =
        assertEquals(96.dp to 0.dp, sideInsets(layout(android), onTabPage = true, safeLeft = 12.dp, safeRight = 0.dp))

    @Test
    fun aPushedPageOnAndroidHasNoStrip() =
        assertEquals(0.dp to 0.dp, sideInsets(layout(android), onTabPage = false, safeLeft = 0.dp, safeRight = 0.dp))
}
