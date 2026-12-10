package com.iching.ai.feature.divination

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.LimitReason
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors

/** Explains why the scroll shows raw scripture, with the ways to get the hermit's words. */
@Composable
fun ReadingNoticeCard(
    notice: ReadingNotice,
    status: AccountStatus,
    canRetry: Boolean,
    isWatchingAd: Boolean,
    upsell: QuotaUpsell,
    onRetry: () -> Unit,
    onWatchAd: () -> Unit,
    onOpenPaywall: () -> Unit,
    onUpsellShown: () -> Unit,
    onUpsellPremium: () -> Unit,
    onUpsellBuyCoins: () -> Unit,
) {
    val strings = LocalStrings.current.divination
    val common = LocalStrings.current.common
    val quota = notice is ReadingNotice.Limited && notice.reason == LimitReason.QUOTA
    val offersUpsell = offersQuotaUpsell(notice, status, canRetry)
    if (offersUpsell) LaunchedEffect(Unit) { onUpsellShown() }
    val message = when (notice) {
        is ReadingNotice.Limited -> when (notice.reason) {
            LimitReason.QUOTA -> if (status.readingsLeft > 0) {
                strings.noticeQuotaGranted
            } else if (offersUpsell) {
                strings.noticeQuotaAdsDone
            } else {
                strings.noticeQuotaDone
            }
            LimitReason.RATE_LIMITED -> strings.noticeRateLimited(notice.retryAfterSeconds)
            LimitReason.AI_DISABLED -> strings.noticeAiDisabled
            LimitReason.FOLLOW_UP_LIMIT -> strings.noticeFollowUpLimit
        }
        is ReadingNotice.Failed -> when (notice.reason) {
            FailureReason.NETWORK -> strings.noticeNetwork
            FailureReason.BLOCKED -> strings.noticeBlocked
            FailureReason.UNAUTHENTICATED -> strings.noticeUnauthenticated
            else -> strings.noticeOther
        }
        ReadingNotice.Offline -> strings.noticeOffline
    }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ZenColors.CinnabarRed.copy(alpha = 0.07f))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(AppIcons.Info, null, tint = ZenColors.CinnabarRed, modifier = Modifier.size(20.dp).padding(top = 2.dp))
            Spacer(Modifier.width(10.dp))
            Text(message, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkBlack)
        }
        val retryable = notice !is ReadingNotice.Offline && !(notice is ReadingNotice.Limited && notice.reason == LimitReason.AI_DISABLED)
        when {
            quota && status.readingsLeft > 0 && canRetry -> {
                Spacer(Modifier.height(12.dp))
                ZenPrimaryButton(strings.getGuidance, onClick = onRetry, modifier = Modifier.fillMaxWidth())
            }
            offersUpsell -> {
                Spacer(Modifier.height(12.dp))
                ZenPrimaryButton(
                    text = common.premiumDaily + (upsell.premiumTrial?.let { " · $it" } ?: ""),
                    onClick = { onUpsellPremium(); onOpenPaywall() },
                    modifier = Modifier.fillMaxWidth(),
                )
                upsell.coins?.let { coins ->
                    Spacer(Modifier.height(8.dp))
                    ZenSecondaryButton(
                        text = if (upsell.buyingCoins) common.working else "${common.coinPack} · ${coins.price}",
                        onClick = onUpsellBuyCoins,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    common.comeBackTomorrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZenColors.InkBlack.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            // Premium has nothing left to buy or watch today; its quota simply resets tomorrow.
            quota -> if (!status.premium) {
                Spacer(Modifier.height(12.dp))
                if (status.adsWatchableLeft > 0 && canRetry) {
                    ZenPrimaryButton(
                        text = if (isWatchingAd) common.openingAd else strings.watchAdForGuidance(status.adsWatchableLeft),
                        onClick = onWatchAd,
                        enabled = !isWatchingAd,
                        color = ZenColors.BambooDeep,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                ZenSecondaryButton(common.premiumDaily, onClick = onOpenPaywall, modifier = Modifier.fillMaxWidth())
            }
            canRetry && retryable -> ZenTextButton(strings.askAgain, onClick = onRetry)
        }
    }
}

