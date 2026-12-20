package com.iching.ai.oracle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import com.iching.ai.domain.wish.WishPart
import com.iching.ai.domain.wish.parseWishSections
import com.iching.ai.domain.wish.splitWishActions
import com.iching.ai.domain.wish.streamWishSections
import com.iching.ai.domain.wish.wishTextWithoutMarkers
import com.iching.ai.ui.components.TypewriterText
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The sage's reading of a wish in its four cards and the scripture line, on screen 9 and in the journal.
 * While it is [streaming] the same four cards fill one after another, so nothing moves when the sage finishes; only
 * then can its tasks be ticked: [done] holds the ticked ones, and without [onToggle] they are only shown.
 * [hint] says the ticks can be found again in the journal. Text without its headings is shown whole in one card.
 */
@Composable
fun WishReadingSections(text: String, streaming: Boolean = false, done: Set<Int> = emptySet(), hint: Boolean = false, onToggle: ((Int) -> Unit)? = null) {
    val strings = LocalStrings.current.wish
    // What each card holds so far, in WishPart order.
    val parts: List<String>? = remember(text, streaming) {
        if (streaming) {
            streamWishSections(text)?.parts
        } else {
            parseWishSections(text)?.let { listOf(it.path, it.timing, it.actions.joinToString("\n"), it.caution, it.reference) }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
        if (parts == null) {
            ZenCard { TypewriterText(wishTextWithoutMarkers(text), animate = streaming, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.fillMaxWidth()) }
            return@Column
        }
        @Composable
        fun card(part: WishPart, title: String, content: @Composable ColumnScope.(String) -> Unit) =
            SectionCard(title, reached = part.ordinal < parts.size) { parts.getOrNull(part.ordinal)?.let { content(it) } }

        card(WishPart.PATH, strings.sectionPath) { Words(it, streaming) }
        card(WishPart.TIMING, strings.sectionTiming) { Words(it, streaming) }
        card(WishPart.ACTIONS, strings.sectionActions) { written ->
            if (streaming) {
                splitWishActions(written).filter { it.isNotEmpty() }.forEachIndexed { i, action -> Words("${strings.actionNumber(i + 1)}  $action", true) }
            } else {
                if (hint) Text(strings.tasksHint, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
                WishTaskList(remember(text) { parseWishSections(text)?.actions.orEmpty() }, done, onToggle)
            }
        }
        card(WishPart.CAUTION, strings.sectionCaution) { Words(it, streaming) }
        if (!streaming) {
            Text(
                strings.referencePrefix + parts[WishPart.REFERENCE.ordinal],
                style = MaterialTheme.typography.labelMedium,
                color = ZenColors.InkSoft,
                modifier = Modifier.fillMaxWidth().padding(horizontal = ZenSpacing.xs),
            )
        }
    }
}

/** One heading of the reading; dimmed until the sage has come to it. */
@Composable
private fun SectionCard(title: String, reached: Boolean, content: @Composable ColumnScope.() -> Unit) = ZenCard {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = ZenColors.CinnabarRed,
        modifier = Modifier.alpha(if (reached) 1f else 0.45f),
    )
    if (reached) {
        Column(Modifier.padding(top = ZenSpacing.xs), verticalArrangement = Arrangement.spacedBy(ZenSpacing.xs)) { content() }
    }
}

@Composable
private fun Words(text: String, streaming: Boolean) =
    TypewriterText(text, animate = streaming, style = MaterialTheme.typography.bodyLarge.copy(color = ZenColors.InkBlack))
