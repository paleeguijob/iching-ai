package com.iching.ai.feature.wish

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.feature.share.WishShareSheet
import com.iching.ai.feature.share.wishShareContent
import com.iching.ai.oracle.TossStage
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.formatDate
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** Screens 8 and 9: the six lines the server cast, the hexagram and the pay card, then the sage's reading. */
@Composable
internal fun WishCastStep(viewModel: WishViewModel, cast: WishCast, units: Int, onPremium: () -> Unit, onKeep: () -> Unit) {
    val toss by viewModel.toss.collectAsStateWithLifecycle()
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    when {
        !toss.done -> TossStage(
            prompt = LocalStrings.current.wish.tossPrompt,
            tosses = toss.tosses,
            currentToss = toss.currentToss,
            tossKey = toss.tossKey,
            isTossing = toss.isTossing,
            awaitingCast = false,
            canToss = !toss.isTossing,
            onToss = viewModel::tossLine,
            onTossRemaining = viewModel::tossRemaining,
        )
        reading.streaming || reading.done || reading.text.isNotEmpty() -> ReadingPage(viewModel, cast, reading, onKeep)
        else -> PayPage(viewModel, cast, units, reading, onPremium)
    }
}

@Composable
private fun PayPage(viewModel: WishViewModel, cast: WishCast, units: Int, reading: WishReadingUi, onPremium: () -> Unit) {
    val strings = LocalStrings.current.wish
    val rite by viewModel.rite.collectAsStateWithLifecycle()
    val hexagram by viewModel.castHexagram.collectAsStateWithLifecycle()
    val pay by viewModel.payState.collectAsStateWithLifecycle()
    val price by viewModel.coinPrice.collectAsStateWithLifecycle()
    val buying by viewModel.buying.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.paywallShown() }
    var expanded by rememberSaveable { mutableStateOf(false) }
    // Only a judgment cut short at three lines has more to read.
    var clipped by remember { mutableStateOf(false) }
    StepPage(foot = {}) {
        SectionLabel(strings.castTitle, color = ZenColors.CinnabarRed)
        Spacer(Modifier.height(ZenSpacing.xs))
        Heading(strings.castHeading(cast.primaryId, rite.category!!))
        Spacer(Modifier.height(ZenSpacing.xs))
        WishQuote(rite.wish)
        hexagram?.let { h ->
            val changing = cast.lines.mapIndexedNotNull { i, l -> if (l.isChanging) i + 1 else null }
            Text("${h.nameTh} · ${strings.castSub(h.nameCn, changing)}", style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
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
            coinPrice = price,
            buying = buying,
            failure = reading.failure,
            onRead = viewModel::read,
            onBuyCoins = viewModel::buyCoins,
            onPremium = onPremium,
        )
        Spacer(Modifier.height(ZenSpacing.sm))
        Text(strings.leaveUnpaid, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
    }
}

@Composable
private fun ReadingPage(viewModel: WishViewModel, cast: WishCast, reading: WishReadingUi, onKeep: () -> Unit) {
    val all = LocalStrings.current
    val strings = all.wish
    val rite by viewModel.rite.collectAsStateWithLifecycle()
    val hexagram by viewModel.castHexagram.collectAsStateWithLifecycle()
    val lang = LocalAppLanguage.current
    var sharing by rememberSaveable { mutableStateOf(false) }
    val category = rite.category!!
    StepPage(foot = {}) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Heading(strings.readingTitle) }
            if (reading.done) ZenTextButton(strings.share, onClick = { sharing = true })
        }
        Spacer(Modifier.height(ZenSpacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
            WishReadingContent(
                wish = rite.wish,
                meta = strings.readingMeta(category, cast.primaryId, formatDate(viewModel.castAtMillis, lang)),
                ui = reading,
                onRetry = viewModel::read,
                onReport = viewModel::report,
                onReminder = viewModel::setReminder,
                onKeep = onKeep,
            )
        }
    }
    if (sharing) {
        val h = hexagram
        WishShareSheet(
            content = wishShareContent(
                wish = rite.wish,
                category = category,
                hexagramNumber = cast.primaryId,
                hexagramName = h?.nameTh.orEmpty(),
                hexagramCn = h?.nameCn.orEmpty(),
                summary = reading.shareSummary,
                strings = strings,
            ),
            log = viewModel::track,
            onDismiss = { sharing = false },
        )
    }
}
