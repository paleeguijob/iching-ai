package com.iching.ai.oracle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.iching.ai.domain.wish.parseWishSections
import com.iching.ai.ui.components.TypewriterText
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The sage's reading of a wish in its four cards and the scripture line, on screen 9 and in the journal.
 * Text without all its headings, or still streaming ([animate]), is shown whole in one card.
 */
@Composable
fun WishReadingSections(text: String, animate: Boolean = false) {
    val strings = LocalStrings.current.wish
    val s = if (animate) null else parseWishSections(text)
    Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
        if (s == null) {
            ZenCard { TypewriterText(text, animate = animate, style = MaterialTheme.typography.bodyLarge) }
            return@Column
        }
        listOf(strings.sectionPath to s.path, strings.sectionTiming to s.timing).forEach { (title, body) -> SectionCard(title) { Body(body) } }
        SectionCard(strings.sectionActions) {
            s.actions.forEachIndexed { i, action -> Body("${strings.actionNumber(i + 1)}  $action") }
        }
        SectionCard(strings.sectionCaution) { Body(s.caution) }
        Text(
            strings.referencePrefix + s.reference,
            style = MaterialTheme.typography.labelMedium,
            color = ZenColors.InkSoft,
            modifier = Modifier.fillMaxWidth().padding(horizontal = ZenSpacing.xs),
        )
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) = ZenCard {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZenColors.CinnabarRed)
    Column(Modifier.padding(top = ZenSpacing.xs), verticalArrangement = Arrangement.spacedBy(ZenSpacing.xs)) { content() }
}

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge, color = ZenColors.InkBlack)
