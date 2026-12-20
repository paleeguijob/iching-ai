package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.wish.RiteStep
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCastResult
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishRite
import com.iching.ai.session.FakeApi
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.ZenTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The rite after the system closed the app behind it: the screen's saved state stays, the view model is new. */
@OptIn(ExperimentalTestApi::class)
class WishRestoreUiTest {
    private val strings = stringsFor(AppLanguage.TH)
    private val api = FakeApi().apply { wishCastResult = WishCastResult.Cast(WishCast("w1", List(6) { LineType.YOUNG_YANG }, 1, null, null)) }
    private val journal = mutableMapOf<Long, Reading>()
    private var left = 0

    private fun newViewModel() = WishViewModel(
        api, festival = { null }, log = { _, _ -> },
        save = { r -> (r.id.takeIf { it != 0L } ?: 1L).also { journal[it] = r.copy(id = it) } },
        load = { journal[it] },
    )

    private var viewModel by mutableStateOf(newViewModel())
    private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
    private var open by mutableStateOf(true)
    private var journalId: Long? = null

    /** The smoke and the glow never rest, so the clock is moved by hand. */
    private fun ComposeUiTest.show() {
        mainClock.autoAdvance = false
        setContent {
            if (open) {
                CompositionLocalProvider(
                    LocalStrings provides strings,
                    LocalAppLanguage provides AppLanguage.TH,
                    LocalSaveableStateRegistry provides registry,
                ) {
                    ZenTheme {
                        Box(Modifier.requiredSize(360.dp, 800.dp)) {
                            WishScreen(viewModel, units = 2, festival = null, onBack = { left++ }, onPremium = {}, onKeep = {}, journalId = journalId)
                        }
                    }
                }
            }
        }
        settle()
    }

    private fun ComposeUiTest.settle() = mainClock.advanceTimeBy(1_000)

    private fun ComposeUiTest.closeAndReopen() {
        val state = registry.performSave()
        // The process is gone: a new view model, knowing only what the page was opened with.
        open = false
        settle()
        viewModel = newViewModel()
        registry = SaveableStateRegistry(state) { true }
        open = true
        settle()
    }

    @Test
    fun aWishHalfWrittenIsStillThere() = runComposeUiTest {
        viewModel.restore(WishRite(RiteStep.WISH, WishCategory.WORK, incenseLit = 3))
        show()
        onNode(hasSetTextAction()).performTextInput("ขอให้ได้งาน")
        settle()
        closeAndReopen()
        assertEquals(RiteStep.WISH, viewModel.rite.value.step)
        assertEquals(WishCategory.WORK, viewModel.rite.value.category)
        onNodeWithText("ขอให้ได้งาน", substring = true).assertExists()
    }

    @Test
    fun aWishAlreadyCastIsOpenedAgainAndNotCastTwice() = runComposeUiTest {
        viewModel.restore(WishRite(RiteStep.ACCEPTED, WishCategory.WORK, incenseLit = 3, wish = "ขอให้ได้งาน", blessed = true))
        show()
        viewModel.castNow()
        settle()
        assertEquals(RiteStep.PAY, viewModel.rite.value.step)
        closeAndReopen()
        assertEquals(RiteStep.PAY, viewModel.rite.value.step)
        assertEquals("w1", viewModel.cast.value?.readingId)
        assertEquals(1, api.wishCasts.size)
        onNodeWithText("ขอให้ได้งาน", substring = true).assertExists()
    }

    @Test
    fun aWishThatIsGoneClosesThePage() = runComposeUiTest {
        journalId = 404
        show()
        assertTrue(left > 0)
        onAllNodes(hasText(strings.wish.chooseTitle)).assertCountEquals(0)
    }
}
