package com.iching.ai.feature.wish

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.feature.share.WishFulfilledShareSheet
import com.iching.ai.feature.share.wishFulfilledShareContent
import com.iching.ai.platform.rememberHaptics
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.rememberArt
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlinx.coroutines.delay

/** How long the thanks incense burns before the wish is closed. */
private const val THANKS_INCENSE_MILLIS = 1_800L

/**
 * Screen 11: the thanking sage, the promise that was made, how long the wish took, then incense lit in thanks
 * and the wish closed. The "came true" card has the category and the days, never the wish.
 */
@Composable
fun FulfilledScreen(viewModel: FulfilledViewModel, onDone: () -> Unit) {
    val strings = LocalStrings.current.wish
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    var lit by rememberSaveable { mutableStateOf(false) }
    var sharing by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(lit) {
        if (!lit) return@LaunchedEffect
        delay(THANKS_INCENSE_MILLIS)
        haptics.thud()
        viewModel.lightThanks()
    }
    PaperBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            WarmTopBar(strings.title, onBack = onDone, modifier = Modifier.padding(horizontal = ZenSpacing.screen))
            val u = ui ?: return@Column
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .navigationBarsPadding().padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(ZenSpacing.md),
            ) {
                rememberArt(ArtPaths.SAGE_THANKS)?.let {
                    Image(it, contentDescription = null, filterQuality = FilterQuality.High, modifier = Modifier.size(200.dp))
                }
                Text(strings.thanksTitle, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ZenColors.InkBlack)
                Text(strings.thanksDays(u.days), style = MaterialTheme.typography.titleMedium, color = ZenColors.BambooDeep)
                ZenCard {
                    Text(
                        u.vow?.let { strings.vowPromise(u.vowText ?: strings.vow(it)) } ?: strings.noVow,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ZenColors.InkBlack,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (lit || u.thanked) {
                    Box(Modifier.height(96.dp).width(48.dp), contentAlignment = Alignment.BottomCenter) {
                        IncenseSmoke(Modifier.fillMaxSize(), wisps = 3)
                        Flame(Modifier.size(10.dp, 16.dp))
                    }
                }
                AnimatedVisibility(u.thanked, enter = fadeIn()) {
                    Text(
                        strings.thanksDone,
                        style = MaterialTheme.typography.titleMedium,
                        color = ZenColors.CinnabarRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                if (u.thanked) {
                    ZenSecondaryButton(strings.shareFulfilled, onClick = { sharing = true }, modifier = Modifier.fillMaxWidth())
                    ZenPrimaryButton(strings.backToJournal, onClick = onDone, modifier = Modifier.fillMaxWidth())
                } else {
                    ZenPrimaryButton(strings.lightThanks, onClick = { lit = true }, enabled = !lit, color = ZenColors.CinnabarRed, modifier = Modifier.fillMaxWidth())
                }
            }
            if (sharing) {
                WishFulfilledShareSheet(
                    wishFulfilledShareContent(u.category, u.days, strings),
                    log = viewModel::track,
                    onDismiss = { sharing = false },
                )
            }
        }
    }
}
