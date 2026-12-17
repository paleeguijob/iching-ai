package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * "นักพรตอ่านคำขอของท่าน": a blurred teaser, what the reading holds, and one button that pays as spec 5.3 says.
 * Short of coins the button buys ten at the store's own price, with Premium under it; never an ad.
 */
@Composable
internal fun WishPayCard(
    pay: WishPayState,
    units: Int,
    coinPrice: String?,
    buying: Boolean,
    failure: FailureReason?,
    onRead: () -> Unit,
    onBuyCoins: () -> Unit,
    onPremium: () -> Unit,
) {
    val strings = LocalStrings.current.wish
    ZenCard(accentTop = true) {
        Column(verticalArrangement = Arrangement.spacedBy(ZenSpacing.sm)) {
            Text(strings.payTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ZenColors.InkBlack)
            // A glimpse of what is behind the button, too soft to read.
            Text(strings.payTeaser, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft, modifier = Modifier.blur(3.dp))
            Text(strings.payIncludes, style = MaterialTheme.typography.bodySmall, color = ZenColors.BambooDeep)
            failure?.let {
                Text(
                    if (it == FailureReason.EXPIRED) strings.statusExpired else strings.readFailed,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZenColors.CinnabarRed,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            val needCoins = pay is WishPayState.NeedCoins
            ZenPrimaryButton(
                strings.payButton(pay, units, coinPrice),
                onClick = if (needCoins) onBuyCoins else onRead,
                enabled = pay != WishPayState.AiOff && !buying && failure != FailureReason.EXPIRED,
                color = if (needCoins) ZenColors.InkBlack else ZenColors.CinnabarRed,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                strings.payNote(pay, units),
                style = MaterialTheme.typography.labelMedium,
                color = ZenColors.InkFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (needCoins) ZenTextButton(strings.premiumOption, onClick = onPremium, modifier = Modifier.fillMaxWidth())
        }
    }
}
