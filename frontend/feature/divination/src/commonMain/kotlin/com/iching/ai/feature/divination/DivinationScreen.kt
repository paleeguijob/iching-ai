package com.iching.ai.feature.divination

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.oracle.readingForSpeech
import com.iching.ai.feature.share.CardPageHost
import com.iching.ai.feature.share.CloseCardPageDialog
import com.iching.ai.feature.share.ReadingBack
import com.iching.ai.feature.share.ReadingCardPage
import com.iching.ai.feature.share.readingBack
import com.iching.ai.feature.share.readingShareContent
import com.iching.ai.feature.share.waitingReadingContent
import com.iching.ai.oracle.AiContentLabel
import com.iching.ai.oracle.CastSummary
import com.iching.ai.oracle.FollowUpSection
import com.iching.ai.oracle.OracleSheet
import com.iching.ai.oracle.ReportDialog
import com.iching.ai.oracle.SafetyStage
import com.iching.ai.oracle.ScriptureSection
import com.iching.ai.oracle.TossStage
import com.iching.ai.platform.ZenSound
import com.iching.ai.platform.rememberSoundPlayer
import com.iching.ai.ui.components.AncientCoin
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.OncePerKey
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SheetEdge
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.sheetBackdrop
import com.iching.ai.ui.components.sheetEdge
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.MessageArea
import com.iching.ai.ui.layout.TallColumn
import com.iching.ai.ui.layout.TitledPages
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenMotion
import com.iching.ai.ui.theme.ZenSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun DivinationScreen(
    viewModel: DivinationViewModel,
    onBack: () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onOpenPaywall: () -> Unit,
    onDone: () -> Unit,
    onCloseCard: () -> Unit = onDone,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val guides = rememberFirstReadingGuides(castDone = state.tossesDone == 6)
    val sound = rememberSoundPlayer()
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    // The reading opens on its card page as soon as the hexagram is known, the hermit writing there until
    // he has finished. "Read in full" goes on to this page; back from it returns to the card, and the card's
    // cross asks before it leaves.
    var cardShown by rememberSaveable { mutableStateOf(false) }
    var cardOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(state.phase, state.cast != null) {
        if (!cardShown && state.cast != null && state.phase != DivinationPhase.CASTING && state.phase != DivinationPhase.SAFETY) {
            cardShown = true
            cardOpen = true
        }
    }
    val onCardPage = cardOpen && state.cast != null
    // On two pages the card and the full reading stand side by side, from the moment the hexagram is known.
    val sideBySide = LocalLayoutMode.current == LayoutMode.BOOK && state.cast != null &&
        state.phase != DivinationPhase.CASTING && state.phase != DivinationPhase.SAFETY
    val back = readingBack(hasCard = cardShown && state.cast != null, cardOpen = cardOpen, sideBySide = sideBySide, leavingInterrupts = state.leavingInterrupts)
    val requestBack = {
        when (back) {
            ReadingBack.SHOW_CARD -> cardOpen = true
            ReadingBack.CONFIRM -> confirmLeave = true
            ReadingBack.LEAVE -> onBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = back != ReadingBack.LEAVE,
        onBackCompleted = { requestBack() },
    )
    if (confirmLeave) {
        val savedInJournal = state.savedReadingId != null && state.serverReadingId != null
        val leave = {
            confirmLeave = false
            onBack()
        }
        // Closing the card ends the reading: a new one goes back to Home rather than to the question screen,
        // and one reopened from the journal goes back to the journal (see [onCloseCard] at the call site).
        val closeCard = {
            confirmLeave = false
            onCloseCard()
        }
        if (state.leavingInterrupts) {
            LeaveReadingDialog(savedInJournal = savedInJournal, onStay = { confirmLeave = false }, onLeave = leave)
        } else {
            CloseCardPageDialog(saved = state.savedReadingId != null, onStay = { confirmLeave = false }, onClose = closeCard)
        }
    }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(3500)
            viewModel.onMessageShown()
        }
    }

    OncePerKey(state.tossKey) {
        if (state.tossKey > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (state.soundEnabled) {
                delay(380)
                sound.play(ZenSound.COIN_TOSS)
            }
        }
    }
    OncePerKey(state.phase) {
        if (state.phase == DivinationPhase.REVEAL && state.soundEnabled) sound.play(ZenSound.WIND_CHIME)
    }
    val newYear = state.status.campaign?.active == true
    OncePerKey("settle") {
        // A chime to settle the mind before the first toss.
        if (state.soundEnabled) {
            delay(500)
            sound.play(ZenSound.WIND_CHIME)
        }
    }

    // A tall window splits at the fold for the toss; every other page is a single column there.
    val tossing = state.phase == DivinationPhase.CASTING && !state.year
    TallColumn(enabled = !tossing) { Box(Modifier.fillMaxSize()) {
        // The reading opens on its card; "Read in full" pushes the reading over it, and back pops it off.
        CardPageHost(
            cardOpen = onCardPage,
            sideBySide = sideBySide,
            card = {
                state.cast?.let { cast ->
                    ReadingCardPage(
                        content = if (state.phase != DivinationPhase.COMPLETE) {
                            waitingReadingContent(cast.primary, newYear)
                        } else {
                            readingShareContent(cast.primary, state.shareSummary.takeIf { state.isAiReading }, newYear)
                        },
                        savedInJournal = state.savedReadingId != null && state.serverReadingId != null,
                        log = viewModel::logEvent,
                        onShown = viewModel::onCardShown,
                        onClose = { confirmLeave = true },
                        onReadInFull = if (sideBySide) null else ({ cardOpen = false }),
                    )
                }
            },
            page = {
                // On two pages, and over the tabletop, a stage places the title on its own first page.
                val split = LocalLayoutMode.current != LayoutMode.COMPACT
                val topBar: @Composable () -> Unit = {
                    WarmTopBar(
                        title = when (state.phase) {
                            DivinationPhase.CASTING -> LocalStrings.current.divination.titleCasting
                            DivinationPhase.REVEAL -> LocalStrings.current.divination.titleReveal
                            DivinationPhase.SAFETY -> LocalStrings.current.divination.titleSafety
                            else -> LocalStrings.current.divination.titleReading
                        },
                        onBack = requestBack,
                        modifier = Modifier.then(if (split) Modifier.statusBarsPadding() else Modifier).padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp),
                    )
                }
                Box(Modifier.fillMaxSize().then(if (sideBySide) Modifier else Modifier.intoStrip().background(warmColors().field).outOfStrip())) {
                    Column(Modifier.fillMaxSize().then(if (split) Modifier else Modifier.statusBarsPadding())) {
                        if (!split && !sideBySide) topBar()
                        AnimatedContent(
                            targetState = state.phase,
                            contentKey = { phase -> if (phase == DivinationPhase.CASTING) 0 else if (phase == DivinationPhase.SAFETY) 1 else 2 },
                            // Into two pages there is nothing to cross-fade: the toss filled both, the reading has the right one.
                            transitionSpec = { fadeIn(ZenMotion.fadeIn()) togetherWith if (sideBySide) fadeOut(snap()) else fadeOut(ZenMotion.fadeOut()) },
                            label = "phase",
                            modifier = Modifier.weight(1f).intoStrip(),
                        ) { phase ->
                            Box(Modifier.outOfStrip()) {
                                when (phase) {
                                    DivinationPhase.CASTING -> if (state.year) {
                                        TitledPages(topBar) { YearWaitingStage() }
                                    } else {
                                        CastingStage(state, viewModel::onToss, viewModel::onTossRemaining, guide = guides.cast, topBar = topBar)
                                    }
                                    DivinationPhase.SAFETY -> TitledPages(topBar) { SafetyStage(state.safetyMessage.orEmpty(), onDone) }
                                    // Nothing to read beside a card: it is still opening, or it never arrived.
                                    else -> if (state.cast == null) {
                                        TitledPages(topBar) { NoReadingStage(state.error.orEmpty()) }
                                    } else ReadingStage(state, viewModel, onOpenHexagram, onOpenPaywall, onDone, guides, onOpenCard = if (sideBySide) null else ({ cardOpen = true }))
                                }
                            }
                        }
                    }
                }
            },
        )
        MessageArea {
            state.message?.let { msg ->
                Text(
                    msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZenColors.PaperCream,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(20.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ZenColors.InkBlack.copy(alpha = 0.9f))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                )
            }
        }
    } }
}

/** Year readings have no toss: the year hexagram arrives from the server. */
@Composable
private fun YearWaitingStage() {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Text(
            LocalStrings.current.divination.yearOpening,
            style = MaterialTheme.typography.bodyMedium,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NoReadingStage(error: String) {
    Box(Modifier.fillMaxSize().padding(horizontal = ZenSpacing.screen), contentAlignment = Alignment.Center) {
        Text(error, color = ZenColors.CinnabarRed, textAlign = TextAlign.Center)
    }
}

@Composable
private fun CastingStage(state: DivinationUiState, onToss: () -> Unit, onTossRemaining: () -> Unit, guide: Boolean, topBar: @Composable () -> Unit) {
    TossStage(
        prompt = if (state.question.isBlank()) LocalStrings.current.divination.blankPrompt else "“${state.question}”",
        tosses = state.tosses,
        currentToss = state.currentToss,
        tossKey = state.tossKey,
        isTossing = state.isTossing,
        awaitingCast = state.awaitingCast,
        canToss = state.canToss,
        onToss = onToss,
        onTossRemaining = onTossRemaining,
        guide = guide,
        topBar = topBar,
    )
}

@Composable
private fun ReadingStage(
    state: DivinationUiState,
    viewModel: DivinationViewModel,
    onOpenHexagram: (Int) -> Unit,
    onOpenPaywall: () -> Unit,
    onDone: () -> Unit,
    guides: FirstReadingGuides,
    /** Opens the reading's card page again, where it can be shared or saved; null where the card is in view already. */
    onOpenCard: (() -> Unit)?,
) {
    val cast = state.cast ?: return
    var showReport by rememberSaveable { mutableStateOf(false) }
    val scroll = rememberScrollState()
    val sheetColor = warmColors().sheet
    val sheetEdge = remember { SheetEdge() }
    Box(Modifier.fillMaxSize().intoStrip().sheetBackdrop(sheetEdge, scroll, sheetColor)) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(scroll),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Beside the card there is no title bar over the page to keep it off the window's edge.
        if (onOpenCard == null) Spacer(Modifier.height(ZenSpacing.screen))
        // On the warm field: the question, the hexagram and the book's own verdict on it.
        CastSummary(
            question = state.question,
            lines = cast.lines,
            primary = cast.primary,
            relating = cast.relating,
            createdAtMillis = null,
            onHexagramClick = onOpenHexagram,
            modifier = Modifier.outOfStrip().padding(horizontal = ZenSpacing.screen),
        )
        Spacer(Modifier.height(12.dp))
        JudgmentLine(cast.primary.judgment, Modifier.outOfStrip().padding(horizontal = ZenSpacing.screen))
        Spacer(Modifier.height(24.dp))
        // The sheet holds the hermit's words and everything after them; it reaches the bottom on a short page.
        Column(
            Modifier
                .fillMaxWidth()
                .sheetEdge(sheetEdge)
                .clip(WarmSheetShape)
                .background(sheetColor)
                .outOfStrip()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
        if (state.phase != DivinationPhase.REVEAL && guides.reading) {
            LaunchedEffect(Unit) { guides.onReadingGuideShown() }
            HowToReadNote(hasRelating = cast.relating != null, onDismiss = guides::dismissReading)
            Spacer(Modifier.height(16.dp))
        }
        if (state.phase != DivinationPhase.REVEAL) {
            if (state.phase == DivinationPhase.COMPLETE) {
                state.notice?.let {
                    ReadingNoticeCard(
                        notice = it,
                        status = state.status,
                        canRetry = state.serverReadingId != null,
                        isWatchingAd = state.isWatchingAd,
                        upsell = state.upsell,
                        onRetry = viewModel::onInterpretAgain,
                        onWatchAd = viewModel::onWatchAd,
                        onOpenPaywall = onOpenPaywall,
                        onUpsellShown = viewModel::onQuotaUpsellShown,
                        onUpsellPremium = viewModel::onUpsellPremium,
                        onUpsellBuyCoins = viewModel::onUpsellBuyCoins,
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
            OracleSheet(
                text = state.interpretation,
                isComplete = state.phase == DivinationPhase.COMPLETE,
                animate = true,
                source = state.source,
            )
            if (state.phase == DivinationPhase.COMPLETE) {
                AiContentLabel(
                    source = state.source,
                    onReport = if (state.isAiReading) ({ showReport = true }) else null,
                    reported = state.reported,
                )
                Spacer(Modifier.height(12.dp))
                onOpenCard?.let { ZenPrimaryButton(LocalStrings.current.divination.shareCard, onClick = it, modifier = Modifier.fillMaxWidth()) }
                if (state.isAiReading) {
                    if (onOpenCard != null) Spacer(Modifier.height(8.dp))
                    ListenButton(
                        text = readingForSpeech(state.interpretation, LocalStrings.current.reading::sectionTitle),
                        premium = state.status.premium,
                        onOpenPaywall = onOpenPaywall,
                        log = viewModel::logEvent,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(20.dp))
                if (state.isAiReading) {
                    FollowUpSection(state.followUp, viewModel::onSendFollowUp, onOpenPaywall)
                    Spacer(Modifier.height(24.dp))
                }
                ScriptureSection(cast.primary, cast.relating, cast.changingPositions)
                Spacer(Modifier.height(20.dp))
                Text(
                    LocalStrings.current.divination.savedNote,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZenColors.BambooDeep,
                )
                Spacer(Modifier.height(12.dp))
                ZenSecondaryButton(LocalStrings.current.divination.backToCalm, onClick = onDone)
                Spacer(Modifier.height(28.dp))
            } else {
                Spacer(Modifier.height(24.dp))
            }
        } else {
            Text(
                LocalStrings.current.divination.unrolling,
                style = MaterialTheme.typography.bodyMedium,
                color = ZenColors.InkSoft,
            )
        }
        }
    }
    }
    if (showReport) {
        ReportDialog(
            onDismiss = { showReport = false },
            onSubmit = {
                showReport = false
                viewModel.onReport(it)
            },
        )
    }
    // Keep the newest words in view while the scroll unrolls, until the seeker scrolls on their own: never
    // pull the page out from under a finger, or back down once they have scrolled up to reread.
    var following by rememberSaveable { mutableStateOf(true) }
    val nearBottomPx = with(LocalDensity.current) { 64.dp.toPx() }
    LaunchedEffect(scroll) {
        launch { scroll.interactionSource.interactions.collect { if (it is DragInteraction.Start) following = false } }
        snapshotFlow { !scroll.isScrollInProgress && scroll.maxValue - scroll.value < nearBottomPx }
            .collect { settledAtBottom -> if (settledAtBottom) following = true }
    }
    LaunchedEffect(state.interpretation.length / 120) {
        if (state.phase == DivinationPhase.INTERPRETING && following && !scroll.isScrollInProgress && scroll.maxValue > 0) {
            scroll.animateScrollTo(scroll.maxValue)
        }
    }
}

/** The book's verdict, lifted from the scripture to sit right under the hexagram it belongs to. */
@Composable
private fun JudgmentLine(judgment: String, modifier: Modifier = Modifier) {
    if (judgment.isBlank()) return
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ZenColors.current.card.copy(alpha = 0.6f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(LocalStrings.current.reading.judgment, style = MaterialTheme.typography.labelMedium, color = ZenColors.CinnabarRed)
        Spacer(Modifier.height(2.dp))
        Text(judgment, style = MaterialTheme.typography.bodyLarge, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
    }
}

@Composable
private fun LeaveReadingDialog(savedInJournal: Boolean, onStay: () -> Unit, onLeave: () -> Unit) {
    val strings = LocalStrings.current.divination
    ZenDialog(
        title = strings.leaveTitle,
        body = if (savedInJournal) strings.leaveSaved else strings.leaveUnsaved,
        confirmLabel = strings.stay,
        onConfirm = onStay,
        dismissLabel = strings.leave,
        onDismiss = onLeave,
        onDismissRequest = onStay,
    )
}
