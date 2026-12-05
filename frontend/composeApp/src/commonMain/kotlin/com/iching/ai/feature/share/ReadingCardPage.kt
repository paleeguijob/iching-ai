package com.iching.ai.feature.share

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.platform.rememberImageSaver
import com.iching.ai.platform.rememberImageSharer
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock

/**
 * The page a new reading opens on. While the hermit writes, it shows the hexagram and the hermit at work;
 * when he has finished, the card springs up with the short reading, to share, keep in the photos, or read
 * in full. [content] is the card; its `waiting` flag says which of the two to show. [onClose] is the cross
 * (the caller asks before leaving), [onReadInFull] the main button.
 */
@Composable
fun ReadingCardPage(
    content: ShareCardContent,
    savedInJournal: Boolean,
    log: (String, Map<String, String>) -> Unit,
    onClose: () -> Unit,
    onReadInFull: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current.share
    Column(
        modifier
            .fillMaxSize()
            .background(warmColors().field)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = ZenSpacing.screen),
    ) {
        WarmTopBar(
            title = strings.pageTitle,
            onBack = onClose,
            backIcon = Icons.Outlined.Close,
            backLabel = LocalStrings.current.common.close,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        AnimatedContent(
            targetState = content.waiting,
            transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(300)) },
            label = "card page",
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) { waiting ->
            if (waiting) {
                WaitingForReading(content, savedInJournal)
            } else {
                CardReady(content, log, onReadInFull)
            }
        }
    }
}

/** The hexagram the seeker cast, and the hermit writing; a hint that they may go and come back. */
@Composable
private fun WaitingForReading(content: ShareCardContent, savedInJournal: Boolean) {
    val strings = LocalStrings.current.share
    val lang = LocalAppLanguage.current
    val hexagram = content.hexagram
    val pulse by rememberInfiniteTransition(label = "writing").animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Restart),
        label = "dots",
    )
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.6f))
        HexagramFigure(hexagram.pattern, lineWidth = 88.dp, lineHeight = 12.dp, gap = 7.dp)
        Spacer(Modifier.height(16.dp))
        // As on the card: the Chinese name large, the Thai or English name beside it on the same baseline.
        Row(verticalAlignment = Alignment.Bottom) {
            Text(hexagram.nameCn, style = MaterialTheme.typography.displaySmall, color = ZenColors.InkBlack)
            Spacer(Modifier.width(10.dp))
            Text(
                hexagram.shortName(lang),
                style = MaterialTheme.typography.titleLarge,
                color = ZenColors.InkBlack,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        val meaning = hexagram.meaning(lang)
        Text(
            listOf(
                strings.trigramPair(
                    LocalStrings.current.common.trigramNature(hexagram.upperTrigram),
                    LocalStrings.current.common.trigramNature(hexagram.lowerTrigram),
                ),
                meaning,
            ).filter { it.isNotEmpty() }.joinToString(" · "),
            style = MaterialTheme.typography.titleSmall,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
        Spacer(Modifier.weight(0.4f))
        Illustration(ArtPaths.SAGE_WRITING, contentDescription = null, modifier = Modifier.size(180.dp)) {}
        Spacer(Modifier.height(12.dp))
        Text(
            strings.writing,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
        )
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { i ->
                Box(
                    Modifier
                        .size(7.dp)
                        .alpha(if (pulse.toInt() == i) 1f else 0.3f)
                        .background(ZenColors.CinnabarRed, CircleShape),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        if (savedInJournal) {
            Text(
                strings.waitingHint,
                style = MaterialTheme.typography.bodySmall,
                color = ZenColors.InkSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 20.dp),
            )
        }
    }
}

/** The finished card, its share and save buttons and ground choice, then the way on to the full reading. */
@Composable
private fun CardReady(content: ShareCardContent, log: (String, Map<String, String>) -> Unit, onReadInFull: () -> Unit) {
    val strings = LocalStrings.current.share
    var background by rememberCardBackground()
    val art = remember(content.hexagram.id) { cardArt(content) }
    val ready = rememberArtReady(art)
    val layer = rememberGraphicsLayer()
    val saver = rememberImageSaver()
    val sharer = rememberImageSharer()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var note by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    LaunchedEffect(Unit) { log("reading_card_shown", mapOf("source" to content.source)) }
    // Kept while the note fades out, so its text does not vanish before it does.
    var shownNote by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    LaunchedEffect(note) {
        note?.let {
            shownNote = it
            delay(2500)
            note = null
        }
    }
    val ground = { content.backgroundFor(background).name.lowercase() }

    fun act(block: suspend (GraphicsLayer) -> Unit) {
        busy = true
        note = null
        scope.launch {
            block(layer)
            busy = false
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        // The note floats over the foot of the card for a moment, so the card never shrinks to make room.
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp)) {
            CardCanvas(layer, ready, pop = true, rounded = true, modifier = Modifier.fillMaxSize()) {
                ShareCard(content, background)
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = note != null,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(300)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            ) {
                shownNote?.let { (text, good) ->
                    Text(
                        text,
                        style = MaterialTheme.typography.labelLarge,
                        color = ZenColors.PaperCream,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .background(
                                (if (good) ZenColors.InkBlack else ZenColors.CinnabarRed).copy(alpha = 0.9f),
                                RoundedCornerShape(50),
                            )
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
        }
        // The image carries no AI label; the page says it here, under the card.
        if (content.aiLabel) {
            Text(
                strings.aiLabel,
                style = MaterialTheme.typography.labelSmall,
                color = ZenColors.InkSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            RoundAction(Icons.Outlined.IosShare, strings.share, enabled = ready && !busy) {
                act { layer ->
                    val shared = layer.cardPng()?.let { sharer.share(it, strings.shareText) } ?: false
                    if (shared) log("share_card", mapOf("source" to content.source, "background" to ground()))
                    if (!shared) note = strings.failed to false
                }
            }
            RoundAction(Icons.Outlined.FileDownload, strings.save, enabled = ready && !busy) {
                act { layer ->
                    val name = "iching-${content.hexagram.id}-${Clock.System.now().toEpochMilliseconds()}"
                    val saved = layer.cardPng()?.let { saver.save(it, name) } ?: false
                    if (saved) log("reading_card_saved", mapOf("background" to ground()))
                    note = (if (saved) strings.saved else strings.saveFailed) to saved
                }
            }
            backgroundChoice(content, background) { background = it }?.let { chips ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // As tall as the round buttons, so the three labels share one line.
                    Box(Modifier.height(52.dp), contentAlignment = Alignment.Center) { chips() }
                    Text(
                        strings.cardGround,
                        style = MaterialTheme.typography.labelMedium,
                        color = ZenColors.InkSoft,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
        ZenPrimaryButton(
            strings.readInFull,
            onClick = onReadInFull,
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
        )
    }
}

/** A round icon button with its name under it. */
@Composable
private fun RoundAction(icon: ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(52.dp).background(ZenColors.Card, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = ZenColors.InkBlack)
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = ZenColors.InkBlack,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
