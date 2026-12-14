package com.iching.ai.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.key
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope

private const val LIST_PANE = "iching.pane.list"
private const val DETAIL_PANE = "iching.pane.detail"

/** Marks an entry whose page is a list that can show a [detailPane] entry beside it. */
fun listPane(): Map<String, Any> = mapOf(LIST_PANE to true)

/** Marks an entry that may stand beside the list it was opened from. */
fun detailPane(): Map<String, Any> = mapOf(DETAIL_PANE to true)

/** The detail to show on the list page's other side; null while the seeker has not chosen one. */
val LocalDetailPane = compositionLocalOf<(@Composable () -> Unit)?> { null }

/** Whether this page stands beside its list instead of filling the window: no back button, no frame of its own. */
val LocalInDetailPane = staticCompositionLocalOf { false }

/**
 * A list and what was opened from it as one page. The list places the two itself, finding the chosen detail in
 * [LocalDetailPane]: it alone knows what to show while nothing is chosen. The page goes by the list's key and
 * metadata, so choosing another row moves nothing, and it counts as the list's tab.
 */
internal data class ListDetailScene(
    val list: NavEntry<NavKey>,
    val detail: NavEntry<NavKey>?,
    override val previousEntries: List<NavEntry<NavKey>>,
) : Scene<NavKey> {
    override val key: Any = list.contentKey
    override val entries: List<NavEntry<NavKey>> = listOfNotNull(list, detail)
    override val metadata: Map<String, Any> = list.metadata

    override val content: @Composable () -> Unit = {
        val pane: (@Composable () -> Unit)? = detail?.let {
            {
                key(it.contentKey) {
                    CompositionLocalProvider(LocalDetailPane provides null, LocalInDetailPane provides true) { it.Content() }
                }
            }
        }
        CompositionLocalProvider(LocalDetailPane provides pane) { list.Content() }
    }
}

/** Pairs a list at the top of the stack, or the detail opened right from it, while [enabled] (two pages). */
class ListDetailSceneStrategy(private val enabled: Boolean) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!enabled) return null
        val top = entries.lastOrNull() ?: return null
        if (LIST_PANE in top.metadata) return ListDetailScene(top, null, entries.dropLast(1))
        val below = entries.getOrNull(entries.lastIndex - 1) ?: return null
        if (DETAIL_PANE !in top.metadata || LIST_PANE !in below.metadata) return null
        return ListDetailScene(below, top, entries.dropLast(2))
    }
}

/** Whether the page on top of [others] is already part of this scene: folding the phone swaps one for the other. */
fun Scene<NavKey>.showsSamePageAs(others: List<NavEntry<NavKey>>): Boolean =
    others.lastOrNull()?.let { top -> entries.any { it.contentKey == top.contentKey } } == true

/** The two scenes are one page folded and unfolded: its list and detail together, or one of them alone. */
fun NavScope.betweenFolds(): Boolean =
    (initialState is ListDetailScene) != (targetState is ListDetailScene) &&
        (initialState.showsSamePageAs(targetState.entries) || targetState.showsSamePageAs(initialState.entries))

/** Whether the chosen row has left the list, e.g. by a search; [ids] is null while the list is still loading. */
fun selectionIsGone(selected: Long?, ids: List<Long>?): Boolean = selected != null && ids != null && selected !in ids
