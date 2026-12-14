package com.iching.ai.ui.layout

import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Where dialogs and sheets may stand, so none lies across the fold. */
class DialogBoundsTest {
    private val turned = WindowLayout(LayoutMode.TALL, 669.dp, 951.dp, 475.5.dp, 475.5.dp, halfOpen = false, strip = null)

    @Test
    fun compactKeepsThePlatformDialog() =
        assertNull(dialogBounds(WindowLayout(LayoutMode.COMPACT, 466.dp, 678.dp, 0.dp, 0.dp, halfOpen = false, strip = null)))

    @Test
    fun bookUsesTheRightPage() = assertEquals(
        DpRect(466.dp, 0.dp, 932.dp, 704.dp),
        dialogBounds(WindowLayout(LayoutMode.BOOK, 932.dp, 704.dp, 466.dp, 466.dp, halfOpen = false, strip = null)),
    )

    @Test
    fun bookLeavesOutARightStrip() = assertEquals(
        DpRect(475.5.dp, 0.dp, 867.dp, 669.dp),
        dialogBounds(
            WindowLayout(
                LayoutMode.BOOK, 951.dp, 669.dp, 475.5.dp, 475.5.dp, halfOpen = false,
                strip = SideStrip(SideEdge.RIGHT, 84.dp, 124.dp, onEveryPage = true),
            ),
        ),
    )

    @Test
    fun tallIsCentredAndNarrow() = assertEquals(DpRect(54.5.dp, 0.dp, 614.5.dp, 951.dp), dialogBounds(turned))

    @Test
    fun halfOpenTallUsesTheLowerHalf() =
        assertEquals(DpRect(54.5.dp, 475.5.dp, 614.5.dp, 951.dp), dialogBounds(turned.copy(halfOpen = true)))
}
