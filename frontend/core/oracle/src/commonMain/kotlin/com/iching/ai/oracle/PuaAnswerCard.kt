package com.iching.ai.oracle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.strings.PuaStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenPalette
import com.iching.ai.ui.theme.ZenSpacing

/**
 * What a finished moon-block rite says: the priest, the answer large, how the blocks fell, and the [answer]'s words.
 * Each ending has its own wash. A rite left before it was over has no answer and draws nothing. [compact] is for a
 * page with little height.
 */
@Composable
fun PuaAnswerCard(rite: PuaRite, answer: String, strings: PuaStrings, modifier: Modifier = Modifier, compact: Boolean = false) {
    val outcome = rite.outcome ?: return
    val wash = puaWash(outcome, ZenColors.current)
    val sage = when (outcome) {
        PuaOutcome.YES -> ArtPaths.SAGE_CHEER
        PuaOutcome.NO -> ArtPaths.SAGE_BLESSING
        PuaOutcome.LAUGH -> ArtPaths.SAGE_PUZZLED
    }
    val type = MaterialTheme.typography
    ZenCard(modifier, contentPadding = PaddingValues(0.dp)) {
        Column(Modifier.fillMaxWidth().background(wash).padding(if (compact) ZenSpacing.md else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
                Illustration(sage, contentDescription = null, modifier = Modifier.size(if (compact) 64.dp else 96.dp)) {}
                Column(Modifier.weight(1f)) {
                    Text(
                        strings.answerTitle(outcome),
                        style = (if (compact) type.titleLarge else type.headlineSmall).copy(fontWeight = FontWeight.Bold),
                        color = if (outcome == PuaOutcome.YES) ZenColors.CinnabarRed else ZenColors.InkBlack,
                    )
                    Text(strings.answerLine(rite), style = type.bodySmall, color = ZenColors.InkSoft)
                }
            }
            Spacer(Modifier.height(if (compact) ZenSpacing.xs else ZenSpacing.sm))
            Text(answer, style = if (compact) type.bodyMedium else type.bodyLarge, color = ZenColors.InkBlack)
            strings.saksBefore(rite)?.let {
                Spacer(Modifier.height(ZenSpacing.xs))
                Text(it, style = type.bodySmall, color = ZenColors.InkSoft)
            }
        }
    }
}

/** Each ending's tint over the card, light enough that the small text on it stays readable in every theme. */
internal fun puaWash(outcome: PuaOutcome, palette: ZenPalette): Color = when (outcome) {
    PuaOutcome.YES -> palette.cinnabarRed.copy(alpha = 0.10f)
    PuaOutcome.NO -> palette.inkSoft.copy(alpha = 0.10f)
    PuaOutcome.LAUGH -> palette.bronzeLight.copy(alpha = 0.15f)
}
