package com.iching.ai.feature.wish

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.iching.ai.domain.wish.toSaved
import com.iching.ai.domain.wish.wishRiteFromSaved
import com.iching.ai.ui.components.ZenDialog
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.wish.Festival
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.domain.wish.MAX_VOW_CHARS
import com.iching.ai.domain.wish.Offering
import com.iching.ai.domain.wish.RiteStep
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishRite
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.wish.page
import com.iching.ai.oracle.PuaBlocks
import com.iching.ai.platform.rememberHaptics
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenChip
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.WishStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlin.math.PI
import kotlin.math.sin

/** Steps the seeker counts at the top of the screen: offerings to the cast. */
private const val COUNTED_STEPS = 5

private fun RiteStep.counted(): Int? = when (this) {
    RiteStep.OFFERINGS -> 1
    RiteStep.INCENSE -> 2
    RiteStep.WISH -> 3
    RiteStep.PUA -> 4
    RiteStep.ACCEPTED, RiteStep.CAST, RiteStep.PAY -> 5
    RiteStep.CHOOSE -> null
}

/**
 * The wish rite, one screen per step of [WishViewModel.rite]: choose, offerings, incense, the wish, the moon blocks and
 * the gods' yes. [payStep] draws the cast and the sage's reading once the server cast the hexagram.
 */
@Composable
fun WishScreen(
    viewModel: WishViewModel,
    /** Units the sage's reading costs, from the server's status. */
    units: Int,
    festival: Festival?,
    onBack: () -> Unit,
    onPremium: () -> Unit,
    /** "เก็บใบคำขอ": the rite is over and the wish is in the journal. */
    onKeep: () -> Unit,
    /** A wish from the journal, opened where it was left. */
    journalId: Long? = null,
) {
    val strings = LocalStrings.current.wish
    // What the system gives back when it closed the app behind the rite: the steps so far, or the row of a wish cast.
    var savedRite by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    var savedId by rememberSaveable { mutableStateOf(journalId) }
    // Before the rite is first read, so the page never opens on a step the seeker is not at.
    remember(viewModel) {
        val id = savedId
        if (id != null) viewModel.resume(id) else savedRite?.let(::wishRiteFromSaved)?.let(viewModel::restore)
        viewModel
    }
    val rite by viewModel.rite.collectAsStateWithLifecycle()
    val castId by viewModel.journalId.collectAsStateWithLifecycle()
    val missing by viewModel.missing.collectAsStateWithLifecycle()
    LaunchedEffect(rite) { savedRite = ArrayList(rite.toSaved()) }
    LaunchedEffect(castId) { castId?.let { savedId = it } }
    LaunchedEffect(missing) { if (missing) onBack() }
    PlaySounds(viewModel.sounds)
    val cast by viewModel.cast.collectAsStateWithLifecycle()
    val pay by viewModel.payState.collectAsStateWithLifecycle()
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    var sharing by rememberSaveable { mutableStateOf(false) }
    val page = rite.page
    // Until the cast is made nothing of the rite is kept, so back asks before it drops the offerings, incense and wish.
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    val underWay = rite.step != RiteStep.CHOOSE && rite.step != RiteStep.PAY
    val requestBack: () -> Unit = { if (underWay) { confirmLeave = true } else onBack() }
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = underWay,
        onBackCompleted = { confirmLeave = true },
    )
    if (confirmLeave) {
        ZenDialog(
            title = strings.leaveTitle,
            body = strings.leaveBody,
            confirmLabel = strings.leaveStay,
            onConfirm = { confirmLeave = false },
            dismissLabel = strings.leaveGo,
            onDismiss = {
                confirmLeave = false
                onBack()
            },
            onDismissRequest = { confirmLeave = false },
        )
    }
    PaperBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Box(Modifier.fillMaxWidth()) {
                WarmTopBar(strings.title, onBack = requestBack, modifier = Modifier.padding(horizontal = ZenSpacing.screen), trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Once the sage is heard the rite is over: no smoke and no count, only the card to share.
                        if (page == RiteStep.PAY && (reading.streaming || reading.done)) {
                            if (reading.done) ZenTextButton(strings.share, onClick = { sharing = true })
                            return@Row
                        }
                        // From the wish on, a little smoke rises beside the count: the seeker is still before the altar.
                        if (page >= RiteStep.WISH) {
                            IncenseSmoke(
                                Modifier.width(28.dp).height(36.dp).semantics { contentDescription = strings.smokeLabel },
                                puffs = 22,
                            )
                        }
                        page.counted()?.let {
                            Text(strings.stepOf(it, COUNTED_STEPS), style = MaterialTheme.typography.labelMedium, color = ZenColors.InkFaint)
                        }
                    }
                })
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                // A wish from the journal takes a moment to be read: an empty page, not the first step of a new rite.
                if (savedId != null && rite.step == RiteStep.CHOOSE) return@Box
                AnimatedContent(page, transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) }) { step ->
                    when (step) {
                        RiteStep.CHOOSE -> ChooseStep(units, pay, onStart = viewModel::choose)
                        RiteStep.OFFERINGS -> OfferingsStep(rite, viewModel.tray, festival, onPlace = viewModel::place, onSkip = viewModel::skipOfferings)
                        RiteStep.INCENSE -> IncenseStep(rite, onLight = { viewModel.light() }, onPlant = viewModel::plant)
                        RiteStep.WISH -> WishStep(viewModel, rite)
                        RiteStep.PUA -> PuaStep(viewModel, rite, onGoOn = viewModel::receiveBlessing)
                        RiteStep.ACCEPTED, RiteStep.CAST -> AcceptedStep(viewModel, rite)
                        RiteStep.PAY -> cast?.let { WishCastStep(viewModel, it, units, sharing, onShareDone = { sharing = false }, onPremium = onPremium, onKeep = onKeep) }
                    }
                }
            }
        }
    }
}

/**
 * The scrolling body of a step, with its buttons kept at the foot above the keyboard. The body is told how much height
 * it has before it must scroll.
 */
@Composable
internal fun StepPage(foot: @Composable ColumnScope.() -> Unit, body: @Composable ColumnScope.(room: Dp) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        // The body is at least as tall as the room it has, so a step can put weighted spacers round its centrepiece
        // (they share the spare room, and shrink to nothing once the page has to scroll).
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val room = maxHeight
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = room)
                    .padding(horizontal = ZenSpacing.screen).padding(top = ZenSpacing.sm, bottom = ZenSpacing.md),
            ) { body(room - ZenSpacing.sm - ZenSpacing.md) }
        }
        Column(
            Modifier.fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))
                .padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(ZenSpacing.sm),
            content = foot,
        )
    }
}

@Composable
internal fun Heading(title: String, body: String? = null) {
    Text(title, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = ZenColors.InkBlack)
    if (body != null) {
        Spacer(Modifier.height(ZenSpacing.xs))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
    }
}

/** The seeker's wish as a short quote, or the silent wish's name, cut short at [maxLines]. */
@Composable
internal fun WishQuote(wish: String, maxLines: Int = 2) {
    val strings = LocalStrings.current.wish
    Text(
        if (wish.isBlank()) strings.silentWishTitle else "“$wish”",
        style = MaterialTheme.typography.bodyLarge,
        fontStyle = FontStyle.Italic,
        color = ZenColors.InkBlack,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth(),
    )
}

// ---------- screen 2 ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChooseStep(units: Int, pay: WishPayState, onStart: (WishCategory) -> Unit) {
    val strings = LocalStrings.current.wish
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    val category = picked?.let { WishCategory.fromWire(it) }
    StepPage(foot = {
        Text(
            "${strings.priceFree} · ${strings.choosePrice(pay, units)}",
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        ZenPrimaryButton(strings.start, onClick = { category?.let(onStart) }, enabled = category != null, modifier = Modifier.fillMaxWidth())
    }) {
        Illustration(ArtPaths.SAGE_PRAYING, contentDescription = null, modifier = Modifier.size(140.dp).align(Alignment.CenterHorizontally)) {}
        Heading(strings.chooseTitle, strings.chooseBody)
        Text(strings.chooseDuration, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint)
        Spacer(Modifier.height(ZenSpacing.lg))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm), maxItemsInEachRow = 3) {
            WishCategory.entries.forEach { c ->
                ZenChip(strings.category(c), selected = c == category, onClick = { picked = c.wire })
            }
        }
        Spacer(Modifier.height(ZenSpacing.lg))
        Text(strings.steps, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
    }
}

// ---------- screen 3 ----------

@Composable
private fun OfferingsStep(rite: WishRite, tray: List<Offering>, festival: Festival?, onPlace: (Offering) -> Unit, onSkip: () -> Unit) {
    val strings = LocalStrings.current.wish
    val rows = tray.chunked(if (tray.size > 4) 3 else 4)
    StepPage(foot = {
        ZenSecondaryButton(strings.skipOfferings, onClick = onSkip, modifier = Modifier.fillMaxWidth())
    }) { room ->
        FittedAltar(
            room = room,
            trayRows = rows.size,
            heading = { Column { Heading(strings.offeringsTitle, strings.offeringsBody) } },
            altar = { AltarScene(rite.placed, incenseLit = 0) },
            tray = {
                Column(verticalArrangement = Arrangement.spacedBy(TRAY_GAP)) {
                    if (festival != null && tray.size > 4) {
                        Text(strings.festivalOfferings(festival.nameTh), style = MaterialTheme.typography.labelSmall, color = ZenColors.CinnabarRed)
                    }
                    rows.forEach { row ->
                        Row(Modifier.fillMaxWidth().weight(1f)) {
                            row.forEach { o -> TrayOffering(o, placed = o in rite.placed, onPlace = { onPlace(o) }, modifier = Modifier.weight(1f).fillMaxHeight()) }
                        }
                    }
                }
            },
        )
    }
}

/** One offering on the tray: its picture takes the height left over its name, and is gone once it is on the altar. */
@Composable
private fun TrayOffering(o: Offering, placed: Boolean, onPlace: () -> Unit, modifier: Modifier) {
    val strings = LocalStrings.current.wish
    val haptics = rememberHaptics()
    Column(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .semantics(mergeDescendants = true) {
                contentDescription = strings.offeringState(o, placed)
                role = Role.Button
            }
            .clickable(enabled = !placed) {
                haptics.tick()
                onPlace()
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.weight(1f).heightIn(min = TRAY_PICTURE_MIN).fillMaxWidth()) {
            if (!placed) Illustration(ArtPaths.offering(o), contentDescription = null, modifier = Modifier.matchParentSize()) {}
        }
        Text(strings.offering(o), style = MaterialTheme.typography.labelSmall, color = if (placed) ZenColors.InkFaint else ZenColors.InkSoft)
    }
}

// ---------- screen 4 ----------

@Composable
private fun IncenseStep(rite: WishRite, onLight: () -> Unit, onPlant: () -> Unit) {
    val strings = LocalStrings.current.wish
    val haptics = rememberHaptics()
    val ready = rite.incenseLit >= com.iching.ai.domain.wish.INCENSE_STICKS
    StepPage(foot = {
        ZenPrimaryButton(strings.plant, onClick = onPlant, enabled = ready, modifier = Modifier.fillMaxWidth())
    }) {
        Heading(strings.incenseTitle, strings.incenseBody)
        Spacer(Modifier.weight(1f))
        AltarScene(
            rite.placed,
            incenseLit = rite.incenseLit,
            onLight = {
                haptics.tick()
                onLight()
            },
            modifier = Modifier.padding(vertical = ZenSpacing.md),
        )
        if (!ready) {
            Text(
                strings.incenseNext(rite.incenseLit + 1),
                style = MaterialTheme.typography.bodySmall,
                color = ZenColors.InkFaint,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        Spacer(Modifier.weight(1f))
    }
}

// ---------- screen 5 ----------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WishStep(viewModel: WishViewModel, rite: WishRite) {
    val strings = LocalStrings.current.wish
    val safety by viewModel.safety.collectAsStateWithLifecycle()
    val focus = LocalFocusManager.current
    val ownVow = remember { BringIntoViewRequester() }
    var text by rememberSaveable { mutableStateOf(rite.wish) }
    var vowWire by rememberSaveable { mutableStateOf(rite.vow?.wire) }
    var vowText by rememberSaveable { mutableStateOf(rite.vowText.orEmpty()) }
    val vow = WishVow.fromWire(vowWire)
    val submit = { words: String ->
        focus.clearFocus()
        viewModel.submitWish(words, vow, vowText)
    }
    StepPage(foot = {
        ZenTextButton(strings.silentWish, onClick = { submit("") }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp))
        ZenPrimaryButton(strings.offerWish, onClick = { submit(text) }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth())
    }) {
        Heading(strings.wishTitle, strings.wishBody)
        safety?.let {
            Spacer(Modifier.height(ZenSpacing.md))
            ZenCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
            }
        }
        Spacer(Modifier.height(ZenSpacing.md))
        WishSlipField(text, onValueChange = { text = it })
        Spacer(Modifier.height(ZenSpacing.lg))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(strings.vowTitle, style = MaterialTheme.typography.titleSmall, color = ZenColors.InkBlack)
            Spacer(Modifier.width(ZenSpacing.xs))
            Text(strings.vowOptional, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint)
        }
        Spacer(Modifier.height(ZenSpacing.sm))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm), maxItemsInEachRow = 3) {
            WishVow.entries.forEach { v ->
                // Tapping the chosen vow again takes it back: the vow is optional.
                ZenChip(strings.vow(v), selected = v == vow, onClick = { vowWire = if (v == vow) null else v.wire }, role = Role.Checkbox)
            }
        }
        if (vow == WishVow.OTHER) Column(Modifier.bringIntoViewRequester(ownVow)) {
            // It opens at the foot of the page, often out of sight.
            LaunchedEffect(Unit) {
                withFrameNanos { }
                ownVow.bringIntoView()
            }
            Spacer(Modifier.height(ZenSpacing.sm))
            ZenCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp)) {
                TextField(
                    value = vowText,
                    onValueChange = { if (it.length <= MAX_VOW_CHARS) vowText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(strings.vowOtherHint, color = ZenColors.InkFaint) },
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        cursorColor = ZenColors.CinnabarRed,
                    ),
                )
            }
            if (vowText.isBlank()) {
                Text(strings.vowBlankNote, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint, modifier = Modifier.padding(top = ZenSpacing.xs))
            }
        }
    }
}

// ---------- screen 6 ----------

@Composable
private fun PuaStep(viewModel: WishViewModel, rite: WishRite, onGoOn: () -> Unit) {
    val strings = LocalStrings.current.wish
    val landing by viewModel.landing.collectAsStateWithLifecycle()
    val shown = landing ?: rite.tosses.lastOrNull()
    val down = landing == null
    StepPage(foot = {
        when {
            !down -> Unit
            rite.step == RiteStep.ACCEPTED -> ZenPrimaryButton(strings.goOn, onClick = onGoOn, color = ZenColors.CinnabarRed, modifier = Modifier.fillMaxWidth())
            shown == null -> ZenPrimaryButton(strings.puaToss, onClick = viewModel::toss, modifier = Modifier.fillMaxWidth())
            else -> {
                ZenPrimaryButton(strings.tossAgain, onClick = viewModel::toss, modifier = Modifier.fillMaxWidth())
                ZenSecondaryButton(strings.editWish, onClick = viewModel::editWish, modifier = Modifier.fillMaxWidth())
            }
        }
    }) {
        Heading(strings.puaTitle, strings.puaPrompt)
        Spacer(Modifier.height(ZenSpacing.md))
        // The gods are asked about these words, so they stay in sight while the blocks fall.
        WishQuote(rite.wish)
        Spacer(Modifier.height(ZenSpacing.xl))
        // A fresh pair of blocks for every throw: the count goes up when they leave the hand, not when they land.
        key(rite.tosses.size + if (landing != null) 1 else 0) {
            PuaBlocks(
                result = shown,
                onToss = if (down && rite.step == RiteStep.PUA) viewModel::toss else null,
                landed = down,
                onLanded = viewModel::onLanded,
                onTouchdown = viewModel::touchdown,
                describe = strings::puaTerm,
                throwHeight = 0.34f,
                modifier = Modifier.padding(vertical = ZenSpacing.md),
            )
        }
        if (down && shown != null) {
            // Sak is the answer the seeker waits for: it alone is marked in cinnabar.
            val sak = shown == PuaResult.SAK
            ZenCard(Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }, accentTop = sak) {
                Text(
                    strings.puaHeadline(shown),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (sak) ZenColors.CinnabarRed else ZenColors.InkBlack,
                )
                Spacer(Modifier.height(ZenSpacing.xs))
                Text(strings.puaMeaning(shown), style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                Spacer(Modifier.height(ZenSpacing.sm))
                Text(strings.puaTerm(shown), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint)
            }
        }
    }
}

// ---------- screen 7 ----------

@Composable
private fun AcceptedStep(viewModel: WishViewModel, rite: WishRite) {
    val strings = LocalStrings.current.wish
    val error by viewModel.castError.collectAsStateWithLifecycle()
    val haptics = rememberHaptics()
    val glow = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        haptics.thud()
        glow.animateTo(1f, tween(1600))
        haptics.thud()
    }
    val casting = rite.step == RiteStep.CAST
    StepPage(foot = {
        if (error != null) {
            Text(strings.castFailed, style = MaterialTheme.typography.bodySmall, color = ZenColors.CinnabarRed, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        ZenPrimaryButton(if (casting) strings.casting else strings.castSix, onClick = viewModel::castNow, enabled = !casting, modifier = Modifier.fillMaxWidth())
    }) {
        Box(Modifier.fillMaxWidth().height(300.dp), contentAlignment = Alignment.Center) {
            GoldenLight(glow.value, Modifier.fillMaxSize())
            Illustration(ArtPaths.SAGE_BLESSING, contentDescription = null, modifier = Modifier.size(220.dp)) {}
        }
        Text(
            strings.acceptedTitle,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = ZenColors.InkBlack,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(ZenSpacing.sm))
        Text(strings.acceptedBody, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

/** A gold glow that brightens behind the sage, with sparks drifting up through it. */
@Composable
private fun GoldenLight(strength: Float, modifier: Modifier) {
    val gold = ZenColors.current.bronzeLight
    val t = rememberInfiniteTransition()
    val rise by t.animateFloat(0f, 1f, infiniteRepeatable(tween(3000, easing = LinearEasing)))
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.7f * strength), Color.Transparent), center = c, radius = size.minDimension * 0.6f), radius = size.minDimension * 0.6f, center = c)
        repeat(10) { k ->
            val p = (rise + k / 10f) % 1f
            val x = c.x + sin((k * 1.7f + p) * PI).toFloat() * size.width * 0.3f
            val y = size.height * (1f - p)
            drawCircle(gold.copy(alpha = strength * sin(p * PI).toFloat()), radius = 2.5f + (k % 3), center = Offset(x, y))
        }
    }
}
