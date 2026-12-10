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
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.strings.DivinationStrings
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.CancellationException

data class FollowUpUi(val question: String, val answer: String, val streaming: Boolean)

/** What the follow-up chat shows: the turns so far, whether an answer is streaming, and how many questions are left. */
data class FollowUpState(val premium: Boolean, val turns: List<FollowUpUi>, val busy: Boolean, val left: Int)

/** Questions still allowed on one reading: every finished turn counts against [perReading]. */
fun followUpsLeft(perReading: Int, turns: List<FollowUpUi>): Int =
    (perReading - turns.count { !it.streaming }).coerceAtLeast(0)

/** What the chat says when the server will not answer a follow-up question. */
data class FollowUpMessages(val limitReached: String, val needsPremium: String, val noNetwork: String, val failed: String)

/** The I Ching page's wording; Siam Si passes its own [limitReached]. */
fun DivinationStrings.followUpMessages(limitReached: String = followUpLimitReached) =
    FollowUpMessages(limitReached, followUpNeedsPremium, followUpNoNetwork, followUpFailed)

/** [turns] with [question] added as the turn now being answered. */
fun askFollowUp(turns: List<FollowUpUi>, question: String): List<FollowUpUi> = turns + FollowUpUi(question, "", streaming = true)

/** [turns] once the stream has ended: whatever arrived for an answer cut short is kept as it is. */
fun settleFollowUps(turns: List<FollowUpUi>): List<FollowUpUi> = turns.map { if (it.streaming) it.copy(streaming = false) else it }

/**
 * Streams the hermit's answer to [question], the last turn of the chat. [answer] replaces that turn as the text
 * arrives; [refused] removes it and says why, when the server will not answer or cannot be reached.
 */
suspend fun streamFollowUp(
    api: OracleApi,
    readingId: String,
    question: String,
    messages: FollowUpMessages,
    answer: (FollowUpUi) -> Unit,
    refused: (message: String) -> Unit,
) {
    var text = StringBuilder()
    try {
        api.followUp(readingId, question).collect { event ->
            when (event) {
                is DivinationEvent.Delta -> {
                    text.append(event.text)
                    answer(FollowUpUi(question, text.toString(), streaming = true))
                }
                is DivinationEvent.Done -> answer(FollowUpUi(question, text.toString().trim(), streaming = false))
                is DivinationEvent.Safety -> {
                    text = StringBuilder(event.message)
                    answer(FollowUpUi(question, event.message, streaming = false))
                }
                is DivinationEvent.Limited -> refused(messages.limitReached)
                is DivinationEvent.Failed -> refused(
                    when (event.reason) {
                        FailureReason.PREMIUM_REQUIRED -> messages.needsPremium
                        FailureReason.NETWORK -> messages.noNetwork
                        else -> messages.failed
                    },
                )
                is DivinationEvent.Created, is DivinationEvent.Cast -> Unit
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        refused(messages.noNetwork)
    }
}

/**
 * Reports a generated interpretation as unsuitable (store rules for AI content). True when the server took the
 * report, which is then logged as `report_sent` with [params].
 */
suspend fun reportInterpretation(
    api: OracleApi,
    readingId: String,
    reason: String,
    log: (String, Map<String, String>) -> Unit,
    params: Map<String, String> = emptyMap(),
): Boolean {
    val ok = runCatching { api.report(readingId, reason, "") }.isSuccess
    if (ok) log("report_sent", mapOf("reason" to reason) + params)
    return ok
}

/** What the reading says after a report: thanks, or that it did not go through. */
fun DivinationStrings.reportMessage(ok: Boolean): String = if (ok) reportThanks else reportFailed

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
