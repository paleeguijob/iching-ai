package com.iching.ai.feature.siamsi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.oracle.TopicTile
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.PuaStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** Same cap as the I Ching question. */
private const val MAX_QUESTION = 300

/**
 * Before the toss: which way to ask, what it is about (if the seeker cares to say) and the question, which may stay
 * empty for a silent prayer. [focusQuestion] opens the keyboard on the question, for one being reworded.
 */
@Composable
internal fun PuaAsk(
    mode: PuaMode,
    topic: QuestionCategory?,
    question: String,
    onMode: (PuaMode) -> Unit,
    onTopic: (QuestionCategory?) -> Unit,
    onQuestion: (String) -> Unit,
    focusQuestion: Boolean,
    onQuestionFocused: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current.pua
    val gap = if (compact) ZenSpacing.sm else ZenSpacing.md
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PuaMode.entries.forEach {
                ModeCard(it, selected = it == mode, strings, compact, Modifier.weight(1f).fillMaxHeight()) { onMode(it) }
            }
        }
        Spacer(Modifier.height(gap))
        Topics(topic, onTopic, scrolls = compact)
        Spacer(Modifier.height(gap))
        QuestionField(
            question = question,
            hint = topic?.let(strings::example) ?: strings.questionHint,
            onQuestion = onQuestion,
            focus = focusQuestion,
            onFocused = onQuestionFocused,
            maxLines = if (compact) 2 else 5,
        )
    }
}

/** One way to ask, with its rule under its name, so no paragraph has to explain the page. */
@Composable
private fun ModeCard(mode: PuaMode, selected: Boolean, strings: PuaStrings, compact: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier
            .clip(shape)
            .background(ZenColors.Card)
            .background(if (selected) ZenColors.CinnabarRed.copy(alpha = 0.08f) else Color.Transparent)
            .border(1.5.dp, if (selected) ZenColors.CinnabarRed else ZenColors.current.outlineVariant, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = if (compact) 10.dp else 14.dp, vertical = if (compact) ZenSpacing.sm else ZenSpacing.md),
    ) {
        Text(
            strings.modeName(mode),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (selected) ZenColors.CinnabarRed else ZenColors.InkBlack,
        )
        Text(strings.modeRule(mode), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
    }
}

/** The five topics in one row; tapping the chosen one again lets it go. With [scrolls] the names keep their room and the row slides. */
@Composable
private fun Topics(chosen: QuestionCategory?, onTopic: (QuestionCategory?) -> Unit, scrolls: Boolean) {
    val common = LocalStrings.current.common
    Row(
        Modifier.fillMaxWidth().then(if (scrolls) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(if (scrolls) 6.dp else ZenSpacing.sm),
    ) {
        QuestionCategory.entries.filter { it.pickable }.forEach {
            TopicTile(it, common.category(it), selected = it == chosen, if (scrolls) Modifier.width(84.dp) else Modifier.weight(1f)) {
                onTopic(if (it == chosen) null else it)
            }
        }
    }
}

@Composable
private fun QuestionField(question: String, hint: String, onQuestion: (String) -> Unit, focus: Boolean, onFocused: () -> Unit, maxLines: Int) {
    // The cursor waits after the words, where a question being reworded goes on.
    var typed by remember { mutableStateOf(TextFieldValue(question, TextRange(question.length))) }
    val value = if (typed.text == question) typed else TextFieldValue(question, TextRange(question.length))
    val requester = remember { FocusRequester() }
    LaunchedEffect(focus) {
        if (!focus) return@LaunchedEffect
        requester.requestFocus()
        onFocused()
    }
    ZenCard(contentPadding = PaddingValues(4.dp)) {
        TextField(
            value = value,
            onValueChange = {
                if (it.text.length <= MAX_QUESTION) {
                    typed = it
                    if (it.text != question) onQuestion(it.text)
                }
            },
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).focusRequester(requester),
            placeholder = { Text(hint, color = ZenColors.InkSoft, maxLines = maxLines) },
            textStyle = MaterialTheme.typography.bodyLarge,
            maxLines = maxLines,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                focusedTextColor = ZenColors.InkBlack,
                unfocusedTextColor = ZenColors.InkBlack,
                cursorColor = ZenColors.CinnabarRed,
            ),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
    }
}
