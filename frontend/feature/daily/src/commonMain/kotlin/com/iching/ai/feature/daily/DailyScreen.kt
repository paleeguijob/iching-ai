package com.iching.ai.feature.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.feature.campaign.campaignLine
import com.iching.ai.feature.poster.PosterCardRow
import com.iching.ai.feature.share.ShareCardSheet
import com.iching.ai.feature.share.dailyShareContent
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.InkDivider
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.SheetEdge
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.sheetBackdrop
import com.iching.ai.ui.components.sheetEdge
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.CentredScroll
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

@Composable
fun DailyScreen(
    viewModel: DailyViewModel,
    onBack: () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onOpenLink: (PosterLink) -> Unit,
    onOpenYear: () -> Unit,
) {
    val lang = LocalAppLanguage.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val card by viewModel.posterCard.collectAsStateWithLifecycle()
    val campaign by viewModel.campaignCard.collectAsStateWithLifecycle()
    var sharing by rememberSaveable { mutableStateOf(false) }
    val strings = LocalStrings.current.daily
    val common = LocalStrings.current.common

    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }

    val (field, sheet) = warmColors()
    val hexagram = state.hexagram
    // Above the choice of layout, so folding the phone finds each where it was left.
    val scroll = rememberScrollState()
    val pageScroll = rememberScrollState()
    val topBar: @Composable () -> Unit = {
        WarmTopBar(strings.title, onBack = onBack, modifier = Modifier.statusBarsPadding().padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp))
    }
    // Today's hexagram and the sage's message for the day, on the warm field.
    val hero: @Composable ColumnScope.(Hexagram) -> Unit = { hexagram ->
        HexagramFigure(hexagram.pattern, lineWidth = 104.dp, lineHeight = 11.dp, gap = 12.dp)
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
        Spacer(Modifier.height(18.dp))
        Text(
            hexagram.dailyMessage,
            style = MaterialTheme.typography.bodyLarge,
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
        )
    }
    // The streak, the book's verdict and what to do next, on the sheet.
    val rest: @Composable ColumnScope.(Hexagram) -> Unit = { hexagram ->
        val week = state.week
        if (week != null) {
            StreakWeekRow(week)
        } else {
            Text(
                strings.streakLine(state.streak.current),
                style = MaterialTheme.typography.labelMedium,
                color = ZenColors.BambooDeep,
            )
        }
        Spacer(Modifier.height(ZenSpacing.lg))
        ZenCard {
            SectionLabel(strings.judgment, Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Text(hexagram.judgment, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(24.dp))
        ZenPrimaryButton(strings.shareToday, onClick = { sharing = true }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        ZenSecondaryButton(strings.readMore, onClick = { onOpenHexagram(hexagram.id) }, modifier = Modifier.fillMaxWidth())
        val year = campaign
        campaignLine(year, LocalStrings.current.home, lang)?.let { line ->
            SideEffect(year::class) { viewModel.onCampaignCardShown(year) }
            Spacer(Modifier.height(16.dp))
            CampaignLineRow(line, onClick = {
                viewModel.onCampaignCardTapped(year)
                onOpenYear()
            })
        }
        card?.let { c ->
            SideEffect(c.id) { viewModel.onPosterCardShown(c.id) }
            Spacer(Modifier.height(16.dp))
            PosterCardRow(
                c,
                onClick = {
                    viewModel.onPosterCardTapped(c.id)
                    onOpenLink(c.link)
                },
                onDismiss = { viewModel.onPosterCardClosed(c.id) },
            )
        }
        Spacer(Modifier.height(24.dp))
    }
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(
            left = {
                Column(Modifier.fillMaxSize().navigationBarsPadding()) {
                    topBar()
                    if (hexagram != null) CentredScroll(Modifier.weight(1f)) { hero(hexagram) }
                }
            },
            right = {
                if (hexagram != null) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(pageScroll).statusBarsPadding().navigationBarsPadding().padding(horizontal = ZenSpacing.screen).padding(top = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { rest(hexagram) }
                }
            },
        )
    } else {
        Column(Modifier.fillMaxSize().intoStrip().background(field).outOfStrip()) {
            topBar()
            if (hexagram == null) return@Column
            val sheetEdge = remember { SheetEdge() }
            Box(Modifier.fillMaxSize().intoStrip().sheetBackdrop(sheetEdge, scroll, sheet)) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        Modifier.fillMaxWidth().outOfStrip().padding(horizontal = ZenSpacing.screen).padding(top = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) { hero(hexagram) }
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
                    ) { rest(hexagram) }
                }
            }
        }
    }
    if (sharing && hexagram != null) {
        ShareCardSheet(dailyShareContent(hexagram), viewModel::logEvent, onDismiss = { sharing = false })
    }

    val unlocked = state.newlyUnlocked.firstOrNull()
    when {
        unlocked != null -> ZenDialog(
            title = strings.unlockTitle(LocalStrings.current.common.theme(unlocked)),
            body = strings.unlockBody(unlocked.unlockDays),
            art = ArtPaths.SAGE_CHEER,
            confirmLabel = strings.acknowledge,
            onConfirm = viewModel::unlockNoticeShown,
            onDismissRequest = viewModel::unlockNoticeShown,
        )
        state.showPushPrompt -> ZenDialog(
            title = strings.pushTitle,
            body = strings.pushBody,
            art = ArtPaths.DAILY_HERO,
            confirmLabel = strings.pushAccept,
            onConfirm = viewModel::acceptPushPrompt,
            dismissLabel = strings.pushLater,
            onDismissRequest = viewModel::dismissPushPrompt,
        )
    }
}
