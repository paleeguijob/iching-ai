package com.iching.ai.ui.layout

import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WindowLayoutTest {
    private fun layout(
        width: Double, height: Double, fold: Fold? = null, barEdge: SideEdge? = null, barTop: Double = 0.0,
        safeLeft: Double = 0.0, safeRight: Double = 0.0, stripInBook: Boolean = false,
    ) = windowLayout(width.dp, height.dp, Posture(fold, barEdge, barTop.dp), safeLeft.dp, safeRight.dp, stripInBook)

    private fun vertical(at: Double, to: Double = at, halfOpen: Boolean = false) = Fold(vertical = true, at.dp, to.dp, halfOpen)
    private fun horizontal(at: Double, halfOpen: Boolean = false) = Fold(vertical = false, at.dp, at.dp, halfOpen)

    @Test
    fun duoClosed() = assertEquals(LayoutMode.COMPACT, layout(466.0, 678.0).mode)

    @Test
    fun duoOpen() = assertEquals(LayoutMode.BOOK, layout(951.0, 669.0, vertical(475.5)).mode)

    @Test
    fun duoOpenWithoutFoldInfo() {
        val l = layout(951.0, 669.0)
        assertEquals(LayoutMode.BOOK, l.mode)
        assertEquals(475.5.dp, l.seamStart)
        assertEquals(475.5.dp, l.seamEnd)
    }

    @Test
    fun duoTurned() {
        val l = layout(669.0, 951.0, horizontal(475.5))
        assertEquals(LayoutMode.TALL, l.mode)
        assertEquals(475.5.dp, l.seamStart)
    }

    @Test
    fun foldCoverAndFoldOpen() {
        assertEquals(LayoutMode.COMPACT, layout(475.0, 751.0).mode)
        assertEquals(LayoutMode.BOOK, layout(932.0, 704.0, vertical(466.0)).mode)
    }

    @Test
    fun anOpenScreenTallerThanWideIsStillABookAroundItsFold() =
        assertEquals(LayoutMode.BOOK, layout(859.0, 954.0, vertical(429.5)).mode)

    @Test
    fun turnedSoTheFoldLiesFlatIsTall() = assertEquals(LayoutMode.TALL, layout(954.0, 859.0, horizontal(429.5)).mode)

    @Test
    fun halfOfASplitScreen() = assertEquals(LayoutMode.COMPACT, layout(475.0, 669.0).mode)

    @Test
    fun theWidthsWhereTheModeChanges() {
        assertEquals(
            listOf(LayoutMode.COMPACT, LayoutMode.TALL, LayoutMode.TALL, LayoutMode.BOOK),
            listOf(599.0, 600.0, 719.0, 720.0).map { layout(it, 600.0).mode },
        )
    }

    @Test
    fun wideHingeEndsEachPageAtItsOwnEdge() {
        val l = layout(940.0, 700.0, vertical(460.0, 480.0))
        assertEquals(460.dp, l.seamStart)
        assertEquals(480.dp, l.seamEnd)
    }

    /** Two apps side by side: the fold is another app's, or runs along this window's edge. */
    @Test
    fun foldOutsideOrOnTheWindowEdgeIsIgnored() {
        for (at in listOf(0.0, 800.0, 900.0, -20.0)) {
            val l = layout(800.0, 600.0, vertical(at))
            assertEquals(LayoutMode.BOOK, l.mode, "fold at $at")
            assertEquals(400.dp, l.seamStart, "fold at $at")
            assertEquals(400.dp, l.seamEnd, "fold at $at")
        }
    }

    /** An uneven split: a page too narrow to read is no page, so the window is halved instead. */
    @Test
    fun foldNearTheEdgeDoesNotLeaveASliverOfAPage() {
        val l = layout(800.0, 600.0, vertical(120.0))
        assertEquals(400.dp, l.seamStart)
    }

    @Test
    fun halfOpenChangesNothingButTheFlag() {
        val flat = layout(951.0, 669.0, vertical(475.5))
        val half = layout(951.0, 669.0, vertical(475.5, halfOpen = true))
        assertEquals(flat, half.copy(halfOpen = false))
        assertEquals(true, half.halfOpen)
    }

    @Test
    fun barEdgeGivesAStripInEveryMode() {
        assertEquals(
            SideStrip(SideEdge.RIGHT, 84.dp, 174.dp, onEveryPage = true),
            layout(466.0, 678.0, barEdge = SideEdge.RIGHT, barTop = 174.0, safeRight = 84.0).strip,
        )
        assertEquals(124.dp, layout(951.0, 669.0, vertical(475.5), SideEdge.RIGHT, 124.0, safeRight = 84.0).strip?.top)
    }

    @Test
    fun stripGrowsToTheSafeArea() =
        assertEquals(96.dp, layout(466.0, 678.0, barEdge = SideEdge.RIGHT, safeRight = 96.0).strip?.width)

    @Test
    fun androidBookGetsALeftStripOnTabPages() {
        assertEquals(SideStrip(SideEdge.LEFT, 84.dp, 0.dp, onEveryPage = false), layout(932.0, 704.0, vertical(466.0), stripInBook = true).strip)
        assertNull(layout(475.0, 751.0, stripInBook = true).strip)
        assertNull(layout(704.0, 932.0, horizontal(466.0), stripInBook = true).strip)
    }
}
