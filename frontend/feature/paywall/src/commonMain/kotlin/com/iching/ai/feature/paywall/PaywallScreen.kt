package com.iching.ai.feature.paywall

import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedVisibility
import com.iching.ai.ui.components.FloatingArt
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.theme.ZenSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.data.BuildConfig
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.yearlySavingPercent
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.CentredScroll
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LeadingButton
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.MessageArea
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.delay

@Composable
fun PaywallScreen(viewModel: PaywallViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    val strings = LocalStrings.current
    val paywall = strings.paywall
    LaunchedEffect(state.purchased) {
        if (state.purchased) {
            delay(1600)
            onClose()
        }
    }

    val closeRow: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            LeadingButton(AppIcons.Close, strings.common.close, onClose) {
                IconButton(onClick = onClose) { Icon(AppIcons.Close, contentDescription = strings.common.close, tint = ZenColors.InkBlack) }
            }
        }
    }
    // What Premium gives, then what it costs: one page on a phone, one on each side of the fold.
    val benefits: @Composable ColumnScope.() -> Unit = {
        FloatingArt(Modifier.size(156.dp), shadow = false) {
            Illustration(ArtPaths.PAYWALL_HERO, contentDescription = null, modifier = Modifier.fillMaxSize()) {
                CinnabarSeal(text = "道", size = 56.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(paywall.title, style = MaterialTheme.typography.headlineMedium, color = ZenColors.InkBlack)
        Text(
            paywall.tagline,
            style = MaterialTheme.typography.bodyMedium,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(20.dp))
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            paywall.benefits.forEach { benefit ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(AppIcons.CheckCircle, null, tint = ZenColors.BambooDeep, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(benefit, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    val plans: @Composable ColumnScope.() -> Unit = {
        if (state.status.premium) {
            Text(
                paywall.memberLine(state.status.premiumUntilMillis),
                style = MaterialTheme.typography.titleSmall,
                color = ZenColors.BambooDeep,
            )
            Spacer(Modifier.height(12.dp))
        }

        when {
            state.loading -> CircularProgressIndicator(color = ZenColors.BambooDeep)
            state.products.isEmpty() -> ZenSecondaryButton(paywall.reload, onClick = viewModel::load)
            else -> {
                if (!state.status.premium) {
                    val saving = yearlySavingPercent(
                        state.subscriptions.firstOrNull { it.kind == ProductKind.MONTHLY },
                        state.subscriptions.firstOrNull { it.kind == ProductKind.YEARLY },
                    )
                    state.subscriptions.forEach { product ->
                        PlanCard(product, selected = product == state.selected, saving = saving, onClick = { viewModel.select(product) })
                        Spacer(Modifier.height(10.dp))
                    }
                    val selected = state.selected
                    if (selected != null && selected.kind != ProductKind.COINS) {
                        Spacer(Modifier.height(6.dp))
                        ZenPrimaryButton(
                            text = if (state.busy) strings.common.working else paywall.trialLabel(selected)?.let(paywall::startTrial) ?: paywall.subscribe(selected),
                            onClick = { viewModel.buy() },
                            enabled = !state.busy,
                            color = ZenColors.CinnabarRed,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            paywall.renewalTerms(selected),
                            style = MaterialTheme.typography.labelSmall,
                            color = ZenColors.InkFaint,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                state.coins?.let { coins ->
                    Spacer(Modifier.height(24.dp))
                    SectionLabel(paywall.coinsHeading)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(ZenColors.Card)
                            .border(1.dp, ZenColors.current.outlineVariant, RoundedCornerShape(16.dp))
                            .clickable(enabled = !state.busy) { viewModel.buy(coins) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(strings.common.coinPack, style = MaterialTheme.typography.titleSmall)
                            Text(
                                paywall.coinsNote(state.status.coins),
                                style = MaterialTheme.typography.labelSmall,
                                color = ZenColors.InkFaint,
                            )
                        }
                        Text(coins.price, style = MaterialTheme.typography.titleMedium, color = ZenColors.CinnabarRed)
                    }
                }
            }
        }

        state.message?.let {
            Spacer(Modifier.height(14.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = ZenColors.CinnabarRed, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = viewModel::restore, enabled = !state.busy) {
                Text(paywall.restore, color = ZenColors.InkSoft, style = MaterialTheme.typography.labelMedium)
            }
            TextButton(onClick = { runCatching { uri.openUri(viewModel.manageSubscriptionsUrl) } }) {
                Text(paywall.manage, color = ZenColors.InkSoft, style = MaterialTheme.typography.labelMedium)
            }
        }
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { runCatching { uri.openUri("${BuildConfig.WEB_BASE_URL}${paywall.termsPath}") } }) {
                Text(paywall.terms, color = ZenColors.InkFaint, style = MaterialTheme.typography.labelSmall)
            }
            TextButton(onClick = { runCatching { uri.openUri("${BuildConfig.WEB_BASE_URL}${paywall.privacyPath}") } }) {
                Text(paywall.privacy, color = ZenColors.InkFaint, style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        Box {
            BookPanes(
                left = {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        closeRow()
                        CentredScroll(Modifier.weight(1f), benefits)
                    }
                },
                right = { CentredScroll(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = ZenSpacing.lg), plans) },
            )
            PurchaseDone(visible = state.purchased, message = state.message)
        }
        return
    }
    PaperBackground(showMountains = false) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            closeRow()
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = ZenSpacing.screen),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                benefits()
                Spacer(Modifier.height(22.dp))
                plans()
            }
        }
        PurchaseDone(visible = state.purchased, message = state.message)
    }
}

/** Shown over the plans for the moment between a purchase and the page closing: the sage cheers. */
@Composable
private fun PurchaseDone(visible: Boolean, message: String?) {
    AnimatedVisibility(visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(160))) {
        Box(Modifier.fillMaxSize().background(ZenColors.Card.copy(alpha = 0.97f)).pointerInput(Unit) { detectTapGestures { } }) {
            MessageArea {
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val scale = remember { Animatable(0.7f) }
                    LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessLow)) }
                    Illustration(
                        ArtPaths.SAGE_CHEER,
                        contentDescription = null,
                        modifier = Modifier.size(200.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value },
                    ) {
                        CinnabarSeal(text = "道", size = 64.dp)
                    }
                    if (message != null) {
                        Spacer(Modifier.height(16.dp))
                        Text(message, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanCard(product: StoreProduct, selected: Boolean, saving: Int?, onClick: () -> Unit) {
    val paywall = LocalStrings.current.paywall
    val border = if (selected) ZenColors.InkBlack else ZenColors.current.outlineVariant
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ZenColors.Card)
            .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (product.kind == ProductKind.YEARLY) paywall.planYearly else paywall.planMonthly, style = MaterialTheme.typography.titleSmall)
                if (product.kind == ProductKind.YEARLY) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        // How much it saves, when the store gave both prices; else the plain claim.
                        saving?.let(paywall::savePercent) ?: paywall.bestValue,
                        style = MaterialTheme.typography.labelSmall,
                        color = ZenColors.PaperCream,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(ZenColors.CinnabarRed).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            paywall.trialLabel(product)?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = ZenColors.BambooDeep) }
        }
        Text(paywall.pricePerPeriod(product), style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack)
    }
}
