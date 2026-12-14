package com.iching.ai.navigation

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategyScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ListDetailSceneTest {

    private fun entry(route: NavKey, metadata: Map<String, Any> = emptyMap()) = NavEntry(route, metadata = metadata) {}

    private val home = entry(HomeRoute)
    private val library = entry(LibraryRoute, listPane(LibraryRoute) + ("tab" to true))
    private fun hexagram(id: Int) = entry(HexagramRoute(id), detailPane(LibraryRoute))

    private fun scene(vararg entries: NavEntry<NavKey>, enabled: Boolean = true): Scene<NavKey>? =
        with(ListDetailSceneStrategy(enabled)) { SceneStrategyScope<NavKey>().calculateScene(entries.toList()) }

    @Test
    fun listAloneAndListWithDetailShareOneSceneKey() {
        val alone = assertNotNull(scene(home, library))
        val one = assertNotNull(scene(home, library, hexagram(1)))
        val two = assertNotNull(scene(home, library, hexagram(2)))
        assertEquals(alone.key, one.key)
        assertEquals(one.key, two.key)
        assertEquals(alone::class, one::class)
        // It stands for the tab whatever is open in it.
        assertEquals(true, two.metadata["tab"])
    }

    @Test
    fun disabledOrUnrelatedEntriesFallThrough() {
        assertNull(scene(home, library, hexagram(1), enabled = false))
        assertNull(scene(home))
        // A hexagram opened from anywhere but the list is a page of its own.
        assertNull(scene(home, entry(DailyRoute), hexagram(1)))
        assertNull(scene(home, library, entry(JournalEntryRoute(1), detailPane(JournalRoute)), hexagram(1)))
        // Nor does it stand beside another list: the reading it was opened from would be gone.
        assertNull(scene(home, entry(JournalRoute, listPane(JournalRoute)), hexagram(1)))
    }

    @Test
    fun backFromTheSceneGoesToTheEntriesBeforeTheList() {
        assertEquals(listOf(home), scene(home, library, hexagram(1))?.previousEntries)
        assertEquals(listOf(home), scene(home, library)?.previousEntries)
    }

    @Test
    fun foldingKeepsThePageInViewButAPushedPageIsAnother() {
        val both = assertNotNull(scene(home, library, hexagram(1)))
        assertEquals(true, both.showsSamePageAs(listOf(hexagram(1))))
        assertEquals(true, both.showsSamePageAs(listOf(library)))
        assertEquals(false, both.showsSamePageAs(listOf(hexagram(2))))
    }
}
