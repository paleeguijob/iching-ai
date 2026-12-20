package com.iching.ai.feature.siamsi

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.feature.share.PuaShareSheet
import com.iching.ai.feature.share.puaShareContent
import com.iching.ai.oracle.PuaAnswerCard
import com.iching.ai.oracle.PuaBlocks
import com.iching.ai.platform.ZenSound
import com.iching.ai.platform.rememberSoundPlayer
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.PuaStrings
import com.iching.ai.ui.strings.answer
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** A page shorter than this, at the seeker's text size, makes the blocks and the priest smaller to keep the answer in view. */
private val COMPACT_BELOW = 560.dp

/** A lower toss than the Siam Si page's, with [THROW_ROOM] above it, keeps the blocks below the question. */
private const val THROW_HEIGHT = 0.34f
private val THROW_ROOM = 60.dp

private val BLOCK_WIDTH = 168.dp
private val COMPACT_BLOCK_WIDTH = 108.dp
/** With an answer to read under them, the blocks give up a little more. */
private val COMPACT_LANDED_BLOCK_WIDTH = 84.dp

/**
 * The moon blocks on their own: a yes-or-no question (or a silent prayer) put as a quick one, answered by one toss, or
 * as a big matter, tossed until three saks in a row as at the temple. Free, with no AI and no ad. Each rite goes into
 * the journal; a yes or a no can be shared without the question, or the question taken on to the I Ching, and a laugh
 * leads back to the question, to put it better.
 */
@Composable
fun PuaScreen(
    viewModel: PuaViewModel,
    onBack: () -> Unit,
    onAskIChing: (question: String, topic: QuestionCategory?) -> Unit,
    initialQuestion: String = "",
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    var question by rememberSaveable { mutableStateOf(initialQuestion) }
    var sharing by rememberSaveable { mutableStateOf(false) }
    // The view model is lost when the system closes the app, so the page keeps the way and topic next to the question:
    // a big matter must not come back as a quick one.
    var mode by rememberSaveable { mutableStateOf(state.rite.mode.name) }
    var topic by rememberSaveable { mutableStateOf(state.topic?.wire) }
    LaunchedEffect(viewModel) {
        viewModel.onMode(PuaMode.fromName(mode))
        viewModel.onTopic(QuestionCategory.fromWire(topic))
        viewModel.state.collect {
            mode = it.rite.mode.name
            topic = it.topic?.wire
        }
    }
    val focus = LocalFocusManager.current
    val sound = rememberSoundPlayer()

    PuaPage(
        ui = state,
        question = question,
        onQuestion = { question = it },
        onMode = viewModel::onMode,
        onTopic = viewModel::onTopic,
        onToss = {
            focus.clearFocus()
            viewModel.onToss(question)
        },
        onLanded = viewModel::onLanded,
        onTouchdown = { if (soundEnabled) sound.play(ZenSound.PUA_DROP) },
        onReword = viewModel::onReword,
        onNewQuestion = {
            question = ""
            viewModel.onNewQuestion()
        },
        onAskIChing = {
            viewModel.onAskIChing()
            onAskIChing(question.trim(), state.topic)
        },
        onShare = { sharing = true },
        onBack = onBack,
    )
    if (sharing && (state.rite.outcome == PuaOutcome.YES || state.rite.outcome == PuaOutcome.NO)) {
        PuaShareSheet(puaShareContent(state.rite, state.startedAt, LocalStrings.current.pua), log = viewModel::logEvent, onDismiss = { sharing = false })
    }
}

/** The page without its view model, so a test can show any state of a rite. */
@Composable
internal fun PuaPage(
    ui: PuaUi,
    question: String,
    onQuestion: (String) -> Unit,
    onMode: (PuaMode) -> Unit,
    onTopic: (QuestionCategory?) -> Unit,
    onToss: () -> Unit,
    onLanded: () -> Unit,
    onTouchdown: () -> Unit,
    onReword: () -> Unit,
    onNewQuestion: () -> Unit,
    onAskIChing: () -> Unit,
    onShare: () -> Unit,
    onBack: () -> Unit,
) {
    val strings = LocalStrings.current.pua
    val rite = ui.rite
    val asked = rite.last != null
    val flying = asked && !ui.landed
    val canToss = !rite.done && !flying
    // Rewording opens the keyboard on the question; a silent prayer has no words to put better.
    var rewording by rememberSaveable { mutableStateOf(false) }
    PaperBackground {
        BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding()) {
            val compact = maxHeight / LocalDensity.current.fontScale < COMPACT_BELOW
            Column(Modifier.fillMaxSize()) {
                WarmTopBar(strings.title, onBack = onBack, modifier = Modifier.padding(horizontal = ZenSpacing.screen))
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val room = maxHeight
                    // The toss starts from the top of its own page, wherever the question was scrolled to.
                    val scroll = key(asked) { rememberScrollState() }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .verticalScroll(scroll)
                            .heightIn(min = room)
                            .padding(horizontal = ZenSpacing.screen)
                            .padding(top = if (compact) ZenSpacing.xs else ZenSpacing.sm),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (!asked) {
                            PuaAsk(
                                mode = rite.mode,
                                topic = ui.topic,
                                question = question,
                                onMode = onMode,
                                onTopic = onTopic,
                                onQuestion = onQuestion,
                                focusQuestion = rewording,
                                onQuestionFocused = { rewording = false },
                                compact = compact,
                            )
                            Spacer(Modifier.weight(1f))
                        } else {
                            Asked(rite, question, flying, strings, compact)
                        }
                        // A fresh pair of blocks for every toss, so a sak after a sak flies again.
                        key(rite.tosses.size) {
                            PuaBlocks(
                                result = rite.last,
                                onToss = if (canToss) onToss else null,
                                landed = ui.landed,
                                onLanded = onLanded,
                                throwHeight = THROW_HEIGHT,
                                restApart = true,
                                onTouchdown = onTouchdown,
                                maxBlockWidth = when {
                                    !compact -> BLOCK_WIDTH
                                    asked -> COMPACT_LANDED_BLOCK_WIDTH
                                    else -> COMPACT_BLOCK_WIDTH
                                },
                                // Nothing of the answer is told while they are still in the air.
                                describe = { if (ui.landed) "${strings.tossName(it)} · ${strings.faces(it)}" else strings.tossing },
                                modifier = Modifier.testTag("pua_blocks").padding(top = if (compact) ZenSpacing.sm else ZenSpacing.md),
                            )
                        }
                        when {
                            !asked -> {
                                if (!compact) Text(strings.tossPrompt, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
                                Spacer(Modifier.weight(1f))
                            }
                            !flying -> {
                                // Where the text is so large that the answer does not fit, the page goes to it.
                                val view = remember { BringIntoViewRequester() }
                                LaunchedEffect(rite.tosses.size) { view.bringIntoView() }
                                val card = Modifier
                                    .bringIntoViewRequester(view)
                                    .testTag("pua_answer")
                                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
                                val outcome = rite.outcome
                                Spacer(Modifier.height(if (compact) ZenSpacing.xs else ZenSpacing.sm))
                                if (outcome == null) {
                                    SakCard(rite.saks, card)
                                } else {
                                    PuaAnswerCard(rite, strings.answer(outcome, ui.topic, question.isBlank(), ui.startedAt), strings, card, compact)
                                }
                                Spacer(Modifier.height(ZenSpacing.sm))
                            }
                        }
                    }
                }
                PuaFoot(
                    rite = rite,
                    flying = flying,
                    silent = question.isBlank(),
                    compact = compact,
                    strings = strings,
                    onToss = onToss,
                    onReword = {
                        rewording = question.isNotBlank()
                        onReword()
                    },
                    onAskIChing = onAskIChing,
                    onShare = onShare,
                    onNewQuestion = onNewQuestion,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))
                        .padding(horizontal = ZenSpacing.screen, vertical = if (compact) ZenSpacing.sm else ZenSpacing.md),
                )
            }
            if (ui.landed && rite.outcome == PuaOutcome.YES) GoldSparks(ui.startedAt, Modifier.matchParentSize())
        }
    }
}

/** What was asked and how, once it has been tossed for: from here it changes only by asking anew. */
@Composable
private fun Asked(rite: PuaRite, question: String, flying: Boolean, strings: PuaStrings, compact: Boolean) {
    val type = MaterialTheme.typography
    Text(strings.modeName(rite.mode), style = type.labelLarge, color = ZenColors.CinnabarRed)
    Text(
        question.trim().let { if (it.isEmpty()) strings.silentPrayer else "“$it”" },
        style = (if (compact) type.bodyMedium else type.bodyLarge).copy(fontWeight = FontWeight.Medium),
        color = ZenColors.InkBlack,
        textAlign = TextAlign.Center,
        maxLines = if (compact) 1 else 2,
        overflow = TextOverflow.Ellipsis,
    )
    if (rite.mode == PuaMode.BIG) {
        // With little height the circles make way for the answer, whose card says how many saks there were.
        AnimatedVisibility(visible = !compact || flying || !rite.done) {
            // A sak still in the air is not counted yet.
            SakCircles(if (flying && rite.last == PuaResult.SAK) rite.saks - 1 else rite.saks, Modifier.padding(top = ZenSpacing.sm))
        }
        if (!compact) Spacer(Modifier.height(THROW_ROOM / 2))
    } else {
        // Head room for the toss's arc, so the blocks never fly over the question.
        Spacer(Modifier.height(if (compact) THROW_ROOM / 2 else THROW_ROOM))
    }
}

/**
 * The buttons at the foot. Before the toss and between the saks of a big matter there is only the next toss. A yes or
 * a no goes on to the I Ching first; a laugh, which answers nothing, back to the question. There is no tossing an
 * answered question again, as at the temple: a question is asked once.
 */
@Composable
private fun PuaFoot(
    rite: PuaRite,
    flying: Boolean,
    silent: Boolean,
    compact: Boolean,
    strings: PuaStrings,
    onToss: () -> Unit,
    onReword: () -> Unit,
    onAskIChing: () -> Unit,
    onShare: () -> Unit,
    onNewQuestion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = Modifier.fillMaxWidth().testTag("pua_primary")
    val outcome = rite.outcome
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(ZenSpacing.sm)) {
        when {
            flying -> ZenPrimaryButton(strings.tossing, onClick = {}, enabled = false, modifier = primary)
            rite.last == null -> ZenPrimaryButton(strings.toss, onClick = onToss, modifier = primary)
            outcome == null -> ZenPrimaryButton(strings.tossNumber(rite.tosses.size + 1), onClick = onToss, modifier = primary)
            outcome == PuaOutcome.LAUGH -> {
                ZenPrimaryButton(if (silent) strings.tossAnew else strings.reword, onClick = onReword, modifier = primary)
                SecondaryPair(strings.askIChingInstead, onAskIChing, strings.otherQuestion, onNewQuestion)
            }
            else -> {
                if (!compact) strings.ichingInvite(outcome)?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                ZenPrimaryButton(strings.askIChing, onClick = onAskIChing, modifier = primary)
                SecondaryPair(strings.share, onShare, strings.otherQuestion, onNewQuestion)
            }
        }
    }
}

@Composable
private fun SecondaryPair(first: String, onFirst: () -> Unit, second: String, onSecond: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm)) {
        // ZenSecondaryButton alone is a little under a comfortable 48 dp.
        ZenSecondaryButton(first, onClick = onFirst, modifier = Modifier.weight(1f).heightIn(min = 48.dp))
        ZenSecondaryButton(second, onClick = onSecond, modifier = Modifier.weight(1f).heightIn(min = 48.dp))
    }
}
