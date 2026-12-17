package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.wish.WishSections
import com.iching.ai.domain.wish.parseWishSections
import com.iching.ai.oracle.AiContentLabel
import com.iching.ai.oracle.ReportDialog
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.TypewriterText
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenChip
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

private val REMINDER_CHOICES = listOf(1, 3)

/**
 * Screen 9: the wish, then the sage's reading in its four cards and the scripture it rests on, the quiet AI line
 * beside the report button, the reminder, and the slip to keep. A reading without all its headings is shown whole.
 */
@Composable
internal fun WishReadingContent(
    wish: String,
    meta: String,
    ui: WishReadingUi,
    onRetry: () -> Unit,
    onReport: (String) -> Unit,
    onReminder: (Int?) -> Unit,
    onKeep: () -> Unit,
) {
    val strings = LocalStrings.current.wish
    var reporting by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
        if (wish.isNotBlank()) {
            Text(
                "“$wish”",
                style = MaterialTheme.typography.titleMedium,
                fontStyle = FontStyle.Italic,
                color = ZenColors.InkBlack,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Text(meta, style = MaterialTheme.typography.labelMedium, color = ZenColors.InkFaint, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        val sections = if (ui.done) parseWishSections(ui.text) else null
        when {
            ui.failure != null && ui.text.isEmpty() -> ZenCard {
                Text(strings.readFailed, style = MaterialTheme.typography.bodyMedium, color = ZenColors.CinnabarRed)
                ZenSecondaryButton(strings.retry, onClick = onRetry, modifier = Modifier.fillMaxWidth().padding(top = ZenSpacing.sm))
            }
            sections != null -> Sections(sections)
            ui.text.isEmpty() -> ZenCard { Text(strings.reading, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkFaint) }
            else -> ZenCard { TypewriterText(ui.text, animate = ui.streaming, style = MaterialTheme.typography.bodyLarge) }
        }
        if (ui.done) {
            AiContentLabel(
                source = InterpretationSource.AI,
                onReport = { reporting = true }.takeIf { !ui.reported },
                reported = ui.reported,
                label = strings.aiNote,
            )
            ZenCard {
                SectionLabel(strings.remindTitle)
                Row(Modifier.fillMaxWidth().padding(top = ZenSpacing.sm), horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    REMINDER_CHOICES.forEach { months ->
                        ZenChip(strings.remindMonths(months), selected = ui.reminderMonths == months, onClick = { onReminder(months) })
                    }
                    ZenChip(strings.remindNone, selected = ui.reminderMonths == null, onClick = { onReminder(null) })
                }
                Text(strings.reminderSet(ui.reminderMonths), style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint, modifier = Modifier.padding(top = ZenSpacing.xs))
            }
            ZenPrimaryButton(strings.keepSlip, onClick = onKeep, modifier = Modifier.fillMaxWidth())
        }
    }
    if (reporting) {
        ReportDialog(onDismiss = { reporting = false }, onSubmit = { reason ->
            reporting = false
            onReport(reason)
        })
    }
}

@Composable
private fun Sections(s: WishSections) {
    val strings = LocalStrings.current.wish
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

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) = ZenCard {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZenColors.CinnabarRed)
    Column(Modifier.padding(top = ZenSpacing.xs), verticalArrangement = Arrangement.spacedBy(ZenSpacing.xs)) { content() }
}

@Composable
private fun Body(text: String) = Text(text, style = MaterialTheme.typography.bodyLarge, color = ZenColors.InkBlack)
