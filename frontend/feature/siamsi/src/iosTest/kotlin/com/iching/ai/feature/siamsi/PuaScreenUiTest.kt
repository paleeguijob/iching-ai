package com.iching.ai.feature.siamsi

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.ZenTheme
import kotlinx.coroutines.flow.flowOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The moon-block page in every state a rite can be in, on a small phone (360×640 dp, of which the status and navigation
 * bars leave 592) with large text.
 */
@OptIn(ExperimentalTestApi::class)
class PuaScreenUiTest {
    private val called = mutableListOf<String>()
    private var ui by mutableStateOf(PuaUi())
    private var question by mutableStateOf("")

    /** The blocks bob for as long as they wait, so the clock is moved by hand. */
    private fun ComposeUiTest.show() {
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(
                LocalStrings provides stringsFor(AppLanguage.TH),
                LocalAppLanguage provides AppLanguage.TH,
                LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f),
            ) {
                ZenTheme {
                    Box(Modifier.requiredSize(360.dp, 592.dp)) {
                        PuaPage(
                            ui = ui,
                            question = question,
                            onQuestion = { question = it },
                            onMode = { called += "mode:$it" },
                            onTopic = { called += "topic:$it" },
                            onToss = { called += "toss" },
                            onLanded = {},
                            onTouchdown = {},
                            onReword = {
                                called += "reword"
                                ui = PuaUi(PuaRite(mode = ui.rite.mode), ui.topic)
                            },
                            onNewQuestion = { called += "new" },
                            onAskIChing = { called += "iching" },
                            onShare = { called += "share" },
                            onBack = {},
                        )
                    }
                }
            }
        }
        settle()
    }

    private fun ComposeUiTest.settle() = mainClock.advanceTimeBy(600)

    private fun landed(last: PuaResult, saks: Int, mode: PuaMode) = PuaUi(PuaRite.of(last, saks, mode), landed = true, startedAt = 1)

    private fun ComposeUiTest.bounds(tag: String) = onNodeWithTag(tag).getUnclippedBoundsInRoot()

    @Test
    fun theBlocksAreWholeBeforeTheTossOnASmallPhone() = runComposeUiTest {
        show()
        PuaMode.entries.forEach { mode ->
            ui = PuaUi(PuaRite(mode = mode))
            settle()
            val blocks = bounds("pua_blocks")
            assertTrue(blocks.bottom <= bounds("pua_primary").top, "$mode: blocks end at ${blocks.bottom}, the button starts at ${bounds("pua_primary").top}")
            assertTrue(blocks.height > 40.dp, "$mode: blocks are ${blocks.height} high")
        }
    }

    @Test
    fun everyAnswerIsReadWithoutScrollingOnASmallPhone() = runComposeUiTest {
        question = "ก".repeat(300)
        show()
        val endings = listOf(
            landed(PuaResult.SAK, 1, PuaMode.QUICK), landed(PuaResult.NO, 0, PuaMode.QUICK), landed(PuaResult.LAUGH, 0, PuaMode.QUICK),
            landed(PuaResult.SAK, 3, PuaMode.BIG), landed(PuaResult.NO, 2, PuaMode.BIG), landed(PuaResult.LAUGH, 2, PuaMode.BIG),
        )
        endings.forEach {
            ui = it
            settle()
            val name = "${it.rite.mode} ${it.rite.outcome}"
            val answer = bounds("pua_answer")
            assertTrue(answer.bottom <= bounds("pua_primary").top, "$name: the answer ends at ${answer.bottom}, the button starts at ${bounds("pua_primary").top}")
            // Nothing was scrolled away to make room for it.
            onNodeWithText(stringsFor(AppLanguage.TH).pua.modeName(it.rite.mode)).assertIsDisplayed()
        }
    }

    @Test
    fun aLaughOffersTheSameQuestionAgain() = runComposeUiTest {
        question = "ย้ายงานดีไหม"
        ui = landed(PuaResult.LAUGH, 0, PuaMode.QUICK)
        show()
        assertTrue(onAllNodesWithText("แชร์ผล").fetchSemanticsNodes().isEmpty(), "a laugh has no answer to share")
        onNodeWithText("ปรับคำถามแล้วโยนใหม่").performClick()
        settle()
        assertEquals(listOf("reword"), called)
        // Back on the question, words kept, ready to type.
        onNode(hasSetTextAction()).assertIsFocused()
        onNodeWithText("ย้ายงานดีไหม").assertIsDisplayed()
    }

    @Test
    fun aLaughAtASilentPrayerAsksForASteadierHeart() = runComposeUiTest {
        ui = landed(PuaResult.LAUGH, 0, PuaMode.QUICK)
        show()
        onNodeWithText("ใจอาจยังไม่นิ่ง", substring = true).assertExists()
        onNodeWithText("ตั้งจิตแล้วโยนใหม่").assertExists()
    }

    @Test
    fun theChosenWayIsAnnounced() = runComposeUiTest {
        show()
        onNodeWithText("ถามเร็ว").assertIsSelected()
        onNodeWithText("เรื่องใหญ่").performClick()
        assertEquals(listOf("mode:BIG"), called)
    }

    @Test
    fun aBigRiteUnderWayOffersOnlyTheNextToss() = runComposeUiTest {
        ui = landed(PuaResult.SAK, 1, PuaMode.BIG)
        show()
        onNodeWithText("อีก ๒ ครั้ง เทพจึงตอบรับ").assertExists()
        assertTrue(onAllNodesWithText("ถามเรื่องอื่น").fetchSemanticsNodes().isEmpty())
        onNodeWithText("โยนครั้งที่ ๒").performClick()
        assertEquals(listOf("toss"), called)
    }

    @Test
    fun aTossInTheAirTellsNothing() = runComposeUiTest {
        ui = PuaUi(PuaRite.of(PuaResult.SAK, 1, PuaMode.QUICK), landed = false, startedAt = 1)
        show()
        onNodeWithText("กำลังโยน…").assertIsNotEnabled()
        assertTrue(onAllNodesWithText("ใช่").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun theBlocksAreDescribedForThisPageAndOnlyOnceTheyLand() = runComposeUiTest {
        // A first sak of a big matter: nothing is confirmed yet, and there is no slip here to confirm.
        ui = PuaUi(PuaRite.of(PuaResult.SAK, 1, PuaMode.BIG), landed = false, startedAt = 1)
        show()
        onNodeWithTag("pua_blocks").assertContentDescriptionEquals("กำลังโยน…")
        ui = ui.copy(landed = true)
        settle()
        onNodeWithTag("pua_blocks").assertContentDescriptionEquals("ศักดิ์ · หงายหนึ่ง คว่ำหนึ่ง")
    }

    @Test
    fun theWayAndTopicComeBackWithTheQuestionAfterTheSystemClosesTheApp() = runComposeUiTest {
        fun model() = PuaViewModel(save = { 1L }, log = { _, _ -> }, soundEnabled = flowOf(false))
        val before = model()
        var viewModel by mutableStateOf(before)
        var registry by mutableStateOf(SaveableStateRegistry(null) { true })
        var open by mutableStateOf(true)
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalStrings provides stringsFor(AppLanguage.TH), LocalAppLanguage provides AppLanguage.TH) {
                if (open) {
                    CompositionLocalProvider(LocalSaveableStateRegistry provides registry) {
                        ZenTheme { PuaScreen(viewModel, onBack = {}, onAskIChing = { _, _ -> }) }
                    }
                }
            }
        }
        settle()
        before.onMode(PuaMode.BIG)
        before.onTopic(QuestionCategory.LOVE)
        settle()
        val saved = registry.performSave()
        // The process is gone: a new view model, knowing only what the page was opened with.
        open = false
        settle()
        val after = model()
        viewModel = after
        registry = SaveableStateRegistry(saved) { true }
        open = true
        settle()
        assertEquals(PuaMode.BIG, after.state.value.rite.mode)
        assertEquals(QuestionCategory.LOVE, after.state.value.topic)
    }
}
