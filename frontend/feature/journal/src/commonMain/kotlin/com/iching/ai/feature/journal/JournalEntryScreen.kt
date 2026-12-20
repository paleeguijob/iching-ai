package com.iching.ai.feature.journal

import androidx.navigation3.runtime.NavKey
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.navigation.WishFulfilledRoute
import com.iching.ai.oracle.WishReadingSections
import kotlin.time.Clock
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.feature.share.puaShareContent
import com.iching.ai.feature.share.PuaShareSheet
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaRite
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.Reading
import com.iching.ai.feature.share.SiamSiShareSheet
import com.iching.ai.feature.share.siamsiShareContent
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.oracle.AiContentLabel
import com.iching.ai.oracle.CastSummary
import com.iching.ai.oracle.InterpretUi
import com.iching.ai.oracle.OracleSheet
import com.iching.ai.oracle.ScriptureSection
import com.iching.ai.oracle.SiamSiSlipContent
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.components.cachedIllustration
import com.iching.ai.ui.components.loadIllustration
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.strings.JournalStrings
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.formatShortDate
import com.iching.ai.ui.strings.formatTime
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlinx.coroutines.flow.drop

/**
 * One reading from the journal. With [onBack] it is a page of its own; without, it stands beside the journal's
 * list, on that page's ground and under no title. [onDeleted] runs once the reading is gone.
 */
@Composable
fun JournalEntryScreen(
    viewModel: JournalEntryViewModel,
    onBack: (() -> Unit)?,
    onDeleted: () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onAskHermit: (Reading) -> Unit,
    onInterpretSiamSi: (SiamSiRoute) -> Unit,
    /** Back to screen 8 for a wish not yet read, or on to screen 11 for one that came true. */
    onWish: (NavKey) -> Unit = {},
) {
    val entry by viewModel.entry.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val journal = strings.journal
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    // Shown again after the hermit was asked from the list beside it, the reading has new words.
    LaunchedEffect(viewModel) { viewModel.load() }
    PaperBackground(showMountains = false, painted = onBack != null) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            WarmTopBar(journal.title.takeIf { onBack != null }.orEmpty(), onBack = onBack, modifier = Modifier.padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp)) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(AppIcons.DeleteOutline, contentDescription = journal.deleteDescription, tint = ZenColors.InkSoft)
                }
            }
            val e = entry ?: return@Column
            e.pua?.let { toss ->
                PuaJournalDetail(e.reading, toss, viewModel::setOutcome, viewModel::logEvent)
                return@Column
            }
            e.wish?.let { wish ->
                WishJournalDetail(e, wish, viewModel, onOpenHexagram, onWish)
                return@Column
            }
            val slip = e.siamsi
            if (slip != null) {
                SiamSiJournalDetail(e.reading, slip, viewModel::setOutcome, viewModel::logEvent, onInterpretSiamSi)
                return@Column
            }
            val primary = e.primary ?: return@Column
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                CastSummary(
                    question = e.reading.question,
                    lines = e.reading.lines,
                    primary = primary,
                    relating = e.relating,
                    createdAtMillis = e.reading.createdAtMillis,
                    onHexagramClick = onOpenHexagram,
                )
                Spacer(Modifier.height(24.dp))
                OracleSheet(
                    text = e.reading.interpretation,
                    isComplete = true,
                    animate = false,
                    source = e.reading.source,
                )
                AiContentLabel(source = e.reading.source, onReport = null)
                if (e.reading.source == InterpretationSource.SCRIPTURE && e.reading.serverId != null) {
                    Spacer(Modifier.height(16.dp))
                    AskHermitCard(onClick = { onAskHermit(e.reading) })
                }
                if (e.reading.followUps.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(strings.divination.followUpTitle, color = ZenColors.CinnabarRed)
                    Spacer(Modifier.height(10.dp))
                    e.reading.followUps.forEach { turn ->
                        Text("“${turn.question}”", style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                        Spacer(Modifier.height(6.dp))
                        Text(turn.answer, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
                        Spacer(Modifier.height(14.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
                OutcomeSection(e.reading.outcome, e.reading.outcomeNote, viewModel::setOutcome)
                Spacer(Modifier.height(24.dp))
                ScriptureSection(primary, e.relating, e.reading.changingPositions)
                Spacer(Modifier.height(40.dp))
            }
        }
    }
    if (confirmDelete) {
        ZenDialog(
            title = journal.deleteTitle,
            body = journal.deleteBody,
            confirmLabel = journal.delete,
            onConfirm = {
                confirmDelete = false
                viewModel.delete(onDeleted)
            },
            destructive = true,
            dismissLabel = strings.common.cancel,
            onDismissRequest = { confirmDelete = false },
        )
    }
}

/**
 * A wish: when, the wish (or a silent one), its category and cast, the sage's reading, and what became of it.
 * The buttons follow the wish's state; one not yet read goes back to the sage within the seven days.
 */
@Composable
private fun WishJournalDetail(
    e: JournalEntry,
    wish: WishInfo,
    viewModel: JournalEntryViewModel,
    onOpenHexagram: (Int) -> Unit,
    onWish: (NavKey) -> Unit,
) {
    val strings = LocalStrings.current
    val w = strings.wish
    val lang = LocalAppLanguage.current
    val reading = e.reading
    val snoozed by viewModel.snoozed.collectAsStateWithLifecycle()
    var confirmWithdraw by rememberSaveable { mutableStateOf(false) }
    val now = Clock.System.now().toEpochMilliseconds()
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(
            "${formatShortDate(reading.createdAtMillis, lang)} · ${w.category(wish.category)}",
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkFaint,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (reading.question.isBlank()) w.silentWishTitle else "“${reading.question}”",
            style = MaterialTheme.typography.titleMedium,
            color = ZenColors.InkBlack,
        )
        wish.vow?.let {
            Spacer(Modifier.height(4.dp))
            Text(w.vowPromise(wish.vowText ?: w.vow(it)), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
        }
        Spacer(Modifier.height(8.dp))
        Text(wishStatusLabel(e, now, w), style = MaterialTheme.typography.labelLarge, color = ZenColors.CinnabarRed)
        e.primary?.let { primary ->
            Spacer(Modifier.height(16.dp))
            CastSummary(
                question = "",
                lines = reading.lines,
                primary = primary,
                relating = e.relating,
                createdAtMillis = reading.createdAtMillis,
                onHexagramClick = onOpenHexagram,
            )
        }
        Spacer(Modifier.height(20.dp))
        when (wish.status) {
            WishStatus.CAST -> {
                val action = journalAction(e, now)
                if (action is JournalAction.HearSage) {
                    ZenPrimaryButton(w.actionHearSage, onClick = { onWish(action.route) }, modifier = Modifier.fillMaxWidth())
                } else {
                    Text(w.statusExpired, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                }
            }
            else -> {
                WishReadingSections(reading.interpretation)
                AiContentLabel(source = InterpretationSource.AI, onReport = null, label = w.aiNote)
            }
        }
        when (wish.status) {
            WishStatus.READ -> {
                Spacer(Modifier.height(24.dp))
                SectionLabel(w.outcomeTitle, color = ZenColors.CinnabarRed)
                Spacer(Modifier.height(10.dp))
                ZenPrimaryButton(w.cameTrue, onClick = { viewModel.wishFulfilled { onWish(WishFulfilledRoute(reading.id)) } }, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                ZenSecondaryButton(w.notYet, onClick = viewModel::wishNotYet, modifier = Modifier.fillMaxWidth())
                if (snoozed) {
                    Text(w.notYetDone, style = MaterialTheme.typography.bodySmall, color = ZenColors.BambooDeep, modifier = Modifier.padding(top = 6.dp))
                }
                ZenTextButton(w.withdraw, onClick = { confirmWithdraw = true }, modifier = Modifier.fillMaxWidth())
            }
            WishStatus.FULFILLED -> {
                Spacer(Modifier.height(24.dp))
                ZenPrimaryButton(w.giveThanks, onClick = { onWish(WishFulfilledRoute(reading.id)) }, modifier = Modifier.fillMaxWidth())
            }
            else -> Unit
        }
        Spacer(Modifier.height(40.dp))
    }
    if (confirmWithdraw) {
        ZenDialog(
            title = w.withdrawTitle,
            body = w.withdrawBody,
            confirmLabel = w.withdraw,
            onConfirm = {
                confirmWithdraw = false
                viewModel.wishWithdrawn()
            },
            dismissLabel = strings.common.cancel,
            onDismissRequest = { confirmWithdraw = false },
        )
    }
}

/** A moon-block entry: when, the question (or a silent prayer), the answer, and "did it come true?". */
@Composable
private fun PuaJournalDetail(
    reading: Reading,
    rite: PuaRite,
    onOutcome: (Outcome?, String?) -> Unit,
    log: (String, Map<String, String>) -> Unit,
) {
    var sharing by rememberSaveable { mutableStateOf(false) }
    val strings = LocalStrings.current
    val pua = strings.pua
    val lang = LocalAppLanguage.current
    val shareable = rite.outcome == PuaOutcome.YES || rite.outcome == PuaOutcome.NO
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(
            "${formatShortDate(reading.createdAtMillis, lang)} · ${formatTime(reading.createdAtMillis, lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkFaint,
        )
        Spacer(Modifier.height(12.dp))
        Text(pua.title, style = MaterialTheme.typography.labelLarge, color = ZenColors.CinnabarRed)
        if (reading.question.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text("“${reading.question}”", style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack)
        }
        Spacer(Modifier.height(16.dp))
        ZenCard(Modifier.fillMaxWidth()) {
            Text(
                pua.headline(rite),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = ZenColors.CinnabarRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            rite.last?.let {
                Text(pua.faces(it), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            Text(pua.journalMeaning(rite), style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            pua.riteNote(rite)?.let {
                Spacer(Modifier.height(8.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
        // A laugh or a rite left halfway has no answer to share.
        if (shareable) {
            Spacer(Modifier.height(16.dp))
            ZenSecondaryButton(pua.share, onClick = { sharing = true }, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(24.dp))
        OutcomeSection(reading.outcome, reading.outcomeNote, onOutcome)
        Spacer(Modifier.height(40.dp))
    }
    if (sharing && shareable) {
        PuaShareSheet(puaShareContent(rite, reading.createdAtMillis, pua), log = log, onDismiss = { sharing = false })
    }
}

/** A Siam Si entry: the slip read-only with its saved interpretation, or just its number when the set is gone. */
@Composable
private fun SiamSiJournalDetail(
    reading: Reading,
    slip: SiamSiJournal,
    onOutcome: (Outcome?, String?) -> Unit,
    log: (String, Map<String, String>) -> Unit,
    onInterpret: (SiamSiRoute) -> Unit,
) {
    var sharing by rememberSaveable { mutableStateOf(false) }
    val strings = LocalStrings.current
    val journal = strings.journal
    val lang = LocalAppLanguage.current
    val interpretRoute = siamsiInterpretRoute(reading)
    val set = slip.set
    val stick = slip.stick
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(
            "${formatShortDate(reading.createdAtMillis, lang)} · ${formatTime(reading.createdAtMillis, lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkFaint,
        )
        Spacer(Modifier.height(12.dp))
        if (set != null && stick != null) {
            SiamSiSlipContent(
                set = set,
                stick = stick,
                question = reading.question,
                category = reading.category,
                interpret = InterpretUi(text = reading.interpretation),
                status = AccountStatus.UNKNOWN_FREE,
                onInterpret = interpretRoute?.let { route -> { onInterpret(route) } },
                onSendFollowUp = null,
                onOpenPaywall = {},
                animateInterpretation = false,
                onShare = { sharing = true },
                showQuestion = true,
            )
            if (reading.interpretation.isBlank()) {
                Spacer(Modifier.height(16.dp))
                ZenSecondaryButton(journal.shareSlip, onClick = { sharing = true }, modifier = Modifier.fillMaxWidth())
            }
            if (sharing) {
                SiamSiShareSheet(siamsiShareContent(set, stick, strings.share, strings.common), log = log, onDismiss = { sharing = false })
            }
        } else {
            Text(slip.label, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack)
            Text(journal.setMissing, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint)
            if (reading.interpretation.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                OracleSheet(text = reading.interpretation, isComplete = true, animate = false, source = reading.source)
            }
        }
        if (reading.followUps.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionLabel(strings.divination.followUpTitle, color = ZenColors.CinnabarRed)
            Spacer(Modifier.height(10.dp))
            reading.followUps.forEach { turn ->
                Text("“${turn.question}”", style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                Spacer(Modifier.height(6.dp))
                Text(turn.answer, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
                Spacer(Modifier.height(14.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        OutcomeSection(reading.outcome, reading.outcomeNote, onOutcome)
        Spacer(Modifier.height(40.dp))
    }
}

/**
 * A small Siam Si stick in place of the hexagram figure on a journal row: the 3D render
 * ([ArtPaths.SIAMSI_STICK], drawn lying flat, red tip right) turned upright, or a bamboo stick drawn here until it ships.
 */
@Composable
internal fun SiamSiStickIcon() {
    val render by produceState(cachedIllustration(ArtPaths.SIAMSI_STICK)) {
        if (value == null) value = loadIllustration(ArtPaths.SIAMSI_STICK)
    }
    Box(
        Modifier.size(width = 34.dp, height = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        render?.let { stick ->
            Image(
                stick,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                // Laid along 42 dp, then turned so the red tip points up, leaning right like a drawn stick.
                modifier = Modifier.requiredSize(width = 42.dp, height = 10.dp).graphicsLayer { rotationZ = -76f },
            )
            return@Box
        }
        Canvas(
            Modifier
                .size(width = 9.dp, height = 40.dp)
                .graphicsLayer { rotationZ = 14f },
        ) {
            val p = ZenColors.current
            val w = 7.dp.toPx()
            val h = 38.dp.toPx()
            val left = (size.width - w) / 2
            val top = (size.height - h) / 2
            val round = CornerRadius(w / 2)
            val drop = 1.5.dp.toPx()
            drawRoundRect(p.stickDeep.copy(alpha = 0.3f), Offset(left + drop, top + drop), Size(w, h), round)
            drawRoundRect(
                Brush.horizontalGradient(listOf(p.stickDeep, p.stickLight, p.stickDeep), startX = left, endX = left + w),
                Offset(left, top),
                Size(w, h),
                round,
            )
            val band = 1.dp.toPx()
            listOf(0.30f, 0.62f).forEach { at ->
                drawRect(p.bambooGreen.copy(alpha = 0.6f), Offset(left, top + h * at), Size(w, band))
            }
            drawRoundRect(
                Color.White.copy(alpha = 0.4f),
                Offset(left + w * 0.28f, top + w * 0.5f),
                Size(1.dp.toPx(), h - w),
                CornerRadius(0.5.dp.toPx()),
            )
        }
    }
}

internal fun outcomeLabel(outcome: Outcome, strings: JournalStrings) = when (outcome) {
    Outcome.YES -> strings.outcomeYes
    Outcome.PARTLY -> strings.outcomePartly
    Outcome.NO -> strings.outcomeNo
}

/** "Did it come true?" with a private note — the heart of the Destiny Journal. */
@Composable
private fun OutcomeSection(outcome: Outcome?, note: String?, onChange: (Outcome?, String?) -> Unit) {
    var draft by rememberSaveable(note) { mutableStateOf(note.orEmpty()) }
    val strings = LocalStrings.current.journal
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(strings.outcomeQuestion)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Outcome.entries.forEach { o ->
                val selected = o == outcome
                Text(
                    outcomeLabel(o, strings),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) ZenColors.PaperCream else ZenColors.BambooDeep,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) ZenColors.BambooDeep else ZenColors.PaperCream)
                        .border(1.dp, ZenColors.BambooGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .clickable { onChange(if (selected) null else o, draft) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { if (it.length <= 2000) draft = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(strings.notePlaceholder, color = ZenColors.InkFaint) },
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZenColors.current.outline,
                unfocusedBorderColor = ZenColors.current.outlineVariant,
                focusedContainerColor = ZenColors.Card,
                unfocusedContainerColor = ZenColors.Card,
            ),
        )
        if (draft != note.orEmpty()) {
            TextButton(onClick = { onChange(outcome, draft) }) { Text(strings.save, color = ZenColors.BambooDeep) }
        }
    }
}

/** A cast the server knows but the hermit never finished (left mid-reading, out of quota, or a failure). */
@Composable
private fun AskHermitCard(onClick: () -> Unit) {
    val strings = LocalStrings.current.journal
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ZenColors.CinnabarRed.copy(alpha = 0.07f))
            .padding(16.dp),
    ) {
        Text(
            strings.askHermitBody,
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkBlack,
        )
        Spacer(Modifier.height(12.dp))
        ZenPrimaryButton(strings.askHermitAction, onClick = onClick, modifier = Modifier.fillMaxWidth())
    }
}
