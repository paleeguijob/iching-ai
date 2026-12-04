package com.iching.ai.feature.journal

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.WarmTabHeader
import com.iching.ai.ui.components.warmColors
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.ui.components.ZenCardRow
import com.iching.ai.ui.theme.tabContentBottomPadding
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.strings.displayName
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.formatShortDate
import com.iching.ai.ui.strings.formatTime
import com.iching.ai.ui.strings.JournalStrings
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.components.ZenCardDivider
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.saveable.rememberSaveable
import com.iching.ai.domain.model.Outcome
import com.iching.ai.feature.reading.AiContentLabel
import com.iching.ai.ui.components.SectionLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.Canvas
import com.iching.ai.ui.components.loadIllustration
import com.iching.ai.ui.components.cachedIllustration
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.Illustration
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.Image
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.Reading
import com.iching.ai.feature.reading.CastSummary
import com.iching.ai.feature.reading.OracleSheet
import com.iching.ai.feature.reading.ScriptureSection
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.feature.siamsi.InterpretUi
import com.iching.ai.feature.siamsi.SiamSiSlipContent
import com.iching.ai.feature.share.SiamSiShareSheet
import com.iching.ai.feature.share.siamsiShareContent
import com.iching.ai.ui.components.ZenChip
import com.iching.ai.ui.components.ZenSecondaryButton
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.graphicsLayer
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.theme.ZenColors
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.ui.strings.CommonStrings
import kotlin.math.abs
import kotlinx.coroutines.launch

@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    onOpenEntry: (Long) -> Unit,
    onAction: (JournalAction) -> Unit,
    onStartIching: () -> Unit,
    onStartSiamsi: () -> Unit,
    onStartCasting: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val category by viewModel.category.collectAsStateWithLifecycle()
    PaperBackground(showMountains = false) {
        when (val s = state) {
            JournalUiState.Loading -> Unit
            is JournalUiState.Loaded -> if (s.isEmpty) {
                EmptyJournal(onStartCasting)
            } else {
                JournalPages(
                    state = s,
                    query = query,
                    category = category,
                    onQueryChange = viewModel::onQueryChange,
                    onCategory = viewModel::onCategorySelected,
                    onOpenEntry = onOpenEntry,
                    onAction = onAction,
                    onStartIching = onStartIching,
                    onStartSiamsi = onStartSiamsi,
                    onOpenPaywall = onOpenPaywall,
                )
            }
        }
    }
}

/**
 * The journal list: a compact warm header with search, underline tabs (All, I Ching, Siam Si) that also swipe,
 * topic chips, then each tab's readings as full-width rows under their month.
 */
@Composable
private fun JournalPages(
    state: JournalUiState.Loaded,
    query: String,
    category: QuestionCategory?,
    onQueryChange: (String) -> Unit,
    onCategory: (QuestionCategory?) -> Unit,
    onOpenEntry: (Long) -> Unit,
    onAction: (JournalAction) -> Unit,
    onStartIching: () -> Unit,
    onStartSiamsi: () -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val strings = LocalStrings.current.journal
    val common = LocalStrings.current.common
    val lang = LocalAppLanguage.current
    val pages = JournalFilter.entries
    val pager = rememberPagerState { pages.size }
    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(warmColors().field)
                .statusBarsPadding()
                .padding(horizontal = ZenSpacing.screen),
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (searching) {
                    JournalSearchField(query, onQueryChange, Modifier.weight(1f))
                    IconButton(onClick = {
                        searching = false
                        onQueryChange("")
                    }) {
                        Icon(Icons.Outlined.Close, contentDescription = strings.closeSearch, tint = ZenColors.InkBlack)
                    }
                } else {
                    Column(Modifier.weight(1f)) {
                        Text(strings.title, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack)
                        Text(strings.subtitle(state.journalDays, state.shownCount), style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
                    }
                    IconButton(onClick = { searching = true }) {
                        Icon(Icons.Outlined.Search, contentDescription = strings.searchDescription, tint = ZenColors.InkBlack)
                    }
                }
            }
            UnderlineTabs(
                labels = pages.map { filterLabel(it, strings) },
                pager = pager,
            )
        }
        if (state.categories.isNotEmpty()) {
            TopicChips(state.categories, category, onCategory)
        }
        HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f).background(ZenColors.Card), beyondViewportPageCount = 1) { index ->
            val filter = pages[index]
            val months = remember(state.entries, filter, lang) { journalMonths(state.entries, filter, lang) }
            if (months.isEmpty()) {
                EmptyJournalPage(
                    art = if (query.isNotBlank()) ArtPaths.SAGE_SEARCHING else ArtPaths.SAGE_WRITING,
                    title = if (query.isNotBlank()) {
                        strings.searchEmpty(query.trim())
                    } else {
                        strings.emptyFilteredTitle(filter.takeIf { it != JournalFilter.ALL }?.let { filterLabel(it, strings) }, category?.let(common::category))
                    },
                    body = strings.emptyFilteredBody(filter == JournalFilter.SIAMSI).takeIf { query.isBlank() },
                    action = strings.emptyFilteredAction(filter == JournalFilter.SIAMSI).takeIf { query.isBlank() },
                    onAction = if (filter == JournalFilter.SIAMSI) onStartSiamsi else onStartIching,
                )
            } else {
                JournalList(months, state.hiddenCount, onOpenEntry, onAction, onOpenPaywall)
            }
        }
    }
}

private fun filterLabel(filter: JournalFilter, strings: JournalStrings) = when (filter) {
    JournalFilter.ALL -> strings.filterAll
    JournalFilter.ICHING -> strings.filterIching
    JournalFilter.SIAMSI -> strings.filterSiamsi
}

/** Three equal tabs over a cinnabar underline that follows the pager as it is swiped, not only when it lands. */
@Composable
private fun UnderlineTabs(labels: List<String>, pager: PagerState) {
    val scope = rememberCoroutineScope()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        val tabWidth = maxWidth / labels.size
        Row(Modifier.fillMaxWidth()) {
            labels.forEachIndexed { index, label ->
                val position = pager.currentPage + pager.currentPageOffsetFraction
                val nearness = (1f - abs(position - index)).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(selected = pager.currentPage == index, role = Role.Tab) {
                            scope.launch { pager.animateScrollToPage(index) }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        style = MaterialTheme.typography.titleSmall,
                        color = lerp(ZenColors.InkSoft, ZenColors.CinnabarRed, nearness),
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .graphicsLayer {
                    translationX = ((pager.currentPage + pager.currentPageOffsetFraction) * tabWidth.toPx()) + tabWidth.toPx() * 0.22f
                }
                .size(width = tabWidth * 0.56f, height = 3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(ZenColors.CinnabarRed),
        )
    }
}

@Composable
private fun TopicChips(categories: List<QuestionCategory>, selected: QuestionCategory?, onSelect: (QuestionCategory?) -> Unit) {
    val strings = LocalStrings.current
    val edge = ZenColors.current.outlineVariant
    LazyRow(
        Modifier
            .fillMaxWidth()
            .background(ZenColors.Card)
            .drawBehind { drawLine(edge, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) },
        contentPadding = PaddingValues(horizontal = ZenSpacing.screen, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { TopicChip(strings.journal.categoryAll, art = null, selected = selected == null) { onSelect(null) } }
        items(categories) { c -> TopicChip(strings.common.category(c), art = ArtPaths.category(c), selected = selected == c) { onSelect(c) } }
    }
}

/** A topic filter: its icon, if it has one, beside its name; washed in cinnabar when chosen. */
@Composable
private fun TopicChip(label: String, art: String?, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    val lift by animateFloatAsState(if (selected) 1.12f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "chipLift")
    Row(
        Modifier
            .clip(shape)
            .background(if (selected) ZenColors.CinnabarRed.copy(alpha = 0.10f) else Color.Transparent)
            .border(1.dp, if (selected) ZenColors.CinnabarRed else ZenColors.current.outline.copy(alpha = 0.6f), shape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .heightIn(min = 34.dp)
            .padding(start = if (art != null) 6.dp else 14.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (art != null) {
            Illustration(art, contentDescription = null, modifier = Modifier.size(24.dp).graphicsLayer { scaleX = lift; scaleY = lift }) {}
            Spacer(Modifier.width(6.dp))
        }
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ZenColors.CinnabarRed else ZenColors.InkBlack,
        )
    }
}

@Composable
private fun JournalSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier) {
    val strings = LocalStrings.current.journal
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZenColors.InkBlack),
        cursorBrush = SolidColor(ZenColors.CinnabarRed),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.focusRequester(focus),
        decorationBox = { field ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(ZenColors.Card)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = ZenColors.InkSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkFaint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    field()
                }
            }
        },
    )
}

@Composable
private fun JournalList(
    months: List<JournalMonth>,
    hiddenCount: Int,
    onOpenEntry: (Long) -> Unit,
    onAction: (JournalAction) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val strings = LocalStrings.current.journal
    val divider = ZenColors.current.outlineVariant
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = tabContentBottomPadding(LocalTabBarHeight.current)),
    ) {
        months.forEach { month ->
            item(key = "month-${month.label}", contentType = "month") {
                Text(
                    month.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ZenColors.InkSoft,
                    modifier = Modifier.padding(start = ZenSpacing.screen, end = ZenSpacing.screen, top = 14.dp, bottom = 4.dp),
                )
            }
            items(month.entries, key = { it.reading.id }, contentType = { "reading" }) { entry ->
                JournalRow(entry, onClick = { onOpenEntry(entry.reading.id) }, onAction = onAction)
                Box(Modifier.padding(start = ZenSpacing.screen + 56.dp).fillMaxWidth().height(1.dp).background(divider))
            }
        }
        if (hiddenCount > 0) {
            item(key = "locked") {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenPaywall)
                        .padding(horizontal = ZenSpacing.screen, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(strings.hiddenTitle(hiddenCount), style = MaterialTheme.typography.titleSmall, color = ZenColors.InkBlack)
                        Text(strings.hiddenBody, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
                    }
                    Spacer(Modifier.width(ZenSpacing.md))
                    ActionPill(strings.seePlans, onClick = onOpenPaywall)
                }
            }
        }
    }
}

/**
 * A reading as one full-width row: its art on the left; date, title, what was drawn and a coloured status in the
 * middle; its topic and a pill to carry on at the right.
 */
@Composable
private fun JournalRow(entry: JournalEntry, onClick: () -> Unit, onAction: (JournalAction) -> Unit) {
    val reading = entry.reading
    val strings = LocalStrings.current.journal
    val common = LocalStrings.current.common
    val lang = LocalAppLanguage.current
    val slip = entry.siamsi
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = ZenSpacing.screen, vertical = 12.dp),
    ) {
        RowArt(entry)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${formatShortDate(reading.createdAtMillis, lang)} · ${formatTime(reading.createdAtMillis, lang).substringBefore(" ")} · " +
                        (if (slip != null) strings.filterSiamsi else strings.filterIching),
                    style = MaterialTheme.typography.labelSmall,
                    color = ZenColors.InkFaint,
                    modifier = Modifier.weight(1f),
                )
                reading.category?.takeIf { it.pickable }?.let {
                    Text(common.category(it), style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
                }
            }
            Spacer(Modifier.height(2.dp))
            val drawn = if (slip != null) {
                strings.slipTitle(slip.set?.name ?: slip.pick.setId, slip.pick.number)
            } else {
                buildString {
                    entry.primary?.let { append(it.displayName(lang)) }
                    entry.relating?.let { append(" → ${it.displayName(lang)}") }
                }
            }
            // A silent prayer has no words of its own, so what was drawn names the row.
            val silent = reading.question.isBlank()
            Text(
                if (silent) drawn else reading.question,
                style = MaterialTheme.typography.titleSmall,
                color = ZenColors.InkBlack,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (silent) strings.prayedInHeart else drawn,
                style = if (silent) MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic) else MaterialTheme.typography.bodySmall,
                color = ZenColors.InkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            // The status and the pill share the last line, as the price and "order again" do in a receipt list.
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (status, color) = statusLine(entry, strings, common)
                Text(
                    status + (reading.outcome?.let { " · ✓ ${outcomeLabel(it, strings)}" } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                    modifier = Modifier.weight(1f),
                )
                journalAction(entry)?.let { action ->
                    Spacer(Modifier.width(8.dp))
                    ActionPill(actionLabel(action, strings), onClick = { onAction(action) })
                }
            }
        }
    }
}

@Composable
private fun statusLine(entry: JournalEntry, strings: JournalStrings, common: CommonStrings): Pair<String, Color> {
    if (entry.reading.yearOf != null) return strings.yearReading to ZenColors.CinnabarRed
    return when (journalStatus(entry)) {
        JournalStatus.GUIDED -> strings.statusGuided to ZenColors.BambooDeep
        JournalStatus.HERMIT_WAITING -> strings.statusHermitWaiting to ZenColors.CinnabarRed
        JournalStatus.SCRIPTURE -> strings.statusScripture to ZenColors.InkSoft
        JournalStatus.SLIP_INTERPRETED -> strings.statusSlip(entry.siamsi?.stick?.level?.let(common::level), true) to ZenColors.BambooDeep
        JournalStatus.SLIP_WAITING -> strings.statusSlip(entry.siamsi?.stick?.level?.let(common::level), false) to ZenColors.CinnabarRed
    }
}

private fun actionLabel(action: JournalAction, strings: JournalStrings) = when (action) {
    is JournalAction.AskAgain -> strings.actionAskAgain
    is JournalAction.HearHermit -> strings.actionHearHermit
    is JournalAction.DrawAgain -> strings.actionDrawAgain
    is JournalAction.Interpret -> strings.actionInterpret
}

/** The small cinnabar pill at the end of a row: "ถามอีกครั้ง ›". */
@Composable
private fun ActionPill(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(ZenColors.CinnabarRed.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = ZenColors.CinnabarRed, maxLines = 1)
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = ZenColors.CinnabarRed, modifier = Modifier.size(16.dp))
    }
}

/** The art tile at the start of a row: the cast's hexagram in cinnabar, or a fortune stick. */
@Composable
private fun RowArt(entry: JournalEntry) {
    val primary = entry.primary
    Box(
        Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (primary != null) ZenColors.CinnabarRed.copy(alpha = 0.1f) else ZenColors.BambooGreen.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        if (primary != null) {
            HexagramFigure(
                pattern = primary.pattern,
                lines = entry.reading.lines,
                lineWidth = 22.dp,
                lineHeight = 3.dp,
                gap = 2.5.dp,
                color = ZenColors.CinnabarRed,
            )
        } else {
            Box(Modifier.graphicsLayer { scaleX = 0.82f; scaleY = 0.82f }) { SiamSiStickIcon() }
        }
    }
}

/** A tab, topic or search with nothing in it: the sage, a line on why, and a way to start one. */
@Composable
private fun EmptyJournalPage(art: String, title: String, body: String?, action: String?, onAction: () -> Unit) {
    val sage by produceState(cachedIllustration(art), art) {
        value = cachedIllustration(art) ?: loadIllustration(art) ?: loadIllustration(ArtPaths.HERO)
    }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp)
            .padding(top = 40.dp, bottom = tabContentBottomPadding(LocalTabBarHeight.current)),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        sage?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Fit, filterQuality = FilterQuality.High, modifier = Modifier.size(148.dp))
            Spacer(Modifier.height(10.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            ActionPill(action, onClick = onAction)
        }
    }
}

@Composable
private fun EmptyJournal(onStartCasting: () -> Unit) {
    val strings = LocalStrings.current.journal
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Illustration(ArtPaths.SAGE_WRITING, contentDescription = null, modifier = Modifier.size(180.dp)) {
            CinnabarSeal(text = "命錄", size = 64.dp)
        }
        Spacer(Modifier.height(16.dp))
        Text(strings.emptyTitle, style = MaterialTheme.typography.headlineSmall, color = ZenColors.InkBlack)
        Spacer(Modifier.height(8.dp))
        Text(
            strings.emptyBody,
            style = MaterialTheme.typography.bodyMedium,
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        ZenPrimaryButton(strings.emptyAction, onClick = onStartCasting)
    }
}

@Composable
fun JournalEntryScreen(
    viewModel: JournalEntryViewModel,
    onBack: () -> Unit,
    onOpenHexagram: (Int) -> Unit,
    onAskHermit: (Reading) -> Unit,
    onInterpretSiamSi: (SiamSiRoute) -> Unit,
) {
    val entry by viewModel.entry.collectAsStateWithLifecycle()
    val strings = LocalStrings.current
    val journal = strings.journal
    var confirmDelete by remember { mutableStateOf(false) }
    PaperBackground(showMountains = false) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            WarmTopBar(journal.title, onBack = onBack, modifier = Modifier.padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp)) {
                IconButton(onClick = { confirmDelete = true }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = journal.deleteDescription, tint = ZenColors.InkSoft)
                }
            }
            val e = entry ?: return@Column
            val slip = e.siamsi
            if (slip != null) {
                SiamSiJournalDetail(e.reading, slip, viewModel::setOutcome, viewModel::logEvent, onInterpretSiamSi)
                return@Column
            }
            val primary = e.primary ?: return@Column
            Column(
                Modifier
                    .fillMaxSize()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                CastSummary(
                    question = e.reading.question,
                    lines = e.reading.lines,
                    primary = primary,
                    relating = e.relating,
                    createdAtMillis = e.reading.createdAtMillis,
                    onHexagramClick = onOpenHexagram,
                )
                Spacer(Modifier.height(24.dp))
                OracleSheet(
                    text = e.reading.interpretation,
                    isComplete = true,
                    animate = false,
                    source = e.reading.source,
                )
                AiContentLabel(source = e.reading.source, onReport = null)
                if (e.reading.source == InterpretationSource.SCRIPTURE && e.reading.serverId != null) {
                    Spacer(Modifier.height(16.dp))
                    AskHermitCard(onClick = { onAskHermit(e.reading) })
                }
                if (e.reading.followUps.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(strings.divination.followUpTitle, color = ZenColors.CinnabarRed)
                    Spacer(Modifier.height(10.dp))
                    e.reading.followUps.forEach { turn ->
                        Text("“${turn.question}”", style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                        Spacer(Modifier.height(6.dp))
                        Text(turn.answer, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
                        Spacer(Modifier.height(14.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
                OutcomeSection(e.reading.outcome, e.reading.outcomeNote, viewModel::setOutcome)
                Spacer(Modifier.height(24.dp))
                ScriptureSection(primary, e.relating, e.reading.changingPositions)
                Spacer(Modifier.height(40.dp))
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(journal.deleteTitle) },
            text = { Text(journal.deleteBody) },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onBack)
                }) { Text(journal.delete, color = ZenColors.CinnabarRed) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(strings.common.cancel) } },
            containerColor = ZenColors.PaperCream,
        )
    }
}

/** A Siam Si entry: the slip read-only with its saved interpretation, or just its number when the set is gone. */
@Composable
private fun SiamSiJournalDetail(
    reading: Reading,
    slip: SiamSiJournal,
    onOutcome: (Outcome?, String?) -> Unit,
    log: (String, Map<String, String>) -> Unit,
    onInterpret: (SiamSiRoute) -> Unit,
) {
    var sharing by remember { mutableStateOf(false) }
    val strings = LocalStrings.current
    val journal = strings.journal
    val lang = LocalAppLanguage.current
    val interpretRoute = siamsiInterpretRoute(reading)
    val set = slip.set
    val stick = slip.stick
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        Text(
            "${formatShortDate(reading.createdAtMillis, lang)} · ${formatTime(reading.createdAtMillis, lang)}",
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkFaint,
        )
        Spacer(Modifier.height(12.dp))
        if (set != null && stick != null) {
            SiamSiSlipContent(
                set = set,
                stick = stick,
                question = reading.question,
                category = reading.category,
                interpret = InterpretUi(text = reading.interpretation),
                status = AccountStatus.UNKNOWN_FREE,
                onInterpret = interpretRoute?.let { route -> { onInterpret(route) } },
                onSendFollowUp = null,
                onOpenPaywall = {},
                animateInterpretation = false,
                onShare = { sharing = true },
                showQuestion = true,
            )
            if (reading.interpretation.isBlank()) {
                Spacer(Modifier.height(16.dp))
                ZenSecondaryButton(journal.shareSlip, onClick = { sharing = true }, modifier = Modifier.fillMaxWidth())
            }
            if (sharing) {
                SiamSiShareSheet(siamsiShareContent(set, stick, strings.share, strings.common), log = log, onDismiss = { sharing = false })
            }
        } else {
            Text(slip.label, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack)
            Text(journal.setMissing, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkFaint)
            if (reading.interpretation.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                OracleSheet(text = reading.interpretation, isComplete = true, animate = false, source = reading.source)
            }
        }
        if (reading.followUps.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            SectionLabel(strings.divination.followUpTitle, color = ZenColors.CinnabarRed)
            Spacer(Modifier.height(10.dp))
            reading.followUps.forEach { turn ->
                Text("“${turn.question}”", style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
                Spacer(Modifier.height(6.dp))
                Text(turn.answer, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
                Spacer(Modifier.height(14.dp))
            }
        }
        Spacer(Modifier.height(24.dp))
        OutcomeSection(reading.outcome, reading.outcomeNote, onOutcome)
        Spacer(Modifier.height(40.dp))
    }
}

/**
 * A small Siam Si stick in place of the hexagram figure on a journal row: the 3D render
 * ([ArtPaths.SIAMSI_STICK], drawn lying flat, red tip right) turned upright, or a bamboo stick drawn here until it ships.
 */
@Composable
private fun SiamSiStickIcon() {
    val render by produceState(cachedIllustration(ArtPaths.SIAMSI_STICK)) {
        if (value == null) value = loadIllustration(ArtPaths.SIAMSI_STICK)
    }
    Box(
        Modifier.size(width = 34.dp, height = 40.dp),
        contentAlignment = Alignment.Center,
    ) {
        render?.let { stick ->
            Image(
                stick,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                // Laid along 42 dp, then turned so the red tip points up, leaning right like a drawn stick.
                modifier = Modifier.requiredSize(width = 42.dp, height = 10.dp).graphicsLayer { rotationZ = -76f },
            )
            return@Box
        }
        Canvas(
            Modifier
                .size(width = 9.dp, height = 40.dp)
                .graphicsLayer { rotationZ = 14f },
        ) {
            val p = ZenColors.current
            val w = 7.dp.toPx()
            val h = 38.dp.toPx()
            val left = (size.width - w) / 2
            val top = (size.height - h) / 2
            val round = CornerRadius(w / 2)
            val drop = 1.5.dp.toPx()
            drawRoundRect(p.stickDeep.copy(alpha = 0.3f), Offset(left + drop, top + drop), Size(w, h), round)
            drawRoundRect(
                Brush.horizontalGradient(listOf(p.stickDeep, p.stickLight, p.stickDeep), startX = left, endX = left + w),
                Offset(left, top),
                Size(w, h),
                round,
            )
            val band = 1.dp.toPx()
            listOf(0.30f, 0.62f).forEach { at ->
                drawRect(p.bambooGreen.copy(alpha = 0.6f), Offset(left, top + h * at), Size(w, band))
            }
            drawRoundRect(
                Color.White.copy(alpha = 0.4f),
                Offset(left + w * 0.28f, top + w * 0.5f),
                Size(1.dp.toPx(), h - w),
                CornerRadius(0.5.dp.toPx()),
            )
        }
    }
}

private fun outcomeLabel(outcome: Outcome, strings: JournalStrings) = when (outcome) {
    Outcome.YES -> strings.outcomeYes
    Outcome.PARTLY -> strings.outcomePartly
    Outcome.NO -> strings.outcomeNo
}

/** "Did it come true?" with a private note — the heart of the Destiny Journal. */
@Composable
private fun OutcomeSection(outcome: Outcome?, note: String?, onChange: (Outcome?, String?) -> Unit) {
    var draft by rememberSaveable(note) { mutableStateOf(note.orEmpty()) }
    val strings = LocalStrings.current.journal
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(strings.outcomeQuestion)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Outcome.entries.forEach { o ->
                val selected = o == outcome
                Text(
                    outcomeLabel(o, strings),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) ZenColors.PaperCream else ZenColors.BambooDeep,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) ZenColors.BambooDeep else ZenColors.PaperCream)
                        .border(1.dp, ZenColors.BambooGreen.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .clickable { onChange(if (selected) null else o, draft) }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = draft,
            onValueChange = { if (it.length <= 2000) draft = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(strings.notePlaceholder, color = ZenColors.InkFaint) },
            textStyle = MaterialTheme.typography.bodyMedium,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZenColors.current.outline,
                unfocusedBorderColor = ZenColors.current.outlineVariant,
                focusedContainerColor = ZenColors.Card,
                unfocusedContainerColor = ZenColors.Card,
            ),
        )
        if (draft != note.orEmpty()) {
            TextButton(onClick = { onChange(outcome, draft) }) { Text(strings.save, color = ZenColors.CinnabarRed) }
        }
    }
}

/** A cast the server knows but the hermit never finished (left mid-reading, out of quota, or a failure). */
@Composable
private fun AskHermitCard(onClick: () -> Unit) {
    val strings = LocalStrings.current.journal
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ZenColors.CinnabarRed.copy(alpha = 0.07f))
            .padding(16.dp),
    ) {
        Text(
            strings.askHermitBody,
            style = MaterialTheme.typography.bodySmall,
            color = ZenColors.InkBlack,
        )
        Spacer(Modifier.height(12.dp))
        ZenPrimaryButton(strings.askHermitAction, onClick = onClick, modifier = Modifier.fillMaxWidth())
    }
}
