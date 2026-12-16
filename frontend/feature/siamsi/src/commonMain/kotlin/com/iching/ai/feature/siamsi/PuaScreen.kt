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
import androidx.compose.runtime.key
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
import com.iching.ai.domain.siamsi.PuaRite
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
 * The moon blocks on their own, as at the temple: a yes-or-no question (or a silent prayer), tossed until three saks
 * in a row say yes, or a laugh or a no ends it. Free, with no AI and no ad. Each rite goes into the journal; once it
 * is over, the answer can be shared as a card without the question, or the question taken on to the I Ching.
 */
@Composable
fun PuaScreen(viewModel: PuaViewModel, onBack: () -> Unit, onAskIChing: (question: String) -> Unit) {
    val strings = LocalStrings.current.pua
    val state by viewModel.state.collectAsStateWithLifecycle()
    var question by rememberSaveable { mutableStateOf("") }
    var sharing by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val rite = state.rite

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
                        readOnly = rite.last != null,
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
                val canToss = !rite.done && (rite.last == null || state.landed)
                // A fresh pair of blocks for every toss, so a sak after a sak flies again.
                key(rite.tosses.size) {
                    PuaBlocks(
                        result = rite.last,
                        onToss = if (canToss) toss else null,
                        landed = state.landed,
                        onLanded = viewModel::onLanded,
                        modifier = Modifier.padding(vertical = ZenSpacing.md),
                    )
                }
                if (rite.last == null) {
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
                val newQuestion = {
                    question = ""
                    viewModel.onNewQuestion()
                }
                AnimatedVisibility(visible = rite.last != null && state.landed, enter = fadeIn(), exit = fadeOut()) {
                    if (rite.last != null) {
                        Column(Modifier.fillMaxWidth().padding(top = ZenSpacing.md)) {
                            PuaRiteCard(rite, saved = state.savedId != null && rite.done, strings = strings)
                            Spacer(Modifier.height(ZenSpacing.md))
                            if (rite.done) {
                                PuaNext(
                                    strings = strings,
                                    onAskIChing = {
                                        viewModel.onAskIChing()
                                        onAskIChing(question.trim())
                                    },
                                    onShare = { sharing = true },
                                    onTossAgain = viewModel::onTossAgain,
                                    onNewQuestion = newQuestion,
                                )
                            } else {
                                ZenPrimaryButton(strings.tossOn, onClick = toss, modifier = Modifier.fillMaxWidth())
                                Spacer(Modifier.height(ZenSpacing.sm))
                                ZenSecondaryButton(strings.newQuestion, onClick = newQuestion, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                Spacer(Modifier.height(ZenSpacing.xl))
                Text(strings.disclaimer, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    if (sharing && rite.done) {
        PuaShareSheet(puaShareContent(rite, strings), log = viewModel::logEvent, onDismiss = { sharing = false })
    }
}

/** The rite so far: its name large, one dot per toss, how the last toss fell and what it all means. */
@Composable
fun PuaRiteCard(rite: PuaRite, saved: Boolean, strings: PuaStrings, modifier: Modifier = Modifier) {
    val last = rite.last ?: return
    ZenCard(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        Text(
            strings.headline(rite),
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(ZenSpacing.sm))
        RoundDots(rite.tosses, Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(ZenSpacing.sm))
        Text(strings.faces(last), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(ZenSpacing.md))
        Text(
            strings.meaning(rite),
            style = if (rite.done) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = ZenColors.InkBlack,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        strings.riteNote(rite)?.let {
            Spacer(Modifier.height(ZenSpacing.sm))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        if (saved) {
            Spacer(Modifier.height(ZenSpacing.sm))
            Text(strings.saved, style = MaterialTheme.typography.labelMedium, color = ZenColors.BambooDeep, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Once the rite is over: on to the I Ching first, then share, ask something new or start over. */
@Composable
private fun PuaNext(
    strings: PuaStrings,
    onAskIChing: () -> Unit,
    onShare: () -> Unit,
    onTossAgain: () -> Unit,
    onNewQuestion: () -> Unit,
) {
    Text(strings.askIChingNote, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
    Spacer(Modifier.height(ZenSpacing.sm))
    ZenPrimaryButton(strings.askIChing, onClick = onAskIChing, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(ZenSpacing.sm))
    ZenSecondaryButton(strings.share, onClick = onShare, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(ZenSpacing.md))
    Text(strings.askAgainNote, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint)
    Spacer(Modifier.height(ZenSpacing.sm))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
        ZenSecondaryButton(strings.newQuestion, onClick = onNewQuestion, modifier = Modifier.weight(1f))
        ZenSecondaryButton(strings.tossAgain, onClick = onTossAgain, modifier = Modifier.weight(1f))
    }
}
