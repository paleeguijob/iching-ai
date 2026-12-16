package com.iching.ai.feature.year

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.CoinFace
import com.iching.ai.domain.model.LineType
import com.iching.ai.oracle.TossStage
import com.iching.ai.platform.ZenSound
import com.iching.ai.platform.rememberSoundPlayer
import com.iching.ai.ui.components.AncientCoin
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.OncePerKey
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.SheetEdge
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenCardDivider
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.sheetBackdrop
import com.iching.ai.ui.components.sheetEdge
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.CentredScroll
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.MessageArea
import com.iching.ai.ui.layout.TallColumn
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.strings.zodiacYearLabel
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlinx.coroutines.delay

/**
 * The year hexagram: the ritual first, then the result. [onShare] and [onAskHermit] show their button
 * only when the caller passes them.
 */
@Composable
fun YearHexagramScreen(
    viewModel: YearViewModel,
    onBack: () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onShare: (() -> Unit)? = null,
    onAskHermit: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val sound = rememberSoundPlayer()
    val ui = state
    val strings = LocalStrings.current.year

    OncePerKey(ui is YearUi.Ritual) {
        // A chime to settle the mind before the first toss.
        if (ui is YearUi.Ritual && soundEnabled) {
            delay(500)
            sound.play(ZenSound.WIND_CHIME)
        }
    }
    val notice = (ui as? YearUi.Result)?.firstTime == true
    OncePerKey("result-$notice") { if (notice && soundEnabled) sound.play(ZenSound.WIND_CHIME) }
    LaunchedEffect(notice) {
        if (notice) {
            delay(4000)
            viewModel.onThemeNoticeShown()
        }
    }

    val warm = warmColors()
    // Like the daily hexagram: the ritual and the result's hero stand on the warm field, the reading rises on the sheet.
    // A tall window splits at the fold for the toss; every other state is a single column there.
    TallColumn(enabled = ui !is YearUi.Ritual) {
        val split = LocalLayoutMode.current != LayoutMode.COMPACT
        val topBar: @Composable () -> Unit = {
            WarmTopBar(
                when (ui) {
                    is YearUi.Ritual -> strings.ritualTitle
                    is YearUi.Result -> strings.heading(zodiacYearLabel(ui.year, LocalAppLanguage.current))
                    else -> ""
                },
                onBack = onBack,
                modifier = Modifier.then(if (split) Modifier.statusBarsPadding() else Modifier).padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp),
            )
        }
        Box(Modifier.fillMaxSize().intoStrip().background(warm.field).outOfStrip()) {
            Column(Modifier.fillMaxSize().then(if (split) Modifier else Modifier.statusBarsPadding())) {
                // On two pages, and over the tabletop, each state places the title on its own first page.
                if (!split) topBar()
                when (ui) {
                    YearUi.Loading -> MessagePages(topBar, strings.loading)
                    is YearUi.Ritual -> RitualStage(ui, soundEnabled, sound::play, viewModel::onToss, topBar)
                    is YearUi.Result -> ResultStage(ui, topBar, onOpenHexagram, onShare, onAskHermit)
                    YearUi.Offline -> MessagePages(topBar, strings.offline, retry = viewModel::retry)
                    YearUi.RateLimited -> MessagePages(topBar, strings.rateLimited, retry = viewModel::retry)
                    YearUi.Inactive -> MessagePages(topBar, strings.inactive)
                }
            }
            MessageArea {
                if (notice) {
                    Text(
                        strings.themeNotice,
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
        }
    }
}

/** On two pages, the title on the left and the message on the right; on a phone just the message. */
@Composable
private fun MessagePages(topBar: @Composable () -> Unit, text: String, retry: (() -> Unit)? = null) {
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(left = { topBar() }, right = { Message(text, retry) })
    } else {
        Message(text, retry)
    }
}

@Composable
private fun Message(text: String, retry: (() -> Unit)? = null) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (retry != null) {
            Illustration(ArtPaths.SAGE_PUZZLED, contentDescription = null, modifier = Modifier.size(160.dp)) {}
            Spacer(Modifier.height(12.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
        )
        if (retry != null) {
            Spacer(Modifier.height(16.dp))
            ZenPrimaryButton(text = LocalStrings.current.year.retry, onClick = retry)
        }
    }
}

/** The reading's coin-toss stage, minus the question and the "toss until done" action. */
@Composable
private fun RitualStage(ui: YearUi.Ritual, soundEnabled: Boolean, play: (ZenSound) -> Unit, onToss: () -> Unit, topBar: @Composable () -> Unit) {
    val haptics = LocalHapticFeedback.current
    OncePerKey(ui.tossKey) {
        if (ui.tossKey > 0) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            if (soundEnabled) {
                delay(380)
                play(ZenSound.COIN_TOSS)
            }
        }
    }
    TossStage(
        prompt = LocalStrings.current.year.ritualPrompt,
        tosses = ui.tosses,
        currentToss = ui.currentToss,
        tossKey = ui.tossKey,
        isTossing = ui.isTossing,
        awaitingCast = ui.awaitingCast,
        canToss = ui.canToss,
        onToss = onToss,
        topBar = topBar,
    )
}

/** Pale gold for the New Year touches; reads on the light papers and on Cinnabar Gold's dark red alike. */
private val YearGold = Color(0xFFC9A24B)

/**
 * The result, laid out like the daily hexagram so the two read as one family: the hexagram and the year's
 * overview on the warm field, then the sheet with the three aspects, the blessing and what to do next.
 * On two pages the hero keeps the left one, under [topBar], and the sheet is the right one.
 * The New Year shows in a few touches only: the 年 seal on the hexagram, gold rules and the blessing's seal frame.
 */
@Composable
private fun ResultStage(
    ui: YearUi.Result,
    topBar: @Composable () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onShare: (() -> Unit)?,
    onAskHermit: (() -> Unit)?,
) {
    val hexagram = ui.hexagram
    val lang = LocalAppLanguage.current
    val message = hexagram.yearMessage
    val strings = LocalStrings.current.year
    val common = LocalStrings.current.common
    val sheet = warmColors().sheet
    // Above the choice of layout, so folding the phone finds each where it was left.
    val scroll = rememberScrollState()
    val pageScroll = rememberScrollState()
    // The hexagram stamped with the year's seal, its name and the year's overview, on the warm field.
    val hero: @Composable ColumnScope.() -> Unit = {
        Box {
            HexagramFigure(
                pattern = null,
                lines = ui.lines.map(LineType::fromValue),
                animateReveal = true,
                lineWidth = 104.dp,
                lineHeight = 11.dp,
                gap = 12.dp,
            )
            CinnabarSeal(
                text = "年",
                size = 36.dp,
                tilt = -8f,
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 26.dp, y = 10.dp).clearAndSetSemantics { },
            )
        }
        Spacer(Modifier.height(18.dp))
        Text(hexagram.nameCn, style = MaterialTheme.typography.displayMedium, color = ZenColors.InkBlack)
        Text(
            "${common.number(hexagram.id)} · ${hexagram.shortName(lang)}",
            style = MaterialTheme.typography.titleSmall,
            color = ZenColors.InkBlack,
        )
        val meaning = hexagram.meaning(lang)
        if (meaning.isNotEmpty()) {
            Text(meaning, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
        }
        if (message != null) {
            Spacer(Modifier.height(18.dp))
            Text(
                message.overview,
                style = MaterialTheme.typography.bodyLarge,
                color = ZenColors.CinnabarRed,
                textAlign = TextAlign.Center,
            )
        }
    }
    val rest: @Composable ColumnScope.() -> Unit = {
        if (message != null) {
            ZenCard(contentPadding = PaddingValues(0.dp)) {
                Box(Modifier.fillMaxWidth().height(3.dp).background(YearGold))
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Aspect("業", strings.work, message.work)
                    ZenCardDivider(Modifier.padding(vertical = 14.dp))
                    Aspect("緣", strings.love, message.love)
                    ZenCardDivider(Modifier.padding(vertical = 14.dp))
                    Aspect("財", strings.money, message.money)
                }
            }
            Spacer(Modifier.height(20.dp))
            Blessing(message.blessing)
        }

        if (onShare != null || onAskHermit != null) {
            Spacer(Modifier.height(24.dp))
            onShare?.let { ZenPrimaryButton(text = strings.share, onClick = it, modifier = Modifier.fillMaxWidth()) }
            if (onShare != null && onAskHermit != null) Spacer(Modifier.height(12.dp))
            onAskHermit?.let { ZenSecondaryButton(text = strings.askHermit, onClick = it, modifier = Modifier.fillMaxWidth()) }
        }
        Spacer(Modifier.height(4.dp))
        TextButton(onClick = { onOpenHexagram(hexagram.id) }) {
            Text(strings.readScripture, color = ZenColors.CinnabarRed, style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            strings.footnote,
            style = MaterialTheme.typography.labelSmall,
            color = ZenColors.InkFaint,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(32.dp))
    }
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(
            left = {
                Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                    topBar()
                    CentredScroll(Modifier.weight(1f), hero)
                }
            },
            right = {
                Column(
                    Modifier.fillMaxSize().verticalScroll(pageScroll).statusBarsPadding().navigationBarsPadding().padding(horizontal = ZenSpacing.screen).padding(top = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    content = rest,
                )
            },
        )
        return
    }
    val sheetEdge = remember { SheetEdge() }
    Box(Modifier.fillMaxSize().intoStrip().sheetBackdrop(sheetEdge, scroll, sheet)) {
        Column(
            Modifier.fillMaxSize().verticalScroll(scroll),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier.fillMaxWidth().outOfStrip().padding(horizontal = ZenSpacing.screen).padding(top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = hero,
            )
            Spacer(Modifier.height(24.dp))
            // The sheet. It reaches the bottom on a short page.
            Column(
                Modifier
                    .fillMaxWidth()
                    .sheetEdge(sheetEdge)
                    .clip(WarmSheetShape)
                    .background(sheet)
                    .outOfStrip()
                    .navigationBarsPadding()
                    .padding(horizontal = ZenSpacing.screen)
                    .padding(top = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = rest,
            )
        }
    }
}

/** One aspect of the year: a small gold glyph beside the label, then the text. The glyph is decoration only. */
@Composable
private fun Aspect(glyph: String, label: String, text: String) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(22.dp)
                    .border(1.dp, YearGold, RoundedCornerShape(5.dp))
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.Center,
            ) {
                Text(glyph, style = MaterialTheme.typography.labelMedium, color = YearGold)
            }
            Spacer(Modifier.width(8.dp))
            SectionLabel(label)
        }
        Spacer(Modifier.height(6.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
    }
}

/** The year's blessing in a seal frame: a cinnabar border with a gold one inside, on the card colour. */
@Composable
private fun Blessing(text: String) {
    val outer = RoundedCornerShape(12.dp)
    val inner = RoundedCornerShape(8.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(outer)
            .background(ZenColors.Card)
            .border(1.5.dp, ZenColors.CinnabarRed.copy(alpha = 0.75f), outer)
            .padding(5.dp)
            .border(1.dp, YearGold.copy(alpha = 0.8f), inner)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
        )
    }
}
