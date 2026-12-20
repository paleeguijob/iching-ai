package com.iching.ai.feature.wish

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.feature.share.WishShareSheet
import com.iching.ai.feature.share.wishShareContent
import com.iching.ai.oracle.TossStage
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.formatDate
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * Screens 8 and 9: the six lines the server cast, the hexagram and the pay card, then the sage's reading.
 * [sharing]: the share sheet is open; the button for it is in the page's top bar.
 */
@Composable
internal fun WishCastStep(
    viewModel: WishViewModel,
    cast: WishCast,
    units: Int,
    sharing: Boolean,
    onShareDone: () -> Unit,
    onPremium: () -> Unit,
    onKeep: () -> Unit,
) {
    val strings = LocalStrings.current.wish
    val lang = LocalAppLanguage.current
    val toss by viewModel.toss.collectAsStateWithLifecycle()
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val rite by viewModel.rite.collectAsStateWithLifecycle()
    val hexagram by viewModel.castHexagram.collectAsStateWithLifecycle()
    val category = rite.category!!
    when {
        !toss.done -> TossStage(
            prompt = strings.tossPrompt,
            tosses = toss.tosses,
            currentToss = toss.currentToss,
            tossKey = toss.tossKey,
            isTossing = toss.isTossing,
            awaitingCast = false,
            canToss = !toss.isTossing,
            onToss = viewModel::tossLine,
            onTossRemaining = viewModel::tossRemaining,
        )
        reading.streaming || reading.done || reading.text.isNotEmpty() -> WishReadingPage(
            cast = cast,
            hexagram = hexagram,
            wish = rite.wish,
            meta = strings.readingMeta(category, cast.primaryId, formatDate(viewModel.castAtMillis, lang)),
            ui = reading,
            onRetry = viewModel::read,
            onReport = viewModel::report,
            onReminder = viewModel::setReminder,
            onToggle = viewModel::toggleTask,
            onKeep = onKeep,
        )
        else -> {
            val pay by viewModel.payState.collectAsStateWithLifecycle()
            val price by viewModel.coinPrice.collectAsStateWithLifecycle()
            val buying by viewModel.buying.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { viewModel.paywallShown() }
            WishPayContent(
                cast = cast,
                hexagram = hexagram,
                category = category,
                wish = rite.wish,
                pay = pay,
                units = units,
                coinPrice = price,
                buying = buying,
                failure = reading.failure,
                onRead = viewModel::read,
                onBuyCoins = viewModel::buyCoins,
                onPremium = onPremium,
            )
        }
    }
    if (sharing) {
        WishShareSheet(
            content = wishShareContent(
                wish = rite.wish,
                category = category,
                hexagramNumber = cast.primaryId,
                hexagramName = hexagram?.nameTh.orEmpty(),
                hexagramCn = hexagram?.nameCn.orEmpty(),
                summary = reading.shareSummary,
                strings = strings,
            ),
            log = viewModel::track,
            onDismiss = onShareDone,
        )
    }
}

/** The figure as it was cast, its changing lines in gold. */
@Composable
private fun CastFigure(cast: WishCast, hexagram: Hexagram?) =
    HexagramFigure(hexagram?.pattern, lines = cast.lines, lineWidth = 84.dp, lineHeight = 10.dp, gap = 7.dp)

/** Screen 8 once the six lines are down: the hexagram, the wish it answers, its judgment, and what the sage can add. */
@Composable
internal fun WishPayContent(
    cast: WishCast,
    hexagram: Hexagram?,
    category: WishCategory,
    wish: String,
    pay: WishPayState,
    units: Int,
    coinPrice: String?,
    buying: Boolean,
    failure: FailureReason?,
    onRead: () -> Unit,
    onBuyCoins: () -> Unit,
    onPremium: () -> Unit,
) {
    val strings = LocalStrings.current.wish
    val lang = LocalAppLanguage.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    // Only a judgment cut short at three lines has more to read.
    var clipped by remember { mutableStateOf(false) }
    StepPage(foot = {}) {
        ZenCard {
            Row(horizontalArrangement = Arrangement.spacedBy(ZenSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
                CastFigure(cast, hexagram)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ZenSpacing.xs)) {
                    Text(strings.castLead(category), style = MaterialTheme.typography.labelMedium, color = ZenColors.InkSoft)
                    val number = strings.castHeading(cast.primaryId, category).substringBefore(" · ")
                    Text(
                        listOfNotNull(number, hexagram?.shortName(lang), hexagram?.nameCn).joinToString(" "),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ZenColors.InkBlack,
                    )
                    if (hexagram != null && lang == AppLanguage.TH) {
                        Text(hexagram.meaningTh, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                    }
                    val changing = cast.lines.mapIndexedNotNull { i, l -> if (l.isChanging) i + 1 else null }
                    if (changing.isNotEmpty()) {
                        Text(strings.castChanging(changing), style = MaterialTheme.typography.labelMedium, color = ZenColors.InkSoft)
                    }
                }
            }
        }
        Spacer(Modifier.height(ZenSpacing.md))
        WishQuote(wish)
        hexagram?.let { h ->
            Spacer(Modifier.height(ZenSpacing.md))
            ZenCard(Modifier.animateContentSize()) {
                Text(strings.judgment, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = ZenColors.BambooDeep)
                Text(
                    h.judgment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZenColors.InkBlack,
                    maxLines = if (expanded) Int.MAX_VALUE else 3,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { if (!expanded) clipped = it.hasVisualOverflow },
                    modifier = Modifier.padding(top = ZenSpacing.xs),
                )
                if (expanded || clipped) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        ZenTextButton(if (expanded) strings.readLess else strings.readMore, onClick = { expanded = !expanded })
                    }
                }
            }
        }
        Spacer(Modifier.height(ZenSpacing.lg))
        WishPayCard(
            pay = pay,
            units = units,
            coinPrice = coinPrice,
            buying = buying,
            failure = failure,
            onRead = onRead,
            onBuyCoins = onBuyCoins,
            onPremium = onPremium,
        )
        Spacer(Modifier.height(ZenSpacing.sm))
        Text(strings.leaveUnpaid, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
    }
}

/** Screen 9: the sage at work over the hexagram, then the wish in the same place; the reading's cards stay under it. */
@Composable
internal fun WishReadingPage(
    cast: WishCast,
    hexagram: Hexagram?,
    wish: String,
    meta: String,
    ui: WishReadingUi,
    onRetry: () -> Unit,
    onReport: (String) -> Unit,
    onReminder: (Int?) -> Unit,
    onToggle: (Int) -> Unit,
    onKeep: () -> Unit,
) {
    val density = LocalDensity.current
    // The head keeps the height it had while the sage wrote, so the cards being read do not move when he finishes.
    var writingHeight by rememberSaveable { mutableIntStateOf(0) }
    StepPage(foot = {}) {
        Box(
            Modifier.fillMaxWidth()
                .heightIn(min = with(density) { writingHeight.toDp() })
                .onSizeChanged { if (ui.streaming) writingHeight = it.height },
            contentAlignment = Alignment.Center,
        ) {
            if (ui.streaming) SageAtWork(cast, hexagram) else WishHead(cast, hexagram, wish, meta)
        }
        Spacer(Modifier.height(ZenSpacing.md))
        WishReadingContent(ui, onRetry = onRetry, onReport = onReport, onReminder = onReminder, onToggle = onToggle, onKeep = onKeep)
    }
}

@Composable
private fun SageAtWork(cast: WishCast, hexagram: Hexagram?) = Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Row(horizontalArrangement = Arrangement.spacedBy(ZenSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
        Illustration(ArtPaths.SAGE_WRITING, contentDescription = null, modifier = Modifier.size(140.dp)) {}
        CastFigure(cast, hexagram)
    }
    // The only words read aloud as they come: the reading itself would be spoken over and over while it streams.
    Text(
        LocalStrings.current.wish.reading,
        style = MaterialTheme.typography.titleSmall,
        color = ZenColors.InkSoft,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(top = ZenSpacing.sm).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun WishHead(cast: WishCast, hexagram: Hexagram?, wish: String, meta: String) =
    Row(horizontalArrangement = Arrangement.spacedBy(ZenSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
        CastFigure(cast, hexagram)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(ZenSpacing.xs)) {
            WishQuote(wish, maxLines = 4)
            Text(meta, style = MaterialTheme.typography.labelMedium, color = ZenColors.InkSoft)
        }
    }
