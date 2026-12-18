package com.iching.ai.feature.siamsi

import com.iching.ai.oracle.PuaBlocks
import com.iching.ai.oracle.PuaResultCard
import com.iching.ai.oracle.RoundDots
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.feature.share.CardPageHost
import com.iching.ai.feature.share.CloseCardPageDialog
import com.iching.ai.feature.share.ReadingBack
import com.iching.ai.feature.share.SiamSiCardPage
import com.iching.ai.feature.share.readingBack
import com.iching.ai.feature.share.siamsiShareContent
import com.iching.ai.oracle.FallenStage
import com.iching.ai.oracle.PreCastSheet
import com.iching.ai.oracle.SafetyStage
import com.iching.ai.oracle.SiamSiCylinder
import com.iching.ai.oracle.SiamSiSlipContent
import com.iching.ai.oracle.siamsiPreCastCopy
import com.iching.ai.platform.ShakeAccumulator
import com.iching.ai.platform.ZenSound
import com.iching.ai.platform.rememberHaptics
import com.iching.ai.platform.rememberShakeDetector
import com.iching.ai.platform.rememberSoundPlayer
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.CentredScroll
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.TabletopPanes
import com.iching.ai.ui.layout.TallColumn
import com.iching.ai.ui.layout.TitledPages
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlin.time.Clock
import kotlinx.coroutines.delay

private const val RATTLE_EVERY_MILLIS = 420L
private const val SHAKE_VISIBLE_MILLIS = 300L
private const val BUZZ_EVERY_MILLIS = 140L

/** One Siam Si draw: shake the cylinder, see the stick, toss the pua, open the slip. */
@Composable
fun SiamSiScreen(
    viewModel: SiamSiViewModel,
    onBack: () -> Unit,
    onOpenPaywall: () -> Unit,
    onHome: () -> Unit = onBack,
    // Closing the slip's card ends the draw: a new one goes Home rather than back to the cylinder, one
    // reopened from the journal goes back to the journal.
    onCloseCard: () -> Unit = onHome,
) {
    val stage by viewModel.stage.collectAsStateWithLifecycle()
    val interpret by viewModel.interpret.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val strings = LocalStrings.current.siamsi

    LaunchedEffect(stage) { if (stage == SiamSiStage.Unpaid) onBack() }
    LaunchedEffect(interpret.message) {
        if (interpret.message != null) {
            delay(4_000)
            viewModel.onMessageShown()
        }
    }
    interpret.sheet?.let { ui ->
        PreCastSheet(
            ui = ui,
            onWatchAd = viewModel::onWatchAd,
            onBuyCoins = viewModel::onBuyCoins,
            onScriptureOnly = viewModel::onSheetDismissed,
            onPremium = {
                viewModel.onPremium()
                onOpenPaywall()
            },
            onCastFromReady = viewModel::onInterpretFromReady,
            onDismiss = viewModel::onSheetDismissed,
            copy = LocalStrings.current.home.siamsiPreCastCopy(),
        )
    }

    val set = viewModel.set
    val slip = stage as? SiamSiStage.Slip
    // The slip opens on its card page, as the I Ching reading does. "Read the full slip" goes on to the slip;
    // back from it returns to the card, and the card's cross asks before it leaves.
    var cardShown by rememberSaveable { mutableStateOf(false) }
    var cardOpen by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(slip != null && set != null) {
        if (!cardShown && slip != null && set != null) {
            cardShown = true
            cardOpen = true
        }
    }
    val onCardPage = cardOpen && slip != null && set != null
    // On two pages the card and the slip stand side by side.
    val sideBySide = LocalLayoutMode.current == LayoutMode.BOOK && slip != null && set != null

    // Ask before leaving only when something would be lost, as the I Ching cast does.
    val leaveWarning = siamsiLeaveWarning(stage, interpret)
    var confirmLeave by rememberSaveable { mutableStateOf<SiamSiLeaveWarning?>(null) }
    var confirmClose by rememberSaveable { mutableStateOf(false) }
    // The pua round last seen to its end. Above the choice of layout, so folding the phone never throws it again.
    var landedRounds by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(stage == SiamSiStage.Shaking) { if (stage == SiamSiStage.Shaking) landedRounds = 0 }
    val back = readingBack(hasCard = cardShown && slip != null, cardOpen = cardOpen, sideBySide = sideBySide, leavingInterrupts = leaveWarning != null)
    val requestBack = {
        when (back) {
            ReadingBack.SHOW_CARD -> cardOpen = true
            ReadingBack.CONFIRM -> if (leaveWarning != null) confirmLeave = leaveWarning else confirmClose = true
            ReadingBack.LEAVE -> onBack()
        }
    }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = back != ReadingBack.LEAVE,
        onBackCompleted = { requestBack() },
    )
    confirmLeave?.let { warning ->
        LeaveDrawDialog(
            warning = warning,
            onStay = { confirmLeave = null },
            onLeave = {
                confirmLeave = null
                onBack()
            },
        )
    }
    if (confirmClose) {
        CloseCardPageDialog(
            saved = true,
            onStay = { confirmClose = false },
            onClose = {
                confirmClose = false
                onCloseCard()
            },
        )
    }

    val warm = warmColors()
    // The draw stands on the warm field like the I Ching toss; the slip reads on the sheet.
    // A tall window splits at the fold for the draw; every other page is a single column there.
    val drawing = leaveWarning == SiamSiLeaveWarning.DRAW || stage == SiamSiStage.Shaking
    TallColumn(enabled = !drawing) {
        // The slip opens on its card; "Read the full slip" pushes the slip over it, and back pops it off.
        CardPageHost(
            cardOpen = onCardPage,
            sideBySide = sideBySide,
            card = {
                if (set != null && slip != null) {
                    SiamSiCardPage(
                        content = siamsiShareContent(set, slip.stick, LocalStrings.current.share, LocalStrings.current.common),
                        log = viewModel::logEvent,
                        onShown = viewModel::onCardShown,
                        onClose = { requestBack() },
                        onReadInFull = if (sideBySide) null else ({ cardOpen = false }),
                    )
                }
            },
            page = {
                // On two pages, and over the tabletop, a stage places the title on its own first page.
                val split = LocalLayoutMode.current != LayoutMode.COMPACT
                val puaNumber = when (val s = stage) {
                    is SiamSiStage.Tossing -> s.number
                    is SiamSiStage.Pua -> s.progress.rounds.last().stick
                    is SiamSiStage.Confirmed -> s.stick.number
                    else -> null
                }
                val topBar: @Composable () -> Unit = {
                    WarmTopBar(
                        title = when {
                            slip != null -> strings.titleSlip
                            puaNumber != null -> strings.titlePua
                            else -> strings.titleSiamsi
                        },
                        onBack = requestBack,
                        modifier = Modifier.then(if (split) Modifier.statusBarsPadding() else Modifier).padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp),
                    ) {
                        if (puaNumber != null) {
                            Text(
                                strings.stickLabel(puaNumber),
                                style = MaterialTheme.typography.bodySmall,
                                color = ZenColors.InkSoft,
                            )
                        }
                    }
                }
                val ground = if (slip != null) warm.sheet else warm.field
                Box(Modifier.fillMaxSize().then(if (sideBySide) Modifier else Modifier.intoStrip().background(ground).outOfStrip())) {
                    Column(Modifier.fillMaxSize().then(if (split) Modifier else Modifier.statusBarsPadding())) {
                        // Beside its card the slip needs no title of its own.
                        if (!split && !sideBySide) topBar()
                        when (val s = stage) {
                            SiamSiStage.Loading, SiamSiStage.Unpaid -> TitledPages(topBar) {}
                            is SiamSiStage.Safety -> TitledPages(topBar) { SafetyStage(s.message, onDone = onBack) }
                            SiamSiStage.Shaking -> ShakeStage(viewModel, soundEnabled, topBar)
                            is SiamSiStage.Fallen -> DrawStep(progress = 0.75f, button = strings.confirmByPua, onButton = viewModel::onStartPua, topBar = topBar) {
                                Spacer(Modifier.weight(1f))
                                FallenStage(s.number)
                            }
                            is SiamSiStage.Tossing -> PuaStep(
                                topBar = topBar,
                                landedRounds = landedRounds,
                                onLanded = { landedRounds = it },
                                results = s.results,
                                shown = null,
                                autoConfirmed = false,
                                button = strings.tossPua,
                                onButton = viewModel::onTossPua,
                                onToss = viewModel::onTossPua,
                            )
                            is SiamSiStage.Pua -> PuaStep(
                                topBar = topBar,
                                landedRounds = landedRounds,
                                onLanded = { landedRounds = it },
                                results = s.progress.rounds.mapNotNull { it.result },
                                shown = s.progress.rounds.last().result,
                                autoConfirmed = false,
                                button = strings.shakeAgain,
                                onButton = viewModel::onReshake,
                                onToss = null,
                            )
                            is SiamSiStage.Confirmed -> PuaStep(
                                topBar = topBar,
                                landedRounds = landedRounds,
                                onLanded = { landedRounds = it },
                                results = s.progress.rounds.mapNotNull { it.result },
                                shown = s.progress.rounds.last().result,
                                autoConfirmed = s.autoConfirmed,
                                button = when {
                                    s.opening -> LocalStrings.current.common.openingAd
                                    viewModel.slipNeedsAd -> strings.openSlipWithAd
                                    else -> strings.openSlip
                                },
                                onButton = viewModel::onOpenSlip,
                                onToss = null,
                                notice = s.notice,
                            )
                            is SiamSiStage.Slip -> if (set != null) {
                                Column(
                                    Modifier
                                        .weight(1f)
                                        .verticalScroll(rememberScrollState())
                                        .navigationBarsPadding()
                                        .padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.sm),
                                ) {
                                    if (sideBySide) Spacer(Modifier.height(ZenSpacing.md))
                                    SiamSiSlipContent(
                                        set = set,
                                        stick = s.stick,
                                        question = viewModel.question,
                                        category = viewModel.category,
                                        interpret = interpret,
                                        status = status,
                                        onInterpret = viewModel::onInterpret,
                                        onSendFollowUp = viewModel::onSendFollowUp,
                                        onOpenPaywall = onOpenPaywall,
                                        onReport = viewModel::onReport,
                                    )
                                    // The slip's card, to share or save, whether or not the hermit has interpreted it.
                                    if (!sideBySide) {
                                        Spacer(Modifier.height(ZenSpacing.lg))
                                        ZenPrimaryButton(strings.shareSlip, onClick = { cardOpen = true }, modifier = Modifier.fillMaxWidth())
                                    }
                                    // The end of the ritual, as on the I Ching reading.
                                    Spacer(Modifier.height(ZenSpacing.md))
                                    ZenSecondaryButton(
                                        LocalStrings.current.divination.backToCalm,
                                        onClick = onHome,
                                        modifier = Modifier.align(Alignment.CenterHorizontally),
                                    )
                                    Spacer(Modifier.height(ZenSpacing.md))
                                }
                            }
                        }
                    }
                }
            },
        )    }
}

@Composable
private fun LeaveDrawDialog(warning: SiamSiLeaveWarning, onStay: () -> Unit, onLeave: () -> Unit) {
    val strings = LocalStrings.current.siamsi
    val (title, body) = when (warning) {
        SiamSiLeaveWarning.DRAW -> strings.leaveDrawTitle to strings.leaveDrawBody
        SiamSiLeaveWarning.INTERPRETING -> strings.leaveInterpretTitle to strings.leaveInterpretBody
        SiamSiLeaveWarning.INTERPRETING_RESUMABLE -> strings.leaveInterpretTitle to strings.leaveResumableBody
    }
    ZenDialog(
        title = title,
        body = body,
        confirmLabel = strings.stay,
        onConfirm = onStay,
        dismissLabel = strings.leave,
        onDismiss = onLeave,
        onDismissRequest = onStay,
    )
}

/** The thin ink line under the bar: how far through the ritual the seeker is. */
@Composable
private fun DrawProgress(fraction: Float) {
    Box(
        Modifier
            .padding(horizontal = ZenSpacing.screen)
            .fillMaxWidth()
            .height(3.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(ZenColors.current.outlineVariant),
    ) {
        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().clip(RoundedCornerShape(2.dp)).background(ZenColors.InkBlack))
    }
}

/**
 * A step of the draw: [content] to watch, [aside] what came of it, then the main button.
 *
 * On a phone they follow one another between the progress line and the pinned button. On two pages [content] has
 * the left one under [topBar], and the rest stands on the right; over the tabletop [content] is above the fold
 * and the rest below it. [content] begins with a spacer weighing 1 to centre it with the one this adds after; it is told how much room there is.
 */
@Composable
private fun DrawStep(
    progress: Float,
    button: String?,
    onButton: () -> Unit,
    topBar: @Composable () -> Unit,
    bottom: (@Composable (Modifier) -> Unit)? = null,
    notice: String? = null,
    aside: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.(room: Dp) -> Unit,
) {
    val foot: @Composable (Modifier) -> Unit = { buttonModifier ->
        notice?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = ZenColors.CinnabarRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = ZenSpacing.screen).padding(top = ZenSpacing.sm),
            )
        }
        Box(Modifier.padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.lg)) {
            when {
                bottom != null -> bottom(buttonModifier)
                button != null -> ZenPrimaryButton(button, onClick = onButton, modifier = buttonModifier.fillMaxWidth())
            }
        }
    }
    val mode = LocalLayoutMode.current
    if (mode == LayoutMode.COMPACT) {
        Column(Modifier.fillMaxSize().navigationBarsPadding()) {
            Spacer(Modifier.height(ZenSpacing.sm))
            DrawProgress(progress)
            BoxWithConstraints(Modifier.weight(1f)) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = ZenSpacing.screen),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    content(this@BoxWithConstraints.maxHeight)
                    aside()
                    Spacer(Modifier.weight(1f))
                }
            }
            foot(Modifier)
        }
        return
    }
    val first: @Composable BoxScope.() -> Unit = {
        Column(Modifier.fillMaxSize().then(if (mode == LayoutMode.BOOK) Modifier.navigationBarsPadding() else Modifier)) {
            topBar()
            BoxWithConstraints(Modifier.weight(1f)) {
                CentredScroll(Modifier.fillMaxSize()) {
                    content(this@BoxWithConstraints.maxHeight)
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    val second: @Composable BoxScope.() -> Unit = {
        Column(Modifier.fillMaxSize().then(if (mode == LayoutMode.BOOK) Modifier.statusBarsPadding() else Modifier).navigationBarsPadding()) {
            Spacer(Modifier.height(ZenSpacing.lg))
            DrawProgress(progress)
            CentredScroll(Modifier.weight(1f)) {
                Spacer(Modifier.weight(1f))
                aside()
                Spacer(Modifier.weight(1f))
            }
            foot(Modifier.heightIn(min = if (mode == LayoutMode.TALL) 72.dp else 0.dp))
        }
    }
    if (mode == LayoutMode.BOOK) BookPanes(left = first, right = second) else TabletopPanes(top = first, bottom = second)
}

@Composable
private fun QuestionLine(question: String) {
    Text(
        if (question.isBlank()) LocalStrings.current.siamsi.prayInHeart else "“$question”",
        style = MaterialTheme.typography.bodyMedium,
        color = ZenColors.InkSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = ZenSpacing.lg, start = ZenSpacing.sm, end = ZenSpacing.sm),
    )
}

/** A press shorter than this is a tap. */
private const val TAP_MILLIS = 350L

/** How long a tap shakes for: past the 1.5 s of shaking a draw needs. */
private const val TAP_SHAKE_MILLIS = 1_800L

/** The height [SiamSiCylinder] needs at full size, its tallest stick included. */
private val CylinderRoom = 410.dp

@Composable
private fun ShakeStage(viewModel: SiamSiViewModel, soundEnabled: Boolean, topBar: @Composable () -> Unit) {
    val detector = rememberShakeDetector()
    val sound = rememberSoundPlayer()
    val haptics = rememberHaptics()
    val accumulator = remember { ShakeAccumulator() }
    var held by remember { mutableStateOf(false) }
    var lastShakeAt by remember { mutableLongStateOf(0L) }
    var recentlyShaken by remember { mutableStateOf(false) }
    val onShaken by rememberUpdatedState(viewModel::onShaken)
    val strings = LocalStrings.current.siamsi
    fun clock() = Clock.System.now().toEpochMilliseconds()
    fun sample(g: Float) {
        val at = clock()
        if (g >= 1.6f) {
            if (lastShakeAt == 0L) viewModel.onShakeStarted()
            lastShakeAt = at
        }
        if (accumulator.onSample(g, at)) {
            haptics.thud()
            onShaken()
        }
    }
    DisposableEffect(detector) {
        detector.start { g -> sample(g) }
        onDispose { detector.stop() }
    }
    // A quick tap shakes on its own long enough to draw; holding shakes for as long as it is held.
    var pressedAt by remember { mutableLongStateOf(0L) }
    var tapShakeUntil by remember { mutableLongStateOf(0L) }
    val onHold: (Boolean) -> Unit = { down ->
        val at = clock()
        if (down) pressedAt = at else if (at - pressedAt < TAP_MILLIS) tapShakeUntil = at + TAP_SHAKE_MILLIS
        held = down
    }
    LaunchedEffect(held, tapShakeUntil) {
        while (held || clock() < tapShakeUntil) {
            sample(2f)
            delay(100)
        }
    }
    // Settles the cylinder once shaking stops, without a forever-running ticker while idle.
    LaunchedEffect(lastShakeAt) {
        if (lastShakeAt == 0L) return@LaunchedEffect
        recentlyShaken = true
        val remaining = SHAKE_VISIBLE_MILLIS - (clock() - lastShakeAt)
        if (remaining > 0L) delay(remaining)
        recentlyShaken = false
    }
    val shaking = held || recentlyShaken
    LaunchedEffect(shaking, soundEnabled) {
        while (shaking && soundEnabled) {
            sound.play(ZenSound.STICK_RATTLE)
            delay(RATTLE_EVERY_MILLIS)
        }
    }
    // The sticks knocking in the hand, felt even with the sound off.
    LaunchedEffect(shaking) {
        while (shaking) {
            haptics.tick()
            delay(BUZZ_EVERY_MILLIS)
        }
    }
    DrawStep(
        progress = 0.5f,
        button = null,
        onButton = {},
        topBar = topBar,
        bottom = { HoldButton(strings.holdToShake, onHold, it) },
        aside = {
            Spacer(Modifier.height(ZenSpacing.md))
            Text(strings.shakeHint, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
        },
    ) { room ->
        QuestionLine(viewModel.question)
        // On a low window the cylinder takes the room the question and the hint leave, so its sticks never cover them.
        if (room < CylinderRoom + 90.dp) {
            BoxWithConstraints(Modifier.weight(9f), contentAlignment = Alignment.BottomCenter) {
                val density = LocalDensity.current
                val scale = (maxHeight / CylinderRoom).coerceIn(0.5f, 1f)
                CompositionLocalProvider(LocalDensity provides Density(density.density * scale, density.fontScale)) {
                    SiamSiCylinder(shaking = shaking, onHoldChange = onHold)
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
            SiamSiCylinder(shaking = shaking, onHoldChange = onHold)
        }
    }
}

/** The main button's look; it reports press and release, so a tap and a hold can both shake. */
@Composable
private fun HoldButton(text: String, onHoldChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ZenColors.InkBlack)
            .semantics { role = Role.Button }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    onHoldChange(true)
                    waitForUpOrCancellation()
                    onHoldChange(false)
                }
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(8.dp).background(ZenColors.CinnabarSoft, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = ZenColors.PaperCream)
    }
}

/**
 * The pua screen: the blocks (tap to toss while [onToss] is set), the result of the last toss with a dot per
 * round, the rules, and the next step. A round up to [landedRounds] has been seen to land already.
 */
@Composable
private fun PuaStep(
    topBar: @Composable () -> Unit,
    landedRounds: Int,
    onLanded: (Int) -> Unit,
    results: List<PuaResult>,
    shown: PuaResult?,
    autoConfirmed: Boolean,
    button: String,
    onButton: () -> Unit,
    onToss: (() -> Unit)?,
    notice: String? = null,
) {
    val strings = LocalStrings.current.siamsi
    DrawStep(
        progress = 0.9f,
        button = button,
        onButton = onButton,
        topBar = topBar,
        notice = notice,
        aside = {
            Spacer(Modifier.height(ZenSpacing.lg))
            // Room kept for the result card, so the blocks do not jump when it appears after the toss.
            Box(Modifier.fillMaxWidth().heightIn(min = 132.dp), contentAlignment = Alignment.TopCenter) {
                if (shown != null) {
                    PuaResultCard(results, autoConfirmed)
                } else if (results.isNotEmpty()) {
                    RoundDots(results)
                }
            }
            Spacer(Modifier.height(ZenSpacing.sm))
            Text(
                strings.puaRules,
                style = MaterialTheme.typography.labelSmall,
                color = ZenColors.InkSoft,
                textAlign = TextAlign.Center,
            )
        },
    ) {
        Text(
            strings.tossPrompt,
            style = MaterialTheme.typography.bodyMedium,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = ZenSpacing.lg),
        )
        // The space above the blocks is where they fly when tossed.
        Spacer(Modifier.weight(1f))
        PuaBlocks(result = shown, onToss = onToss, landed = shown != null && results.size <= landedRounds, onLanded = { onLanded(results.size) })
    }
}
