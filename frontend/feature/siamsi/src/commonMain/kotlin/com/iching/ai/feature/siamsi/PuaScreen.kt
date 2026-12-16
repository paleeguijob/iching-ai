package com.iching.ai.feature.siamsi

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.feature.share.PuaShareSheet
import com.iching.ai.feature.share.puaShareContent
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.PuaStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** Same cap as the I Ching question. */
private const val MAX_QUESTION = 300

/**
 * The moon blocks on their own: a yes-or-no question (or a silent prayer), one toss, and the answer in plain words.
 * Free, with no AI and no ad. Each toss goes into the journal; the answer can be shared as a card without the question.
 */
@Composable
fun PuaScreen(viewModel: PuaViewModel, onBack: () -> Unit) {
    val strings = LocalStrings.current.pua
    val state by viewModel.state.collectAsStateWithLifecycle()
    var question by rememberSaveable { mutableStateOf("") }
    var sharing by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val result = state.result

    PaperBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            WarmTopBar(strings.title, onBack = onBack, modifier = Modifier.padding(horizontal = ZenSpacing.screen))
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = ZenSpacing.screen)
                    .padding(top = ZenSpacing.sm, bottom = ZenSpacing.xl),
            ) {
                Text(strings.intro, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                Spacer(Modifier.height(ZenSpacing.md))
                ZenCard(contentPadding = PaddingValues(4.dp)) {
                    TextField(
                        value = question,
                        onValueChange = { if (it.length <= MAX_QUESTION) question = it },
                        // The answer belongs to the question it was tossed for: change it only by asking anew.
                        readOnly = result != null,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
                        placeholder = { Text(strings.questionHint, color = ZenColors.InkFaint) },
                        textStyle = MaterialTheme.typography.bodyLarge,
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
                Spacer(Modifier.height(ZenSpacing.lg))
                val toss = {
                    focus.clearFocus()
                    viewModel.onToss(question)
                }
                PuaBlocks(
                    result = result,
                    onToss = if (result == null) toss else null,
                    landed = state.landed,
                    onLanded = viewModel::onLanded,
                    modifier = Modifier.padding(vertical = ZenSpacing.md),
                )
                if (result == null) {
                    Text(
                        strings.tossPrompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZenColors.InkFaint,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(ZenSpacing.lg))
                    ZenPrimaryButton(strings.toss, onClick = toss, modifier = Modifier.fillMaxWidth())
                }
                AnimatedVisibility(visible = result != null && state.landed, enter = fadeIn(), exit = fadeOut()) {
                    if (result != null) {
                        PuaAnswer(
                            result = result,
                            saved = state.savedId != null,
                            strings = strings,
                            onShare = { sharing = true },
                            onTossAgain = viewModel::onTossAgain,
                            onNewQuestion = {
                                question = ""
                                viewModel.onNewQuestion()
                            },
                        )
                    }
                }
                Spacer(Modifier.height(ZenSpacing.xl))
                Text(strings.disclaimer, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    if (sharing && result != null) {
        PuaShareSheet(puaShareContent(result, strings), log = viewModel::logEvent, onDismiss = { sharing = false })
    }
}

/** The answer: its name large, how the blocks fell, what it means, and what to do next. */
@Composable
private fun PuaAnswer(
    result: PuaResult,
    saved: Boolean,
    strings: PuaStrings,
    onShare: () -> Unit,
    onTossAgain: () -> Unit,
    onNewQuestion: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = ZenSpacing.md)) {
        ZenCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
            Text(
                strings.headline(result),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = ZenColors.CinnabarRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(ZenSpacing.xs))
            Text(strings.faces(result), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(ZenSpacing.md))
            Text(strings.meaning(result), style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            if (saved) {
                Spacer(Modifier.height(ZenSpacing.sm))
                Text(strings.saved, style = MaterialTheme.typography.labelMedium, color = ZenColors.BambooDeep, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(ZenSpacing.md))
        Text(strings.askAgainNote, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
        Spacer(Modifier.height(ZenSpacing.md))
        ZenPrimaryButton(strings.share, onClick = onShare, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(ZenSpacing.sm))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            ZenSecondaryButton(strings.newQuestion, onClick = onNewQuestion, modifier = Modifier.weight(1f))
            ZenSecondaryButton(strings.tossAgain, onClick = onTossAgain, modifier = Modifier.weight(1f))
        }
    }
}
