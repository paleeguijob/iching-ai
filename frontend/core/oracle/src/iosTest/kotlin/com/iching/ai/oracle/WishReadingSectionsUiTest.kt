package com.iching.ai.oracle

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.ZenTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val READING =
    "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย ๓ ช่วย [สิ่งที่ต้องระวัง] ใจร้อน [อ้างอิง] กวาที่ ๑"

/** The sage's reading in its cards, on a narrow phone with large text. */
@OptIn(ExperimentalTestApi::class)
class WishReadingSectionsUiTest {
    private val wish = stringsFor(AppLanguage.TH).wish
    private var text by mutableStateOf(READING)
    private var streaming by mutableStateOf(false)
    private var done by mutableStateOf(emptySet<Int>())
    private val toggled = mutableListOf<Int>()

    private fun ComposeUiTest.show(open: Boolean = true) = setContent {
        CompositionLocalProvider(
            LocalStrings provides stringsFor(AppLanguage.TH),
            LocalAppLanguage provides AppLanguage.TH,
            LocalDensity provides Density(LocalDensity.current.density, fontScale = 1.3f),
        ) {
            ZenTheme {
                Box(Modifier.requiredWidth(360.dp).verticalScroll(rememberScrollState())) {
                    WishReadingSections(text, streaming, done, onToggle = if (open) ({ i: Int -> toggled += i }) else null)
                }
            }
        }
    }

    private fun ComposeUiTest.titles() = listOf(wish.sectionPath, wish.sectionTiming, wish.sectionActions, wish.sectionCaution).forEach {
        onNodeWithText(it).assertExists("no \"$it\"")
    }

    @Test
    fun aHalfWrittenReadingShowsNoMarker() = runComposeUiTest {
        text = "[ทางของคำขอ] มีทาง [จังห"
        streaming = true
        show()
        titles()
        onNodeWithText("มีทาง").assertExists()
        onAllNodes(hasText("[", substring = true)).assertCountEquals(0)
    }

    @Test
    fun theTasksCanBeTickedOnlyOnceTheSageHasFinished() = runComposeUiTest {
        text = "[ทางของคำขอ] มีทาง [จังหวะเวลา] รอ [สิ่งที่ควรทำ] ๑ เขียน ๒ คุย"
        streaming = true
        show()
        onNodeWithText("คุย", substring = true).assertExists()
        onAllNodes(isToggleable()).assertCountEquals(0)
        text = READING
        streaming = false
        waitForIdle()
        titles()
        onAllNodes(isToggleable()).assertCountEquals(3)
        onNodeWithText("กวาที่ ๑", substring = true).assertExists()
    }

    @Test
    fun aTaskIsACheckbox() = runComposeUiTest {
        show()
        val second = onNodeWithText("คุย", substring = true)
        second.assertIsOff().assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        onAllNodes(isToggleable()).assertCountEquals(3)
        val height = second.getUnclippedBoundsInRoot().height
        assertTrue(height >= 48.dp, "the row is only $height high")
        second.performClick()
        assertEquals(listOf(1), toggled)
        done = setOf(1)
        waitForIdle()
        second.assertIsOn()
        onNodeWithText("เขียน", substring = true).assertIsOff()
    }

    @Test
    fun aClosedWishShowsItsTicksButTakesNone() = runComposeUiTest {
        done = setOf(1)
        show(open = false)
        onNodeWithText("คุย", substring = true).assertIsOn().assertHasNoClickAction()
        onAllNodes(hasText(wish.tasksHint)).assertCountEquals(0)
    }

    @Test
    fun aReadingWithoutItsHeadingsIsOneCard() = runComposeUiTest {
        text = "คำขอนี้มีทาง ค่อยเป็นค่อยไป"
        show()
        onNodeWithText(text).assertExists()
        onAllNodes(isToggleable()).assertCountEquals(0)
        onAllNodes(hasText(wish.sectionPath)).assertCountEquals(0)
    }
}
