package com.iching.ai.feature.siamsi

import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.model.SiamSiStatus
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.repository.SiamSiRepository
import com.iching.ai.domain.siamsi.DivinationMode
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.domain.siamsi.SiamSiSetRef
import com.iching.ai.domain.siamsi.SiamSiUsage
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.platform.NativeAds
import com.iching.ai.platform.ResultCallback
import com.iching.ai.ui.strings.thaiLanguageHolder
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

private class HomeSettings(initial: AppSettings) : SettingsRepository {
    val flow = MutableStateFlow(initial)
    override val settings: Flow<AppSettings> = flow
    override suspend fun update(transform: (AppSettings) -> AppSettings) = flow.update(transform)
    override suspend fun clear() {
        flow.value = AppSettings()
    }
}

private class AnswerAds(val answer: String) : NativeAds {
    override fun showRewarded(callback: ResultCallback) = callback.onResult(answer, null)
    override fun preload() = Unit
}

private fun sampleSet(id: String) = SiamSiSet(id, id, 1, "t", "n", emptyList())

/** Hands out the bundled sets the server lists, in its order. */
private object Sets : SiamSiRepository {
    private val bundled = listOf("guanyin100", "jiazi60")
    override suspend fun available(refs: List<SiamSiSetRef>) = refs.map { it.id }.filter { it in bundled }.map(::sampleSet)
    override suspend fun set(id: String) = if (id in bundled) sampleSet(id) else null
}

private val BOTH = listOf(SiamSiSetRef("guanyin100", 1), SiamSiSetRef("jiazi60", 1))
private fun statusWith(enabled: Boolean, sets: List<SiamSiSetRef> = BOTH) =
    AccountStatus.UNKNOWN_FREE.copy(siamsi = SiamSiStatus(enabled = enabled, sets = sets, drawsPerDay = 1))

@OptIn(ExperimentalCoroutinesApi::class)
class SiamSiHomeViewModelTest {
    private val scheduler = TestCoroutineScheduler()
    private val dispatcher = StandardTestDispatcher(scheduler)
    private val scope = CoroutineScope(dispatcher)
    private var today = 20_400L
    private val events = mutableListOf<Pair<String, Map<String, String>>>()
    private val navigation = mutableListOf<SiamSiNav>()
    private lateinit var settings: HomeSettings

    @BeforeTest
    fun setUp() = Dispatchers.setMain(dispatcher)

    @AfterTest
    fun tearDown() {
        scope.cancel()
        Dispatchers.resetMain()
    }

    private fun viewModel(
        status: AccountStatus = statusWith(enabled = true),
        stored: AppSettings = AppSettings(),
        online: Boolean = true,
        repository: SiamSiRepository = Sets,
    ): SiamSiHomeViewModel {
        settings = HomeSettings(stored)
        val statusFlow = MutableStateFlow(status)
        val onlineFlow = MutableStateFlow(online)
        val log = { name: String, params: Map<String, String> -> events += name to params }
        val gate = SiamSiDrawGate(settings, AnswerAds("rewarded"), statusFlow, log, { today })
        val vm = SiamSiHomeViewModel(ObserveSettingsUseCase(settings), UpdateSettingsUseCase(settings), repository, gate, statusFlow, onlineFlow, log, thaiLanguageHolder())
        listOf(vm.siamsiSets, vm.selectedSet, vm.enabled, vm.prayer, vm.limitReached).forEach { it.launchIn(scope) }
        vm.navigation.onEach { navigation += it }.launchIn(scope)
        scheduler.advanceUntilIdle()
        return vm
    }

    @Test
    fun switchingToEnglishReloadsTheSetsInEnglish() {
        val language = MutableStateFlow(com.iching.ai.domain.model.AppLanguage.TH)
        val byLanguage = object : SiamSiRepository {
            override suspend fun available(refs: List<SiamSiSetRef>) = refs.map {
                sampleSet(it.id).copy(name = if (language.value == com.iching.ai.domain.model.AppLanguage.EN) "English ${it.id}" else it.id)
            }
            override suspend fun set(id: String) = sampleSet(id)
        }
        settings = HomeSettings(AppSettings())
        val statusFlow = MutableStateFlow(statusWith(enabled = true))
        val onlineFlow = MutableStateFlow(true)
        val log = { name: String, params: Map<String, String> -> events += name to params }
        val holder = com.iching.ai.ui.strings.AppLanguageHolder(
            ObserveSettingsUseCase(object : SettingsRepository by settings {
                override val settings: Flow<AppSettings> = language.map { AppSettings(language = it) }
            }),
            flowOf(true), scope,
        )
        val gate = SiamSiDrawGate(settings, AnswerAds("rewarded"), statusFlow, log, { today })
        val vm = SiamSiHomeViewModel(ObserveSettingsUseCase(settings), UpdateSettingsUseCase(settings), byLanguage, gate, statusFlow, onlineFlow, log, holder)
        vm.siamsiSets.launchIn(scope)
        scheduler.advanceUntilIdle()
        assertEquals(listOf("guanyin100", "jiazi60"), vm.siamsiSets.value.map { it.name })
        language.value = com.iching.ai.domain.model.AppLanguage.EN
        scheduler.advanceUntilIdle()
        assertEquals(listOf("English guanyin100", "English jiazi60"), vm.siamsiSets.value.map { it.name })
    }

    @Test
    fun disabledHidesSiamSiWithoutForgettingTheChoice() {
        val vm = viewModel(status = statusWith(enabled = false), stored = AppSettings(divinationMode = DivinationMode.SIAMSI))
        assertEquals(false, vm.enabled.value)
        assertEquals(DivinationMode.SIAMSI, settings.flow.value.divinationMode)
    }

    @Test
    fun enabledWithNoSetsStaysHidden() {
        val vm = viewModel(status = statusWith(enabled = true, sets = emptyList()))
        assertEquals(false, vm.enabled.value)
    }

    @Test
    fun choosingSiamSiFromHomeIsRemembered() {
        val vm = viewModel()
        vm.onChosenFromHome()
        scheduler.advanceUntilIdle()
        assertEquals(DivinationMode.SIAMSI, settings.flow.value.divinationMode)
        assertEquals("siamsi_mode_selected" to mapOf("mode" to DivinationMode.SIAMSI.wire), events.last())
    }

    @Test
    fun thePageStartsOnTheSetDrawnLastTime() {
        val vm = viewModel(stored = AppSettings(siamsiSetId = "jiazi60"))
        vm.onPageOpened("visit1")
        scheduler.advanceUntilIdle()
        assertEquals("jiazi60", vm.selectedSet.value?.id)
        assertEquals("jiazi60", vm.lastSetId.value)
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        assertEquals("guanyin100", vm.selectedSet.value?.id)
        assertEquals("siamsi_set_selected" to mapOf("set" to "guanyin100"), events.last())
    }

    @Test
    fun noSetIsPickedBeforeAFirstDraw() {
        val vm = viewModel()
        vm.onPageOpened("visit2")
        scheduler.advanceUntilIdle()
        assertNull(vm.selectedSet.value)
    }

    @Test
    fun aSetHandedInWinsOverTheRememberedOne() {
        val vm = viewModel(stored = AppSettings(siamsiSetId = "jiazi60"))
        vm.onPageOpened("visit3")
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        assertEquals("guanyin100", vm.selectedSet.value?.id)
    }

    @Test
    fun startWithoutASetDoesNothing() {
        val vm = viewModel()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertNull(vm.prayer.value)
        assertEquals(0, settings.flow.value.siamsiUsage.used)
    }

    @Test
    fun startCountsTheDrawAndAsksForThePrayer() {
        val vm = viewModel()
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertEquals(SiamSiRoute("guanyin100", question = ""), vm.prayer.value)
        assertEquals(SiamSiUsage(today, used = 1, pendingDraw = true), settings.flow.value.siamsiUsage)
        assertEquals("prayer_shown", events.last().first)
        assertEquals(emptyList(), navigation)
    }

    @Test
    fun prayingOpensTheDraw() {
        val vm = viewModel()
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        vm.onPrayed()
        scheduler.advanceUntilIdle()
        assertNull(vm.prayer.value)
        assertEquals(listOf<SiamSiNav>(SiamSiNav.Draw(SiamSiRoute("guanyin100", question = ""))), navigation)
        assertEquals("prayer_done", events.last().first)
    }

    @Test
    fun aDrawIsRememberedAndTakesTheNewBadgeAway() {
        val fresh = object : SiamSiRepository {
            override suspend fun available(refs: List<SiamSiSetRef>) = refs.map { sampleSet(it.id).copy(addedOn = today - 3) }
            override suspend fun set(id: String) = sampleSet(id).copy(addedOn = today - 3)
        }
        val vm = viewModel(repository = fresh)
        listOf(vm.newSetIds, vm.lastSetId).forEach { it.launchIn(scope) }
        scheduler.advanceUntilIdle()
        assertEquals(setOf("guanyin100", "jiazi60"), vm.newSetIds.value)
        vm.onSetSelected("jiazi60")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        vm.onPrayed()
        scheduler.advanceUntilIdle()
        assertEquals("jiazi60", settings.flow.value.siamsiSetId)
        assertEquals(listOf("jiazi60"), settings.flow.value.siamsiDrawnSetIds)
        assertEquals(setOf("guanyin100"), vm.newSetIds.value)
        assertEquals("jiazi60", vm.lastSetId.value)
    }

    @Test
    fun startWithNothingLeftSaysSoInsteadOfPraying() {
        val vm = viewModel(stored = AppSettings(siamsiUsage = SiamSiUsage(today, used = 1)))
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertTrue(vm.limitReached.value)
        assertNull(vm.prayer.value)
        vm.onLimitDismissed()
        scheduler.advanceUntilIdle()
        assertFalse(vm.limitReached.value)
    }

    @Test
    fun notReadyKeepsTheDrawForNextTime() {
        val vm = viewModel()
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        vm.onPrayerDismissed()
        scheduler.advanceUntilIdle()
        assertNull(vm.prayer.value)
        assertEquals("prayer_dismissed", events.last().first)
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertEquals(SiamSiRoute("guanyin100", question = ""), vm.prayer.value)
        assertEquals(1, settings.flow.value.siamsiUsage.used)
    }

    @Test
    fun aNewDayGivesTheDrawBack() {
        val vm = viewModel(stored = AppSettings(siamsiUsage = SiamSiUsage(today, used = 1)))
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertTrue(vm.limitReached.value)
        today += 1
        vm.onLimitDismissed()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertEquals(SiamSiRoute("guanyin100", question = ""), vm.prayer.value)
    }

    @Test
    fun aSecondTapBeforeThePageComesBackIsIgnored() {
        val vm = viewModel()
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        vm.onPrayed()
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertNull(vm.prayer.value)
        vm.onResumed()
        vm.onStart()
        scheduler.advanceUntilIdle()
        assertEquals(SiamSiRoute("guanyin100", question = ""), vm.prayer.value)
    }

    @Test
    fun offlineAtLaunchKeepsSiamSiIfItWasOnBefore() {
        val vm = viewModel(
            status = AccountStatus.UNKNOWN_FREE,
            online = false,
            stored = AppSettings(divinationMode = DivinationMode.SIAMSI, siamsiLastEnabled = true),
        )
        assertEquals(true, vm.enabled.value)
        assertEquals(listOf("guanyin100", "jiazi60"), vm.siamsiSets.value.map { it.id })
    }

    @Test
    fun onlineBeforeTheServerAnswersKeepsSiamSiIfItWasOnBefore() {
        val vm = viewModel(status = AccountStatus.UNKNOWN_FREE, online = true, stored = AppSettings(siamsiLastEnabled = true))
        assertEquals(true, vm.enabled.value)
        assertEquals(true, settings.flow.value.siamsiLastEnabled)
    }

    @Test
    fun theServerSwitchIsRememberedForOfflineLaunches() {
        viewModel(stored = AppSettings())
        assertEquals(true, settings.flow.value.siamsiLastEnabled)
        viewModel(status = statusWith(enabled = false), stored = AppSettings(siamsiLastEnabled = true))
        assertEquals(false, settings.flow.value.siamsiLastEnabled)
    }

    @Test
    fun theSetsOnTheDeviceShowWhileADownloadIsStillRunning() {
        val slow = object : SiamSiRepository {
            override suspend fun available(refs: List<SiamSiSetRef>): List<SiamSiSet> = kotlinx.coroutines.awaitCancellation()
            override suspend fun local(refs: List<SiamSiSetRef>) = Sets.local(refs)
            override suspend fun set(id: String) = Sets.set(id)
        }
        val vm = viewModel(repository = slow)
        assertEquals(true, vm.enabled.value)
        assertEquals(listOf("guanyin100", "jiazi60"), vm.siamsiSets.value.map { it.id })
    }

    @Test
    fun prayerAndChosenSetSurviveTheScreenBeingRebuilt() {
        val vm = viewModel()
        vm.onPageOpened("visit")
        vm.onSetSelected("guanyin100")
        scheduler.advanceUntilIdle()
        vm.onStart()
        scheduler.advanceUntilIdle()
        // Folding an Android phone rebuilds the screen: the same visit announces itself again.
        vm.onPageOpened("visit")
        vm.onResumed()
        scheduler.advanceUntilIdle()
        assertEquals("guanyin100", vm.prayer.value?.setId)
        assertEquals("guanyin100", vm.selectedSet.value?.id)
    }

    @Test
    fun aNewVisitStartsOnTheSetTheCallerChose() {
        val vm = viewModel(stored = AppSettings(siamsiSetId = "guanyin100"))
        vm.onPageOpened("first", setId = null)
        scheduler.advanceUntilIdle()
        vm.onPageOpened("second", setId = "jiazi60")
        scheduler.advanceUntilIdle()
        assertEquals("jiazi60", vm.selectedSet.value?.id)
    }
}
