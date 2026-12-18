package com.iching.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.ui.NavDisplay
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.model.needsLanguagePick
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.feature.home.HomeViewModel
import com.iching.ai.feature.onboarding.LanguagePickScreen
import com.iching.ai.feature.onboarding.OnboardingScreen
import com.iching.ai.feature.siamsi.SiamSiHomeViewModel
import com.iching.ai.navigation.DailyRoute
import com.iching.ai.navigation.HomeRoute
import com.iching.ai.navigation.JournalEntryRoute
import com.iching.ai.navigation.JournalRoute
import com.iching.ai.navigation.LibraryRoute
import com.iching.ai.navigation.ListDetailSceneStrategy
import com.iching.ai.navigation.NavScope
import com.iching.ai.navigation.Navigator
import com.iching.ai.navigation.PaywallRoute
import com.iching.ai.navigation.PendingNavigation
import com.iching.ai.navigation.SettingsRoute
import com.iching.ai.navigation.YearRoute
import com.iching.ai.navigation.WishRoute
import com.iching.ai.navigation.betweenFolds
import com.iching.ai.navigation.platformNavTransitions
import com.iching.ai.navigation.rememberNavigationState
import com.iching.ai.navigation.toEntries
import com.iching.ai.session.AppSession
import com.iching.ai.ui.components.InkTab
import com.iching.ai.ui.components.InkTabBar
import com.iching.ai.ui.components.InkTabRail
import com.iching.ai.ui.components.TabGlyph
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.LocalSideBack
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.PageFrame
import com.iching.ai.ui.layout.SideBackButton
import com.iching.ai.ui.layout.SideBackState
import com.iching.ai.ui.layout.SideEdge
import com.iching.ai.ui.layout.SideStrip
import com.iching.ai.ui.layout.TallColumnWidth
import com.iching.ai.ui.layout.windowLayout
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
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

private data class TopLevelTab(val route: NavKey, val label: (HomeStrings) -> String, val glyph: TabGlyph)

private val TABS = listOf(
    TopLevelTab(HomeRoute, { it.tabAsk }, TabGlyph.HOME),
    TopLevelTab(LibraryRoute, { it.tabLibrary }, TabGlyph.BOOK),
    TopLevelTab(JournalRoute, { it.tabJournal }, TabGlyph.NOTEBOOK),
    TopLevelTab(SettingsRoute, { it.tabMore }, TabGlyph.MORE),
)

private val TOP_LEVEL_ROUTES: Set<NavKey> = TABS.mapTo(linkedSetOf()) { it.route }

@Composable
fun App() {
    val observeSettings = koinInject<ObserveSettingsUseCase>()
    val settings by remember { observeSettings() }.collectAsStateWithLifecycle(initialValue = null)
    val current = settings
    val languageHolder = koinInject<AppLanguageHolder>()
    val language by languageHolder.language.collectAsStateWithLifecycle()
    val englishEnabled by languageHolder.englishEnabled.collectAsStateWithLifecycle()
    ZenTheme(theme = current?.selectedTheme) {
        CompositionLocalProvider(LocalStrings provides stringsFor(language), LocalAppLanguage provides language) {
            ProvideWindowLayout {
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
                    current.needsLanguagePick(englishEnabled) -> PageFrame {
                        LanguagePickScreen(onPick = { lang ->
                            scope.launch { updateSettings { it.copy(language = lang) } }
                            session.log("language_selected", mapOf("lang" to lang.wire, "source" to "first_launch"))
                        })
                    }
                    !current.onboardingAccepted -> PageFrame {
                        OnboardingScreen(onAccept = { scope.launch { updateSettings { it.copy(onboardingAccepted = true) } } })
                    }
                    else -> {
                        LaunchedEffect(Unit) { session.start() }
                        // A new language rebuilds everything below, which is what returns the app to Home after a switch.
                        key(language) { MainNavigation() }
                    }
                }
            }
        }
    }
}

private fun SideStrip.alignment(top: Boolean): Alignment = when (edge) {
    SideEdge.LEFT -> if (top) AbsoluteAlignment.TopLeft else AbsoluteAlignment.BottomLeft
    SideEdge.RIGHT -> if (top) AbsoluteAlignment.TopRight else AbsoluteAlignment.BottomRight
}

/**
 * Works out the layout once for the whole app, first-launch pages included. [content] keeps its place in the
 * composition whatever the layout is, so folding the phone rearranges the pages without starting them over.
 */
@Composable
private fun ProvideWindowLayout(content: @Composable () -> Unit) {
    val posture = rememberDevicePosture()
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val safe = WindowInsets.safeDrawing
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val layout = windowLayout(
            width = maxWidth,
            height = maxHeight,
            posture = posture,
            safeLeft = with(density) { safe.getLeft(this, direction).toDp() },
            safeRight = with(density) { safe.getRight(this, direction).toDp() },
            stripInBook = stripInBook,
        )
        val strip = layout.strip
        val sideBack = remember { SideBackState() }
        CompositionLocalProvider(
            LocalWindowLayout provides layout,
            LocalLayoutMode provides layout.mode,
            LocalSideBack provides sideBack,
            content = content,
        )
        if (strip?.onEveryPage == true) {
            Box(Modifier.align(strip.alignment(top = true)).padding(top = strip.top).width(strip.width), contentAlignment = Alignment.TopCenter) {
                SideBackButton(sideBack)
            }
        }
    }
}

private fun Scene<NavKey>.isTabScene(): Boolean =
    metadata.containsKey(TAB_ENTRY_METADATA_KEY)

/** The move is from one tab to another or the same page folded, not a page pushed over a tab or popped back to it. */
private fun NavScope.standsInPlace(): Boolean = (initialState.isTabScene() && targetState.isTabScene()) || betweenFolds()

@Composable
private fun MainNavigation() {
    val navigationState = rememberNavigationState(
        startRoute = HomeRoute,
        topLevelRoutes = TOP_LEVEL_ROUTES,
    )
    val navigator = remember(navigationState) { Navigator(navigationState) }
    val twoPanes = LocalLayoutMode.current == LayoutMode.BOOK
    val sceneStrategies = remember(twoPanes) { listOf(ListDetailSceneStrategy(enabled = twoPanes)) }
    // A list with its detail beside it is still the tab's own page.
    val tabInView = if (twoPanes && navigationState.openDetail != null) navigationState.topLevelRoute else navigator.currentRoute
    val currentTab = TABS.firstOrNull { it.route == tabInView }

    // Shared across Home, I Ching, and Siam Si Pick so poster popup, pre-cast sheet, and Siam Si sets survive Paywall.
    val homeViewModel: HomeViewModel = koinViewModel()
    val siamSiHomeViewModel: SiamSiHomeViewModel = koinViewModel()

    /** Where a poster leads; the library and journal are tabs, so they open the way the tab bar does. */
    fun openLink(link: PosterLink) = when (link) {
        PosterLink.PAYWALL -> navigator.navigate(PaywallRoute)
        PosterLink.DAILY -> navigator.navigate(DailyRoute, singleTop = true)
        PosterLink.YEAR -> navigator.navigate(YearRoute)
        PosterLink.LIBRARY -> navigator.openTab(LibraryRoute)
        PosterLink.JOURNAL -> navigator.openTab(JournalRoute)
        PosterLink.WISH -> navigator.navigate(WishRoute(), singleTop = true)
    }

    val pendingDaily by PendingNavigation.daily.collectAsStateWithLifecycle()
    LaunchedEffect(pendingDaily) {
        if (pendingDaily) {
            navigator.navigate(DailyRoute, singleTop = true)
            PendingNavigation.consumeDaily()
        }
    }

    val pendingWish by PendingNavigation.wish.collectAsStateWithLifecycle()
    LaunchedEffect(pendingWish) {
        pendingWish?.let { id ->
            navigator.openTab(JournalRoute)
            navigator.openDetail(JournalEntryRoute(id))
            PendingNavigation.consumeWish()
        }
    }

    val pendingYear by PendingNavigation.year.collectAsStateWithLifecycle()
    LaunchedEffect(pendingYear) {
        if (pendingYear) {
            navigator.navigate(YearRoute, singleTop = true)
            PendingNavigation.consumeYear()
        }
    }

    val entryProvider = remember(navigator, homeViewModel, siamSiHomeViewModel) {
        appEntryProvider(navigator, homeViewModel, siamSiHomeViewModel, ::openLink)
    }

    val focusManager = LocalFocusManager.current

    // Tapping empty space hides the keyboard. Buttons and text fields consume their own taps,
    // and a scroll cancels the gesture, so neither reaches this.
    val density = LocalDensity.current
    var tabBarHeight by remember { mutableStateOf(ZenSpacing.tabBar) }
    val layout = LocalWindowLayout.current
    val strip = layout.strip
    // Beside the pages instead of under them, the bar leaves their foot free but for the system's own bar.
    val footHeight = if (strip == null) tabBarHeight else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Box(
        Modifier
            .fillMaxSize()
            .background(ZenColors.PaperCream)
            .pointerInput(Unit) { detectTapGestures { focusManager.clearFocus() } },
    ) {
        CompositionLocalProvider(LocalTabBarHeight provides footHeight) {
            NavDisplay(
                entries = navigationState.toEntries(entryProvider),
                sceneStrategies = sceneStrategies,
                onBack = { navigator.goBack(twoPanes) },
                modifier = Modifier.fillMaxSize(),
                // Tabs sit side by side, so moving between them cross-fades; every other page is a push.
                transitionSpec = {
                    if (standsInPlace()) {
                        fadeIn(ZenMotion.fadeIn()) togetherWith fadeOut(ZenMotion.fadeOut())
                    } else {
                        platformNavTransitions.transitionSpec(this)
                    }
                },
                popTransitionSpec = {
                    if (standsInPlace()) {
                        fadeIn(ZenMotion.fadeIn()) togetherWith fadeOut(ZenMotion.fadeOut())
                    } else {
                        platformNavTransitions.popTransitionSpec(this)
                    }
                },
                predictivePopTransitionSpec = { swipeEdge ->
                    if (standsInPlace()) {
                        fadeIn(ZenMotion.fadeIn()) togetherWith fadeOut(ZenMotion.fadeOut())
                    } else {
                        platformNavTransitions.predictivePopTransitionSpec(this, swipeEdge)
                    }
                },
            )
        }
        // The tab bar belongs to the tab pages: it leaves with them when a page is pushed over them, drifting
        // and fading as they do, and comes back with them.
        AnimatedVisibility(
            visible = currentTab != null,
            enter = slideInHorizontally(ZenMotion.push()) { -it / ZenMotion.PARALLAX } + fadeIn(ZenMotion.push()),
            exit = slideOutHorizontally(ZenMotion.push()) { -it / ZenMotion.PARALLAX } + fadeOut(tween(ZenMotion.FADE_OUT_MILLIS)),
            modifier = Modifier
                .align(
                    when {
                        strip == null -> Alignment.BottomCenter
                        strip.onEveryPage -> strip.alignment(top = false)
                        else -> AbsoluteAlignment.CenterLeft
                    },
                )
                .semantics {
                    isTraversalGroup = true
                    traversalIndex = 2f
                },
        ) {
            if (strip != null) {
                ZenTabRail(selected = currentTab, strip = strip, onSelect = { navigator.openTab(it.route) })
            } else {
                ZenTabBar(
                    selected = currentTab,
                    onSelect = { navigator.openTab(it.route) },
                    modifier = Modifier
                        .then(if (layout.mode == LayoutMode.TALL) Modifier.widthIn(max = TallColumnWidth) else Modifier)
                        .onSizeChanged { tabBarHeight = with(density) { it.height.toDp() } },
                )
            }
        }
    }
}

/** The floating ink tab bar (see [InkTabBar]). */
@Composable
private fun ZenTabBar(selected: TopLevelTab?, onSelect: (TopLevelTab) -> Unit, modifier: Modifier = Modifier) {
    val home = LocalStrings.current.home
    val tabs = remember(home) { TABS.map { InkTab(it.glyph, it.label(home)) } }
    InkTabBar(
        tabs = tabs,
        selectedIndex = TABS.indexOf(selected),
        onSelect = { onSelect(TABS[it]) },
        modifier = modifier,
    )
}

/** How far the rail stands from the foot of the window in the system's strip. */
private val RAIL_FOOT = 32.dp

/** The tab bar standing in the side strip: at its foot under the clock on iOS, half way up on Android. */
@Composable
private fun ZenTabRail(selected: TopLevelTab?, strip: SideStrip, onSelect: (TopLevelTab) -> Unit) {
    val home = LocalStrings.current.home
    val tabs = remember(home) { TABS.map { InkTab(it.glyph, it.label(home)) } }
    val place = if (strip.onEveryPage) {
        Modifier.padding(bottom = RAIL_FOOT)
    } else {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Left + WindowInsetsSides.Vertical))
    }
    Box(place.width(strip.width), contentAlignment = Alignment.Center) {
        InkTabRail(tabs = tabs, selectedIndex = TABS.indexOf(selected), onSelect = { onSelect(TABS[it]) })
    }
}
