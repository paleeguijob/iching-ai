package com.iching.ai.oracle

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.PageSheet
import com.iching.ai.ui.layout.dialogBounds
import com.iching.ai.ui.strings.HomeStrings
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** The words that differ between an I Ching cast and a Siam Si interpretation. */
data class PreCastCopy(val adButton: String, val withoutWords: String, val ready: String)

fun HomeStrings.ichingPreCastCopy() = PreCastCopy(preCastWatchAd, preCastWithoutWords, preCastReady)

fun HomeStrings.siamsiPreCastCopy() = PreCastCopy(siamsiPreCastWatchAd, siamsiPreCastWithoutWords, siamsiPreCastReady)

/** The choice before casting when nothing pays for the hermit's words yet (spec 3.1–3.3). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PreCastSheet(
    ui: PreCastSheetUi,
    onWatchAd: () -> Unit,
    onBuyCoins: () -> Unit,
    onScriptureOnly: () -> Unit,
    onPremium: () -> Unit,
    onCastFromReady: () -> Unit,
    onDismiss: () -> Unit,
    copy: PreCastCopy? = null,
) {
    val strings = LocalStrings.current.home
    val copy = copy ?: strings.ichingPreCastCopy()
    val busy by rememberUpdatedState(ui.busy)
    // An ad or a purchase in progress must not be swiped away under the seeker's thumb.
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { !busy || it != SheetValue.Hidden },
    )
    val content: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = ZenSpacing.screen).padding(bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                ui.question.ifBlank { strings.preCastBlankQuestion }.let { if (ui.question.isBlank()) it else "“$it”" },
                style = MaterialTheme.typography.bodyMedium,
                color = ZenColors.InkSoft,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            when (ui.kind) {
                PreCastSheetKind.AD -> AdChoice(ui, copy, onWatchAd, onScriptureOnly, onPremium)
                PreCastSheetKind.UPSELL -> UpsellChoice(ui, copy, onPremium, onBuyCoins, onScriptureOnly)
                PreCastSheetKind.READY -> ReadyChoice(copy, onCastFromReady)
            }
            ui.message?.let {
                Spacer(Modifier.height(12.dp))
                Text(it, style = MaterialTheme.typography.bodySmall, color = ZenColors.CinnabarRed, textAlign = TextAlign.Center)
            }
        }
    }
    if (dialogBounds(LocalWindowLayout.current) != null) {
        PageSheet(onDismiss, dismissible = !ui.busy, content = content)
    } else {
        ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = ZenColors.PaperCream) { content() }
    }
}

@Composable
private fun Heading(title: String, body: String?) {
    Text(title, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
    body?.let {
        Spacer(Modifier.height(6.dp))
        Text(it, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
    }
    Spacer(Modifier.height(20.dp))
}

@Composable
private fun AdChoice(ui: PreCastSheetUi, copy: PreCastCopy, onWatchAd: () -> Unit, onScriptureOnly: () -> Unit, onPremium: () -> Unit) {
    val strings = LocalStrings.current.home
    val common = LocalStrings.current.common
    Heading(strings.preCastAdTitle, strings.preCastAdBody)
    ZenPrimaryButton(
        text = if (ui.busy) common.openingAd else copy.adButton,
        onClick = onWatchAd,
        enabled = !ui.busy,
        color = ZenColors.BambooDeep,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    ZenSecondaryButton(copy.withoutWords, onClick = onScriptureOnly, enabled = !ui.busy, modifier = Modifier.fillMaxWidth())
    TextButton(onClick = onPremium, enabled = !ui.busy) {
        Text(common.premiumDailyNoAds, style = MaterialTheme.typography.labelMedium, color = ZenColors.CinnabarRed)
    }
}

@Composable
private fun UpsellChoice(ui: PreCastSheetUi, copy: PreCastCopy, onPremium: () -> Unit, onBuyCoins: () -> Unit, onScriptureOnly: () -> Unit) {
    val strings = LocalStrings.current.home
    val common = LocalStrings.current.common
    Heading(strings.preCastUpsellTitle, strings.preCastUpsellBody)
    ZenPrimaryButton(
        text = common.premiumDaily + (ui.premiumTrial?.let { " · $it" } ?: ""),
        onClick = onPremium,
        enabled = !ui.busy,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(8.dp))
    ZenSecondaryButton(
        text = if (ui.busy) common.working else common.coinPack + (ui.coins?.let { " · ${it.price}" } ?: ""),
        onClick = onBuyCoins,
        enabled = !ui.busy,
        modifier = Modifier.fillMaxWidth(),
    )
    TextButton(onClick = onScriptureOnly, enabled = !ui.busy) {
        Text(copy.withoutWords, style = MaterialTheme.typography.labelMedium, color = ZenColors.InkSoft)
    }
    Text(
        common.comeBackTomorrow,
        style = MaterialTheme.typography.labelSmall,
        color = ZenColors.InkBlack.copy(alpha = 0.6f),
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun ReadyChoice(copy: PreCastCopy, onCastFromReady: () -> Unit) {
    Heading(LocalStrings.current.home.preCastReadyTitle, null)
    ZenPrimaryButton(copy.ready, onClick = onCastFromReady, modifier = Modifier.fillMaxWidth())
}

enum class PreCastSheetKind { AD, UPSELL, READY }

/** The sheet shown before casting; [coins] and [premiumTrial] stay null until the store answers. */
data class PreCastSheetUi(
    val kind: PreCastSheetKind,
    val question: String,
    val adsLeft: Int = 0,
    val coins: StoreProduct? = null,
    val premiumTrial: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
)
