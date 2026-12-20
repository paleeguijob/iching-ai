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
import androidx.compose.ui.text.style.TextAlign
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.oracle.AiContentLabel
import com.iching.ai.oracle.ReportDialog
import com.iching.ai.oracle.WishReadingSections
import com.iching.ai.ui.components.SectionLabel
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
        when {
            ui.failure != null && ui.text.isEmpty() -> ZenCard {
                Text(strings.readFailed, style = MaterialTheme.typography.bodyMedium, color = ZenColors.CinnabarRed)
                ZenSecondaryButton(strings.retry, onClick = onRetry, modifier = Modifier.fillMaxWidth().padding(top = ZenSpacing.sm))
            }
            ui.text.isEmpty() -> ZenCard { Text(strings.reading, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkFaint) }
            else -> WishReadingSections(ui.text, streaming = !ui.done)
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
                Text(if (ui.reminderBlocked) strings.remindBlocked else strings.reminderSet(ui.reminderMonths), style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint, modifier = Modifier.padding(top = ZenSpacing.xs))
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
