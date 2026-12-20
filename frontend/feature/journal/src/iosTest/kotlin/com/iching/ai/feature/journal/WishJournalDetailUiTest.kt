package com.iching.ai.feature.journal

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.ZenTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DAY = 86_400_000L

/** A wish's page in the journal on a 360×800 dp phone with large text. */
@OptIn(ExperimentalTestApi::class)
class WishJournalDetailUiTest {
    private val strings = stringsFor(AppLanguage.TH)
    private val w = strings.wish
    private val hexagram = Hexagram(53, "漸", "", "เจี้ยน — ความค่อยเป็นค่อยไป", "001011", emptyList(), "", "", "", List(6) { "" })
    private val called = mutableListOf<String>()
    private var now by mutableStateOf(6 * DAY)
    private var snoozed by mutableStateOf(false)
    private var reading by mutableStateOf(
        Reading(
            id = 4, question = "", createdAtMillis = 0, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 53, relatingId = null,
            interpretation = "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๕๓",
            source = InterpretationSource.AI, serverId = "w4",
            wish = WishInfo(WishCategory.WORK, null, null, 1, null, WishStatus.READ, 30 * DAY, 0, null, null),
        ),
    )

    private fun wish(change: (WishInfo) -> WishInfo) {
        reading = reading.copy(wish = change(reading.wish!!))
    }

    private fun ComposeUiTest.show() = setContent {
        CompositionLocalProvider(
            LocalStrings provides strings,
            LocalAppLanguage provides AppLanguage.TH,
            LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f),
        ) {
            ZenTheme {
                Box(Modifier.requiredSize(360.dp, 800.dp)) {
                    WishJournalDetail(
                        JournalEntry(reading, hexagram, null), reading.wish!!, now, snoozed,
                        onTask = { called += "task:$it" }, onCameTrue = { called += "true" }, onNotYet = { called += "notYet" },
                        onWithdraw = {}, onOpenHexagram = {}, onWish = {},
                    )
                }
            }
        }
    }

    private fun ComposeUiTest.none(text: String) = onAllNodes(hasText(text, substring = true)).assertCountEquals(0)
    private fun ComposeUiTest.top(text: String) = onNodeWithText(text).getUnclippedBoundsInRoot().top

    @Test
    fun theWaitingDaysComeFirstWithTheTasksToTick() = runComposeUiTest {
        show()
        none(strings.reading.unspokenQuestion)
        onNodeWithText("วันที่ ๖ จาก ๓๐").assertIsDisplayed()
        onNodeWithText(w.tasksQuestion).assertIsDisplayed()
        none(w.tasksHint)
        onNodeWithText("คุย", substring = true).performClick()
        assertEquals(listOf("task:1"), called)
        assertTrue(top(w.tasksQuestion) < top(w.outcomeTitle))
    }

    @Test
    fun withoutAReminderOnlyTheDayIsTold() = runComposeUiTest {
        wish { it.copy(remindAtMillis = null) }
        show()
        onNodeWithText("วันที่ ๖").assertIsDisplayed()
    }

    @Test
    fun everyTaskStartedIsCheered() = runComposeUiTest {
        show()
        none(w.tasksAllDone(3))
        wish { it.copy(tasksDone = setOf(0, 1, 2)) }
        waitForIdle()
        onNodeWithText(w.tasksAllDone(3)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun theSagesWordsOpenOnThePageAndCloseAgain() = runComposeUiTest {
        show()
        none(w.sectionPath)
        onNodeWithText(w.readAgain).performScrollTo().performClick()
        onNodeWithText(w.sectionPath).assertExists()
        onNodeWithText(w.readAgain).performScrollTo().performClick()
        none(w.sectionPath)
    }

    @Test
    fun aReadingWithoutItsHeadingsIsShownInFull() = runComposeUiTest {
        reading = reading.copy(interpretation = "คำขอนี้มีทาง")
        show()
        onNodeWithText("คำขอนี้มีทาง").assertExists()
        onNodeWithText("วันที่ ๖ จาก ๓๐").assertExists()
        none(w.readAgain)
        none(w.tasksQuestion)
        onAllNodes(isToggleable()).assertCountEquals(0)
    }

    @Test
    fun onTheDayTheAnswerIsAskedFirstAndStaysPutAfterNotYet() = runComposeUiTest {
        now = 31 * DAY
        show()
        val before = top(w.outcomeTitle)
        assertTrue(before < top(w.tasksQuestion))
        onNodeWithText(w.notYet).performClick()
        wish { it.copy(remindAtMillis = 61 * DAY) }
        snoozed = true
        waitForIdle()
        assertEquals(before, top(w.outcomeTitle))
        onNodeWithText(w.notYetDone).assertIsDisplayed()
    }

    @Test
    fun aWishThatIsOverShowsItsTicksButTakesNone() = runComposeUiTest {
        wish { it.copy(status = WishStatus.THANKED, tasksDone = setOf(1)) }
        show()
        onNodeWithText(w.sectionPath).assertExists()
        onAllNodes(isToggleable()).assertCountEquals(3)
        onNodeWithText("คุย", substring = true).performScrollTo().performClick()
        assertTrue(called.isEmpty())
    }
}
