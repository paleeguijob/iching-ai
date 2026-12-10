package com.iching.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.model.needsLanguagePick
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.feature.onboarding.LanguagePickScreen
import com.iching.ai.feature.onboarding.OnboardingScreen
import com.iching.ai.navigation.DailyRoute
import com.iching.ai.navigation.HomeRoute
import com.iching.ai.navigation.JournalRoute
import com.iching.ai.navigation.LibraryRoute
import com.iching.ai.navigation.NavScope
import com.iching.ai.navigation.PaywallRoute
import com.iching.ai.navigation.PendingNavigation
import com.iching.ai.navigation.SettingsRoute
import com.iching.ai.navigation.YearRoute
import com.iching.ai.navigation.platformNavTransitions
import com.iching.ai.session.AppSession
import com.iching.ai.ui.components.InkTab
import com.iching.ai.ui.components.InkTabBar
import com.iching.ai.ui.components.TabGlyph
import com.iching.ai.ui.strings.AppLanguageHolder
import com.iching.ai.ui.strings.HomeStrings
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.languageReady
import com.iching.ai.ui.strings.stringsFor
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenMotion
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.theme.ZenTheme
import kotlin.reflect.KClass
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

private data class TopLevelTab(val route: Any, val routeClass: KClass<*>, val label: (HomeStrings) -> String, val glyph: TabGlyph)

private val TABS = listOf(
    TopLevelTab(HomeRoute, HomeRoute::class, { it.tabAsk }, TabGlyph.HOME),
    TopLevelTab(LibraryRoute, LibraryRoute::class, { it.tabLibrary }, TabGlyph.BOOK),
    TopLevelTab(JournalRoute, JournalRoute::class, { it.tabJournal }, TabGlyph.NOTEBOOK),
    TopLevelTab(SettingsRoute, SettingsRoute::class, { it.tabMore }, TabGlyph.MORE),
)

@Composable
fun App() {
    val observeSettings = koinInject<ObserveSettingsUseCase>()
    val settings by remember { observeSettings() }.collectAsStateWithLifecycle(initialValue = null)
    val current = settings
    SideEffect { current?.let { ZenColors.useTheme(it.selectedTheme) } }
    val languageHolder = koinInject<AppLanguageHolder>()
    val language by languageHolder.language.collectAsStateWithLifecycle()
    val englishEnabled by languageHolder.englishEnabled.collectAsStateWithLifecycle()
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

/** The move is from one tab to another, not a page pushed over a tab or popped back to it. */
private fun NavScope.betweenTabs(): Boolean =
    TABS.any { initialState.destination.hasRoute(it.routeClass) } && TABS.any { targetState.destination.hasRoute(it.routeClass) }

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

        val pendingDaily by PendingNavigation.daily.collectAsStateWithLifecycle()
        LaunchedEffect(pendingDaily) {
            if (pendingDaily) {
                nav.navigate(DailyRoute) { launchSingleTop = true }
                PendingNavigation.consumeDaily()
            }
        }

        val pendingYear by PendingNavigation.year.collectAsStateWithLifecycle()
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
                // Tabs sit side by side, so moving between them cross-fades; every other page is a push.
                enterTransition = { if (betweenTabs()) fadeIn(ZenMotion.fadeIn()) else platformNavTransitions.enter(this) },
                exitTransition = { if (betweenTabs()) fadeOut(ZenMotion.fadeOut()) else platformNavTransitions.exit(this) },
                popEnterTransition = { if (betweenTabs()) fadeIn(ZenMotion.fadeIn()) else platformNavTransitions.popEnter(this) },
                popExitTransition = { if (betweenTabs()) fadeOut(ZenMotion.fadeOut()) else platformNavTransitions.popExit(this) },
                predictivePopEnterTransition = platformNavTransitions.predictivePopEnter,
                predictivePopExitTransition = platformNavTransitions.predictivePopExit,
            ) {
                askingScreens(nav, ::openLink)
                yearScreens(nav)
                readingScreens(nav)
                journalScreens(nav, openHomeTab = { openTab(TABS.first()) })
                settingsScreens(nav, openHomeTab = { openTab(TABS.first()) })
            }

            }
            // The tab bar belongs to the tab pages: it leaves with them when a page is pushed over them, drifting
            // and fading as they do, and comes back with them.
            AnimatedVisibility(
                visible = currentTab != null,
                enter = slideInHorizontally(ZenMotion.push()) { -it / ZenMotion.PARALLAX } + fadeIn(ZenMotion.push()),
                exit = slideOutHorizontally(ZenMotion.push()) { -it / ZenMotion.PARALLAX } + fadeOut(tween(ZenMotion.FADE_OUT_MILLIS)),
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

/** The floating ink tab bar (see [InkTabBar]). */
@Composable
private fun ZenTabBar(selected: TopLevelTab?, onSelect: (TopLevelTab) -> Unit, modifier: Modifier = Modifier) {
    val home = LocalStrings.current.home
    InkTabBar(
        tabs = TABS.map { InkTab(it.glyph, it.label(home)) },
        selectedIndex = TABS.indexOf(selected),
        onSelect = { onSelect(TABS[it]) },
        modifier = modifier,
    )
}
