package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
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
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.ZenTheme
import kotlin.test.Test
import kotlin.test.assertEquals

private const val READING =
    "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๕๓"

/** Screens 5 to 7 on a 360×800 dp phone with large text. */
@OptIn(ExperimentalTestApi::class)
class WishReadingUiTest {
    private val wish = stringsFor(AppLanguage.TH).wish
    private val hexagram = Hexagram(
        id = 53, nameCn = "漸", pinyin = "jiàn", nameTh = "เจี้ยน — ความค่อยเป็นค่อยไป", pattern = "001011", keywords = emptyList(),
        judgment = "หญิงสาวออกเรือนตามขั้นตอน เป็นมงคล", image = "", description = "", lines = List(6) { "" },
    )
    private val called = mutableListOf<String>()
    private var lines by mutableStateOf(List(6) { if (it == 2) LineType.OLD_YANG else LineType.YOUNG_YIN })
    private var ui by mutableStateOf(WishReadingUi(text = READING, done = true))

    private fun ComposeUiTest.show(page: @Composable () -> Unit) = setContent {
        CompositionLocalProvider(
            LocalStrings provides stringsFor(AppLanguage.TH),
            LocalAppLanguage provides AppLanguage.TH,
            LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f),
        ) {
            ZenTheme { Box(Modifier.requiredSize(360.dp, 800.dp)) { page() } }
        }
    }

    private fun ComposeUiTest.showPay() = show {
        WishPayContent(
            cast = WishCast("w1", lines, 53, null, null), hexagram = hexagram, category = WishCategory.WORK, wish = "ขอให้ได้เลื่อนตำแหน่ง",
            pay = WishPayState.Coins(5), units = 2, coinPrice = null, buying = false, failure = null,
            onRead = { called += "read" }, onBuyCoins = {}, onPremium = {},
        )
    }

    private fun ComposeUiTest.showReading() = show {
        WishReadingPage(
            cast = WishCast("w1", lines, 53, null, null), hexagram = hexagram, wish = "ขอให้ได้เลื่อนตำแหน่ง", meta = "META", ui = ui,
            onRetry = {}, onReport = {}, onReminder = {}, onToggle = { called += "task:$it" }, onKeep = {},
        )
    }

    private fun ComposeUiTest.none(text: String) = onAllNodes(hasText(text, substring = true)).assertCountEquals(0)

    @Test
    fun theHexagramIsShownAndTheSageCanBePaid() = runComposeUiTest {
        showPay()
        onNodeWithText("เจี้ยน", substring = true).assertIsDisplayed()
        onNodeWithText("ความค่อยเป็นค่อยไป").assertIsDisplayed()
        onNodeWithText(wish.castChanging(listOf(3))).assertIsDisplayed()
        none("[")
        onNodeWithText(wish.payButton(WishPayState.Coins(5), 2, null)).performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("read"), called)
    }

    @Test
    fun aCastThatDoesNotChangeSaysNothingOfGoldLines() = runComposeUiTest {
        lines = List(6) { LineType.YOUNG_YIN }
        showPay()
        none("เส้นสีทอง")
    }

    @Test
    fun theSageAtWorkIsTheOnlyThingReadAloud() = runComposeUiTest {
        ui = WishReadingUi(text = "", streaming = true)
        showReading()
        onNodeWithText(wish.reading).assertIsDisplayed()
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertCountEquals(1)
        ui = WishReadingUi(text = "[ทางของคำขอ] มีทาง", streaming = true)
        waitForIdle()
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion)).assertCountEquals(1)
    }

    @Test
    fun theCardsStayWhereTheyAreWhenTheSageFinishes() = runComposeUiTest {
        ui = WishReadingUi(text = READING.substringBefore(" [อ้าง"), streaming = true)
        showReading()
        val before = onNodeWithText(wish.sectionPath).getUnclippedBoundsInRoot().top
        ui = WishReadingUi(text = READING, done = true)
        waitForIdle()
        assertEquals(before, onNodeWithText(wish.sectionPath).getUnclippedBoundsInRoot().top)
    }

    @Test
    fun aTickGoesToTheTask() = runComposeUiTest {
        showReading()
        onNodeWithText("คุย", substring = true).performScrollTo().performClick()
        assertEquals(listOf("task:1"), called)
    }

    @Test
    fun theWeekNudgeIsPromisedOnlyWhenItWillCome() = runComposeUiTest {
        showReading()
        onNodeWithText(wish.weekNote).assertExists()
        ui = WishReadingUi(text = READING, done = true, reminderMonths = null)
        waitForIdle()
        none(wish.weekNote)
        ui = WishReadingUi(text = READING, done = true, reminderBlocked = true)
        waitForIdle()
        none(wish.weekNote)
        onNodeWithText(wish.remindBlocked).assertExists()
        ui = WishReadingUi(text = READING, done = true, tasksDone = setOf(0, 1, 2))
        waitForIdle()
        none(wish.weekNote)
        ui = WishReadingUi(text = "คำขอนี้มีทาง", done = true)
        waitForIdle()
        none(wish.weekNote)
        onAllNodes(isToggleable()).assertCountEquals(0)
    }
}
