package com.iching.ai.feature.home

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.SideEdge
import com.iching.ai.ui.layout.SideStrip
import com.iching.ai.ui.layout.WindowLayout
import kotlin.test.Test
import kotlin.test.assertEquals

/** How large the sage stands on Home. */
class HomeLayoutTest {
    private fun window(mode: LayoutMode, width: Dp, height: Dp, strip: SideStrip? = null) =
        WindowLayout(mode, width, height, 0.dp, 0.dp, halfOpen = false, strip = strip)

    private val strip = SideStrip(SideEdge.RIGHT, 84.dp, 174.dp, onEveryPage = true)

    @Test
    fun aPhoneWithoutAStripNeverChanges() = assertEquals(172.dp, homeSageSize(window(LayoutMode.COMPACT, 466.dp, 678.dp)))

    @Test
    fun besideAStripAShortWindowMakesRoomForTheCards() =
        assertEquals(150.dp, homeSageSize(window(LayoutMode.COMPACT, 466.dp, 678.dp, strip)))

    @Test
    fun besideAStripATallWindowKeepsHim() = assertEquals(172.dp, homeSageSize(window(LayoutMode.COMPACT, 466.dp, 700.dp, strip)))

    @Test
    fun aPageToHimself() = assertEquals(296.dp, homeSageSize(window(LayoutMode.BOOK, 951.dp, 669.dp, strip)))
}
