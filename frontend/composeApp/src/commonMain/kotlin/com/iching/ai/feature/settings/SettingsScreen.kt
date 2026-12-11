package com.iching.ai.feature.settings

import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.formatNumber
import com.iching.ai.ui.components.extendColorAbove
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.SageAvatar
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.components.bleedPastSafeSides
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.tabContentBottomPadding
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.platform.rememberTextSharer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.iching.ai.ui.theme.ZenMotion
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.iching.ai.ui.components.readableWidth
import com.iching.ai.ui.components.safeSidePadding
import com.iching.ai.ui.components.safeTopPadding

import androidx.compose.ui.semantics.selected
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import androidx.compose.ui.text.style.TextOverflow
import com.iching.ai.domain.model.Account
import com.iching.ai.ui.components.ZenCardDivider
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.CinnabarSeal
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.data.BuildConfig
import com.iching.ai.platform.BuildFlags
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.domain.model.SignInProvider
import com.iching.ai.domain.model.currentOn
import com.iching.ai.domain.oracle.bangkokEpochDay
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.paletteFor
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.SettingsStrings
import kotlinx.coroutines.delay
import kotlin.time.Clock

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    /** Where to go once the account is gone: Home, as this page is a tab with nothing to go back to. */
    onAccountDeleted: () -> Unit,
    onOpenPaywall: () -> Unit,
    onOpenYear: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenLanguage: () -> Unit,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val account by viewModel.account.collectAsStateWithLifecycle()
    val yearResult by viewModel.yearResult.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val uri = LocalUriHandler.current
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmSignOut by remember { mutableStateOf(false) }
    val notificationsGranted by viewModel.notificationsGranted.collectAsStateWithLifecycle()
    val pushBlocked by viewModel.pushBlocked.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val englishEnabled by viewModel.englishEnabled.collectAsStateWithLifecycle()
    val textSharer = rememberTextSharer()
    val strings = LocalStrings.current
    val st = strings.settings
    LifecycleResumeEffect(viewModel) {
        viewModel.refreshNotificationPermission()
        onPauseOrDispose { }
    }
    val current = settings ?: return

    if (pushBlocked) {
        ZenDialog(
            title = st.pushBlockedTitle,
            body = st.pushBlockedBody,
            confirmLabel = strings.divination.openSettings,
            onConfirm = viewModel::openNotificationSettings,
            dismissLabel = strings.divination.notNow,
            onDismissRequest = viewModel::dismissPushBlocked,
        )
    }

    LaunchedEffect(message) {
        if (message != null) {
            delay(4000)
            viewModel.messageShown()
        }
    }

    var page by rememberSaveable { mutableStateOf(SettingsPage.MAIN) }
    // Held here, so coming back from a sub-page finds the main page where it was left.
    val mainScroll = rememberScrollState()
    // System Back from a sub-page returns to the main settings page instead of leaving settings.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = page != SettingsPage.MAIN,
        onBackCompleted = { page = SettingsPage.MAIN },
    )
    Box(Modifier.fillMaxSize()) {
        // Sub-pages are pushed over the main page and popped off it, as every page in the app is (ZenMotion).
        // Each page carries its own paper, top bar and status-bar spacing, so nothing jumps while they move.
        AnimatedContent(
            targetState = page,
            transitionSpec = {
                val forward = targetState != SettingsPage.MAIN
                val parallax = { w: Int -> w / ZenMotion.PARALLAX }
                if (forward) {
                    (slideInHorizontally(ZenMotion.push()) { it } togetherWith slideOutHorizontally(ZenMotion.push()) { -parallax(it) })
                        .apply { targetContentZIndex = 1f }
                } else {
                    (slideInHorizontally(ZenMotion.push()) { -parallax(it) } togetherWith slideOutHorizontally(ZenMotion.push()) { it })
                        .apply { targetContentZIndex = -1f }
                }
            },
            label = "settingsPage",
            modifier = Modifier.fillMaxSize(),
        ) { shown ->
            PaperBackground(showMountains = false) {
                // The main page is a tab: its warm head runs up under the status bar and holds the title. Sub-pages step back to it.
                Column(Modifier.fillMaxSize().then(if (shown == SettingsPage.MAIN) Modifier else Modifier.safeTopPadding())) {
                    if (shown != SettingsPage.MAIN) {
                        WarmTopBar(
                            shown.title(st),
                            onBack = { page = SettingsPage.MAIN },
                            modifier = Modifier.padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp),
                        )
                    }
                    message?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = ZenColors.PaperCream,
                            modifier = Modifier
                                .then(if (shown == SettingsPage.MAIN) Modifier.safeTopPadding() else Modifier)
                                .padding(horizontal = ZenSpacing.screen)
                                .padding(bottom = ZenSpacing.sm)
                                .readableWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ZenColors.BambooDeep)
                                .padding(12.dp),
                        )
                    }
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(if (shown == SettingsPage.MAIN) mainScroll else rememberScrollState())
                                // The main page has no top bar to keep the sides clear, and its warm head reaches past them.
                                .then(if (shown == SettingsPage.MAIN) Modifier.padding(safeSidePadding(ZenSpacing.screen)) else Modifier.padding(horizontal = ZenSpacing.screen))
                                .padding(top = if (shown == SettingsPage.MAIN) 0.dp else ZenSpacing.xs, bottom = tabContentBottomPadding(LocalTabBarHeight.current))
                                // The main page's warm head spans the screen, so there only the cards below it are narrowed.
                                .then(if (shown == SettingsPage.MAIN) Modifier else Modifier.readableWidth()),
                            verticalArrangement = Arrangement.spacedBy(ZenSpacing.md),
                        ) {
                            when (shown) {
                                SettingsPage.MAIN -> {
                                    val guest = (account?.provider ?: SignInProvider.ANONYMOUS) == SignInProvider.ANONYMOUS
                                    ProfileHero(account = account, title = page.title(st), strings = st, busy = busy, onSignOut = { confirmSignOut = true })
                                    Column(Modifier.readableWidth(), verticalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
                                        PremiumCard(
                                            premium = status.premium,
                                            untilMillis = status.premiumUntilMillis,
                                            strings = st,
                                            onClick = onOpenPaywall,
                                            // Rides up over the bottom of the warm head, and takes the column's gap with it.
                                            modifier = Modifier.pullUp(PremiumOverlap + ZenSpacing.md),
                                        )
                                        StatTiles(
                                            readingsLeft = status.readingsLeftToday,
                                            coins = status.coins,
                                            streak = current.streak.currentOn(bangkokEpochDay(Clock.System.now().toEpochMilliseconds())),
                                            strings = st,
                                        )
                                        if (guest) {
                                            AccountCard(
                                                account = account,
                                                supportsApple = viewModel.supportsApple,
                                                supportsGoogle = viewModel.supportsGoogle,
                                                busy = busy,
                                                strings = st,
                                                onLink = viewModel::link,
                                                onSignOut = { confirmSignOut = true },
                                            )
                                        }

                                        Card {
                                            SwitchRow(st.sound, checked = current.soundEnabled, onCheckedChange = viewModel::setSound)
                                            if (viewModel.dailyPushSupported) {
                                                Divider()
                                                SwitchRow(
                                                    st.dailyPush,
                                                    subtitle = st.dailyPushSubtitle,
                                                    checked = current.dailyPushEnabled && notificationsGranted,
                                                    onCheckedChange = viewModel::setDailyPush,
                                                )
                                            }
                                            yearResult?.let { year ->
                                                Divider()
                                                LinkRow(st.yearRow(year), onClick = onOpenYear)
                                            }
                                            if (englishEnabled) {
                                                Divider()
                                                LinkRow(st.language, onClick = onOpenLanguage)
                                            }
                                        }

                                        // Testing only: never shown in a release build, so it needs no translation.
                                        if (BuildFlags.isDebug) {
                                            Card {
                                                SwitchRow(
                                                    "Debug · ไม่จำกัดโควตา",
                                                    subtitle = "เปิด: เสี่ยงเซียมซีได้ไม่จำกัด · ปิด: ติดโควตาเหมือนผู้ใช้จริง",
                                                    checked = current.debugUnlimitedQuota,
                                                    onCheckedChange = viewModel::setDebugUnlimitedQuota,
                                                )
                                            }
                                        }

                                        Card {
                                            Row(
                                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(st.theme, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                                Text(
                                                    st.streak(current.streak.currentOn(bangkokEpochDay(Clock.System.now().toEpochMilliseconds())), current.streak.best),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ZenColors.InkFaint,
                                                )
                                            }
                                            ThemePicker(
                                                selected = current.selectedTheme,
                                                unlocked = current.streak.unlocked,
                                                hintFor = { lockedThemeHint(it, status.campaign?.active == true, st) },
                                                lockedSuffix = st.lockedSuffix,
                                                onSelect = viewModel::selectTheme,
                                            )
                                        }

                                        Card {
                                            LinkRow(SettingsPage.ACCOUNT.title(st)) { page = SettingsPage.ACCOUNT }
                                            Divider()
                                            LinkRow(SettingsPage.FEEDBACK.title(st)) { page = SettingsPage.FEEDBACK }
                                            Divider()
                                            LinkRow(SettingsPage.ABOUT.title(st)) { page = SettingsPage.ABOUT }
                                        }

                                        VersionLine(st.version(viewModel.appVersion))
                                    }
                                }

                                SettingsPage.ACCOUNT -> {
                                    SectionLabel(st.sectionAccount)
                                    Card {
                                        LinkRow(st.syncJournal, enabled = !busy) { viewModel.syncJournal() }
                                    }

                                    SectionLabel(st.sectionPurchases, modifier = Modifier.padding(top = ZenSpacing.sm))
                                    Card {
                                        LinkRow(st.restore, enabled = !busy) { viewModel.restore() }
                                        Divider()
                                        LinkRow(st.manageSubscriptions) { runCatching { uri.openUri(viewModel.manageSubscriptionsUrl) } }
                                    }

                                    Spacer(Modifier.height(ZenSpacing.lg))
                                    Card {
                                        LinkRow(st.deleteAccount, color = ZenColors.CinnabarRed, enabled = !busy) { confirmDelete = true }
                                    }
                                }

                                SettingsPage.FEEDBACK -> {
                                    Card {
                                        val storeUrls = viewModel.storeUrls
                                        if (storeUrls.isNotEmpty()) {
                                            LinkRow(strings.review.rateApp, subtitle = strings.review.rateAppSubtitle) {
                                                viewModel.onRateAppTapped()
                                                openFirst(storeUrls, uri::openUri)
                                            }
                                            Divider()
                                        }
                                        viewModel.shareAppText?.let { shareText ->
                                            LinkRow(st.shareApp, subtitle = st.shareAppSubtitle) {
                                                viewModel.onShareAppTapped()
                                                textSharer.share(shareText)
                                            }
                                            Divider()
                                        }
                                        LinkRow(st.sendFeedback, subtitle = st.sendFeedbackSubtitle, onClick = viewModel::openFeedback)
                                    }
                                }

                                SettingsPage.ABOUT -> {
                                    Text(
                                        st.aboutBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ZenColors.InkSoft,
                                    )
                                    Card {
                                        LinkRow(st.howToCast, onClick = onOpenGuide)
                                        Divider()
                                        LinkRow(st.privacy) { runCatching { uri.openUri("${BuildConfig.WEB_BASE_URL}${st.privacyPath}") } }
                                        Divider()
                                        LinkRow(st.terms) { runCatching { uri.openUri("${BuildConfig.WEB_BASE_URL}${st.termsPath}") } }
                                    }
                                    VersionLine(st.version(viewModel.appVersion))
                                }
                            }
                        }
                }
                // The main page scrolls up under the status bar; keep a strip of the warm head there so the clock stays clear.
                if (shown == SettingsPage.MAIN) {
                    Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(warmColors().field))
                }
            }
        }
    }

    if (feedback.open) {
        FeedbackSheet(
            ui = feedback,
            onTextChange = viewModel::onFeedbackText,
            onSend = viewModel::sendFeedback,
            onDismiss = viewModel::closeFeedback,
        )
    }

    if (confirmSignOut) {
        ZenDialog(
            title = st.signOutTitle,
            body = st.signOutBody,
            confirmLabel = st.signOut,
            onConfirm = {
                confirmSignOut = false
                viewModel.signOut()
            },
            destructive = true,
            dismissLabel = strings.common.cancel,
            onDismissRequest = { confirmSignOut = false },
        )
    }

    if (confirmDelete) {
        ZenDialog(
            title = st.deleteTitle,
            body = st.deleteBody,
            confirmLabel = st.deleteConfirm,
            onConfirm = {
                confirmDelete = false
                viewModel.deleteAccount(onDone = onAccountDeleted)
            },
            destructive = true,
            dismissLabel = strings.common.cancel,
            onDismissRequest = { confirmDelete = false },
        )
    }
}

/**
 * The first block of Settings. Signed out (an anonymous account on this device): a sign-in button per
 * provider, so linking is one tap away. Signed in with Apple/Google: who, and a way to sign out.
 */
@Composable
private fun AccountCard(
    account: Account?,
    supportsApple: Boolean,
    supportsGoogle: Boolean,
    busy: Boolean,
    strings: SettingsStrings,
    onLink: (SignInProvider) -> Unit,
    onSignOut: () -> Unit,
) {
    val provider = account?.provider ?: SignInProvider.ANONYMOUS
    ZenCard(accentTop = provider == SignInProvider.ANONYMOUS) {
        if (provider == SignInProvider.ANONYMOUS) {
            Text(strings.signInTitle, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(ZenSpacing.xs))
            Text(strings.linkHint, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
            Spacer(Modifier.height(ZenSpacing.md))
            // Apple leads where it is offered (App Store rule); Google then takes the quieter button.
            if (supportsApple) {
                ZenPrimaryButton(
                    strings.signInApple,
                    onClick = { onLink(SignInProvider.APPLE) },
                    enabled = !busy,
                    showSeal = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (supportsGoogle) {
                if (supportsApple) {
                    Spacer(Modifier.height(ZenSpacing.sm))
                    ZenSecondaryButton(
                        strings.signInGoogle,
                        onClick = { onLink(SignInProvider.GOOGLE) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    ZenPrimaryButton(
                        strings.signInGoogle,
                        onClick = { onLink(SignInProvider.GOOGLE) },
                        enabled = !busy,
                        showSeal = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            val label = if (provider == SignInProvider.APPLE) strings.linkedApple else strings.linkedGoogle
            val email = account?.email?.takeIf { it.isNotBlank() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(ZenColors.InkBlack),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (email?.firstOrNull() ?: if (provider == SignInProvider.APPLE) 'A' else 'G').uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = ZenColors.PaperCream,
                    )
                }
                Spacer(Modifier.width(ZenSpacing.md))
                Column(Modifier.weight(1f)) {
                    Text(
                        email ?: label,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (email != null) Text(label, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
                }
                ZenTextButton(strings.signOut, onClick = onSignOut, enabled = !busy)
            }
        }
    }
}

/** Why a theme is still locked: days in a row for streak themes, the year hexagram for the campaign one. */
internal fun lockedThemeHint(theme: AppTheme, campaignActive: Boolean, strings: SettingsStrings): String = when {
    theme.unlockDays >= 0 -> strings.lockedStreak(theme.unlockDays)
    campaignActive -> strings.lockedCampaign
    else -> strings.lockedSpecial
}

/**
 * One row of theme dots. The selected dot gets an ink ring; locked dots carry a small lock, and tapping
 * one says how to unlock it underneath instead of switching.
 */
@Composable
private fun ThemePicker(
    selected: AppTheme,
    unlocked: Set<AppTheme>,
    hintFor: (AppTheme) -> String,
    lockedSuffix: String,
    onSelect: (AppTheme) -> Unit,
) {
    val common = LocalStrings.current.common
    var hinted by remember { mutableStateOf<AppTheme?>(null) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            AppTheme.entries.forEach { theme ->
                val isUnlocked = theme in unlocked
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(onClickLabel = common.theme(theme)) {
                            if (isUnlocked) {
                                hinted = null
                                onSelect(theme)
                            } else {
                                hinted = theme
                            }
                        }
                        .semantics {
                            contentDescription = common.theme(theme) + if (!isUnlocked) lockedSuffix else ""
                            this.selected = theme == selected
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier
                            .size(30.dp)
                            .then(if (theme == selected) Modifier.border(2.dp, ZenColors.InkBlack, CircleShape) else Modifier)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(paletteFor(theme).paperCream)
                            // The theme's own ink as a rim, so similar papers (ink paper, bamboo) stay tellable apart.
                            .border(4.dp, paletteFor(theme).inkBlack, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!isUnlocked) {
                            Icon(Icons.Outlined.Lock, null, tint = paletteFor(theme).inkFaint, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        val h = hinted
        Text(
            if (h != null) "${common.theme(h)} · ${hintFor(h)}" else common.theme(selected),
            style = MaterialTheme.typography.labelSmall,
            color = if (h != null) ZenColors.InkSoft else ZenColors.InkFaint,
        )
    }
}

/** The main settings page and the rarely-used groups that open from it, so the main page fits one screen. */
private enum class SettingsPage {
    MAIN, ACCOUNT, FEEDBACK, ABOUT;

    fun title(strings: SettingsStrings): String = when (this) {
        MAIN -> strings.pageMain
        ACCOUNT -> strings.pageAccount
        FEEDBACK -> strings.pageFeedback
        ABOUT -> strings.pageAbout
    }
}

@Composable
private fun SwitchRow(text: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, subtitle: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = ZenColors.InkBlack, checkedThumbColor = ZenColors.PaperCream),
        )
    }
}

@Composable
private fun VersionLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = ZenColors.InkFaint,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Card(content: @Composable ColumnScope.() -> Unit) {
    ZenCard(contentPadding = PaddingValues(0.dp), content = content)
}

@Composable
private fun Divider() {
    ZenCardDivider()
}

@Composable
private fun LinkRow(
    text: String,
    color: Color = ZenColors.InkBlack,
    enabled: Boolean = true,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (subtitle == null) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = if (enabled) color else color.copy(alpha = 0.4f))
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkFaint)
        }
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = ZenColors.InkFaint)
    }
}

/** How far the Premium card rides up over the warm head of the More tab. */
private val PremiumOverlap = 44.dp

/** Lays the content out [by] higher and gives that height back, so what follows closes up under it. */
private fun Modifier.pullUp(by: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val px = by.roundToPx()
    layout(placeable.width, (placeable.height - px).coerceAtLeast(0)) { placeable.place(0, -px) }
}

/** The head of the More tab on the warm field: its title, then who is signed in. */
@Composable
private fun ProfileHero(account: Account?, title: String, strings: SettingsStrings, busy: Boolean, onSignOut: () -> Unit) {
    val provider = account?.provider ?: SignInProvider.ANONYMOUS
    val email = account?.email?.takeIf { it.isNotBlank() }
    Column(
        Modifier
            .fillMaxWidth()
            .bleedPastSafeSides(ZenSpacing.screen)
            .extendColorAbove(warmColors().field)
            .background(warmColors().field)
            .safeTopPadding()
            .padding(horizontal = ZenSpacing.screen)
            .padding(top = 14.dp, bottom = PremiumOverlap + 18.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack)
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (provider == SignInProvider.ANONYMOUS) {
                SageAvatar(size = 60.dp)
            } else {
                Box(
                    Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFC6603F), Color(0xFF8E2F1C)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        (email?.firstOrNull() ?: if (provider == SignInProvider.APPLE) 'A' else 'G').uppercase(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                val label = when (provider) {
                    SignInProvider.ANONYMOUS -> strings.notLinked
                    SignInProvider.APPLE -> strings.linkedApple
                    else -> strings.linkedGoogle
                }
                Text(
                    email ?: label,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZenColors.InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (email != null) Text(label, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
            }
            if (provider != SignInProvider.ANONYMOUS) ZenTextButton(strings.signOut, onClick = onSignOut, enabled = !busy)
        }
    }
}

/**
 * Premium, as a card washed from gold through cinnabar to rose, with the badge to its right. A member's card
 * turns to jade and says until when.
 */
@Composable
private fun PremiumCard(premium: Boolean, untilMillis: Long?, strings: SettingsStrings, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    val colors = if (premium) {
        listOf(Color(0xFF2F4A3C), Color(0xFF3F6A52), Color(0xFF5C8A5E))
    } else {
        listOf(Color(0xFFE0A64A), Color(0xFFCF6A3E), Color(0xFFB23A4C))
    }
    val accent = colors.first()
    Box(
        modifier
            .fillMaxWidth()
            .shadow(14.dp, shape, ambientColor = colors[1], spotColor = colors[1])
            .clip(shape)
            .background(Brush.linearGradient(colors))
            .drawBehind {
                // A soft light in the top right corner, as on lacquer.
                drawCircle(
                    Brush.radialGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), center = Offset(size.width * 0.92f, 0f), radius = size.width * 0.45f),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.92f, 0f),
                )
            }
            .clickable(onClick = onClick)
            .padding(18.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(LocalStrings.current.paywall.title, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    if (premium) untilMillis?.let(strings::memberUntil) ?: strings.planPremium else strings.premiumPitch,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.94f),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    if (premium) strings.details else strings.upgrade,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (premium) accent else Color(0xFFB3452B),
                    modifier = Modifier
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Illustration(ArtPaths.PREMIUM_BADGE, contentDescription = null, modifier = Modifier.size(88.dp)) { GemMark() }
        }
    }
}

/** Stands in for the Premium badge art until it ships: a rounded gem in the card's gradient, lit from the top left. */
@Composable
private fun GemMark() {
    Canvas(Modifier.size(64.dp)) {
        val side = size.minDimension * 0.66f
        rotate(45f) {
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color(0xFFFFF3C4), Color(0xFFF3C260), Color(0xFFE07A4A), Color(0xFFB8364A)),
                    start = Offset(center.x - side / 2, center.y - side / 2),
                    end = Offset(center.x + side / 2, center.y + side / 2),
                ),
                topLeft = Offset(center.x - side / 2, center.y - side / 2),
                size = Size(side, side),
                cornerRadius = CornerRadius(side * 0.22f),
            )
        }
        drawCircle(Color.White.copy(alpha = 0.8f), radius = side * 0.09f, center = Offset(center.x - side * 0.22f, center.y - side * 0.3f))
    }
}

/** Readings left today, coins, and days in a row, each as a small tile. */
@Composable
private fun StatTiles(readingsLeft: Int, coins: Int, streak: Int, strings: SettingsStrings) {
    val lang = LocalAppLanguage.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            formatNumber(readingsLeft, lang) to strings.statReadingsLeft,
            formatNumber(coins, lang) to strings.statCoins,
            strings.statDays(streak) to strings.statStreak,
        ).forEach { (value, label) ->
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ZenColors.current.card)
                    .border(1.dp, ZenColors.current.outlineVariant, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Text(value, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack, maxLines = 1)
                Text(label, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
