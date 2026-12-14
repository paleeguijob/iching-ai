package com.iching.ai.feature.library

import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.Trigram
import com.iching.ai.navigation.selectionIsGone
import com.iching.ai.oracle.ScriptureBlock
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.InkDivider
import com.iching.ai.ui.components.LineGlyph
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.TermLabel
import com.iching.ai.ui.components.WarmTabHeader
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenCardDivider
import com.iching.ai.ui.components.ZenCardRow
import com.iching.ai.ui.components.ZenChip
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
import com.iching.ai.ui.layout.stripPadding
import com.iching.ai.ui.strings.CommonStrings
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.displayName
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.theme.tabContentBottomPadding
import kotlinx.coroutines.flow.drop

/**
 * The sixty-four hexagrams, to search and filter. On two pages [detail] stands beside them: the hexagram chosen
 * ([selectedId]), or the first one listed until the seeker chooses, which [detail] is given. [onSelectionGone] runs
 * when a search or filter leaves the chosen one out.
 */
@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onOpenHexagram: (Int) -> Unit,
    selectedId: Int? = null,
    onSelectionGone: () -> Unit = {},
    detail: @Composable (firstVisible: Int) -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val visible = state.visible
    val strings = LocalStrings.current
    val library = strings.library
    val common = strings.common
    val lang = LocalAppLanguage.current
    val bottom = tabContentBottomPadding(LocalTabBarHeight.current)
    val searchState = rememberTextFieldState(state.query)
    LaunchedEffect(searchState) {
        snapshotFlow { searchState.text.toString() }.drop(1).collect(viewModel::onQueryChange)
    }
    val book = LocalLayoutMode.current == LayoutMode.BOOK
    val shownId = (selectedId ?: visible.firstOrNull()?.id).takeIf { book }
    if (book) {
        val gone = selectionIsGone(selectedId?.toLong(), visible.map { it.id.toLong() }.takeUnless { state.isLoading })
        LaunchedEffect(gone) { if (gone) onSelectionGone() }
    }
    val noResults = if (state.query.isBlank()) library.noResults else library.noResultsFor(state.query)
    val warm = warmColors()
    Box(Modifier.fillMaxSize().intoStrip().background(if (book) warm.field else warm.sheet).outOfStrip()) {
        BookPage(SideEdge.LEFT.takeIf { book }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().intoStrip().imePadding(),
                contentPadding = stripPadding(horizontal = ZenSpacing.screen, bottom = bottom),
            ) {
                item(contentType = "header") {
                    Column {
                        WarmTabHeader(library.title, library.subtitle, onField = book)
                        TextField(
                            state = searchState,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                            lineLimits = TextFieldLineLimits.SingleLine,
                            leadingIcon = { Icon(AppIcons.Search, null, tint = ZenColors.InkFaint) },
                            trailingIcon = {
                                if (searchState.text.isNotEmpty()) {
                                    IconButton(onClick = { searchState.clearText() }) {
                                        Icon(AppIcons.Close, library.clear, tint = ZenColors.InkFaint)
                                    }
                                }
                            },
                            placeholder = { Text(library.searchPlaceholder, color = ZenColors.InkFaint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            shape = RoundedCornerShape(12.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = ZenColors.Card,
                                unfocusedContainerColor = ZenColors.Card,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                focusedTextColor = ZenColors.InkBlack,
                                unfocusedTextColor = ZenColors.InkBlack,
                                cursorColor = ZenColors.CinnabarRed,
                            ),
                        )
                        Spacer(Modifier.height(ZenSpacing.md))
                    }
                }
                item(contentType = "filter") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm),
                    ) {
                        ZenChip(library.filterAll, state.trigram == null, onClick = { viewModel.onTrigramChange(null) })
                        Trigram.entries.forEach { t ->
                            ZenChip("${t.symbol} ${common.trigramNature(t)}", state.trigram == t, onClick = { viewModel.onTrigramChange(t) })
                        }
                    }
                    Spacer(Modifier.height(ZenSpacing.md))
                }
                itemsIndexed(visible, key = { _, h -> h.id }, contentType = { _, _ -> "hexagram" }) { index, hexagram ->
                    HexagramRow(
                        hexagram = hexagram,
                        lang = lang,
                        common = common,
                        first = index == 0,
                        last = index == visible.lastIndex,
                        selected = hexagram.id == shownId,
                        onClick = { onOpenHexagram(hexagram.id) },
                    )
                }
                if (!state.isLoading && visible.isEmpty()) {
                    item(contentType = "empty") {
                        if (book) {
                            Illustration(ArtPaths.SAGE_SEARCHING, contentDescription = null, modifier = Modifier.fillMaxWidth().height(180.dp)) {}
                        } else {
                            Text(
                                noResults,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZenColors.InkSoft,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                            )
                        }
                    }
                }
            }
        }
        if (book) BookPage(SideEdge.RIGHT) {
            if (shownId != null) {
                detail(shownId)
            } else if (!state.isLoading) {
                Text(
                    noResults,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZenColors.InkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxSize().imePadding().wrapContentHeight().padding(32.dp),
                )
            }
        }
    }
}

/** One row of the list; consecutive rows read as a single card (rounded only at the ends). */
@Composable
private fun HexagramRow(
    hexagram: Hexagram,
    lang: AppLanguage,
    common: CommonStrings,
    first: Boolean,
    last: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
) {
    ZenCardRow(first, last) {
        Row(
            Modifier.fillMaxWidth().shownInDetail(selected).clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                common.number(hexagram.id),
                style = MaterialTheme.typography.labelMedium,
                color = ZenColors.CinnabarRed,
                modifier = Modifier.width(24.dp),
            )
            HexagramFigure(hexagram.pattern, lineWidth = 30.dp, lineHeight = 4.dp, gap = 3.dp)
            Spacer(Modifier.width(ZenSpacing.md))
            Column(Modifier.weight(1f)) {
                Text(hexagram.displayName(lang), style = MaterialTheme.typography.titleSmall, color = ZenColors.InkBlack)
                val meaning = hexagram.meaning(lang)
                if (meaning.isNotEmpty()) {
                    Text(
                        meaning,
                        style = MaterialTheme.typography.bodySmall,
                        color = ZenColors.InkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * One hexagram in full. With [onBack] it is a page of its own: a column on a phone, the figure and its names
 * facing the text on two pages. Without, it stands beside the library's list, on that page's ground.
 */
@Composable
fun HexagramDetailScreen(viewModel: HexagramDetailViewModel, onBack: (() -> Unit)?) {
    val hexagram by viewModel.hexagram.collectAsStateWithLifecycle()
    val h = hexagram
    val scroll = rememberScrollState()
    if (onBack == null) {
        if (h != null) {
            HexagramColumn(scroll, Modifier.statusBarsPadding()) {
                Spacer(Modifier.height(ZenSpacing.screen))
                HexagramHead(h)
                Spacer(Modifier.height(ZenSpacing.lg))
                HexagramText(h)
            }
        }
        return
    }
    val title = h?.let { "${it.nameCn} · ${it.shortName(LocalAppLanguage.current)}" }.orEmpty()
    val topBar: @Composable () -> Unit = {
        WarmTopBar(title, onBack = onBack, modifier = Modifier.statusBarsPadding().padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp))
    }
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(
            left = {
                Column(Modifier.fillMaxSize()) {
                    topBar()
                    if (h != null) HexagramColumn(rememberScrollState()) { HexagramHead(h) }
                }
            },
            right = {
                if (h != null) {
                    HexagramColumn(scroll, Modifier.statusBarsPadding()) {
                        Spacer(Modifier.height(ZenSpacing.screen))
                        HexagramText(h)
                    }
                }
            },
        )
        return
    }
    PaperBackground(showMountains = false) {
        Column(Modifier.fillMaxSize()) {
            topBar()
            if (h == null) return@Column
            HexagramColumn(scroll) {
                HexagramHead(h)
                Spacer(Modifier.height(ZenSpacing.lg))
                HexagramText(h)
            }
        }
    }
}

@Composable
private fun HexagramColumn(scroll: ScrollState, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .navigationBarsPadding()
            .padding(horizontal = ZenSpacing.screen),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        content()
        Spacer(Modifier.height(48.dp))
    }
}

/** The figure, its names and the two trigrams it is made of. */
@Composable
private fun ColumnScope.HexagramHead(h: Hexagram) {
    val library = LocalStrings.current.library
    val lang = LocalAppLanguage.current
    Text(library.hexagramNumber(h.id), style = MaterialTheme.typography.labelLarge, color = ZenColors.CinnabarRed)
    Spacer(Modifier.height(16.dp))
    Box(contentAlignment = Alignment.TopEnd) {
        HexagramFigure(h.pattern, lineWidth = 132.dp, lineHeight = 15.dp, gap = 14.dp, modifier = Modifier.padding(12.dp))
    }
    Spacer(Modifier.height(16.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(h.nameCn, style = MaterialTheme.typography.displayMedium, color = ZenColors.InkBlack)
        Spacer(Modifier.width(12.dp))
        CinnabarSeal(text = h.nameCn.take(2), size = 40.dp)
    }
    Text("${h.shortName(lang)} · ${h.pinyin}", style = MaterialTheme.typography.titleMedium, color = ZenColors.InkSoft)
    val meaning = h.meaning(lang)
    if (meaning.isNotEmpty()) {
        Text(meaning, style = MaterialTheme.typography.titleLarge, color = ZenColors.BambooDeep, textAlign = TextAlign.Center)
    }
    Spacer(Modifier.height(14.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TrigramChip(library.upperTrigram, library.upperTrigramMeaning, h.upperTrigram)
        TrigramChip(library.lowerTrigram, library.lowerTrigramMeaning, h.lowerTrigram)
    }
    if (h.keywords.isNotEmpty()) {
        Spacer(Modifier.height(14.dp))
        Text(
            h.keywords.joinToString("  ·  "),
            style = MaterialTheme.typography.labelMedium,
            color = ZenColors.InkFaint,
            textAlign = TextAlign.Center,
        )
    }
}

/** The book's own text: the judgment, the image and the six lines. */
@Composable
private fun HexagramText(h: Hexagram) {
    val strings = LocalStrings.current
    val library = strings.library
    ZenCard(contentPadding = PaddingValues(20.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            ScriptureBlock(strings.reading.judgment, h.judgment, ZenColors.CinnabarRed)
            ScriptureBlock(strings.reading.image, h.image)
            ScriptureBlock(library.overview, h.description)
            SectionLabel(library.sixLines, color = ZenColors.InkSoft)
            for (position in 6 downTo 1) {
                LineRow(position, h.pattern[position - 1] == '1', h.lines[position - 1])
            }
            h.allLines?.let { ScriptureBlock(library.whenAllLinesChange, it, ZenColors.CinnabarRed) }
        }
    }
}

@Composable
private fun TrigramChip(label: String, explanation: String, trigram: Trigram) {
    Row(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ZenColors.Card)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Illustration(ArtPaths.trigram(trigram), contentDescription = null, modifier = Modifier.size(36.dp)) {
            Text(trigram.symbol, style = MaterialTheme.typography.titleLarge, color = ZenColors.BambooDeep)
        }
        Spacer(Modifier.width(8.dp))
        Column {
            TermLabel(label, explanation, style = MaterialTheme.typography.labelSmall, color = ZenColors.InkSoft)
            Text("${LocalStrings.current.common.trigramNature(trigram)} ${trigram.nameCn}", style = MaterialTheme.typography.labelLarge, color = ZenColors.InkBlack)
        }
    }
}

@Composable
private fun LineRow(position: Int, isYang: Boolean, text: String) {
    val library = LocalStrings.current.library
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.width(56.dp).padding(top = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            LineGlyph(isYang, Modifier.size(width = 34.dp, height = 6.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(library.linePosition(position), style = MaterialTheme.typography.labelMedium, color = ZenColors.BambooDeep)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
        }
    }
}
