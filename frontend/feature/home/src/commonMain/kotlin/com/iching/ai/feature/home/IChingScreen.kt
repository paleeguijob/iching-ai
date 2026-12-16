package com.iching.ai.feature.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLengthReject
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.offset
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.feature.prayer.PrayerDialog
import com.iching.ai.oracle.PreCastSheet
import com.iching.ai.ui.components.AncientCoin
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.FloatingArt
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenChip
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.HomeStrings
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The I Ching page, opened from Home: three coins that start the cast like the button does, the question box and
 * Start. After any ad the pre-cast sheet asks for, the prayer comes, then the toss. Typing hides the coins, except
 * on an unfolded phone, where they have the left page to themselves.
 */
@Composable
fun IChingScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit,
    onCast: (String, QuestionCategory?) -> Unit,
    onOpenPaywall: () -> Unit,
    initialQuestion: String = "",
    initialCategory: String? = null,
) {
    val strings = LocalStrings.current.home
    val common = LocalStrings.current.common
    // The journal's "ask again" opens the page with the question it asked before.
    val questionState = rememberTextFieldState(initialQuestion)
    var category by rememberSaveable { mutableStateOf(initialCategory) }
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val deciding by viewModel.deciding.collectAsStateWithLifecycle()
    val prayer by viewModel.prayer.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.castRequests.collect {
            onCast(it.question, it.category)
            // Once the reading opens, its question is asked: the page comes back empty for the next one.
            questionState.clearText()
            category = null
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()
        onPauseOrDispose { }
    }
    sheet?.let { ui ->
        PreCastSheet(
            ui = ui,
            onWatchAd = viewModel::onWatchAd,
            onBuyCoins = viewModel::onBuyCoins,
            onScriptureOnly = viewModel::onScriptureOnly,
            onPremium = {
                viewModel.onPremium()
                onOpenPaywall()
            },
            onCastFromReady = viewModel::onCastFromReady,
            onDismiss = viewModel::onSheetDismissed,
        )
    }
    prayer?.let { request ->
        PrayerDialog(
            prayer = LocalStrings.current.prayer.iching(request.question),
            confirm = LocalStrings.current.prayer.prayedIching,
            onPrayed = viewModel::onPrayed,
            onDismiss = viewModel::onPrayerDismissed,
        )
    }

    val start = { viewModel.onStart(questionState.text.toString().trim(), QuestionCategory.fromWire(category)) }
    var focused by remember { mutableStateOf(false) }
    // The keyboard inset changes on every frame while it slides; the page recomposes only when it comes or goes.
    val ime = WindowInsets.ime
    val navBars = WindowInsets.navigationBars
    val density = LocalDensity.current
    val imeUp by remember(ime, density) { computedStateOf { ime.getBottom(density) > 0 } }
    // Typing while the keyboard is up; a keyboard closed with Back leaves the field focused but brings the coins back.
    val typing = focused && imeUp

    val form: @Composable () -> Unit = {
        // The topics stay in view from the start, so a seeker can pick one before tapping the box.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val pickable = QuestionCategory.entries.filter { it.pickable }
            pickable.forEach { c ->
                val selected = category == c.wire
                TopicTile(c, common.category(c), selected, Modifier.weight(1f), onClick = {
                    category = if (selected) null else c.wire
                    val current = questionState.text.toString()
                    if (!selected && (current.isBlank() || pickable.any { it.sampleTh == current || common.categorySample(it) == current })) {
                        questionState.setTextAndPlaceCursorAtEnd(common.categorySample(c))
                    }
                })
            }
        }
        Spacer(Modifier.height(ZenSpacing.sm))
        AskField(
            state = questionState,
            placeholder = strings.askPlaceholder,
            onFocusChange = { focused = it },
            expanded = typing,
        )
        Spacer(Modifier.height(ZenSpacing.md))
        ZenPrimaryButton(
            text = startButtonText(deciding, strings),
            onClick = start,
            enabled = !deciding,
            // At this size the seal reads as a media "stop" mark next to the word, so this button goes without it.
            showSeal = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(
            left = {
                Column(Modifier.fillMaxSize().padding(horizontal = ZenSpacing.screen)) {
                    WarmTopBar(title = strings.modeIching, onBack = onBack, modifier = Modifier.statusBarsPadding())
                    Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().padding(bottom = ZenSpacing.lg), contentAlignment = Alignment.Center) {
                        Ritual(label = startButtonText(deciding, strings), enabled = !deciding, onStart = start)
                    }
                }
            },
            // Only this page gives way to the keyboard; the coins across the fold stay whole.
            right = {
                BoxWithConstraints(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .bottomPaddingInLayout { max(ime.getBottom(this).toDp(), navBars.getBottom(this).toDp()) },
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .heightIn(min = maxHeight)
                            .padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.lg),
                        verticalArrangement = Arrangement.Center,
                    ) { form() }
                }
            },
        )
        return
    }
    val (field, sheetColor) = warmColors()
    // The warm band holds the ritual; the sheet below holds the question and the button, and rides up with the
    // keyboard while the ritual steps aside.
    Column(Modifier.fillMaxSize().intoStrip().background(field)) {
        WarmTopBar(
            title = strings.modeIching,
            onBack = onBack,
            modifier = Modifier.outOfStrip().statusBarsPadding().padding(horizontal = ZenSpacing.screen),
        )
        Box(
            Modifier.weight(1f).fillMaxWidth().outOfStrip().padding(horizontal = ZenSpacing.screen).padding(bottom = ZenSpacing.lg),
            contentAlignment = Alignment.Center,
        ) {
            // While typing the ritual shrinks to its question and the coins, so the band above the keyboard never goes blank.
            Ritual(label = startButtonText(deciding, strings), enabled = !deciding, onStart = start, compact = typing)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .clip(WarmSheetShape)
                .background(sheetColor)
                .outOfStrip()
                .padding(horizontal = ZenSpacing.screen)
                .padding(top = ZenSpacing.lg)
                .bottomPaddingInLayout { max(ime.getBottom(this).toDp(), navBars.getBottom(this).toDp()) + ZenSpacing.md },
        ) {
            form()
        }
    }
}

/** Bottom padding worked out in the layout phase, so a value that changes every frame never recomposes. */
private fun Modifier.bottomPaddingInLayout(bottom: Density.() -> Dp): Modifier = layout { measurable, constraints ->
    val bottomPx = bottom().roundToPx().coerceAtLeast(0)
    val placeable = measurable.measure(constraints.offset(vertical = -bottomPx))
    layout(placeable.width, constraints.constrainHeight(placeable.height + bottomPx)) { placeable.place(0, 0) }
}

/**
 * The middle of the page: a line asking what is on the seeker's mind, then the three coins that start the cast like
 * the button does. On a short screen the caption goes first, then the coins shrink.
 */
@Composable
private fun Ritual(label: String, enabled: Boolean, onStart: () -> Unit, compact: Boolean = false) {
    val strings = LocalStrings.current.home
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        if (compact) {
            CompactRitual(label = label, enabled = enabled, onStart = onStart, height = maxHeight)
            return@BoxWithConstraints
        }
        val roomy = maxHeight >= 250.dp
        val tight = maxHeight < 190.dp
        val spacious = maxHeight >= 420.dp
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ZenSpacing.md)) {
            Text(
                strings.ritualPrompt,
                style = if (tight) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.displaySmall,
                color = ZenColors.CinnabarRed,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            // The coins start the cast like the button does. Until the 3D coins ship, the toss screen's own coins stand in.
            val art = if (tight) 96.dp else if (spacious) 176.dp else 136.dp
            Box(
                Modifier
                    .clip(RoundedCornerShape(32.dp))
                    .clickable(enabled = enabled, role = Role.Button, onClick = onStart)
                    .semantics {
                        contentDescription = label
                        role = Role.Button
                    }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                FloatingArt(Modifier.size(width = art * 1.5f, height = art), amplitude = 5.dp, periodMillis = 4000) {
                    Illustration(path = ArtPaths.ICHING, contentDescription = null, modifier = Modifier.fillMaxSize()) {
                        CoinTrio(size = art * 0.46f, modifier = Modifier.clearAndSetSemantics { })
                    }
                }
            }
            if (roomy) {
                Text(strings.ritualCaption, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkBlack.copy(alpha = 0.72f), textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * The ritual while the keyboard is up: the question in a smaller size over the coins drawn small, which still start the
 * cast. A band too short for both keeps only the question; one too short for that stays empty.
 */
@Composable
private fun CompactRitual(label: String, enabled: Boolean, onStart: () -> Unit, height: Dp) {
    val strings = LocalStrings.current.home
    if (height < 48.dp) return
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(ZenSpacing.sm)) {
        Text(
            strings.ritualPrompt,
            style = MaterialTheme.typography.headlineMedium,
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        if (height >= 120.dp) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(enabled = enabled, role = Role.Button, onClick = onStart)
                    .semantics {
                        contentDescription = label
                        role = Role.Button
                    }
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                // The same coins as the full ritual, only smaller, so the page keeps one picture as the keyboard comes and goes.
                val art = 52.dp
                Illustration(path = ArtPaths.ICHING, contentDescription = null, modifier = Modifier.size(width = art * 1.5f, height = art)) {
                    CoinTrio(size = art * 0.46f, modifier = Modifier.clearAndSetSemantics { })
                }
            }
        }
    }
}

/** The same bronze coins the toss screen throws, resting at slightly different angles. */
@Composable
internal fun CoinTrio(size: Dp, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(size / 6), verticalAlignment = Alignment.CenterVertically) {
        AncientCoin(face = null, tossKey = 0, size = size, modifier = Modifier.rotate(-8f))
        AncientCoin(face = null, tossKey = 0, size = size, modifier = Modifier.offset(y = -(size / 7)).rotate(14f))
        AncientCoin(face = null, tossKey = 0, size = size, modifier = Modifier.rotate(-14f))
    }
}

/** The question box: up to two lines at rest, a few more while typing. */
@Composable
private fun AskField(
    state: TextFieldState,
    placeholder: String,
    onFocusChange: (Boolean) -> Unit,
    expanded: Boolean,
) {
    val shape = RoundedCornerShape(if (expanded) 20.dp else 26.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ZenColors.Card)
            // Focus shows in cinnabar, like the cursor and a chosen topic, so the field never weighs as much as the button.
            .border(1.dp, if (expanded) ZenColors.CinnabarRed.copy(alpha = 0.7f) else ZenColors.current.outlineVariant, shape),
    ) {
        TextField(
            state = state,
            inputTransformation = InputTransformation.maxLengthReject(300),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (expanded) 88.dp else 52.dp)
                .onFocusChanged { onFocusChange(it.isFocused) },
            placeholder = {
                Text(placeholder, color = ZenColors.InkFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            // At rest the box still shows two lines: a topic's sample question is longer than one, and a single line
            // cut it off mid-word with no sign there was more.
            lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = if (expanded) 4 else 2),
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = quietFieldColors(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default),
        )
    }
}

/** The seeker's question box, used by the year question screen. */
@Composable
internal fun QuestionField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String = LocalStrings.current.home.yearPlaceholder,
) {
    ZenCard(contentPadding = PaddingValues(4.dp)) {
        TextField(
            value = value,
            onValueChange = { if (it.length <= 300) onChange(it) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
            placeholder = { Text(placeholder, color = ZenColors.InkFaint) },
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = quietFieldColors(),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Default),
        )
    }
}

@Composable
private fun quietFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    focusedTextColor = ZenColors.InkBlack,
    unfocusedTextColor = ZenColors.InkBlack,
    cursorColor = ZenColors.CinnabarRed,
)

/** The Start button waits, with a word, while the status is checked before casting. */
fun startButtonText(deciding: Boolean, strings: HomeStrings): String =
    if (deciding) strings.startButtonDeciding else strings.startButton

/** A question topic as a small card: its icon over its name, washed in cinnabar when chosen. */
@Composable
private fun TopicTile(topic: QuestionCategory, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    val lift by animateFloatAsState(if (selected) 1.08f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "topicLift")
    Column(
        modifier
            .clip(shape)
            .background(if (selected) ZenColors.CinnabarRed.copy(alpha = 0.10f) else ZenColors.Card)
            .border(1.dp, if (selected) ZenColors.CinnabarRed else ZenColors.current.outlineVariant, shape)
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(top = 6.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val art = ArtPaths.category(topic)
        if (art != null) {
            Illustration(art, contentDescription = null, modifier = Modifier.size(34.dp).graphicsLayer { scaleX = lift; scaleY = lift }) {}
            Spacer(Modifier.height(2.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ZenColors.CinnabarRed else ZenColors.InkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
