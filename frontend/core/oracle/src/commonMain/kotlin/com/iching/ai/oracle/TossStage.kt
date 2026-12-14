package com.iching.ai.oracle

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import com.iching.ai.domain.model.CoinToss
import com.iching.ai.domain.model.LineType
import com.iching.ai.ui.components.AncientCoin
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.TabletopPanes
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The coin-toss stage shared by the reading and the year ritual: the hexagram building up line by line,
 * the three coins and the toss button. It shows whatever [tosses] it is given; the caller decides the faces.
 * [onTossRemaining] is null where there is no "toss until done" action. With [guide], the first cast also says
 * how to toss and what each line means in plain words.
 *
 * On two pages the coins are on the left and the hexagram with its buttons on the right; on a tall window the
 * coins are above the fold, to watch, and the rest below it, to touch. There it draws [topBar] itself, over the
 * coins; on a phone the caller keeps its own above the stage.
 */
@Composable
fun TossStage(
    prompt: String,
    tosses: List<CoinToss>,
    currentToss: CoinToss?,
    tossKey: Int,
    isTossing: Boolean,
    awaitingCast: Boolean,
    canToss: Boolean,
    onToss: () -> Unit,
    onTossRemaining: (() -> Unit)? = null,
    guide: Boolean = false,
    topBar: @Composable () -> Unit = {},
) {
    val noRipple = remember { MutableInteractionSource() }
    // The toss already seen to its end. Above the choice of layout, so folding the phone never throws it again.
    var landedKey by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(tossKey, isTossing) { if (!isTossing) landedKey = tossKey }
    val story: @Composable (Dp) -> Unit = { coin ->
        TossStory(prompt, tosses, currentToss, tossKey, landed = tossKey == landedKey, isTossing, awaitingCast, guide, coin)
    }
    // A tap anywhere on either page tosses, as the button does.
    val tapToToss = Modifier.clickable(interactionSource = noRipple, indication = null, enabled = canToss, onClick = onToss)
    when (LocalLayoutMode.current) {
        LayoutMode.COMPACT -> Column(Modifier.fillMaxSize().then(tapToToss), horizontalAlignment = Alignment.CenterHorizontally) {
            // On the warm field: progress, the question, the coins and what the last toss gave.
            story(78.dp)
            // The sheet: the hexagram building up, then the toss buttons.
            TossControls(
                tosses, canToss, onToss, onTossRemaining,
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .intoStrip()
                    .clip(WarmSheetShape)
                    .background(warmColors().sheet)
                    .outOfStrip()
                    .navigationBarsPadding()
                    .padding(horizontal = ZenSpacing.screen)
                    .padding(top = 20.dp),
            )
        }
        LayoutMode.BOOK -> BookPanes(
            modifier = tapToToss,
            left = { StoryPage(topBar) { story(118.dp) } },
            right = {
                TossControls(
                    tosses, canToss, onToss, onTossRemaining,
                    Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = ZenSpacing.screen).padding(top = 20.dp),
                )
            },
        )
        LayoutMode.TALL -> TabletopPanes(
            modifier = tapToToss,
            top = {
                BoxWithConstraints {
                    val coin = min(148.dp, (maxWidth - ZenSpacing.screen * 2 - CoinGap * 2) / 3)
                    StoryPage(topBar) { story(coin) }
                }
            },
            bottom = {
                Row(
                    Modifier.fillMaxSize().navigationBarsPadding().padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(ZenSpacing.screen),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CastSoFar(tosses, roomy = false, Modifier.weight(1f))
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        TossButtons(tosses, canToss, onToss, onTossRemaining, Modifier.heightIn(min = 72.dp))
                    }
                }
            },
        )
    }
}

/** The page or half the coins have to themselves: the title at its head, the toss in its middle. */
@Composable
private fun StoryPage(topBar: @Composable () -> Unit, story: @Composable () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        topBar()
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight),
                verticalArrangement = Arrangement.Center,
            ) { story() }
        }
    }
}

private val CoinGap = 18.dp

/** Progress, the question, the three coins and what the last toss gave. [landed] coins are drawn where they fell. */
@Composable
private fun TossStory(
    prompt: String,
    tosses: List<CoinToss>,
    currentToss: CoinToss?,
    tossKey: Int,
    landed: Boolean,
    isTossing: Boolean,
    awaitingCast: Boolean,
    guide: Boolean,
    coin: Dp,
) {
    val strings = LocalStrings.current.divination
    Column(Modifier.fillMaxWidth().padding(horizontal = ZenSpacing.screen), horizontalAlignment = Alignment.CenterHorizontally) {
        CastProgress(tosses.size)
        Spacer(Modifier.height(ZenSpacing.md))
        Text(
            prompt,
            style = MaterialTheme.typography.titleMedium,
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
            maxLines = 3,
        )
        if (guide && tosses.isEmpty() && !awaitingCast) {
            Spacer(Modifier.height(ZenSpacing.sm))
            Text(
                strings.tossHint,
                style = MaterialTheme.typography.bodySmall,
                color = ZenColors.InkSoft,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(CoinGap)) {
            val faces = currentToss?.faces
            repeat(3) { i ->
                AncientCoin(
                    face = faces?.get(i),
                    tossKey = tossKey,
                    // The middle coin lands a beat later, so the three don't settle as one.
                    delayMillis = i * 90 + if (i == 1) 80 else 0,
                    size = coin,
                    landed = landed,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        // Plain words first ("a solid line, steady"), the book's name for it small underneath.
        Box(Modifier.heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
            val last = tosses.lastOrNull()
            if (awaitingCast) {
                Text(strings.settling, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
            } else if (!isTossing && last != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        strings.lineGloss(last.line),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (last.line.isChanging) ZenColors.CinnabarRed else ZenColors.InkBlack,
                        textAlign = TextAlign.Center,
                    )
                    Text(strings.lineLabel(last.line), style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** The least height [TossControls] needs to show its card at full size: the card, a gap, both buttons and the foot. */
private val ControlsRoom = 340.dp

/** The hexagram building up, then the toss buttons at the foot. Where the window is low the hexagram shrinks, never the buttons. */
@Composable
private fun TossControls(tosses: List<CoinToss>, canToss: Boolean, onToss: () -> Unit, onTossRemaining: (() -> Unit)?, modifier: Modifier) {
    BoxWithConstraints(modifier) {
        // Tall phones get a bigger hexagram, so the sheet is not left half empty under it.
        val roomy = maxHeight > 470.dp
        val low = maxHeight < ControlsRoom
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (low) {
                CastSoFar(tosses, roomy = false, Modifier.fillMaxWidth().weight(1f), fitted = true)
                Spacer(Modifier.height(12.dp))
            } else {
                Spacer(Modifier.weight(0.6f))
                CastSoFar(tosses, roomy, Modifier.fillMaxWidth())
                Spacer(Modifier.weight(1f).heightIn(min = 16.dp))
            }
            TossButtons(tosses, canToss, onToss, onTossRemaining)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/** The card with the lines cast so far, from the bottom up. [fitted] draws the lines in the height the card is given. */
@Composable
private fun CastSoFar(tosses: List<CoinToss>, roomy: Boolean, modifier: Modifier, fitted: Boolean = false) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ZenColors.current.card)
            .padding(vertical = if (fitted) 10.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(LocalStrings.current.divination.castBuildsUp, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
        Spacer(Modifier.height(if (fitted) 8.dp else 12.dp))
        // The 3D bars stand taller than the line itself; the gap keeps them clear of each other.
        val line = if (roomy) 16.dp else 13.dp
        val gap = if (roomy) 18.dp else 15.dp
        if (fitted) {
            BoxWithConstraints(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                val scale = (maxHeight / (line * 6 + gap * 5)).coerceIn(0f, 1f)
                CastLines(tosses, 150.dp * scale, line * scale, gap * scale)
            }
        } else {
            CastLines(tosses, if (roomy) 184.dp else 150.dp, line, gap)
        }
    }
}

@Composable
private fun CastLines(tosses: List<CoinToss>, width: Dp, line: Dp, gap: Dp) {
    HexagramFigure(
        pattern = null,
        lines = tosses.map { it.line } + List(6 - tosses.size) { LineType.YOUNG_YANG },
        revealed = tosses.size,
        animateReveal = true,
        lineWidth = width,
        lineHeight = line,
        gap = gap,
    )
}

@Composable
private fun TossButtons(tosses: List<CoinToss>, canToss: Boolean, onToss: () -> Unit, onTossRemaining: (() -> Unit)?, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current.divination
    ZenPrimaryButton(
        text = if (tosses.isEmpty()) strings.toss else strings.tossNext,
        onClick = onToss,
        enabled = canToss,
        modifier = modifier.fillMaxWidth(),
    )
    if (onTossRemaining != null) {
        ZenTextButton(strings.tossRest, onClick = onTossRemaining, enabled = canToss)
    }
}

/** "4 / 6" with a thin ink bar: how many of the six lines are cast. */
@Composable
private fun CastProgress(cast: Int) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            LocalStrings.current.divination.castProgress(cast),
            style = MaterialTheme.typography.labelMedium,
            color = ZenColors.InkSoft,
            modifier = Modifier.align(Alignment.End),
        )
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(RoundedCornerShape(2.dp)).background(ZenColors.current.outlineVariant)) {
            Box(Modifier.fillMaxWidth(cast / 6f).fillMaxHeight().background(ZenColors.InkBlack))
        }
    }
}
