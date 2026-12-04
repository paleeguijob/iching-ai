package com.iching.ai.feature.share

import kotlin.time.Clock
import com.iching.ai.platform.rememberImageSaver
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.RowScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import com.iching.ai.ui.components.preloadIllustrations
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.ZenChip
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.iching.ai.platform.encodePng
import com.iching.ai.platform.rememberImageSharer
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

private const val CARD_WIDTH_PX = 1080f
private const val CARD_HEIGHT_PX = 1920f

/** Full-screen preview of the card, with the button that opens the system share sheet. */
@Composable
fun ShareCardSheet(content: ShareCardContent, log: (String, Map<String, String>) -> Unit, onDismiss: () -> Unit) {
    var background by rememberCardBackground()
    val strings = LocalStrings.current.share
    ShareImageSheet(
        art = cardArt(content),
        onShared = { log("share_card", mapOf("source" to content.source, "background" to content.backgroundFor(background).name.lowercase())) },
        onDismiss = onDismiss,
        options = backgroundChoice(content, background) { background = it },
    ) { ShareCard(content, background) }
}

/**
 * The card that opens over a new reading: the hexagram at once, the short reading settling into it when the
 * hermit has finished. The seeker can keep it in their photos, or go on to the reading in full.
 */
@Composable
fun ReadingCardPopup(content: ShareCardContent, log: (String, Map<String, String>) -> Unit, onSeeMore: () -> Unit) {
    var background by rememberCardBackground()
    val strings = LocalStrings.current.share
    val saver = rememberImageSaver()
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { log("reading_card_shown", mapOf("source" to content.source)) }
    CardDialog(
        art = cardArt(content),
        onDismiss = onSeeMore,
        pop = true,
        note = result?.let { saved -> (if (saved) strings.saved else strings.saveFailed) to saved },
        options = backgroundChoice(content, background) { background = it },
        actions = { layer, ready ->
            ZenSecondaryButton(
                strings.save,
                enabled = ready && !content.waiting && !saving,
                onClick = {
                    saving = true
                    result = null
                    scope.launch {
                        val saved = try {
                            val png = withContext(Dispatchers.Default) { layer.toImageBitmap().encodePng() }
                            saver.save(png, "iching-${content.hexagram.id}-${Clock.System.now().toEpochMilliseconds()}")
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            false
                        }
                        if (saved) log("reading_card_saved", mapOf("background" to content.backgroundFor(background).name.lowercase()))
                        result = saved
                        saving = false
                    }
                },
                modifier = Modifier.weight(1f),
            )
            ZenPrimaryButton(
                strings.seeMore,
                onClick = onSeeMore,
                showSeal = false,
                modifier = Modifier.weight(1f),
            )
        },
    ) { ShareCard(content, background) }
}

/** The ground a hexagram card starts on: the one that suits the reader's theme. */
@Composable
private fun rememberCardBackground() = ZenColors.current.isDark.let { dark ->
    remember { mutableStateOf(if (dark) ShareBackground.NIGHT else ShareBackground.DAWN) }
}

/** Dawn or night under the card; none for the new-year card, which has only its own ground. */
private fun backgroundChoice(
    content: ShareCardContent,
    background: ShareBackground,
    onChoose: (ShareBackground) -> Unit,
): (@Composable () -> Unit)? = if (content.style == CardStyle.NEW_YEAR) null else ({
    val strings = LocalStrings.current.share
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ZenChip(strings.backgroundDawn, selected = background == ShareBackground.DAWN, onClick = { onChoose(ShareBackground.DAWN) })
        ZenChip(strings.backgroundNight, selected = background == ShareBackground.NIGHT, onClick = { onChoose(ShareBackground.NIGHT) })
    }
})

/** Everything a hexagram card draws from files: both grounds, its two trigrams and the hexagram pieces. */
private fun cardArt(content: ShareCardContent): List<String> =
    ShareBackground.entries.map { it.path } +
        listOf(trigramArt(content.hexagram.upperTrigram), trigramArt(content.hexagram.lowerTrigram)) +
        listOf(ArtPaths.HEX_YANG, ArtPaths.HEX_YIN, ArtPaths.HEX_YANG_MOVING, ArtPaths.HEX_YIN_MOVING)

/** The Siam Si card in the same preview; counted as `siamsi_share`. */
@Composable
fun SiamSiShareSheet(content: SiamSiShareContent, log: (String, Map<String, String>) -> Unit, onDismiss: () -> Unit) =
    ShareImageSheet(art = listOf(ShareBackground.SIAMSI), onShared = { log("siamsi_share", mapOf("set" to content.setId)) }, onDismiss = onDismiss) {
        SiamSiShareCard(content)
    }

/** Previews a card with Close and Share; [onShared] runs once the system share sheet took the pixels. */
@Composable
private fun ShareImageSheet(
    art: List<String>,
    onShared: () -> Unit,
    onDismiss: () -> Unit,
    options: (@Composable () -> Unit)? = null,
    card: @Composable () -> Unit,
) {
    val sharer = rememberImageSharer()
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val strings = LocalStrings.current.share
    CardDialog(
        art = art,
        onDismiss = onDismiss,
        note = if (failed) strings.failed to false else null,
        options = options,
        actions = { layer, ready ->
            ZenSecondaryButton(strings.close, onClick = onDismiss, modifier = Modifier.weight(1f))
            ZenPrimaryButton(
                text = strings.share,
                enabled = ready && !sharing,
                modifier = Modifier.weight(1f),
                onClick = {
                    sharing = true
                    failed = false
                    scope.launch {
                        val shared = try {
                            val png = withContext(Dispatchers.Default) { layer.toImageBitmap().encodePng() }
                            sharer.share(png, strings.shareText)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            false
                        }
                        if (shared) onShared()
                        failed = !shared
                        sharing = false
                    }
                },
            )
        },
        card = card,
    )
}

/**
 * A full-screen dialog showing [card] at 1080×1920 px, recorded into a layer so [actions] can take exactly
 * those pixels. The card shows, and [actions] are told it is ready, only once its [art] is decoded, so no
 * picture is ever missing from it. With [pop] the card springs up as it appears. [note] is a line under the
 * card, green when it reports something done and red when something failed; [options] sit under that.
 */
@Composable
private fun CardDialog(
    art: List<String>,
    onDismiss: () -> Unit,
    note: Pair<String, Boolean>?,
    options: (@Composable () -> Unit)?,
    actions: @Composable RowScope.(layer: GraphicsLayer, ready: Boolean) -> Unit,
    pop: Boolean = false,
    card: @Composable () -> Unit,
) {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(art) {
        preloadIllustrations(*art.toTypedArray())
        ready = true
    }
    val layer = rememberGraphicsLayer()
    val appear = remember { Animatable(if (pop) 0f else 1f) }
    LaunchedEffect(ready) {
        if (ready && pop) appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(
            Modifier
                .fillMaxSize()
                .background(ZenColors.PaperShade)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
        ) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val fit = with(LocalDensity.current) {
                    min(maxWidth.toPx() / CARD_WIDTH_PX, maxHeight.toPx() / CARD_HEIGHT_PX)
                }
                // Fixed density and font scale: the same pixels on every phone, whatever its settings.
                CompositionLocalProvider(LocalDensity provides Density(3f, fontScale = 1f)) {
                    Box(
                        Modifier
                            .requiredSize(360.dp, 640.dp)
                            .graphicsLayer {
                                // The pop scales the view only; the recorded layer stays at full size.
                                val grow = 0.82f + 0.18f * appear.value
                                scaleX = fit * grow
                                scaleY = fit * grow
                                alpha = appear.value.coerceIn(0f, 1f)
                            }
                            .drawWithContent {
                                layer.record { this@drawWithContent.drawContent() }
                                drawLayer(layer)
                            },
                    ) {
                        if (ready) card()
                    }
                }
            }
            note?.let { (text, good) ->
                Text(
                    text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (good) ZenColors.BambooDeep else ZenColors.CinnabarRed,
                    modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally),
                )
            }
            options?.let {
                Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) { it() }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                actions(layer, ready)
            }
        }
    }
}
