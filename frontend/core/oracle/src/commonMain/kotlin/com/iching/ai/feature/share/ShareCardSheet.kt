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
import com.iching.ai.ui.components.forgetIllustration
import androidx.compose.runtime.DisposableEffect
import com.iching.ai.ui.components.ArtPaths
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.PageDialog
import com.iching.ai.ui.layout.dialogBounds
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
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
    val background = rememberCardBackground(content)
    ShareImageSheet(
        art = cardArt(content, background),
        onShared = { log("share_card", mapOf("source" to content.source, "background" to background.name.lowercase())) },
        onDismiss = onDismiss,
    ) { ShareCard(content, background) }
}

/**
 * The ground a hexagram card stands on: picked from the everyday ones by the card itself, so the first look
 * feels random but the same card opened again keeps its ground. The new-year card always stands on its own.
 */
@Composable
internal fun rememberCardBackground(content: ShareCardContent): ShareBackground {
    val background = remember(content.groundKey, content.style) { content.backgroundFor(ShareBackground.forCard(content.groundKey)) }
    // A ground is a full-size picture; once its card closes it leaves the cache, so a session never holds all of them.
    DisposableEffect(background) { onDispose { forgetIllustration(background.path) } }
    return background
}

/** Everything a hexagram card draws from files: its one ground, its two trigrams and the hexagram pieces. */
internal fun cardArt(content: ShareCardContent, background: ShareBackground): List<String> =
    listOf(background.path) +
        listOf(trigramArt(content.hexagram.upperTrigram), trigramArt(content.hexagram.lowerTrigram)) +
        listOf(ArtPaths.HEX_YANG, ArtPaths.HEX_YIN, ArtPaths.HEX_YANG_MOVING, ArtPaths.HEX_YIN_MOVING)

/** The Siam Si card in the same preview; counted as `siamsi_share`. */
@Composable
fun SiamSiShareSheet(content: SiamSiShareContent, log: (String, Map<String, String>) -> Unit, onDismiss: () -> Unit) {
    DisposableEffect(Unit) { onDispose { forgetIllustration(ShareBackground.SIAMSI) } }
    ShareImageSheet(art = listOf(ShareBackground.SIAMSI), onShared = { log("siamsi_share", mapOf("set" to content.setId)) }, onDismiss = onDismiss) {
        SiamSiShareCard(content)
    }
}

/** The moon-block card in the same preview; counted as `pua_share` with the result. */
@Composable
fun PuaShareSheet(content: PuaShareContent, log: (String, Map<String, String>) -> Unit, onDismiss: () -> Unit) {
    val art = puaCardArt(content.result)
    DisposableEffect(Unit) { onDispose { forgetIllustration(PUA_GROUND.path) } }
    ShareImageSheet(art = art, onShared = { log("pua_share", mapOf("result" to content.result.name.lowercase(), "confirmed" to content.confirmed.toString())) }, onDismiss = onDismiss) {
        PuaShareCard(content)
    }
}

/** The wish card in the same preview; counted as `wish_share` with kind = reading. */
@Composable
fun WishShareSheet(content: WishShareContent, log: (String, Map<String, String>) -> Unit, onDismiss: () -> Unit) {
    DisposableEffect(Unit) { onDispose { forgetIllustration(WISH_GROUND.path) } }
    ShareImageSheet(art = wishCardArt(), onShared = { log("wish_share", mapOf("kind" to "reading")) }, onDismiss = onDismiss) {
        WishShareCard(content)
    }
}

/** The "came true" card; counted as `wish_share` with kind = fulfilled. */
@Composable
fun WishFulfilledShareSheet(content: WishFulfilledShareContent, log: (String, Map<String, String>) -> Unit, onDismiss: () -> Unit) {
    DisposableEffect(Unit) { onDispose { forgetIllustration(WISH_GROUND.path) } }
    ShareImageSheet(art = wishFulfilledCardArt(), onShared = { log("wish_share", mapOf("kind" to "fulfilled")) }, onDismiss = onDismiss) {
        WishFulfilledShareCard(content)
    }
}

/** Previews a card with Close and Share; [onShared] runs once the system share sheet took the pixels. */
@Composable
private fun ShareImageSheet(
    art: List<String>,
    onShared: () -> Unit,
    onDismiss: () -> Unit,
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
 * A full-screen dialog showing [card] through [CardCanvas]. [note] is a line under the card, green when it
 * reports something done and red when something failed; [actions] sit under that.
 */
@Composable
private fun CardDialog(
    art: List<String>,
    onDismiss: () -> Unit,
    note: Pair<String, Boolean>?,
    actions: @Composable RowScope.(layer: GraphicsLayer, ready: Boolean) -> Unit,
    card: @Composable () -> Unit,
) {
    val ready = rememberArtReady(art)
    val layer = rememberGraphicsLayer()
    val onPage = dialogBounds(LocalWindowLayout.current) != null
    val content: @Composable () -> Unit = {
        Column(
            (
                if (onPage) {
                    Modifier.padding(ZenSpacing.screen).fillMaxSize().clip(RoundedCornerShape(24.dp)).background(ZenColors.PaperShade)
                } else {
                    Modifier.fillMaxSize().background(ZenColors.PaperShade).statusBarsPadding().navigationBarsPadding()
                }
                ).padding(16.dp),
        ) {
            CardCanvas(layer, ready, pop = false, modifier = Modifier.weight(1f).fillMaxWidth(), card = card)
            CardNote(note, Modifier.align(Alignment.CenterHorizontally))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                actions(layer, ready)
            }
        }
    }
    if (onPage) {
        PageDialog(onDismiss, content = content)
    } else {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false), content = content)
    }
}

/** True once every picture in [art] is decoded, so a card never shows, or is saved, with one missing. */
@Composable
internal fun rememberArtReady(art: List<String>): Boolean {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(art) {
        preloadIllustrations(*art.toTypedArray())
        ready = true
    }
    return ready
}

/**
 * [card] at 1080×1920 px, scaled to fit the space it is given and recorded into [layer], so a share or a
 * save takes exactly those pixels. It draws only once [ready]; with [pop] it springs up as it appears.
 */
@Composable
internal fun CardCanvas(
    layer: GraphicsLayer,
    ready: Boolean,
    pop: Boolean,
    modifier: Modifier = Modifier,
    /** Round the corners and lift the card off the page; the saved and shared pixels stay square. */
    rounded: Boolean = false,
    card: @Composable () -> Unit,
) {
    val appear = remember { Animatable(if (pop) 0f else 1f) }
    LaunchedEffect(ready) {
        if (ready && pop) appear.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
    }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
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
                        if (rounded) {
                            shape = RoundedCornerShape(18.dp)
                            clip = true
                            shadowElevation = 10.dp.toPx()
                        }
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
}

/** A line under a card: green when it reports something done, red when something failed. */
@Composable
internal fun CardNote(note: Pair<String, Boolean>?, modifier: Modifier = Modifier) {
    note?.let { (text, good) ->
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (good) ZenColors.BambooDeep else ZenColors.CinnabarRed,
            modifier = modifier.padding(top = 8.dp),
        )
    }
}

/** The card's pixels as a PNG, encoded off the main thread; null if the platform could not encode them. */
internal suspend fun GraphicsLayer.cardPng(): ByteArray? = try {
    withContext(Dispatchers.Default) { toImageBitmap().encodePng() }
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    null
}
