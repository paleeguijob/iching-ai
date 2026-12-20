package com.iching.ai.feature.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavKey
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.wish.WishBadge
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishTasks
import com.iching.ai.domain.wish.keptVow
import com.iching.ai.domain.wish.wishBadge
import com.iching.ai.domain.wish.wishDay
import com.iching.ai.domain.wish.wishTasks
import com.iching.ai.feature.journal.WishDetailBlock.CAST
import com.iching.ai.feature.journal.WishDetailBlock.HEAR_SAGE
import com.iching.ai.feature.journal.WishDetailBlock.OUTCOME
import com.iching.ai.feature.journal.WishDetailBlock.READING
import com.iching.ai.feature.journal.WishDetailBlock.READ_AGAIN
import com.iching.ai.feature.journal.WishDetailBlock.STATUS
import com.iching.ai.feature.journal.WishDetailBlock.THANKS
import com.iching.ai.feature.journal.WishDetailBlock.WAITING
import com.iching.ai.feature.journal.WishDetailBlock.WISH
import com.iching.ai.navigation.WishFulfilledRoute
import com.iching.ai.oracle.AiContentLabel
import com.iching.ai.oracle.CastSummary
import com.iching.ai.oracle.WishReadingSections
import com.iching.ai.oracle.WishTaskList
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.formatShortDate
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** The parts of a wish's page, in the order they are shown. */
enum class WishDetailBlock { WISH, STATUS, OUTCOME, WAITING, CAST, READ_AGAIN, READING, HEAR_SAGE, THANKS }

/** What a wish's page shows: what the seeker can do now comes before what is only there to look back on. */
fun wishDetailBlocks(wish: WishInfo, now: Long): List<WishDetailBlock> = when (wish.status) {
    WishStatus.CAST -> listOf(WISH, STATUS, CAST, HEAR_SAGE)
    WishStatus.READ ->
        if (wishBadge(wish, now) == WishBadge.ASK) listOf(WISH, OUTCOME, WAITING, CAST, READ_AGAIN) else listOf(WISH, WAITING, CAST, READ_AGAIN, OUTCOME)
    WishStatus.FULFILLED -> listOf(WISH, STATUS, CAST, READING, THANKS)
    WishStatus.THANKED, WishStatus.WITHDRAWN -> listOf(WISH, STATUS, CAST, READING)
}

/**
 * A wish in the journal. While it waits, the day and the sage's things to do lead, his whole reading folds away under
 * a button, and what became of it is asked last, or first once its day has come. One not yet read goes back to the
 * sage within the seven days.
 */
@Composable
internal fun WishJournalDetail(
    e: JournalEntry,
    wish: WishInfo,
    now: Long,
    /** "ยังไม่สมหวัง" was just tapped. */
    snoozed: Boolean,
    onTask: (Int) -> Unit,
    onCameTrue: () -> Unit,
    onNotYet: () -> Unit,
    onWithdraw: () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onWish: (NavKey) -> Unit,
) {
    val strings = LocalStrings.current
    val w = strings.wish
    val reading = e.reading
    val tasks = remember(reading) { wishTasks(reading) }
    var confirmWithdraw by rememberSaveable { mutableStateOf(false) }
    var readingOpen by rememberSaveable { mutableStateOf(false) }
    // Settled when the page opens: "not yet" moves the reminder, and the buttons must not jump from under the finger.
    val blocks = remember(reading.id, wish.status) { wishDetailBlocks(wish, now) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(ZenSpacing.lg),
    ) {
        blocks.forEach { block ->
            when (block) {
                WISH -> WishWords(e, wish)
                STATUS -> Text(wishStatusLabel(e, now, w), style = MaterialTheme.typography.labelLarge, color = ZenColors.CinnabarRed)
                OUTCOME -> Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.sm)) {
                    SectionLabel(w.outcomeTitle, color = ZenColors.CinnabarRed)
                    ZenPrimaryButton(w.cameTrue, onClick = onCameTrue, modifier = Modifier.fillMaxWidth())
                    ZenSecondaryButton(w.notYet, onClick = onNotYet, modifier = Modifier.fillMaxWidth())
                    if (snoozed) {
                        Text(
                            w.notYetDone,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZenColors.BambooDeep,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                    ZenTextButton(w.withdraw, onClick = { confirmWithdraw = true }, modifier = Modifier.fillMaxWidth())
                }
                WAITING -> WaitingCard(e, wish, tasks, now, onTask)
                CAST -> e.primary?.let { primary ->
                    CastSummary(
                        question = null,
                        lines = reading.lines,
                        primary = primary,
                        relating = e.relating,
                        createdAtMillis = null,
                        onHexagramClick = onOpenHexagram,
                    )
                }
                READ_AGAIN -> {
                    // Without its headings there are no tasks above, so nothing is gained by folding the words away.
                    if (tasks != null) {
                        ZenSecondaryButton(w.readAgain, onClick = { readingOpen = !readingOpen }, modifier = Modifier.fillMaxWidth())
                    }
                    if (tasks == null || readingOpen) SagesWords(e, wish, onTask)
                }
                READING -> SagesWords(e, wish, onTask = null)
                HEAR_SAGE -> (journalAction(e, now) as? JournalAction.HearSage)?.let { action ->
                    ZenPrimaryButton(w.actionHearSage, onClick = { onWish(action.route) }, modifier = Modifier.fillMaxWidth())
                }
                THANKS ->
                    ZenPrimaryButton(w.giveThanks, onClick = { onWish(WishFulfilledRoute(reading.id)) }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(ZenSpacing.lg))
    }
    if (confirmWithdraw) {
        ZenDialog(
            title = w.withdrawTitle,
            body = w.withdrawBody,
            confirmLabel = w.withdraw,
            onConfirm = {
                confirmWithdraw = false
                onWithdraw()
            },
            dismissLabel = strings.common.cancel,
            onDismissRequest = { confirmWithdraw = false },
        )
    }
}

/** When, about what, the wish itself (or that it was made in silence) and the vow made with it. */
@Composable
private fun WishWords(e: JournalEntry, wish: WishInfo) {
    val w = LocalStrings.current.wish
    Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.xs)) {
        Text(
            "${formatShortDate(e.reading.createdAtMillis, LocalAppLanguage.current)} · ${w.category(wish.category)}",
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkSoft,
        )
        Text(
            e.reading.question.takeIf { it.isNotBlank() }?.let { "“$it”" } ?: w.silentWishTitle,
            style = MaterialTheme.typography.titleMedium,
            color = ZenColors.InkBlack,
        )
        wish.keptVow?.let {
            Text(w.vowPromise(wish.vowText ?: w.vow(it)), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
        }
    }
}

/** How long the wish has waited, and the sage's things to do with their ticks. */
@Composable
private fun WaitingCard(e: JournalEntry, wish: WishInfo, tasks: WishTasks?, now: Long, onTask: (Int) -> Unit) = ZenCard {
    val w = LocalStrings.current.wish
    val readAt = wish.readAtMillis ?: e.reading.createdAtMillis
    val day = wishDay(readAt, now).coerceAtLeast(1)
    val of = wish.remindAtMillis?.let { wishDay(readAt, it) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm)) {
        Text(w.statusWaiting, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZenColors.BambooDeep, modifier = Modifier.weight(1f))
        // Past the day it was to be asked, "day 45 of 30" says nothing.
        Text(w.waitingDay(day, of?.takeIf { day <= it }), style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
    }
    if (of != null && of > 0) WishBar(day / of.toFloat(), Modifier.fillMaxWidth().padding(top = ZenSpacing.sm))
    if (tasks == null) return@ZenCard
    Text(
        w.tasksQuestion,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = ZenColors.InkBlack,
        modifier = Modifier.padding(top = ZenSpacing.md, bottom = ZenSpacing.xs),
    )
    WishTaskList(tasks.actions, tasks.done, onTask)
    if (tasks.allDone) {
        Row(
            Modifier.fillMaxWidth().padding(top = ZenSpacing.sm).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(ZenSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Illustration(ArtPaths.SAGE_CHEER, contentDescription = null, modifier = Modifier.size(72.dp)) {}
            Text(w.tasksAllDone(tasks.actions.size), style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SagesWords(e: JournalEntry, wish: WishInfo, onTask: ((Int) -> Unit)?) = Column {
    WishReadingSections(e.reading.interpretation, done = wish.tasksDone, onToggle = onTask)
    AiContentLabel(source = InterpretationSource.AI, onReport = null, label = LocalStrings.current.wish.aiNote)
}

/** A thin bar filled to [fraction]; the words beside it say the same, so it is silent to a screen reader. */
@Composable
internal fun WishBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.height(6.dp).clip(CircleShape).background(ZenColors.current.outlineVariant)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(ZenColors.BambooDeep))
    }
}
