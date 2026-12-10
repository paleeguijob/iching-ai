package com.iching.ai

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.campaignIdFor
import com.iching.ai.feature.daily.DailyScreen
import com.iching.ai.feature.divination.DivinationScreen
import com.iching.ai.feature.home.AskYearScreen
import com.iching.ai.feature.home.HomeScreen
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
import com.iching.ai.navigation.PaywallRoute
import com.iching.ai.navigation.SettingsRoute
import com.iching.ai.navigation.SiamSiPickRoute
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.navigation.YearAskRoute
import com.iching.ai.navigation.YearRoute
import com.iching.ai.navigation.cachedWhileTransitioning
import com.iching.ai.session.AppSession
import com.iching.ai.ui.components.LocalPageMoving
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.zodiacYearLabel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Every page of the app and how it moves to the others. The wiring stays in the shell, not in the feature
// modules: pages from different features share view models through Home's back stack entry and open each
// other's routes, and a feature module never depends on another one.

/** "Back to home" at the end of a reading: Home when it is under this page, else just back. */
internal fun NavController.homeFrom(entry: NavBackStackEntry) {
    if (entry.lifecycle.currentState != Lifecycle.State.RESUMED) return
    if (!popBackStack<HomeRoute>(inclusive = false)) popBackStack()
}

/**
 * Pops [entry] only while it is the settled top screen. A second tap on a back button lands during
 * the exit transition, and popping again would remove the screen below, even Home, leaving it blank.
 */
internal fun NavController.popFrom(entry: NavBackStackEntry) {
    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) popBackStack()
}

internal inline fun <reified T : Any> NavGraphBuilder.screen(noinline content: @Composable (NavBackStackEntry) -> Unit) {
    composable<T> { entry ->
        val transition = this.transition
        CompositionLocalProvider(LocalPageMoving provides { transition.isRunning }) {
            Box(Modifier.fillMaxSize().cachedWhileTransitioning(this)) { content(entry) }
        }
    }
}

/** Home and the ways of asking it opens: I Ching, Siam Si and the daily hexagram. */
internal fun NavGraphBuilder.askingScreens(nav: NavController, openLink: (PosterLink) -> Unit) {
    screen<HomeRoute> {
        HomeScreen(
            viewModel = koinViewModel(),
            siamsiEnabled = koinViewModel<SiamSiHomeViewModel>().enabled,
            onOpenIChing = { nav.navigate(IChingRoute()) { launchSingleTop = true } },
            onOpenSiamSi = { nav.navigate(SiamSiPickRoute()) { launchSingleTop = true } },
            onOpenDaily = { nav.navigate(DailyRoute) { launchSingleTop = true } },
            onOpenYear = { nav.navigate(YearRoute) { launchSingleTop = true } },
            onOpenLink = openLink,
        )
    }
    // Both pages share Home's view models, which live as long as Home does: one poster popup, one
    // pre-cast sheet that survives the paywall, and Siam Si's server state loaded once.
    screen<IChingRoute> { entry ->
        val home = remember(entry) { nav.getBackStackEntry<HomeRoute>() }
        val route = entry.toRoute<IChingRoute>()
        IChingScreen(
            viewModel = koinViewModel(viewModelStoreOwner = home),
            initialQuestion = route.question,
            initialCategory = route.category,
            onBack = { nav.popFrom(entry) },
            onCast = { question, category -> nav.navigate(DivinationRoute(question, category?.wire)) },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
        )
    }
    screen<SiamSiPickRoute> { entry ->
        val home = remember(entry) { nav.getBackStackEntry<HomeRoute>() }
        val siamsi: SiamSiHomeViewModel = koinViewModel(viewModelStoreOwner = home)
        LaunchedEffect(entry) { siamsi.onChosenFromHome() }
        SiamSiPickScreen(
            viewModel = siamsi,
            initialSetId = entry.toRoute<SiamSiPickRoute>().setId,
            onBack = { nav.popFrom(entry) },
            onDraw = { nav.navigate(it) },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
        )
    }
    screen<SiamSiRoute> { entry ->
        val route = entry.toRoute<SiamSiRoute>()
        SiamSiScreen(
            viewModel = koinViewModel { parametersOf(route) },
            onBack = { nav.popFrom(entry) },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
            onHome = { nav.homeFrom(entry) },
            onCloseCard = { if (route.journalId != null) nav.popFrom(entry) else nav.homeFrom(entry) },
        )
    }
    screen<DailyRoute> { entry ->
        DailyScreen(
            viewModel = koinViewModel(),
            onBack = { nav.popFrom(entry) },
            onOpenHexagram = { nav.navigate(HexagramRoute(it)) },
            onOpenLink = openLink,
            onOpenYear = { nav.navigate(YearRoute) },
        )
    }
}

/** The year's hexagram and asking the hermit about the year. */
internal fun NavGraphBuilder.yearScreens(nav: NavController) {
    screen<YearRoute> { entry ->
        val session = koinInject<AppSession>()
        val yearViewModel: YearViewModel = koinViewModel()
        val yearState by yearViewModel.state.collectAsStateWithLifecycle()
        var sharing by remember { mutableStateOf(false) }
        YearHexagramScreen(
            viewModel = yearViewModel,
            onBack = { nav.popFrom(entry) },
            onOpenHexagram = { nav.navigate(HexagramRoute(it)) },
            onShare = { sharing = true },
            onAskHermit = {
                val year = (yearState as? YearUi.Result)?.year
                if (year != null) {
                    session.log("year_ai_tap", mapOf("campaign_id" to campaignIdFor(session.status.value.campaign, year)))
                    nav.navigate(YearAskRoute(year))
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
    screen<YearAskRoute> { entry ->
        val year = entry.toRoute<YearAskRoute>().year
        AskYearScreen(
            viewModel = koinViewModel(),
            onBack = { nav.popFrom(entry) },
            onCast = { question ->
                // Replaces the question screen. Closing the reading's card goes Home, like any new reading.
                nav.navigate(DivinationRoute(question, QuestionCategory.NEWYEAR.wire, yearOf = year)) {
                    popUpTo<YearAskRoute> { inclusive = true }
                }
            },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
        )
    }
}

/** A reading, and the library of hexagrams it links to. */
internal fun NavGraphBuilder.readingScreens(nav: NavController) {
    screen<DivinationRoute> { entry ->
        val route = entry.toRoute<DivinationRoute>()
        DivinationScreen(
            viewModel = koinViewModel {
                parametersOf(*listOfNotNull<Any>(route.question, QuestionCategory.fromWire(route.category), route.resumeId, route.yearOf).toTypedArray())
            },
            onBack = { nav.popFrom(entry) },
            onOpenHexagram = { nav.navigate(HexagramRoute(it)) },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
            onDone = { nav.homeFrom(entry) },
            // A reading reopened from the journal closes back to the journal; a new one closes to Home.
            onCloseCard = { if (route.resumeId != null) nav.popFrom(entry) else nav.homeFrom(entry) },
        )
    }
    screen<LibraryRoute> {
        LibraryScreen(viewModel = koinViewModel(), onOpenHexagram = { nav.navigate(HexagramRoute(it)) })
    }
    screen<HexagramRoute> { entry ->
        val route = entry.toRoute<HexagramRoute>()
        HexagramDetailScreen(
            viewModel = koinViewModel(key = "hexagram-${route.id}") { parametersOf(route.id) },
            onBack = { nav.popFrom(entry) },
        )
    }
}

/** The journal and one entry in it. */
internal fun NavGraphBuilder.journalScreens(nav: NavController, openHomeTab: () -> Unit) {
    screen<JournalRoute> {
        JournalScreen(
            viewModel = koinViewModel(),
            onOpenEntry = { nav.navigate(JournalEntryRoute(it)) },
            onAction = { action ->
                when (action) {
                    is JournalAction.AskAgain -> nav.navigate(action.route)
                    is JournalAction.HearHermit -> nav.navigate(action.route)
                    is JournalAction.DrawAgain -> nav.navigate(action.route)
                    is JournalAction.Interpret -> nav.navigate(action.route)
                }
            },
            onStartIching = { nav.navigate(IChingRoute()) },
            onStartSiamsi = { nav.navigate(SiamSiPickRoute()) },
            onStartCasting = { openHomeTab() },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
        )
    }
    screen<JournalEntryRoute> { entry ->
        val route = entry.toRoute<JournalEntryRoute>()
        JournalEntryScreen(
            viewModel = koinViewModel { parametersOf(route.id) },
            onBack = { nav.popFrom(entry) },
            onOpenHexagram = { nav.navigate(HexagramRoute(it)) },
            onInterpretSiamSi = { route ->
                nav.navigate(route) { popUpTo<JournalEntryRoute> { inclusive = true } }
            },
            onAskHermit = { reading ->
                // Replaces the entry: once the hermit has spoken, back leads to the refreshed journal.
                nav.navigate(DivinationRoute(reading.question, reading.category?.wire, resumeId = reading.id)) {
                    popUpTo<JournalEntryRoute> { inclusive = true }
                }
            },
        )
    }
}

/** Settings and the pages it opens. */
internal fun NavGraphBuilder.settingsScreens(nav: NavController, openHomeTab: () -> Unit) {
    screen<SettingsRoute> {
        SettingsScreen(
            viewModel = koinViewModel(),
            onAccountDeleted = { openHomeTab() },
            onOpenPaywall = { nav.navigate(PaywallRoute) },
            onOpenYear = { nav.navigate(YearRoute) },
            onOpenGuide = { nav.navigate(GuideRoute) },
            onOpenLanguage = { nav.navigate(LanguageSettingsRoute) },
        )
    }
    screen<LanguageSettingsRoute> { entry ->
        LanguageSettingsScreen(viewModel = koinViewModel(), onBack = { nav.popFrom(entry) })
    }
    screen<GuideRoute> { entry ->
        GuideScreen(onClose = { nav.popFrom(entry) })
    }
    screen<PaywallRoute> { entry ->
        PaywallScreen(viewModel = koinViewModel(), onClose = { nav.popFrom(entry) })
    }
}
