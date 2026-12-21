package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Festival
import com.iching.ai.domain.wish.RiteStep
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishRite
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.session.FakeApi
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.ZenTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Screens 1 to 4 and 11 on a 360×800 dp phone with large text, less 48 dp of system bars. */
@OptIn(ExperimentalTestApi::class)
class WishRiteUiTest {
    private val wish = stringsFor(AppLanguage.TH).wish
    private val cny = Festival("cny2570", "ตรุษจีน")

    /** The smoke and the flames never rest, so the clock is moved by hand. */
    private fun ComposeUiTest.show(fontScale: Float = 1.3f, page: @Composable () -> Unit) {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(
                LocalStrings provides stringsFor(AppLanguage.TH),
                LocalAppLanguage provides AppLanguage.TH,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = fontScale),
            ) {
                ZenTheme { Box(Modifier.requiredSize(360.dp, 752.dp)) { page() } }
            }
        }
        settle()
    }

    private fun ComposeUiTest.settle(millis: Long = 1_000) = mainClock.advanceTimeBy(millis)

    private fun ComposeUiTest.rite(rite: WishRite, festival: Festival? = null): WishViewModel {
        val viewModel = WishViewModel(FakeApi(), festival = { festival }, log = { _, _ -> })
        viewModel.restore(rite)
        show { WishScreen(viewModel, units = 2, festival = festival, onBack = {}, onPremium = {}, onKeep = {}) }
        return viewModel
    }

    private fun SemanticsNodeInteraction.box() = getUnclippedBoundsInRoot()

    @Test
    fun allSixFestivalOfferingsShowWithoutScrolling() = runComposeUiTest {
        val vm = rite(WishRite(RiteStep.OFFERINGS, WishCategory.WORK), cny)
        assertEquals(6, vm.tray.size)
        val foot = onNodeWithText(wish.skipOfferings).box().top
        vm.tray.forEach { o ->
            val box = onNodeWithContentDescription(wish.offeringState(o, placed = false)).box()
            assertTrue(box.top > 0.dp && box.bottom <= foot, "$o at $box, foot at $foot")
            assertTrue(box.width >= 48.dp && box.height >= 48.dp, "$o is $box")
        }
        // The table gives way only as far as the mockup lets it.
        assertTrue(onNodeWithContentDescription(wish.altarLabel).box().width >= 360.dp * 0.55f)
    }

    @Test
    fun theFourOrdinaryOfferingsStandInOneRow() = runComposeUiTest {
        val vm = rite(WishRite(RiteStep.OFFERINGS, WishCategory.WORK))
        assertEquals(4, vm.tray.size)
        val boxes = vm.tray.map { onNodeWithContentDescription(wish.offeringState(it, placed = false)).box() }
        assertEquals(1, boxes.map { it.top }.distinct().size, "$boxes")
        assertTrue(boxes.last().right <= 360.dp)
        onNodeWithContentDescription(wish.offeringState(vm.tray[3], placed = false)).performClick()
        settle()
        assertEquals(setOf(vm.tray[3]), vm.rite.value.placed)
    }

    @Test
    fun aSilentWishIsAlwaysInReach() = runComposeUiTest {
        val vm = rite(WishRite(RiteStep.WISH, WishCategory.WORK, incenseLit = 3))
        // Scrolling needs the clock to run by itself, which the smoke never lets settle.
        onNodeWithText(wish.vow(WishVow.OTHER)).performSemanticsAction(SemanticsActions.OnClick)
        settle()
        val silent = onNodeWithText("อธิษฐานในใจ ไม่ต้องพิมพ์")
        assertTrue(silent.box().bottom <= onNodeWithText(wish.offerWish).box().top)
        assertTrue(silent.box().bottom <= 752.dp && silent.box().height >= 20.dp)
        // The field and its note open below the fold, so the page brings them up.
        assertTrue(onNodeWithText("ถ้าเว้นว่าง จะถือว่าไม่ได้ให้คำมั่น").box().bottom <= silent.box().top)
        onNode(hasText(wish.vowOtherHint)).performTextInput("ถวายส้ม")
        settle()
        onAllNodes(hasText(wish.vowBlankNote)).assertCountEquals(0)
        silent.performClick()
        settle()
        assertEquals(RiteStep.PUA, vm.rite.value.step)
        assertEquals("", vm.rite.value.wish)
    }

    @Test
    fun theBlocksCardSaysWhatItMeansFirst() = runComposeUiTest {
        rite(WishRite(RiteStep.PUA, WishCategory.WORK, incenseLit = 3, wish = "ขอให้ได้งาน", tosses = listOf(PuaResult.LAUGH)))
        val tops = listOf("เทพยังไม่ตอบ", "ลองกล่าวคำขอให้ชัดขึ้น แล้วโยนใหม่ได้", "หงายทั้งคู่ เรียกว่า หัวเราะ")
            .map { onNode(hasText(it)).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
        onNodeWithText(wish.tossAgain).assertExists()
    }

    @Test
    fun theThanksIncenseStandsInTheBurnerAndLightsOneByOne() = runComposeUiTest {
        var row = Reading(
            id = 4, question = "ขอให้สอบติด", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YIN }, primaryId = 2, relatingId = null,
            interpretation = "คำอ่าน", source = InterpretationSource.AI, serverId = "w4",
            wish = WishInfo(WishCategory.STUDY, WishVow.ORANGES, null, 1, null, WishStatus.FULFILLED, null, 1, 2, null),
        )
        val viewModel = FulfilledViewModel(
            journalId = 4, load = { row }, log = { _, _ -> }, now = { 3 },
            saveStatus = { _, change -> row.copy(wish = change(row.wish!!)).also { row = it } },
        )
        show { FulfilledScreen(viewModel, onDone = {}) }
        fun lit() = (1..3).count { onAllNodes(hasContentDescription(wish.incenseStick(it, lit = true))).fetchSemanticsNodes().isNotEmpty() }
        // Planted before anything is lit.
        (1..3).forEach { onNodeWithContentDescription(wish.incenseStick(it, lit = false)).assertExists() }
        onAllNodes(hasText(wish.shareFulfilled)).assertCountEquals(0)
        onNodeWithText(wish.lightThanks).performClick()
        settle(200)
        assertEquals(1, lit())
        settle(600)
        assertEquals(2, lit())
        settle(600)
        assertEquals(3, lit())
        assertEquals(WishStatus.FULFILLED, row.wish!!.status)
        settle(1_000)
        assertEquals(WishStatus.THANKED, row.wish!!.status)
        onNodeWithText(wish.thanksDone).assertExists()
        onNodeWithText(wish.shareFulfilled).assertExists()
        onNodeWithText(wish.backToJournal).assertExists()
    }

    @Test
    fun theThanksPageOfADeletedWishCloses() = runComposeUiTest {
        var closed = 0
        val viewModel = FulfilledViewModel(journalId = 4, load = { null }, log = { _, _ -> }, now = { 3 }, saveStatus = { _, _ -> null })
        show { FulfilledScreen(viewModel, onDone = { closed++ }) }
        settle(200)
        assertEquals(1, closed)
    }
}
