package com.iching.ai.feature.share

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
    val dark = ZenColors.current.isDark
    // Starts on the ground that suits the reader's theme; the new-year card has only its own.
    var background by remember { mutableStateOf(if (dark) ShareBackground.NIGHT else ShareBackground.DAWN) }
    val choosable = content.style != CardStyle.NEW_YEAR
    val strings = LocalStrings.current.share
    ShareImageSheet(
        art = cardArt(content),
        onShared = { log("share_card", mapOf("source" to content.source, "background" to content.backgroundFor(background).name.lowercase())) },
        onDismiss = onDismiss,
        options = if (!choosable) null else ({
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ZenChip(strings.backgroundDawn, selected = background == ShareBackground.DAWN, onClick = { background = ShareBackground.DAWN })
                ZenChip(strings.backgroundNight, selected = background == ShareBackground.NIGHT, onClick = { background = ShareBackground.NIGHT })
            }
        }),
    ) { ShareCard(content, background) }
}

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

/**
 * Previews [card] at 1080×1920 px and shares exactly those pixels; [onShared] runs once the system took them.
 * The card shows, and can be shared, only once its [art] is decoded, so no picture is ever missing from it.
 * [options] sit between the card and the buttons.
 */
@Composable
private fun ShareImageSheet(
    art: List<String>,
    onShared: () -> Unit,
    onDismiss: () -> Unit,
    options: (@Composable () -> Unit)? = null,
    card: @Composable () -> Unit,
) {
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(art) {
        preloadIllustrations(*art.toTypedArray())
        ready = true
    }
    val layer = rememberGraphicsLayer()
    val sharer = rememberImageSharer()
    val scope = rememberCoroutineScope()
    var sharing by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val strings = LocalStrings.current.share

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
                                scaleX = fit
                                scaleY = fit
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
            if (failed) {
                Text(
                    strings.failed,
                    color = ZenColors.CinnabarRed,
                    modifier = Modifier.padding(top = 8.dp).align(Alignment.CenterHorizontally),
                )
            }
            options?.let {
                Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) { it() }
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
        }
    }
}
