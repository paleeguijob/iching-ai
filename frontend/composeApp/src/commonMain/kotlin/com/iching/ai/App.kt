package com.iching.ai

import androidx.compose.ui.text.style.TextOverflow
import com.iching.ai.ui.strings.HomeStrings
import com.iching.ai.ui.theme.LocalTabBarHeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import com.iching.ai.ui.theme.ZenSpacing
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import com.iching.ai.ui.strings.AppLanguageHolder
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.languageReady
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.zodiacYearLabel
import com.iching.ai.ui.strings.stringsFor
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.iching.ai.feature.daily.DailyScreen
import com.iching.ai.feature.divination.DivinationScreen
import com.iching.ai.feature.home.AskYearScreen
import com.iching.ai.feature.home.HomeScreen
import com.iching.ai.feature.home.IChingScreen
import com.iching.ai.feature.siamsi.SiamSiHomeViewModel
import com.iching.ai.feature.siamsi.SiamSiPickScreen
import com.iching.ai.navigation.IChingRoute
import com.iching.ai.navigation.SiamSiPickRoute
import com.iching.ai.feature.journal.JournalEntryScreen
import com.iching.ai.feature.journal.JournalScreen
import com.iching.ai.feature.library.HexagramDetailScreen
import com.iching.ai.feature.library.LibraryScreen
import com.iching.ai.feature.settings.SettingsScreen
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.navigation.DailyRoute
import com.iching.ai.navigation.DivinationRoute
import com.iching.ai.navigation.HexagramRoute
import com.iching.ai.navigation.HomeRoute
import com.iching.ai.navigation.JournalEntryRoute
import com.iching.ai.navigation.JournalRoute
import com.iching.ai.navigation.LibraryRoute
import com.iching.ai.navigation.PaywallRoute
import com.iching.ai.navigation.GuideRoute
import com.iching.ai.navigation.PendingNavigation
import com.iching.ai.navigation.SettingsRoute
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.feature.siamsi.SiamSiScreen
import com.iching.ai.navigation.YearAskRoute
import com.iching.ai.navigation.YearRoute
import com.iching.ai.feature.share.ShareCardSheet
import com.iching.ai.feature.share.yearShareContent
import com.iching.ai.feature.year.YearHexagramScreen
import com.iching.ai.feature.year.YearUi
import com.iching.ai.feature.year.YearViewModel
import com.iching.ai.navigation.cachedWhileTransitioning
import com.iching.ai.navigation.platformNavTransitions
import com.iching.ai.feature.onboarding.OnboardingScreen
import com.iching.ai.feature.onboarding.LanguagePickScreen
import com.iching.ai.feature.settings.LanguageSettingsScreen
import com.iching.ai.domain.model.needsLanguagePick
import com.iching.ai.navigation.LanguageSettingsRoute
import com.iching.ai.feature.onboarding.GuideScreen
import com.iching.ai.feature.paywall.PaywallScreen
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.campaignIdFor
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.session.AppSession
import org.koin.compose.koinInject
import kotlinx.coroutines.launch
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenTheme
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.reflect.KClass

private data class TopLevelTab(val route: Any, val routeClass: KClass<*>, val label: (HomeStrings) -> String, val icon: ImageVector)

private val TABS = listOf(
    TopLevelTab(HomeRoute, HomeRoute::class, { it.tabAsk }, Icons.Outlined.Spa),
    TopLevelTab(LibraryRoute, LibraryRoute::class, { it.tabLibrary }, Icons.AutoMirrored.Outlined.MenuBook),
    TopLevelTab(JournalRoute, JournalRoute::class, { it.tabJournal }, Icons.Outlined.HistoryEdu),
)

@Composable
fun App() {
    val observeSettings = koinInject<ObserveSettingsUseCase>()
    val settings by remember { observeSettings() }.collectAsState(initial = null)
    val current = settings
    SideEffect { current?.let { ZenColors.useTheme(it.selectedTheme) } }
    val languageHolder = koinInject<AppLanguageHolder>()
    val language by languageHolder.language.collectAsState()
    val englishEnabled by languageHolder.englishEnabled.collectAsState()
    ZenTheme {
      CompositionLocalProvider(LocalStrings provides stringsFor(language), LocalAppLanguage provides language) {
        val updateSettings = koinInject<UpdateSettingsUseCase>()
        val session = koinInject<AppSession>()
        val scope = rememberCoroutineScope()
        val ready = languageReady(current, englishEnabled, language)
        // Held back until the language reflects the settings: the first value is a Thai placeholder.
        LaunchedEffect(language, ready) { if (ready) session.setUserProperty("app_lang", language.wire) }
        // Home tells the launch logo when it is whole; the first-launch pages need nothing more than the settings.
        val firstLaunchPage = current != null && ready && (current.needsLanguagePick(englishEnabled) || !current.onboardingAccepted)
        LaunchedEffect(firstLaunchPage) { if (firstLaunchPage) StartupGate.markReady() }
        when {
            current == null || !ready -> Box(Modifier.fillMaxSize().background(ZenColors.PaperCream))
            current.needsLanguagePick(englishEnabled) -> LanguagePickScreen(onPick = { lang ->
                scope.launch { updateSettings { it.copy(language = lang) } }
                session.log("language_selected", mapOf("lang" to lang.wire, "source" to "first_launch"))
            })
            !current.onboardingAccepted -> OnboardingScreen(onAccept = {
                scope.launch { updateSettings { it.copy(onboardingAccepted = true) } }
            })
            else -> {
                LaunchedEffect(Unit) { session.start() }
                // A new language rebuilds everything below, which is what returns the app to Home after a switch.
                key(language) { MainNavigation() }
            }
        }
      }
    }
}

/**
 * Pops [entry] only while it is the settled top screen. A second tap on a back button lands during
 * the exit transition, and popping again would remove the screen below, even Home, leaving it blank.
 */
/** "Back to home" at the end of a reading: Home when it is under this page, else just back. */
private fun NavController.homeFrom(entry: NavBackStackEntry) {
    if (entry.lifecycle.currentState != Lifecycle.State.RESUMED) return
    if (!popBackStack<HomeRoute>(inclusive = false)) popBackStack()
}

private fun NavController.popFrom(entry: NavBackStackEntry) {
    if (entry.lifecycle.currentState == Lifecycle.State.RESUMED) popBackStack()
}

private inline fun <reified T : Any> NavGraphBuilder.screen(noinline content: @Composable (NavBackStackEntry) -> Unit) {
    composable<T> { entry ->
        Box(Modifier.fillMaxSize().cachedWhileTransitioning(this)) { content(entry) }
    }
}

@Composable
private fun MainNavigation() {
    run {
        val nav = rememberNavController()
        val backStack by nav.currentBackStackEntryAsState()
        val destination = backStack?.destination
        val currentTab = TABS.firstOrNull { tab -> destination?.hasRoute(tab.routeClass) == true }

        fun openTab(tab: TopLevelTab) {
            nav.navigate(tab.route) {
                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }

        /** Where a poster leads; the library and journal are tabs, so they open the way the tab bar does. */
        fun openLink(link: PosterLink) = when (link) {
            PosterLink.PAYWALL -> nav.navigate(PaywallRoute)
            PosterLink.DAILY -> nav.navigate(DailyRoute) { launchSingleTop = true }
            PosterLink.YEAR -> nav.navigate(YearRoute)
            PosterLink.LIBRARY -> openTab(TABS[1])
            PosterLink.JOURNAL -> openTab(TABS[2])
        }

        val pendingDaily by PendingNavigation.daily.collectAsState()
        LaunchedEffect(pendingDaily) {
            if (pendingDaily) {
                nav.navigate(DailyRoute) { launchSingleTop = true }
                PendingNavigation.consumeDaily()
            }
        }

        val pendingYear by PendingNavigation.year.collectAsState()
        LaunchedEffect(pendingYear) {
            if (pendingYear) {
                nav.navigate(YearRoute) { launchSingleTop = true }
                PendingNavigation.consumeYear()
            }
        }

        val focusManager = LocalFocusManager.current

        // Tapping empty space hides the keyboard. Buttons and text fields consume their own taps,
        // and a scroll cancels the gesture, so neither reaches this.
        val density = LocalDensity.current
        var tabBarHeight by remember { mutableStateOf(ZenSpacing.tabBar) }
        Box(
            Modifier
                .fillMaxSize()
                .background(ZenColors.PaperCream)
                .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
        ) {
            CompositionLocalProvider(LocalTabBarHeight provides tabBarHeight) {
            NavHost(
                nav,
                startDestination = HomeRoute,
                modifier = Modifier.fillMaxSize(),
                enterTransition = platformNavTransitions.enter,
                exitTransition = platformNavTransitions.exit,
                popEnterTransition = platformNavTransitions.popEnter,
                popExitTransition = platformNavTransitions.popExit,
                predictivePopEnterTransition = platformNavTransitions.predictivePopEnter,
                predictivePopExitTransition = platformNavTransitions.predictivePopExit,
            ) {
                screen<HomeRoute> {
                    HomeScreen(
                        viewModel = koinViewModel(),
                        siamsi = koinViewModel(),
                        onOpenIChing = { nav.navigate(IChingRoute) { launchSingleTop = true } },
                        onOpenSiamSi = { nav.navigate(SiamSiPickRoute) { launchSingleTop = true } },
                        onOpenSettings = { nav.navigate(SettingsRoute) },
                        onOpenDaily = { nav.navigate(DailyRoute) { launchSingleTop = true } },
                        onOpenYear = { nav.navigate(YearRoute) { launchSingleTop = true } },
                        onOpenLink = ::openLink,
                    )
                }
                // Both pages share Home's view models, which live as long as Home does: one poster popup, one
                // pre-cast sheet that survives the paywall, and Siam Si's server state loaded once.
                screen<IChingRoute> { entry ->
                    val home = remember(entry) { nav.getBackStackEntry<HomeRoute>() }
                    IChingScreen(
                        viewModel = koinViewModel(viewModelStoreOwner = home),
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
                    )
                }
                screen<DailyRoute> { entry ->
                    DailyScreen(
                        viewModel = koinViewModel(),
                        onBack = { nav.popFrom(entry) },
                        onOpenHexagram = { nav.navigate(HexagramRoute(it)) },
                        onOpenLink = ::openLink,
                        onOpenYear = { nav.navigate(YearRoute) },
                    )
                }
                screen<YearRoute> { entry ->
                    val session = koinInject<AppSession>()
                    val yearViewModel: YearViewModel = koinViewModel()
                    val yearState by yearViewModel.state.collectAsState()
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
                            // Replaces the question screen: back from the reading leads to the year hexagram.
                            nav.navigate(DivinationRoute(question, QuestionCategory.NEWYEAR.wire, yearOf = year)) {
                                popUpTo<YearAskRoute> { inclusive = true }
                            }
                        },
                        onOpenPaywall = { nav.navigate(PaywallRoute) },
                    )
                }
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
                screen<JournalRoute> {
                    JournalScreen(
                        viewModel = koinViewModel(),
                        onOpenEntry = { nav.navigate(JournalEntryRoute(it)) },
                        onStartCasting = { openTab(TABS.first()) },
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
                screen<SettingsRoute> { entry ->
                    SettingsScreen(
                        viewModel = koinViewModel(),
                        onBack = { nav.popFrom(entry) },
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

            }
            AnimatedVisibility(
                visible = currentTab != null,
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                ZenTabBar(
                    selected = currentTab,
                    onSelect = ::openTab,
                    modifier = Modifier.onSizeChanged { tabBarHeight = with(density) { it.height.toDp() } },
                )
            }
        }
    }
}

/** Flat full-width tab bar; the open tab is inked and marked with a small cinnabar dot. */
@Composable
private fun ZenTabBar(selected: TopLevelTab?, onSelect: (TopLevelTab) -> Unit, modifier: Modifier = Modifier) {
    val edge = ZenColors.current.outlineVariant
    Row(
        modifier
            .fillMaxWidth()
            .background(ZenColors.PaperMid.copy(alpha = 0.92f))
            .drawBehind { drawLine(edge, Offset.Zero, Offset(size.width, 0f), strokeWidth = 1.dp.toPx()) }
            .navigationBarsPadding()
            .heightIn(min = ZenSpacing.tabBar)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TABS.forEach { tab ->
            val tabLabel = tab.label(LocalStrings.current.home)
            val isSelected = tab == selected
            val tint = if (isSelected) ZenColors.InkBlack else ZenColors.InkFaint
            Column(
                Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(tab) }
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(tab.icon, contentDescription = tabLabel, tint = tint, modifier = Modifier.size(20.dp))
                Text(tabLabel, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .size(4.dp)
                        .background(if (isSelected) ZenColors.CinnabarRed else Color.Transparent, RoundedCornerShape(1.dp)),
                )
            }
        }
    }
}
