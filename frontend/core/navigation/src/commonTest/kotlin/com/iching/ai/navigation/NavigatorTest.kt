package com.iching.ai.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.PolymorphicSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NavigatorTest {

    private val tabs: List<NavKey> = listOf(HomeRoute, LibraryRoute, JournalRoute, SettingsRoute)

    private fun newNavigator(): Navigator {
        val state = NavigationState(
            startRoute = HomeRoute,
            topLevelRoute = mutableStateOf<NavKey>(HomeRoute),
            backStacks = tabs.associateWith { NavBackStack(it) },
        )
        return Navigator(state)
    }

    @Test
    fun switchingTabsPreservesIndependentBackStacks() {
        val nav = newNavigator()

        nav.navigate(IChingRoute("career"))
        assertEquals(IChingRoute("career"), nav.currentRoute)

        nav.openTab(LibraryRoute)
        assertEquals(LibraryRoute, nav.currentRoute)
        nav.navigate(HexagramRoute(1))
        assertEquals(HexagramRoute(1), nav.currentRoute)

        nav.openTab(HomeRoute)
        assertEquals(IChingRoute("career"), nav.currentRoute)

        nav.openTab(LibraryRoute)
        assertEquals(HexagramRoute(1), nav.currentRoute)
    }

    @Test
    fun singleTopPreventsDuplicateRouteAndUpdatesChangedArgs() {
        val nav = newNavigator()

        nav.navigate(IChingRoute("first"), singleTop = true)
        nav.navigate(IChingRoute("first"), singleTop = true)
        assertEquals(listOf<NavKey>(HomeRoute, IChingRoute("first")), nav.state.backStacks[HomeRoute]?.toList())

        nav.navigate(IChingRoute("second"), singleTop = true)
        assertEquals(listOf<NavKey>(HomeRoute, IChingRoute("second")), nav.state.backStacks[HomeRoute]?.toList())
    }

    @Test
    fun popIgnoresDuplicateTapForAlreadyPoppedRoute() {
        val nav = newNavigator()
        val detail = HexagramRoute(42)

        nav.openTab(LibraryRoute)
        nav.navigate(detail)
        assertEquals(detail, nav.currentRoute)

        nav.pop(detail)
        assertEquals(LibraryRoute, nav.currentRoute)

        // Second tap during exit transition must not pop underlying tab root or switch tabs.
        nav.pop(detail)
        assertEquals(LibraryRoute, nav.currentRoute)
        assertEquals(LibraryRoute, nav.state.topLevelRoute)
    }

    @Test
    fun replaceTopSwapsIntermediateScreen() {
        val nav = newNavigator()
        val reading = DivinationRoute("2026", "newyear", yearOf = 2026)

        nav.navigate(YearRoute)
        nav.navigate(YearAskRoute(2026))
        nav.replaceTop(reading)

        assertEquals(listOf<NavKey>(HomeRoute, YearRoute, reading), nav.state.backStacks[HomeRoute]?.toList())
        nav.goBack()
        assertEquals(YearRoute, nav.currentRoute)
    }

    @Test
    fun homeFromClearsCurrentAndHomeStacksAndGuardsDoubleTap() {
        val nav = newNavigator()
        val reading = DivinationRoute("love", "love")

        nav.openTab(JournalRoute)
        nav.navigate(IChingRoute("love", "love"))
        nav.navigate(reading)

        nav.homeFrom(reading)
        assertEquals(HomeRoute, nav.state.topLevelRoute)
        assertEquals(HomeRoute, nav.currentRoute)
        assertEquals(listOf<NavKey>(JournalRoute), nav.state.backStacks[JournalRoute]?.toList())

        // Duplicate call during exit must be a no-op.
        nav.homeFrom(reading)
        assertEquals(HomeRoute, nav.currentRoute)
    }

    @Test
    fun goBackReturnsToStartTabFromOtherTabRoot() {
        val nav = newNavigator()

        nav.openTab(SettingsRoute)
        nav.navigate(GuideRoute)
        nav.goBack()
        assertEquals(SettingsRoute, nav.currentRoute)

        nav.goBack()
        assertEquals(HomeRoute, nav.state.topLevelRoute)
        assertEquals(HomeRoute, nav.currentRoute)

        // Going back at start tab root keeps start tab intact.
        nav.goBack()
        assertEquals(listOf<NavKey>(HomeRoute), nav.state.backStacks[HomeRoute]?.toList())
    }

    @Test
    fun choosingAnotherRowReplacesTheDetail() {
        val nav = newNavigator()
        nav.openTab(LibraryRoute)

        nav.openDetail(HexagramRoute(1))
        assertEquals(HexagramRoute(1), nav.state.openDetail)
        nav.openDetail(HexagramRoute(2))

        assertEquals(listOf<NavKey>(LibraryRoute, HexagramRoute(2)), nav.state.backStacks[LibraryRoute]?.toList())
    }

    @Test
    fun onAPhoneBackFromDetailShowsTheList() {
        val nav = newNavigator()
        nav.openTab(LibraryRoute)
        nav.openDetail(HexagramRoute(1))

        nav.goBack()
        assertEquals(LibraryRoute, nav.currentRoute)
    }

    @Test
    fun onTwoPanesBackLeavesTheTab() {
        val nav = newNavigator()
        nav.openTab(LibraryRoute)
        nav.openDetail(HexagramRoute(1))

        nav.goBack(twoPanes = true)
        assertEquals(HomeRoute, nav.state.topLevelRoute)
        // The choice is still there when the seeker comes back to the tab.
        nav.openTab(LibraryRoute)
        assertEquals(HexagramRoute(1), nav.state.openDetail)
    }

    @Test
    fun hexagramOpenedFromAJournalEntryIsAFullPage() {
        val nav = newNavigator()
        nav.openTab(JournalRoute)
        nav.openDetail(JournalEntryRoute(5))
        nav.navigate(HexagramRoute(3))
        assertNull(nav.state.openDetail)

        nav.goBack(twoPanes = true)
        assertEquals(JournalEntryRoute(5), nav.currentRoute)
        assertEquals(JournalRoute, nav.state.topLevelRoute)
    }

    @Test
    fun pagesPushedFromHomeStillPopOnTwoPanes() {
        val nav = newNavigator()
        nav.navigate(DailyRoute)
        nav.navigate(HexagramRoute(3))
        assertNull(nav.state.openDetail)

        nav.goBack(twoPanes = true)
        assertEquals(DailyRoute, nav.currentRoute)
    }

    @Test
    fun clearingTheDetailLeavesTheListAndNothingElse() {
        val nav = newNavigator()
        nav.openTab(JournalRoute)
        nav.openDetail(JournalEntryRoute(5))
        nav.clearDetail()
        assertEquals(listOf<NavKey>(JournalRoute), nav.state.backStacks[JournalRoute]?.toList())

        nav.navigate(SiamSiPickRoute())
        nav.clearDetail()
        assertEquals(SiamSiPickRoute(), nav.currentRoute)
    }

    @Test
    fun aListKeepsItsChoiceWhileAnotherTabOrPageIsInView() {
        val nav = newNavigator()
        nav.openTab(JournalRoute)
        nav.openDetail(JournalEntryRoute(5))
        nav.navigate(HexagramRoute(3))
        assertEquals(JournalEntryRoute(5), nav.state.detailOf(JournalRoute))

        nav.openTab(LibraryRoute)
        assertEquals(JournalEntryRoute(5), nav.state.detailOf(JournalRoute))
        assertNull(nav.state.detailOf(LibraryRoute))
    }

    @Test
    fun selectionWaitsForTheList() {
        assertFalse(selectionIsGone(5, null))
        assertTrue(selectionIsGone(5, listOf(1, 2)))
        assertFalse(selectionIsGone(5, listOf(5)))
        assertFalse(selectionIsGone(null, listOf(1)))
    }

    @Test
    fun allRoutesRoundTripThroughNavSavedStateConfig() {
        val json = Json { serializersModule = NavSavedStateConfig.serializersModule }
        val serializer = PolymorphicSerializer(NavKey::class)
        val allRoutes: List<NavKey> = listOf(
            HomeRoute,
            IChingRoute("question", "work"),
            SiamSiPickRoute("wat-arun"),
            DivinationRoute("question", "love", resumeId = 7L, yearOf = 2026),
            YearAskRoute(2026),
            SiamSiRoute("wat-arun", "question", "health", journalId = 9L),
            DailyRoute,
            YearRoute,
            LibraryRoute,
            HexagramRoute(64),
            JournalRoute,
            JournalEntryRoute(12L),
            SettingsRoute,
            PaywallRoute,
            GuideRoute,
            LanguageSettingsRoute,
        )

        for (route in allRoutes) {
            val encoded = json.encodeToString(serializer, route)
            val decoded = json.decodeFromString(serializer, encoded)
            assertEquals(route, decoded)
        }
    }
}
