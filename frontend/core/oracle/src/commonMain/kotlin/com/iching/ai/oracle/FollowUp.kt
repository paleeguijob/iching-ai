package com.iching.ai.oracle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors

data class FollowUpUi(val question: String, val answer: String, val streaming: Boolean)

/** What the follow-up chat shows: the turns so far, whether an answer is streaming, and how many questions are left. */
data class FollowUpState(val premium: Boolean, val turns: List<FollowUpUi>, val busy: Boolean, val left: Int)

/** Questions still allowed on one reading: every finished turn counts against [perReading]. */
fun followUpsLeft(perReading: Int, turns: List<FollowUpUi>): Int =
    (perReading - turns.count { !it.streaming }).coerceAtLeast(0)

/** Premium chat with the hermit about the same cast (up to N turns), or a teaser for free users. */
@Composable
fun FollowUpSection(
    state: FollowUpState,
    onSend: (String) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val strings = LocalStrings.current.divination
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(strings.followUpTitle, color = ZenColors.CinnabarRed)
        Spacer(Modifier.height(12.dp))
        if (!state.premium) {
            ZenCard(onClick = onOpenPaywall) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Lock, null, tint = ZenColors.BambooDeep)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(strings.followUpTeaser(3), style = MaterialTheme.typography.bodyMedium)
                    Text(strings.followUpPremiumOnly, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
                }
                Text(strings.seePlans, style = MaterialTheme.typography.labelMedium, color = ZenColors.CinnabarRed)
            }
            }
        } else {
            FollowUpThread(state, onSend)
        }
    }
}

@Composable
private fun FollowUpThread(state: FollowUpState, onSend: (String) -> Unit) {
    val strings = LocalStrings.current.divination
    Column(Modifier.fillMaxWidth()) {
        state.turns.forEach { turn ->
            Text(
                "“${turn.question}”",
                style = MaterialTheme.typography.bodyMedium,
                color = ZenColors.InkSoft,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                turn.answer.ifEmpty { strings.hermitThinking },
                style = MaterialTheme.typography.bodyMedium,
                color = if (turn.answer.isEmpty()) ZenColors.InkFaint else ZenColors.InkBlack,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ZenColors.Card)
                    .padding(14.dp),
            )
            Spacer(Modifier.height(14.dp))
        }
        if (state.left > 0) {
            var draft by rememberSaveable { mutableStateOf("") }
            OutlinedTextField(
                value = draft,
                onValueChange = { if (it.length <= 300) draft = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.busy,
                placeholder = { Text(strings.followUpPlaceholder(state.left), color = ZenColors.InkFaint) },
                trailingIcon = {
                    if (state.busy) {
                        CircularProgressIndicator(Modifier.size(20.dp), color = ZenColors.BambooDeep, strokeWidth = 2.dp)
                    } else {
                        IconButton(onClick = { onSend(draft); draft = "" }, enabled = draft.isNotBlank()) {
                            Icon(AppIcons.Send, contentDescription = strings.send, tint = ZenColors.CinnabarRed)
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ZenColors.current.outline,
                    unfocusedBorderColor = ZenColors.current.outlineVariant,
                    focusedContainerColor = ZenColors.Card,
                    unfocusedContainerColor = ZenColors.Card,
                ),
            )
        } else {
            Text(strings.followUpsUsed, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
        }
    }
}
