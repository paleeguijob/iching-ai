package com.iching.ai.feature.journal

import androidx.compose.material3.minimumInteractiveComponentSize
import com.iching.ai.domain.wish.WishBadge
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.wishBadge
import com.iching.ai.domain.wish.wishReadExpired
import com.iching.ai.domain.wish.wishTasks
import com.iching.ai.ui.components.rememberArt
import kotlin.time.Clock
import com.iching.ai.domain.siamsi.PuaResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.navigation.selectionIsGone
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.cachedIllustration
import com.iching.ai.ui.components.loadIllustration
import com.iching.ai.ui.components.shownInDetail
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.layout.BookPage
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.SideEdge
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.CommonStrings
import com.iching.ai.ui.strings.JournalStrings
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.displayName
import com.iching.ai.ui.strings.formatShortDate
import com.iching.ai.ui.strings.formatTime
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.theme.tabContentBottomPadding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.roundToInt
import com.iching.ai.ui.strings.Strings
import kotlin.math.abs
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Every reading asked so far. On two pages [detail] stands beside them: the reading chosen ([selectedId]), or the
 * first one of the open tab until the seeker chooses, which [detail] is given. [onSelectionGone] runs when a
 * search, topic or tab leaves the chosen one out.
 */
@Composable
fun JournalScreen(
    viewModel: JournalViewModel,
    onOpenEntry: (Long) -> Unit,
    onAction: (JournalAction) -> Unit,
    onStartIching: () -> Unit,
    onStartSiamsi: () -> Unit,
    onStartCasting: () -> Unit,
    onOpenPaywall: () -> Unit,
    selectedId: Long? = null,
    onSelectionGone: () -> Unit = {},
    detail: @Composable (firstVisible: Long) -> Unit = {},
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
                    selectedId = selectedId,
                    onSelectionGone = onSelectionGone,
                    detail = detail,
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
    selectedId: Long?,
    onSelectionGone: () -> Unit,
    detail: @Composable (firstVisible: Long) -> Unit,
) {
    val strings = LocalStrings.current.journal
    val lang = LocalAppLanguage.current
    // The wish and moon-block tabs appear once they have something to show, so a switched-off rite leaves no trace here.
    val pages = JournalFilter.entries.filter {
        when (it) {
            JournalFilter.WISH -> state.hasWishes
            JournalFilter.PUA -> state.hasPua
            else -> true
        }
    }
    val pager = rememberPagerState { pages.size }
    var searching by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    val book = LocalLayoutMode.current == LayoutMode.BOOK
    val openTab = pages[pager.settledPage]
    val openMonths = remember(state.entries, openTab, lang) { journalMonths(state.entries, openTab, lang) }
    val openIds = openMonths.flatMap { month -> month.entries.map { it.reading.id } }
    val shownId = (selectedId ?: openIds.firstOrNull()).takeIf { book }
    if (book) {
        val gone = selectionIsGone(selectedId, openIds)
        LaunchedEffect(gone) { if (gone) onSelectionGone() }
    }
    Box(Modifier.fillMaxSize().then(if (book) Modifier.background(warmColors().field) else Modifier)) {
        BookPage(SideEdge.LEFT.takeIf { book }) {
            Column(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .intoStrip()
                        .background(warmColors().field)
                        .outOfStrip()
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
                                Icon(AppIcons.Close, contentDescription = strings.closeSearch, tint = ZenColors.InkBlack)
                            }
                        } else {
                            Column(Modifier.weight(1f)) {
                                Text(strings.title, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack)
                                Text(strings.subtitle(state.journalDays, state.shownCount), style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
                            }
                            IconButton(onClick = { searching = true }) {
                                Icon(AppIcons.Search, contentDescription = strings.searchDescription, tint = ZenColors.InkBlack)
                            }
                        }
                    }
                    UnderlineTabs(
                        labels = pages.map { filterLabel(it, LocalStrings.current) },
                        pager = pager,
                    )
                }
                if (state.categories.isNotEmpty()) {
                    TopicChips(state.categories, category, onCategory)
                }
                HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f).intoStrip().background(ZenColors.Card).outOfStrip(), beyondViewportPageCount = 1) { index ->
                    val filter = pages[index]
                    val months = remember(state.entries, filter, lang) { journalMonths(state.entries, filter, lang) }
                    if (months.isEmpty()) {
                        val empty = emptyPage(filter, query, category)
                        EmptyJournalPage(empty, artOnly = book, onAction = if (filter == JournalFilter.SIAMSI) onStartSiamsi else onStartIching)
                    } else {
                        JournalList(months, state.hiddenCount, shownId, onOpenEntry, onAction, onOpenPaywall)
                    }
                }
            }
        }
        if (book) {
            BookPage(SideEdge.RIGHT) {
                if (shownId != null) {
                    detail(shownId)
                } else {
                    Column(
                        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        EmptyPageText(emptyPage(openTab, query, category), if (openTab == JournalFilter.SIAMSI) onStartSiamsi else onStartIching)
                    }
                }
            }
        }
    }
}

/** What an empty tab, topic or search says: the sage's picture, a line on why, and a way to start one. */
private class EmptyPage(val art: String, val title: String, val body: String?, val action: String?)

@Composable
private fun emptyPage(filter: JournalFilter, query: String, category: QuestionCategory?): EmptyPage {
    val strings = LocalStrings.current.journal
    val common = LocalStrings.current.common
    if (query.isNotBlank()) return EmptyPage(ArtPaths.SAGE_SEARCHING, strings.searchEmpty(query.trim()), body = null, action = null)
    val siamsi = filter == JournalFilter.SIAMSI
    return EmptyPage(
        art = ArtPaths.SAGE_WRITING,
        title = strings.emptyFilteredTitle(filter.takeIf { it != JournalFilter.ALL }?.let { filterLabel(it, LocalStrings.current) }, category?.let(common::category)),
        body = strings.emptyFilteredBody(siamsi),
        action = strings.emptyFilteredAction(siamsi),
    )
}

private fun filterLabel(filter: JournalFilter, strings: Strings) = when (filter) {
    JournalFilter.ALL -> strings.journal.filterAll
    JournalFilter.ICHING -> strings.journal.filterIching
    JournalFilter.SIAMSI -> strings.journal.filterSiamsi
    JournalFilter.WISH -> strings.wish.filterWish
    JournalFilter.PUA -> strings.pua.filterPua
}

/** No tab is narrower than this, at the normal text size, so five of them slide rather than squeeze. */
private val MIN_TAB_WIDTH = 76.dp

/**
 * Equal tabs over a cinnabar underline that follows the pager as it is swiped, not only when it lands. They share the
 * width while there is room; past that the row slides, keeping the open tab in view.
 */
@Composable
private fun UnderlineTabs(labels: List<String>, pager: PagerState) {
    val scope = rememberCoroutineScope()
    val inactiveColor = ZenColors.InkSoft
    val activeColor = ZenColors.CinnabarRed
    val labelStyle = MaterialTheme.typography.titleSmall
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        val tab = maxOf(maxWidth / labels.size, MIN_TAB_WIDTH * LocalDensity.current.fontScale)
        val tabPx = with(LocalDensity.current) { tab.toPx() }
        val roomPx = constraints.maxWidth
        LaunchedEffect(pager.currentPage, tabPx, roomPx) {
            scroll.animateScrollTo((tabPx * (pager.currentPage + 0.5f) - roomPx / 2f).roundToInt().coerceAtLeast(0))
        }
        Row(
            Modifier
                .horizontalScroll(scroll)
                .drawBehind {
                    val position = pager.currentPage + pager.currentPageOffsetFraction
                    val barHeight = 3.dp.toPx()
                    val corner = 2.dp.toPx()
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(position * tabPx + tabPx * 0.22f, size.height - barHeight),
                        size = Size(tabPx * 0.56f, barHeight),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                },
        ) {
            labels.forEachIndexed { index, label ->
                Box(
                    Modifier
                        .width(tab)
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(selected = pager.currentPage == index, role = Role.Tab) {
                            scope.launch { pager.animateScrollToPage(index) }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        style = labelStyle,
                        maxLines = 1,
                        color = {
                            val position = pager.currentPage + pager.currentPageOffsetFraction
                            val nearness = (1f - abs(position - index)).coerceIn(0f, 1f)
                            lerp(inactiveColor, activeColor, nearness)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicChips(categories: List<QuestionCategory>, selected: QuestionCategory?, onSelect: (QuestionCategory?) -> Unit) {
    val strings = LocalStrings.current
    val edge = ZenColors.current.outlineVariant
    Row(
        Modifier
            .fillMaxWidth()
            .intoStrip()
            .background(ZenColors.Card)
            .drawBehind { drawLine(edge, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .outOfStrip()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = ZenSpacing.screen, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TopicChip(strings.journal.categoryAll, selected == null) { onSelect(null) }
        categories.forEach { c -> TopicChip(strings.common.category(c), selected == c) { onSelect(c) } }
    }
}

@Composable
private fun TopicChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(percent = 50)
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) ZenColors.Card else ZenColors.InkBlack,
        modifier = Modifier
            .clip(shape)
            .then(if (selected) Modifier.background(ZenColors.CinnabarRed) else Modifier.border(1.dp, ZenColors.current.outline.copy(alpha = 0.6f), shape))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}

@Composable
private fun JournalSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier) {
    val strings = LocalStrings.current.journal
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    // The field owns its text; every edit is passed up so the list filters as the person types.
    val state = rememberTextFieldState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(1).collect { latestOnQueryChange(it) }
    }
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ZenColors.InkBlack),
        cursorBrush = SolidColor(ZenColors.CinnabarRed),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.focusRequester(focus),
        decorator = { field ->
            Row(
                Modifier
                    .clip(RoundedCornerShape(percent = 50))
                    .background(ZenColors.Card)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(AppIcons.Search, contentDescription = null, tint = ZenColors.InkSoft, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (state.text.isEmpty()) {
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
    shownId: Long?,
    onOpenEntry: (Long) -> Unit,
    onAction: (JournalAction) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val allStrings = LocalStrings.current
    val strings = allStrings.journal
    val common = allStrings.common
    val lang = LocalAppLanguage.current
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
                JournalRow(
                    entry = entry,
                    strings = strings,
                    common = common,
                    lang = lang,
                    selected = entry.reading.id == shownId,
                    onClick = { onOpenEntry(entry.reading.id) },
                    onAction = onAction,
                )
                Box(Modifier.padding(start = ZenSpacing.screen + 56.dp).fillMaxWidth().height(1.dp).background(divider))
            }
        }
        if (hiddenCount > 0) {
            item(key = "locked", contentType = "locked") {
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
private fun JournalRow(
    entry: JournalEntry,
    strings: JournalStrings,
    common: CommonStrings,
    lang: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit,
    onAction: (JournalAction) -> Unit,
) {
    val reading = entry.reading
    val slip = entry.siamsi
    Row(
        Modifier
            .fillMaxWidth()
            .shownInDetail(selected)
            .clickable(onClick = onClick)
            .padding(horizontal = ZenSpacing.screen, vertical = 14.dp),
    ) {
        RowArt(entry)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // The tab and the art tile already say I Ching or Siam Si, so the line holds only when.
                Text(
                    "${formatShortDate(reading.createdAtMillis, lang)} · ${formatTime(reading.createdAtMillis, lang).substringBefore(" ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ZenColors.InkSoft,
                    modifier = Modifier.weight(1f),
                )
                reading.category?.takeIf { it.pickable }?.let {
                    Text(common.category(it), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
                }
            }
            val toss = entry.pua
            val wish = entry.wish
            val drawn = if (wish != null) {
                "${LocalStrings.current.wish.category(wish.category)} · ${entry.primary?.displayName(lang).orEmpty()}"
            } else if (toss != null) {
                // Named by its question; the answer is on the status line.
                LocalStrings.current.pua.silentPrayer
            } else if (slip != null) {
                strings.slipTitle(slip.set?.name ?: slip.pick.setId, slip.pick.number)
            } else {
                buildString {
                    entry.primary?.let { append(it.displayName(lang)) }
                    entry.relating?.let { append(" → ${it.displayName(lang)}") }
                }
            }
            // A silent prayer has no words of its own, so what was drawn names the row; a silent wish is named as one.
            val silent = reading.question.isBlank() && wish == null
            Text(
                when {
                    wish != null -> wishRowTitle(entry, LocalStrings.current.wish)
                    silent -> drawn
                    else -> reading.question
                },
                style = MaterialTheme.typography.titleSmall,
                color = ZenColors.InkBlack,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            // A silent prayer's title is already what was drawn; saying "prayed in silence" on every such row is noise.
            if (!silent && toss == null) {
                Text(drawn, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            // The status and the pill share the last line, as the price and "order again" do in a receipt list.
            Row(verticalAlignment = Alignment.CenterVertically) {
                val (status, color) = statusLine(entry, strings, common)
                Box(Modifier.size(6.dp).clip(CircleShape).background(color))
                Spacer(Modifier.width(7.dp))
                Text(
                    status + (reading.outcome?.let { " · ✓ ${outcomeLabel(it, strings)}" } ?: ""),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = color,
                    modifier = Modifier.weight(1f),
                )
                journalAction(entry)?.let { action ->
                    Spacer(Modifier.width(8.dp))
                    ActionPill(actionLabel(action, strings), onClick = { onAction(action) })
                }
            }
            if (wish?.status == WishStatus.READ) {
                val tasks = remember(reading) { wishTasks(reading) }
                if (tasks != null && tasks.count > 0) WishBar(tasks.count / tasks.actions.size.toFloat(), Modifier.padding(top = 6.dp).width(96.dp))
            }
        }
    }
}

@Composable
private fun statusLine(entry: JournalEntry, strings: JournalStrings, common: CommonStrings): Pair<String, Color> {
    if (entry.reading.yearOf != null) return strings.yearReading to ZenColors.CinnabarRed
    entry.wish?.let { wish ->
        val now = Clock.System.now().toEpochMilliseconds()
        val color = when (wishBadge(wish, now)) {
            WishBadge.WAITING -> ZenColors.BambooDeep
            // Past the seven days there is nothing left to do, so the row stops calling for attention.
            WishBadge.UNPAID -> if (wishReadExpired(entry.reading.createdAtMillis, now)) ZenColors.InkSoft else ZenColors.CinnabarRed
            WishBadge.ASK -> ZenColors.CinnabarRed
            WishBadge.THANKED, WishBadge.WITHDRAWN -> ZenColors.InkSoft
        }
        return wishStatusLabel(entry, now, LocalStrings.current.wish) to color
    }
    return when (journalStatus(entry)) {
        JournalStatus.GUIDED -> strings.statusGuided to ZenColors.BambooDeep
        JournalStatus.HERMIT_WAITING -> strings.statusHermitWaiting to ZenColors.CinnabarRed
        JournalStatus.SCRIPTURE -> strings.statusScripture to ZenColors.InkSoft
        JournalStatus.SLIP_INTERPRETED -> strings.statusSlip(entry.siamsi?.stick?.level?.let(common::level), true) to ZenColors.BambooDeep
        JournalStatus.SLIP_WAITING -> strings.statusSlip(entry.siamsi?.stick?.level?.let(common::level), false) to ZenColors.CinnabarRed
        JournalStatus.WISH -> "" to ZenColors.InkSoft
        JournalStatus.PUA -> entry.pua?.let { LocalStrings.current.pua.rowTitle(it) }.orEmpty() to
            if (entry.pua?.confirmed == true) ZenColors.BambooDeep else ZenColors.InkSoft
    }
}

@Composable
private fun actionLabel(action: JournalAction, strings: JournalStrings) = when (action) {
    is JournalAction.AskAgain -> strings.actionAskAgain
    is JournalAction.HearHermit -> strings.actionHearHermit
    is JournalAction.DrawAgain -> strings.actionDrawAgain
    is JournalAction.Interpret -> strings.actionInterpret
    is JournalAction.TossAgain -> LocalStrings.current.pua.journalAction
    is JournalAction.HearSage -> LocalStrings.current.wish.actionHearSage
    is JournalAction.AnswerWish -> LocalStrings.current.wish.actionAnswer
    is JournalAction.GiveThanks -> LocalStrings.current.wish.giveThanks
}

/** The small cinnabar pill at the end of a row: "ถามอีกครั้ง ›". */
@Composable
private fun ActionPill(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(percent = 50))
            .background(ZenColors.CinnabarRed.copy(alpha = 0.1f))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = ZenColors.CinnabarRed, maxLines = 1)
        Icon(AppIcons.KeyboardArrowRight, contentDescription = null, tint = ZenColors.CinnabarRed, modifier = Modifier.size(16.dp))
    }
}

/** The art tile at the start of a row: the cast's hexagram in the 3D pieces, or a fortune stick. */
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
        val wish = entry.wish
        if (wish != null) {
            val thanked = wish.status == WishStatus.THANKED
            rememberArt(if (thanked) ArtPaths.WISH_SLIP_FULFILLED else ArtPaths.WISH_SLIP)?.let {
                Image(it, contentDescription = null, modifier = Modifier.size(40.dp))
            }
        } else if (primary != null) {
            HexagramFigure(
                pattern = primary.pattern,
                lines = entry.reading.lines,
                lineWidth = 24.dp,
                lineHeight = 3.5.dp,
                gap = 2.dp,
            )
        } else if (entry.pua != null) {
            CinnabarSeal(text = "筊", size = 28.dp, tilt = -6f)
        } else {
            Box(Modifier.graphicsLayer { scaleX = 0.82f; scaleY = 0.82f }) { SiamSiStickIcon() }
        }
    }
}

/** An empty tab of the pager. On two pages its words stand on the facing page and only the picture is here. */
@Composable
private fun EmptyJournalPage(empty: EmptyPage, artOnly: Boolean, onAction: () -> Unit) {
    val art = empty.art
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
        if (!artOnly) EmptyPageText(empty, onAction)
    }
}

@Composable
private fun ColumnScope.EmptyPageText(empty: EmptyPage, onAction: () -> Unit) {
    Text(empty.title, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
    if (empty.body != null) {
        Spacer(Modifier.height(6.dp))
        Text(empty.body, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
    }
    if (empty.action != null) {
        Spacer(Modifier.height(16.dp))
        ActionPill(empty.action, onClick = onAction)
    }
}

/** Nothing asked yet. On two pages the sage sits on the left and the invitation on the right. */
@Composable
private fun EmptyJournal(onStartCasting: () -> Unit) {
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(
            left = { EmptyJournalColumn { EmptyJournalArt() } },
            right = { EmptyJournalColumn { EmptyJournalText(onStartCasting) } },
        )
        return
    }
    EmptyJournalColumn {
        EmptyJournalArt()
        Spacer(Modifier.height(16.dp))
        EmptyJournalText(onStartCasting)
    }
}

@Composable
private fun EmptyJournalColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
private fun EmptyJournalArt() {
    Illustration(ArtPaths.SAGE_WRITING, contentDescription = null, modifier = Modifier.size(180.dp)) {
        CinnabarSeal(text = "命錄", size = 64.dp)
    }
}

@Composable
private fun EmptyJournalText(onStartCasting: () -> Unit) {
    val strings = LocalStrings.current.journal
    Text(strings.emptyTitle, style = MaterialTheme.typography.headlineSmall, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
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
