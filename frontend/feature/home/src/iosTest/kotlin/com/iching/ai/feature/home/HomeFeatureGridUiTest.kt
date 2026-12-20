package com.iching.ai.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.iching.ai.ui.theme.ZenTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Home's feature grid as a seeker meets it: which tiles show, how they are laid out, where the carousel sits, and
 * what a tap does. Runs on the iOS simulator; the year tile's server state is fed in directly.
 */
@OptIn(ExperimentalTestApi::class)
class HomeFeatureGridUiTest {
    private val opened = mutableListOf<String>()
    private val tapped = mutableListOf<String>()

    @Composable
    private fun Grid(siamsi: Boolean, year: YearTile?, carouselAfterRow: Int = 2, lang: AppLanguage = AppLanguage.TH) {
        CompositionLocalProvider(LocalStrings provides stringsFor(lang), LocalAppLanguage provides lang) {
            Box(Modifier.width(400.dp)) {
                FeatureGrid(
                    features = homeFeatures(
                        siamsiShown = siamsi,
                        yearTile = year,
                        onTapped = { tapped += it },
                        onOpenIChing = { opened += "iching" },
                        onOpenSiamSi = { opened += "siamsi" },
                        onOpenYear = { opened += "year" },
                    ),
                    tilesAlpha = 1f,
                    carouselAfterRow = carouselAfterRow,
                ) { Box(Modifier.fillMaxWidth().height(40.dp).testTag("carousel")) }
            }
        }
    }

    // Each tile is one button whose screen-reader text starts with its title.
    private fun tile(title: String) = "$title. "

    @Test
    fun yearTileShowsWithBuddhistYearAndOpensYearPage() = runComposeUiTest {
        setContent { Grid(siamsi = true, year = YearTile(2027)) }
        onNodeWithContentDescription(tile("ดวงปี ๒๕๗๐"), substring = true).assertIsDisplayed().performClick()
        assertEquals(listOf("year"), opened)
        assertEquals(listOf("year"), tapped)
    }

    @Test
    fun yearTileHiddenWhenNotOffered() = runComposeUiTest {
        setContent { Grid(siamsi = true, year = null) }
        onNodeWithContentDescription(tile("อี้จิง"), substring = true).assertIsDisplayed()
        assertTrue(onAllNodesWithDescription("ดวงปี").isEmpty(), "no year tile while the campaign is off and nothing is cast")
    }

    @Test
    fun yearTileWithoutCampaignYearShowsPlainTitle() = runComposeUiTest {
        setContent { Grid(siamsi = false, year = YearTile(null)) }
        onNodeWithContentDescription(tile("ดวงปี"), substring = true).assertIsDisplayed()
    }

    @Test
    fun englishYearTile() = runComposeUiTest {
        setContent { Grid(siamsi = false, year = YearTile(2027), lang = AppLanguage.EN) }
        onNodeWithContentDescription(tile("Year 2027"), substring = true).assertIsDisplayed()
    }

    @Test
    fun loneIChingKeepsFullWidthAndYearTileIsHalf() = runComposeUiTest {
        setContent { Grid(siamsi = false, year = YearTile(2027)) }
        val iching = onNodeWithContentDescription(tile("อี้จิง"), substring = true).getBoundsInRoot()
        val year = onNodeWithContentDescription(tile("ดวงปี ๒๕๗๐"), substring = true).getBoundsInRoot()
        assertTrue(year.top >= iching.bottom, "the year tile sits in its own row under I Ching")
        val ichingWidth = (iching.right - iching.left).value
        val yearWidth = (year.right - year.left).value
        assertTrue(ichingWidth > 300f, "I Ching alone spans the row, was $ichingWidth")
        assertTrue(yearWidth < ichingWidth * 0.6f, "the year tile keeps half the width, was $yearWidth of $ichingWidth")
    }

    @Test
    fun tappingMainTilesOpensThemAndIsLogged() = runComposeUiTest {
        setContent { Grid(siamsi = true, year = null) }
        onNodeWithContentDescription(tile("อี้จิง"), substring = true).performClick()
        onNodeWithContentDescription(tile("เซียมซี"), substring = true).performClick()
        assertEquals(listOf("iching", "siamsi"), opened)
        assertEquals(listOf("iching", "siamsi"), tapped)
    }

    @Test
    fun carouselSitsAfterTheServersRow() = runComposeUiTest {
        // Rows: [I Ching, Siam Si], [year]. After row 1 the carousel lies between them.
        setContent { Grid(siamsi = true, year = YearTile(2027), carouselAfterRow = 1) }
        val carousel = onNodeWithTag("carousel").getBoundsInRoot()
        val iching = onNodeWithContentDescription(tile("อี้จิง"), substring = true).getBoundsInRoot()
        val year = onNodeWithContentDescription(tile("ดวงปี ๒๕๗๐"), substring = true).getBoundsInRoot()
        assertTrue(carousel.top >= iching.bottom && carousel.bottom <= year.top, "row 1: between the main cards and the year tile")
    }

    @Test
    fun carouselAboveAllAtZero() = runComposeUiTest {
        setContent { Grid(siamsi = true, year = YearTile(2027), carouselAfterRow = 0) }
        val carousel = onNodeWithTag("carousel").getBoundsInRoot()
        val iching = onNodeWithContentDescription(tile("อี้จิง"), substring = true).getBoundsInRoot()
        assertTrue(carousel.bottom <= iching.top, "0: above every tile")
    }

    @Test
    fun carouselUnderAllPastTheLastRow() = runComposeUiTest {
        setContent { Grid(siamsi = true, year = YearTile(2027), carouselAfterRow = 9) }
        val carousel = onNodeWithTag("carousel").getBoundsInRoot()
        val year = onNodeWithContentDescription(tile("ดวงปี ๒๕๗๐"), substring = true).getBoundsInRoot()
        assertTrue(carousel.top >= year.bottom, "past the last row: under every tile")
    }

    /** The card hides its words behind one description, so they are measured on their own, as wide as half a 360 dp row. */
    @Test
    fun theMoonBlockTileShowsItsWholeNameAtLargeText() = runComposeUiTest {
        val pua = stringsFor(AppLanguage.TH).pua
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f)) {
                ZenTheme { Box(Modifier.width(154.dp)) { CompactCardWords(pua.title, pua.cardTagline) } }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(pua.title).performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val title = layouts.single()
        assertTrue(!title.hasVisualOverflow && !title.isLineEllipsized(title.lineCount - 1), "the name is cut off")
    }
}

@OptIn(ExperimentalTestApi::class)
private fun androidx.compose.ui.test.ComposeUiTest.onAllNodesWithDescription(text: String) =
    onAllNodes(androidx.compose.ui.test.hasContentDescription(text, substring = true)).fetchSemanticsNodes()
