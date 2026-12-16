package com.iching.ai.feature.divination

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.HexagramRepository
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.ResolveCastUseCase
import com.iching.ai.domain.usecase.SaveReadingUseCase
import com.iching.ai.domain.usecase.TossCoinsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.platform.NativeBridges
import com.iching.ai.session.AppSession
import com.iching.ai.session.FakeApi
import com.iching.ai.session.FakeAuth
import com.iching.ai.session.FakeJournal
import com.iching.ai.session.FakePurchases
import com.iching.ai.session.FirebaseApiSession
import com.iching.ai.session.LoggedAnalytics
import com.iching.ai.session.NoAds
import com.iching.ai.session.NoNotifications
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.Posture
import com.iching.ai.ui.layout.windowLayout
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.strings.thaiLanguageHolder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module

private class KeptSettings : SettingsRepository {
    override val settings = MutableStateFlow(AppSettings())
    override suspend fun update(transform: (AppSettings) -> AppSettings) = settings.update(transform)
    override suspend fun clear() = Unit
}

private object NoBook : HexagramRepository {
    override suspend fun all() = emptyList<Hexagram>()
    override suspend fun byId(id: Int): Hexagram = error("no hexagram")
    override suspend fun byPattern(pattern: String): Hexagram = error("no hexagram")
}

private class UnreachableApi : OracleApi by FakeApi() {
    override fun divineYear(question: String): Flow<DivinationEvent> = flowOf(DivinationEvent.Failed(FailureReason.NETWORK))
}

/** The reading page as a seeker meets it on two pages. Runs on the iOS simulator. */
@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class DivinationScreenUiTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val settings = KeptSettings()
    private val strings = stringsFor(AppLanguage.TH)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        startKoin {
            modules(module {
                single { ObserveSettingsUseCase(settings) }
                single { UpdateSettingsUseCase(settings) }
            })
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
        Dispatchers.resetMain()
    }

    private fun yearReading(): DivinationViewModel {
        val api = UnreachableApi()
        val auth = FakeAuth()
        return DivinationViewModel(
            question = "",
            category = null,
            tossCoins = TossCoinsUseCase(),
            resolveCast = ResolveCastUseCase(NoBook),
            saveReading = SaveReadingUseCase(FakeJournal()),
            api = api,
            session = AppSession(
                NativeBridges(auth, FakePurchases(), NoAds, LoggedAnalytics(), NoNotifications),
                FirebaseApiSession(auth), api, FakeJournal(), settings, CoroutineScope(dispatcher),
            ),
            observeSettings = ObserveSettingsUseCase(settings),
            languageHolder = thaiLanguageHolder(),
            yearOf = 2027,
        )
    }

    @Composable
    private fun OnTwoPages(content: @Composable () -> Unit) {
        val layout = windowLayout(800.dp, 600.dp, Posture(), 0.dp, 0.dp, stripInBook = false)
        assertEquals(LayoutMode.BOOK, layout.mode)
        CompositionLocalProvider(
            LocalStrings provides strings,
            LocalAppLanguage provides AppLanguage.TH,
            LocalWindowLayout provides layout,
            LocalLayoutMode provides layout.mode,
            content = content,
        )
    }

    @Test
    fun aReadingThatNeverArrivedStillHasItsTitleAndAWayBack() = runComposeUiTest {
        var left = 0
        val viewModel = yearReading()
        setContent { OnTwoPages { DivinationScreen(viewModel, onBack = { left++ }, onOpenHexagram = {}, onOpenPaywall = {}, onDone = {}) } }
        waitForIdle()
        val error = onNodeWithText(strings.divination.hermitUnreachable).assertIsDisplayed().getBoundsInRoot()
        assertTrue(error.left >= 400.dp, "the message keeps to the right-hand page: $error")
        onNodeWithText(strings.divination.titleReading).assertIsDisplayed()
        onNodeWithContentDescription(strings.common.back).performClick()
        assertEquals(1, left)
    }

    @Test
    fun theNotesOfAFirstReadingOutliveAFoldButNotADismissal() = runComposeUiTest {
        var shown by mutableStateOf(true)
        lateinit var guides: FirstReadingGuides
        setContent {
            val holder = rememberSaveableStateHolder()
            if (shown) {
                holder.SaveableStateProvider("reading") {
                    guides = rememberFirstReadingGuides(castDone = true)
                    if (guides.cast) Text("cast note")
                    if (guides.reading) {
                        LaunchedEffect(Unit) { guides.onReadingGuideShown() }
                        Text("reading note")
                    }
                }
            }
        }
        fun rebuild() {
            shown = false
            waitForIdle()
            shown = true
            waitForIdle()
        }
        waitForIdle()
        assertEquals(true to true, settings.settings.value.let { it.castGuideSeen to it.readingGuideSeen })
        rebuild()
        onNodeWithText("cast note").assertIsDisplayed()
        onNodeWithText("reading note").assertIsDisplayed()
        guides.dismissReading()
        rebuild()
        assertEquals(0, onAllNodesWithText("reading note").fetchSemanticsNodes().size)
    }
}
