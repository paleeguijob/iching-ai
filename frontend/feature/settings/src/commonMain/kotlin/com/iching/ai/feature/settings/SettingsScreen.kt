package com.iching.ai.feature.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.iching.ai.data.BuildConfig
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.domain.model.SignInProvider
import com.iching.ai.domain.model.currentOn
import com.iching.ai.domain.oracle.bangkokEpochDay
import com.iching.ai.platform.BuildFlags
import com.iching.ai.platform.rememberTextSharer
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.LocalSideBack
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.SettingsStrings
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenMotion
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.theme.tabContentBottomPadding
import kotlin.time.Clock
import kotlinx.coroutines.delay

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
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmSignOut by rememberSaveable { mutableStateOf(false) }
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
    val headScroll = rememberScrollState()
    val optionsScroll = rememberScrollState()
    // System Back from a sub-page returns to the main settings page instead of leaving settings.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = page != SettingsPage.MAIN,
        onBackCompleted = { page = SettingsPage.MAIN },
    )
    val book = LocalLayoutMode.current == LayoutMode.BOOK
    // Who is signed in, the plan and the day's numbers: the head of the page, or the left one of two.
    val head: @Composable ColumnScope.() -> Unit = {
        val guest = (account?.provider ?: SignInProvider.ANONYMOUS) == SignInProvider.ANONYMOUS
        ProfileHero(account = account, title = SettingsPage.MAIN.title(st), strings = st, busy = busy, onSignOut = { confirmSignOut = true }, overlapped = !book)
        PremiumCard(
            premium = status.premium,
            untilMillis = status.premiumUntilMillis,
            strings = st,
            onClick = onOpenPaywall,
            // Rides up over the bottom of the warm head, and takes the column's gap with it.
            modifier = if (book) Modifier else Modifier.pullUp(PremiumOverlap + ZenSpacing.md),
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
    }
    val options: @Composable ColumnScope.() -> Unit = {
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
            // Only where the rite is on: a switch for something the seeker cannot find would only puzzle.
            if (status.wish.enabled) {
                Divider()
                SwitchRow(
                    LocalStrings.current.wish.remindersSetting,
                    subtitle = LocalStrings.current.wish.remindersSettingSubtitle,
                    checked = current.wishRemindersEnabled,
                    onCheckedChange = viewModel::setWishReminders,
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
                Divider()
                LinkRow("Debug · เตือนคำขอในอีก ๑ นาที (รายการล่าสุด)", onClick = viewModel::testWishReminder)
                Divider()
                LinkRow("Debug · ถามสิ่งที่ควรทำในอีก ๑ นาที (รายการล่าสุด)", onClick = viewModel::testWishWeek)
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
    val stack: @Composable () -> Unit = {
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
            modifier = Modifier.fillMaxSize().intoStrip(),
        ) { shown ->
            // On two pages the list is the right one, on its own sheet; each page still hides the one it slides over.
            val ground: @Composable (@Composable BoxScope.() -> Unit) -> Unit = { contents ->
                if (book) Box(Modifier.fillMaxSize().background(warmColors().sheet), content = contents) else PaperBackground(Modifier.outOfStrip(), showMountains = false, content = contents)
            }
            ground {
                // The main page is a tab: its warm head runs up under the status bar and holds the title. Sub-pages step back to it.
                Column(Modifier.fillMaxSize().then(if (shown == SettingsPage.MAIN && !book) Modifier else Modifier.statusBarsPadding())) {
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
                                .then(if (shown == SettingsPage.MAIN && !book) Modifier.statusBarsPadding() else Modifier)
                                .padding(horizontal = ZenSpacing.screen)
                                .padding(bottom = ZenSpacing.sm)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ZenColors.BambooDeep)
                                .padding(12.dp),
                        )
                    }
                        Column(
                            Modifier
                                .fillMaxSize()
                                .intoStrip()
                                .verticalScroll(if (shown != SettingsPage.MAIN) rememberScrollState() else if (book) optionsScroll else mainScroll)
                                .outOfStrip()
                                .padding(horizontal = ZenSpacing.screen)
                                .padding(top = if (shown != SettingsPage.MAIN) ZenSpacing.xs else if (book) 20.dp else 0.dp, bottom = tabContentBottomPadding(LocalTabBarHeight.current)),
                            verticalArrangement = Arrangement.spacedBy(ZenSpacing.md),
                        ) {
                            when (shown) {
                                SettingsPage.MAIN -> {
                                    if (!book) head()
                                    options()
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
                if (shown == SettingsPage.MAIN && !book) {
                    Spacer(Modifier.fillMaxWidth().intoStrip().windowInsetsTopHeight(WindowInsets.statusBars).background(warmColors().field))
                }
            }
        }
    
    }
    if (book) {
        BookPanes(
            left = {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(headScroll)
                        .padding(horizontal = ZenSpacing.screen)
                        .padding(bottom = tabContentBottomPadding(LocalTabBarHeight.current)),
                    verticalArrangement = Arrangement.spacedBy(ZenSpacing.md),
                    content = head,
                )
            },
            right = {
                // The tab bar stays in the side strip, so a sub-page keeps its own back button.
                CompositionLocalProvider(LocalSideBack provides null) { stack() }
            },
        )
    } else {
        Box(Modifier.fillMaxSize()) { stack() }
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

/** Why a theme is still locked: days in a row for streak themes, the year hexagram for the campaign one. */
internal fun lockedThemeHint(theme: AppTheme, campaignActive: Boolean, strings: SettingsStrings): String = when {
    theme.unlockDays >= 0 -> strings.lockedStreak(theme.unlockDays)
    campaignActive -> strings.lockedCampaign
    else -> strings.lockedSpecial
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

