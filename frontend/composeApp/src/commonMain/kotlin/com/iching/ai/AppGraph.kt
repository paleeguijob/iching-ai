package com.iching.ai

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.campaignIdFor
import com.iching.ai.feature.daily.DailyScreen
import com.iching.ai.feature.divination.DivinationScreen
import com.iching.ai.feature.home.AskYearScreen
import com.iching.ai.feature.home.HomeScreen
import com.iching.ai.feature.home.HomeViewModel
import com.iching.ai.feature.home.IChingScreen
import com.iching.ai.feature.journal.JournalAction
import com.iching.ai.feature.journal.JournalEntryScreen
import com.iching.ai.feature.journal.JournalScreen
import com.iching.ai.feature.library.HexagramDetailScreen
import com.iching.ai.feature.library.LibraryScreen
import com.iching.ai.feature.onboarding.GuideScreen
import com.iching.ai.feature.paywall.PaywallScreen
import com.iching.ai.feature.settings.LanguageSettingsScreen
import com.iching.ai.feature.settings.SettingsScreen
import com.iching.ai.feature.share.ShareCardSheet
import com.iching.ai.feature.share.yearShareContent
import com.iching.ai.feature.siamsi.SiamSiHomeViewModel
import com.iching.ai.feature.siamsi.SiamSiPickScreen
import com.iching.ai.feature.siamsi.PuaScreen
import com.iching.ai.feature.wish.FulfilledScreen
import com.iching.ai.feature.wish.WishScreen
import com.iching.ai.feature.siamsi.SiamSiScreen
import com.iching.ai.feature.year.YearHexagramScreen
import com.iching.ai.feature.year.YearUi
import com.iching.ai.feature.year.YearViewModel
import com.iching.ai.navigation.DailyRoute
import com.iching.ai.navigation.DivinationRoute
import com.iching.ai.navigation.GuideRoute
import com.iching.ai.navigation.HexagramRoute
import com.iching.ai.navigation.HomeRoute
import com.iching.ai.navigation.IChingRoute
import com.iching.ai.navigation.JournalEntryRoute
import com.iching.ai.navigation.JournalRoute
import com.iching.ai.navigation.LanguageSettingsRoute
import com.iching.ai.navigation.LibraryRoute
import com.iching.ai.navigation.LocalDetailPane
import com.iching.ai.navigation.LocalInDetailPane
import com.iching.ai.navigation.Navigator
import com.iching.ai.navigation.PaywallRoute
import com.iching.ai.navigation.PuaRoute
import com.iching.ai.navigation.WishFulfilledRoute
import com.iching.ai.navigation.WishRoute
import com.iching.ai.navigation.SettingsRoute
import com.iching.ai.navigation.SiamSiPickRoute
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.navigation.YearAskRoute
import com.iching.ai.navigation.YearRoute
import com.iching.ai.navigation.cachedWhileTransitioning
import com.iching.ai.navigation.detailPane
import com.iching.ai.navigation.listPane
import com.iching.ai.session.AppSession
import com.iching.ai.ui.components.LocalPageMoving
import com.iching.ai.ui.layout.LocalOnTabPage
import com.iching.ai.ui.layout.PageFrame
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.zodiacYearLabel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Every page of the app and how it moves to the others. The wiring stays in the shell, not in the feature
// modules: Home, I Ching, and Siam Si Pick share their ViewModels from MainNavigation, and a feature module
// never depends on another one.

internal const val TAB_ENTRY_METADATA_KEY = "iching.tab"
private val TAB_ENTRY_METADATA: Map<String, Any> = mapOf(TAB_ENTRY_METADATA_KEY to true)

internal fun appEntryProvider(
    navigator: Navigator,
    homeViewModel: HomeViewModel,
    siamSiHomeViewModel: SiamSiHomeViewModel,
    openLink: (PosterLink) -> Unit,
): (NavKey) -> NavEntry<NavKey> = entryProvider {
    askingScreens(navigator, homeViewModel, siamSiHomeViewModel, openLink)
    yearScreens(navigator)
    readingScreens(navigator)
    journalScreens(navigator)
    settingsScreens(navigator)
}

private inline fun <reified T : NavKey> EntryProviderScope<NavKey>.screen(
    isTab: Boolean = false,
    /** The page arranges a tall window itself instead of standing in one column. */
    drawsTall: Boolean = false,
    /** The page pairs with another on two pages: see [listPane] and [detailPane]. */
    pane: Map<String, Any> = emptyMap(),
    noinline content: @Composable (T) -> Unit,
) {
    entry<T>(metadata = pane + if (isTab) TAB_ENTRY_METADATA else emptyMap()) { route ->
        val animatedScope = LocalNavAnimatedContentScope.current
        CompositionLocalProvider(
            LocalPageMoving provides { animatedScope.transition.isRunning },
            LocalOnTabPage provides isTab,
        ) {
            Box(Modifier.fillMaxSize().cachedWhileTransitioning(animatedScope)) {
                PageFrame(drawsTall, inPane = LocalInDetailPane.current) { content(route) }
            }
        }
    }
}

/** What a list shows beside it: the detail opened from it, or [first] while nothing was. */
@Composable
private fun DetailOr(first: Any, content: @Composable () -> Unit) {
    val opened = LocalDetailPane.current
    if (opened != null) opened() else key(first) { content() }
}

/** A page beside its list has nowhere to go back to; the list is in view. */
@Composable
private fun backUnlessInPane(back: () -> Unit): (() -> Unit)? = back.takeUnless { LocalInDetailPane.current }

/** Home and the ways of asking it opens: I Ching, Siam Si and the daily hexagram. */
private fun EntryProviderScope<NavKey>.askingScreens(
    navigator: Navigator,
    homeViewModel: HomeViewModel,
    siamSiHomeViewModel: SiamSiHomeViewModel,
    openLink: (PosterLink) -> Unit,
) {
    screen<HomeRoute>(isTab = true) {
        HomeScreen(
            viewModel = homeViewModel,
            siamsiEnabled = siamSiHomeViewModel.enabled,
            onOpenIChing = { navigator.navigate(IChingRoute(), singleTop = true) },
            onOpenSiamSi = { navigator.navigate(SiamSiPickRoute(), singleTop = true) },
            onOpenDaily = { navigator.navigate(DailyRoute, singleTop = true) },
            onOpenYear = { navigator.navigate(YearRoute, singleTop = true) },
            onOpenPua = { navigator.navigate(PuaRoute(), singleTop = true) },
            onOpenWish = { navigator.navigate(WishRoute(), singleTop = true) },
            onOpenLink = openLink,
        )
    }
    screen<PuaRoute> { route ->
        PuaScreen(
            viewModel = koinViewModel { parametersOf(route) },
            initialQuestion = route.question,
            onBack = { navigator.pop(route) },
            onAskIChing = { question, category -> navigator.navigate(IChingRoute(question, category?.wire)) },
        )
    }
    screen<WishFulfilledRoute> { route ->
        FulfilledScreen(viewModel = koinViewModel { parametersOf(route.journalId) }, onDone = { navigator.pop(route) })
    }
    screen<WishRoute> { route ->
        val session = koinInject<AppSession>()
        val status by session.status.collectAsStateWithLifecycle()
        WishScreen(
            viewModel = koinViewModel(),
            units = status.wish.unitsNeeded,
            festival = status.wish.festival,
            onBack = { navigator.pop(route) },
            onPremium = { navigator.navigate(PaywallRoute) },
            onKeep = {
                navigator.pop(route)
                navigator.navigate(JournalRoute, singleTop = true)
            },
            journalId = route.journalId,
        )
    }
    // Both pages share Home's view models, which live as long as MainNavigation does: one poster popup,
    // one pre-cast sheet that survives the paywall, and Siam Si's server state loaded once.
    screen<IChingRoute> { route ->
        IChingScreen(
            viewModel = homeViewModel,
            initialQuestion = route.question,
            initialCategory = route.category,
            onBack = { navigator.pop(route) },
            onCast = { question, category -> navigator.navigate(DivinationRoute(question, category?.wire)) },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
        )
    }
    screen<SiamSiPickRoute> { route ->
        var logged by rememberSaveable { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            if (!logged) {
                logged = true
                siamSiHomeViewModel.onChosenFromHome()
            }
        }
        SiamSiPickScreen(
            viewModel = siamSiHomeViewModel,
            initialSetId = route.setId,
            onBack = { navigator.pop(route) },
            onDraw = { navigator.navigate(it) },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
        )
    }
    screen<SiamSiRoute>(drawsTall = true) { route ->
        SiamSiScreen(
            viewModel = koinViewModel { parametersOf(route) },
            onBack = { navigator.pop(route) },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
            onHome = { navigator.homeFrom(route) },
            onCloseCard = { if (route.journalId != null) navigator.pop(route) else navigator.homeFrom(route) },
        )
    }
    screen<DailyRoute> { route ->
        DailyScreen(
            viewModel = koinViewModel(),
            onBack = { navigator.pop(route) },
            onOpenHexagram = { navigator.navigate(HexagramRoute(it)) },
            onOpenLink = openLink,
            onOpenYear = { navigator.navigate(YearRoute) },
        )
    }
}

/** The year's hexagram and asking the hermit about the year. */
private fun EntryProviderScope<NavKey>.yearScreens(navigator: Navigator) {
    screen<YearRoute>(drawsTall = true) { route ->
        val session = koinInject<AppSession>()
        val yearViewModel: YearViewModel = koinViewModel()
        val yearState by yearViewModel.state.collectAsStateWithLifecycle()
        var sharing by rememberSaveable { mutableStateOf(false) }
        YearHexagramScreen(
            viewModel = yearViewModel,
            onBack = { navigator.pop(route) },
            onOpenHexagram = { navigator.navigate(HexagramRoute(it)) },
            onShare = { sharing = true },
            onAskHermit = {
                val year = (yearState as? YearUi.Result)?.year
                if (year != null) {
                    session.log("year_ai_tap", mapOf("campaign_id" to campaignIdFor(session.status.value.campaign, year)))
                    navigator.navigate(YearAskRoute(year))
                }
            },
        )
        val result = yearState as? YearUi.Result
        if (sharing && result != null) {
            ShareCardSheet(
                content = yearShareContent(result.hexagram, zodiacYearLabel(result.year, LocalAppLanguage.current), LocalStrings.current.share),
                log = { name, params ->
                    session.log(name, params)
                    // The sheet reports a finished share once; the year campaign counts it as its own event.
                    if (name == "share_card") {
                        session.log(
                            "year_share",
                            mapOf("campaign_id" to campaignIdFor(session.status.value.campaign, result.year), "target" to "image"),
                        )
                    }
                },
                onDismiss = { sharing = false },
            )
        }
    }
    screen<YearAskRoute> { route ->
        AskYearScreen(
            viewModel = koinViewModel(),
            onBack = { navigator.pop(route) },
            onCast = { question ->
                // Replaces the question screen. Closing the reading's card goes Home, like any new reading.
                navigator.replaceTop(DivinationRoute(question, QuestionCategory.NEWYEAR.wire, yearOf = route.year))
            },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
        )
    }
}

/** A reading, and the library of hexagrams it links to. */
private fun EntryProviderScope<NavKey>.readingScreens(navigator: Navigator) {
    screen<DivinationRoute>(drawsTall = true) { route ->
        DivinationScreen(
            viewModel = koinViewModel {
                parametersOf(*listOfNotNull<Any>(route.question, QuestionCategory.fromWire(route.category), route.resumeId, route.yearOf).toTypedArray())
            },
            onBack = { navigator.pop(route) },
            onOpenHexagram = { navigator.navigate(HexagramRoute(it)) },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
            onDone = { navigator.homeFrom(route) },
            // A reading reopened from the journal closes back to the journal; a new one closes to Home.
            onCloseCard = { if (route.resumeId != null) navigator.pop(route) else navigator.homeFrom(route) },
        )
    }
    screen<LibraryRoute>(isTab = true, pane = listPane(LibraryRoute)) {
        LibraryScreen(
            viewModel = koinViewModel(),
            onOpenHexagram = { navigator.openDetail(HexagramRoute(it)) },
            selectedId = (navigator.state.detailOf(LibraryRoute) as? HexagramRoute)?.id,
            onSelectionGone = navigator::clearDetail,
            detail = { first ->
                DetailOr(first) {
                    HexagramDetailScreen(viewModel = koinViewModel(key = "hexagram-$first") { parametersOf(first) }, onBack = null)
                }
            },
        )
    }
    screen<HexagramRoute>(pane = detailPane(LibraryRoute)) { route ->
        HexagramDetailScreen(
            viewModel = koinViewModel(key = "hexagram-${route.id}") { parametersOf(route.id) },
            onBack = backUnlessInPane { navigator.pop(route) },
        )
    }
}

/** The journal and one entry in it. */
private fun EntryProviderScope<NavKey>.journalScreens(navigator: Navigator) {
    screen<JournalRoute>(isTab = true, pane = listPane(JournalRoute)) {
        JournalScreen(
            viewModel = koinViewModel(),
            onOpenEntry = { navigator.openDetail(JournalEntryRoute(it)) },
            onAction = { action ->
                when (action) {
                    is JournalAction.AskAgain -> navigator.navigate(action.route)
                    is JournalAction.HearHermit -> navigator.navigate(action.route)
                    is JournalAction.DrawAgain -> navigator.navigate(action.route)
                    is JournalAction.Interpret -> navigator.navigate(action.route)
                    is JournalAction.TossAgain -> navigator.navigate(action.route)
                    is JournalAction.HearSage -> navigator.navigate(action.route)
                    is JournalAction.AnswerWish -> navigator.openDetail(action.route)
                    is JournalAction.GiveThanks -> navigator.navigate(action.route)
                }
            },
            onStartIching = { navigator.navigate(IChingRoute()) },
            onStartSiamsi = { navigator.navigate(SiamSiPickRoute()) },
            onStartCasting = { navigator.openHomeTab() },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
            selectedId = (navigator.state.detailOf(JournalRoute) as? JournalEntryRoute)?.id,
            onSelectionGone = navigator::clearDetail,
            detail = { first ->
                DetailOr(first) {
                    // Nothing was opened, so there is no page to close or replace: the list shows its next reading.
                    JournalEntryScreen(
                        viewModel = koinViewModel(key = "entry-$first") { parametersOf(first) },
                        onBack = null,
                        onDeleted = {},
                        // The reading becomes the chosen one, so back and folding find it again.
                        onOpenHexagram = {
                            navigator.openDetail(JournalEntryRoute(first))
                            navigator.navigate(HexagramRoute(it))
                        },
                        onInterpretSiamSi = { navigator.navigate(it) },
                        onAskHermit = { navigator.navigate(DivinationRoute(it.question, it.category?.wire, resumeId = it.id)) },
                        onWish = { navigator.navigate(it) },
                    )
                }
            },
        )
    }
    screen<JournalEntryRoute>(pane = detailPane(JournalRoute)) { route ->
        JournalEntryScreen(
            viewModel = koinViewModel { parametersOf(route.id) },
            onBack = backUnlessInPane { navigator.pop(route) },
            onDeleted = { navigator.pop(route) },
            onOpenHexagram = { navigator.navigate(HexagramRoute(it)) },
            onInterpretSiamSi = { siamSiRoute -> navigator.replaceTop(siamSiRoute) },
            onAskHermit = { reading ->
                // Replaces the entry: once the hermit has spoken, back leads to the refreshed journal.
                navigator.replaceTop(DivinationRoute(reading.question, reading.category?.wire, resumeId = reading.id))
            },
            onWish = { navigator.navigate(it) },
        )
    }
}

/** Settings and the pages it opens. */
private fun EntryProviderScope<NavKey>.settingsScreens(navigator: Navigator) {
    screen<SettingsRoute>(isTab = true) {
        SettingsScreen(
            viewModel = koinViewModel(),
            onAccountDeleted = { navigator.openHomeTab() },
            onOpenPaywall = { navigator.navigate(PaywallRoute) },
            onOpenYear = { navigator.navigate(YearRoute) },
            onOpenGuide = { navigator.navigate(GuideRoute) },
            onOpenLanguage = { navigator.navigate(LanguageSettingsRoute) },
        )
    }
    screen<LanguageSettingsRoute> { route ->
        LanguageSettingsScreen(viewModel = koinViewModel(), onBack = { navigator.pop(route) })
    }
    screen<GuideRoute> { route ->
        GuideScreen(onClose = { navigator.pop(route) })
    }
    screen<PaywallRoute> { route ->
        PaywallScreen(viewModel = koinViewModel(), onClose = { navigator.pop(route) })
    }
}
