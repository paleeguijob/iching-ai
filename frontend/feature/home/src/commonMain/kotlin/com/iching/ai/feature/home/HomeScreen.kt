package com.iching.ai.feature.home

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.StartupGate
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.feature.poster.BannerCarousel
import com.iching.ai.feature.poster.PosterPopupDialog
import com.iching.ai.oracle.SmallCylinder
import com.iching.ai.ui.components.AncientCoin
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.FloatingArt
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.WarmCircleButton
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.extendColorAbove
import com.iching.ai.ui.components.preloadIllustrations
import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.WindowLayout
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.layout.outOfStrip
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.formatNumber
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.theme.LocalTabBarHeight
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.theme.tabContentBottomPadding
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

/**
 * Home: the seeker chooses how to ask. A warm band carries the greeting and the sage; below it a rounded sheet
 * holds the ways in as illustrated tiles, two to a row (Siam Si only while the server allows it; a lone tile takes the
 * full width), then the server's banner carousel. New features join as further tiles in [homeFeatures]. Unfolded, the
 * greeting and the sheet are two facing pages.
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    /** Whether Siam Si's card shows; null until the server has answered. */
    siamsiEnabled: StateFlow<Boolean?>,
    onOpenIChing: () -> Unit,
    onOpenSiamSi: () -> Unit,
    onOpenDaily: () -> Unit,
    onOpenYear: () -> Unit,
    onOpenPua: () -> Unit,
    onOpenLink: (PosterLink) -> Unit,
    onOpenWish: () -> Unit = {},
) {
    val strings = LocalStrings.current.home
    val siamsiShown by siamsiEnabled.collectAsStateWithLifecycle()
    // Both ways of asking appear together: until Home knows whether Siam Si is on, neither card shows.
    // No fade: the launch logo normally covers this wait, and a fade would only start once Home first draws.
    val cardsAlpha = if (siamsiShown == null) 0f else 1f
    // The launch logo stays up until Home can draw whole: its three illustrations decoded and Siam Si's card decided.
    LaunchedEffect(Unit) {
        preloadIllustrations(
            ArtPaths.HERO, ArtPaths.ICHING, ArtPaths.SIAMSI,
            ArtPaths.HEX_YANG, ArtPaths.HEX_YIN, ArtPaths.HEX_YANG_MOVING, ArtPaths.HEX_YIN_MOVING, ArtPaths.SIAMSI_STICK,
        )
        snapshotFlow { siamsiShown }.first { it != null }
        StartupGate.markReady()
    }
    val popup by viewModel.popup.collectAsStateWithLifecycle()
    popup?.let { p ->
        SideEffect(p.id) { viewModel.onPopupDisplayed(p.id) }
        PosterPopupDialog(
            p,
            onTap = { viewModel.onPopupTapped()?.let(onOpenLink) },
            onClose = viewModel::onPopupClosed,
        )
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()
        onPauseOrDispose { }
    }

    val (heroField, sheet) = warmColors()
    val daily by viewModel.dailyHexagram.collectAsStateWithLifecycle()
    val year by viewModel.yearHexagram.collectAsStateWithLifecycle()
    val banners by viewModel.banners.collectAsStateWithLifecycle()
    val bannerAfterRow by viewModel.bannerAfterRow.collectAsStateWithLifecycle()
    val yearTile by viewModel.yearTile.collectAsStateWithLifecycle()
    val puaShown by viewModel.puaTile.collectAsStateWithLifecycle()
    val wishTile by viewModel.wishTile.collectAsStateWithLifecycle()

    // The year hexagram, once cast, speaks in place of today's.
    val spoken = year?.let { it to true } ?: daily?.let { it to false }
    val openSpoken = if (year != null) onOpenYear else onOpenDaily
    val grid: @Composable (Boolean) -> Unit = { loneShortCardFillsRow ->
        FeatureGrid(
            features = homeFeatures(
                siamsiShown = siamsiShown == true,
                yearTile = yearTile,
                puaShown = puaShown,
                onTapped = viewModel::onFeatureTapped,
                onOpenIChing = onOpenIChing,
                onOpenSiamSi = onOpenSiamSi,
                onOpenYear = onOpenYear,
                onOpenPua = onOpenPua,
                wishTile = wishTile,
                onOpenWish = onOpenWish,
            ),
            tilesAlpha = cardsAlpha,
            carouselAfterRow = bannerAfterRow,
            loneShortCardFillsRow = loneShortCardFillsRow,
        ) {
            BannerCarousel(
                banners = banners,
                onShown = viewModel::onBannerShown,
                onTap = { banner -> viewModel.onBannerTapped(banner)?.let(onOpenLink) },
                horizontalInset = ZenSpacing.screen,
            )
        }
    }
    val sageSize = homeSageSize(LocalWindowLayout.current)
    // Above the choice of layout, so folding the phone keeps the place.
    val scroll = rememberScrollState()

    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        BookPanes(
            left = { GreetingPage(spoken, openSpoken, sageSize) },
            right = {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .statusBarsPadding()
                        .padding(top = ZenSpacing.lg, bottom = tabContentBottomPadding(LocalTabBarHeight.current)),
                ) { grid(true) }
            },
        )
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize().intoStrip().background(sheet)) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                // Home fits the screen, and a page that cannot scroll never bounces on iOS: one spare dp lets it
                // stretch on a pull like the other tabs, while scrolling it moves nothing you can see.
                .heightIn(min = maxHeight + 1.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .extendColorAbove(heroField)
                    .background(heroField)
                    .outOfStrip()
                    .statusBarsPadding()
                    .padding(horizontal = ZenSpacing.screen)
                    .padding(bottom = 20.dp + SheetOverlap),
            ) {
                NameRow()
                Row(Modifier.fillMaxWidth().padding(top = ZenSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        strings.hubQuestion,
                        style = MaterialTheme.typography.displaySmall,
                        color = ZenColors.CinnabarRed,
                        modifier = Modifier.weight(1f).semantics { heading() },
                    )
                    // Lifted into the empty right side of the name row above, so the cloud sits higher and the head is shorter.
                    SpeakingSage(
                        spoken,
                        openSpoken,
                        sageSize,
                        Modifier.width(172.dp).layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            val lift = BubbleLift.roundToPx()
                            layout(placeable.width, (placeable.height - lift).coerceAtLeast(0)) { placeable.place(0, -lift) }
                        },
                    )
                }
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = -SheetOverlap)
                    .clip(WarmSheetShape)
                    .background(sheet)
                    .outOfStrip()
                    .padding(top = ZenSpacing.lg)
                    .padding(bottom = tabContentBottomPadding(LocalTabBarHeight.current)),
            ) { grid(false) }
        }
    }
}

/**
 * How large the sage stands: large where he has a page to himself, a little smaller on a short window whose tab
 * bar is at the side, so both ways of asking show whole without scrolling. The same as ever on other phones.
 */
internal fun homeSageSize(layout: WindowLayout): Dp = when {
    layout.mode == LayoutMode.BOOK -> 296.dp
    layout.strip != null && layout.height < 700.dp -> 150.dp
    else -> 172.dp
}

/** The left page of Home on an unfolded phone: the question large, and the sage beneath it. */
@Composable
private fun GreetingPage(spoken: Pair<Hexagram, Boolean>?, onOpenSpoken: () -> Unit, sageSize: Dp) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = ZenSpacing.screen)
                .padding(bottom = ZenSpacing.lg),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                NameRow()
                val style = MaterialTheme.typography.displaySmall
                Text(
                    LocalStrings.current.home.hubQuestion,
                    style = style.copy(fontSize = 42.sp, lineHeight = style.lineHeight * (42f / style.fontSize.value)),
                    color = ZenColors.CinnabarRed,
                    modifier = Modifier.padding(top = ZenSpacing.sm).semantics { heading() },
                )
            }
            SpeakingSage(spoken, onOpenSpoken, sageSize, Modifier.align(Alignment.CenterHorizontally).padding(top = ZenSpacing.lg))
        }
    }
}

/** The app's seal and name. Settings live in the tab bar's "More"; the row keeps the height the gear gave it. */
@Composable
private fun NameRow() {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        CinnabarSeal(text = "易", size = 28.dp, tilt = 0f)
        Spacer(Modifier.width(10.dp))
        Text(LocalStrings.current.home.appName, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, maxLines = 1, modifier = Modifier.weight(1f))
    }
}

/**
 * The sage speaks today's hexagram, or the year's ([spoken]'s second part): a cloud of speech above his head,
 * its two puffs trailing down to him.
 */
@Composable
private fun SpeakingSage(spoken: Pair<Hexagram, Boolean>?, onOpenSpoken: () -> Unit, sageSize: Dp, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        spoken?.let { (hexagram, isYear) ->
            Column(Modifier.width(172.dp)) {
                DailyBubble(hexagram, isYear = isYear, onClick = onOpenSpoken)
                SpeechPuffs()
            }
        }
        FloatingArt(Modifier.size(sageSize), amplitude = 5.dp, periodMillis = 4200) {
            Illustration(path = ArtPaths.HERO, contentDescription = null, modifier = Modifier.fillMaxSize()) {
                HeroFallback()
            }
        }
    }
}

/** One way in from home: a tile in the grid. New features join as further entries of [homeFeatures]. */
internal class HomeFeature(
    /** Analytics name of the tile (feature_tile_tapped). */
    val id: String,
    val title: String,
    val tagline: String,
    val hanzi: String,
    val description: String,
    val onClick: () -> Unit,
    /** A main way of asking (I Ching, Siam Si): a tall illustrated card in the top rows. Others get short cards. */
    val main: Boolean = false,
    /** A card that always takes a whole row, after the short cards, so its art shows large (the wish rite). */
    val wide: Boolean = false,
    /** A small label beside the title, such as "ใหม่"; null for none. */
    val badge: String? = null,
    val art: @Composable () -> Unit,
)

/**
 * The tiles in display order: I Ching, Siam Si while the server allows it, the year while it is offered, then the
 * moon blocks while the server allows them ([puaShown], Thai only for now).
 */
@Composable
internal fun homeFeatures(
    siamsiShown: Boolean,
    yearTile: YearTile?,
    onTapped: (String) -> Unit,
    onOpenIChing: () -> Unit,
    onOpenSiamSi: () -> Unit,
    onOpenYear: () -> Unit,
    puaShown: Boolean = false,
    onOpenPua: () -> Unit = {},
    wishTile: WishTile? = null,
    onOpenWish: () -> Unit = {},
): List<HomeFeature> {
    val strings = LocalStrings.current.home
    return buildList {
        add(
            HomeFeature("iching", strings.modeIching, strings.ichingCardTagline, "易經", "${strings.modeIching}. ${strings.ichingCardBody}", { onTapped("iching"); onOpenIChing() }, main = true) {
                FloatingArt(Modifier.fillMaxSize(), phaseMillis = 0) {
                    Illustration(path = ArtPaths.ICHING, contentDescription = null, modifier = Modifier.fillMaxSize()) {
                        CoinCluster(coin = 60.dp)
                    }
                }
            },
        )
        if (siamsiShown) {
            add(
                HomeFeature("siamsi", strings.modeSiamsi, strings.siamsiCardTagline, "求籤", "${strings.modeSiamsi}. ${strings.siamsiCardBody}", { onTapped("siamsi"); onOpenSiamSi() }, main = true) {
                    FloatingArt(Modifier.fillMaxSize(), phaseMillis = 1300) {
                        Illustration(path = ArtPaths.SIAMSI, contentDescription = null, modifier = Modifier.fillMaxSize()) {
                            SmallCylinder(height = 150.dp, modifier = Modifier.rotate(10f))
                        }
                    }
                },
            )
        }
        if (yearTile != null) {
            val title = strings.yearCardTitle(yearTile.year)
            add(HomeFeature("year", title, strings.yearCardTagline, "年卦", "$title. ${strings.yearCardBody}", { onTapped("year"); onOpenYear() }) { YearTileArt() })
        }
        if (puaShown) {
            val pua = LocalStrings.current.pua
            add(HomeFeature("pua", pua.title, pua.cardTagline, "擲筊", "${pua.title}. ${pua.cardBody}", { onTapped("pua"); onOpenPua() }) { PuaTileArt() })
        }
        if (wishTile != null) {
            val wish = LocalStrings.current.wish
            val badge = wish.newBadge.takeIf { wishTile.isNew }
            add(
                HomeFeature(
                    "wish", wish.title, wish.cardTagline, "祈福",
                    listOfNotNull(wish.title, badge, wish.cardTagline).joinToString(". "),
                    { onTapped("wish"); onOpenWish() }, wide = true, badge = badge,
                ) {
                    Illustration(
                        path = if (wishTile.festival) ArtPaths.HOME_WISH_FESTIVAL else ArtPaths.HOME_WISH,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                    ) { CinnabarSeal(text = "福", size = 56.dp, tilt = -8f) }
                },
            )
        }
    }
}

/**
 * The grid's rows: the main ways of asking two to a row, then the short cards two to a row, then each wide card on
 * a row of its own. Kinds never share a row, so a lone I Ching or a lone short card keeps its usual look.
 */
internal fun featureRows(features: List<HomeFeature>): List<List<HomeFeature>> =
    features.filter { it.main }.chunked(2) +
        features.filter { !it.main && !it.wide }.chunked(2) +
        features.filter { it.wide && !it.main }.map { listOf(it) }

/** Stand-in for the moon-blocks tile's 3D art until its picture ships: the two red crescents, one down and one up. */
@Composable
private fun PuaTileArt() {
    val block = ZenColors.CinnabarRed
    val edge = ZenColors.current.cardShadow
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        Canvas(Modifier.align(Alignment.Center).offset(x = (-8).dp, y = (-10).dp).size(width = 64.dp, height = 32.dp)) {
            val w = size.width / 2.3f
            val h = size.height * 0.62f
            listOf(Offset(0f, size.height - h) to -14f, Offset(size.width - w, size.height - h - 4f) to 12f).forEachIndexed { i, (at, tilt) ->
                rotate(tilt, pivot = Offset(at.x + w / 2, at.y + h / 2)) {
                    val crescent = Path().apply {
                        moveTo(at.x, at.y + h)
                        if (i == 0) {
                            // Face down: the flat face to the table, the curved back up.
                            quadraticTo(at.x + w / 2, at.y - h * 0.6f, at.x + w, at.y + h)
                        } else {
                            // Face up: the flat face up, the curve beneath.
                            moveTo(at.x, at.y)
                            quadraticTo(at.x + w / 2, at.y + h * 1.6f, at.x + w, at.y)
                        }
                        close()
                    }
                    drawPath(crescent, edge, style = Stroke(width = 3f))
                    drawPath(crescent, block)
                }
            }
        }
    }
}

/** Stand-in for the year tile's 3D art until its picture ships: the 年 seal with a bronze coin leaning on it. */
@Composable
private fun YearTileArt() {
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        CinnabarSeal(text = "年", size = 44.dp, tilt = -8f, modifier = Modifier.align(Alignment.Center).offset(x = 2.dp, y = (-6).dp))
        AncientCoin(face = null, tossKey = 0, size = 30.dp, modifier = Modifier.align(Alignment.BottomStart).offset(x = 6.dp, y = (-10).dp).rotate(-12f))
    }
}

/**
 * The tiles two to a row, with [carousel] after [carouselAfterRow] rows (0 = above them all; past the last row =
 * under them all), as the server places it. The main ways of asking come first as tall illustrated cards (a lone one
 * takes the full width, so I Ching alone looks as it always has); every other feature follows as short cards, so new
 * features add little height. A lone short card keeps half the width, like its neighbours, unless [loneShortCardFillsRow].
 * The tiles keep the screen's side inset; the carousel spans the full width and insets itself, so its shadow shows.
 */
@Composable
internal fun FeatureGrid(
    features: List<HomeFeature>,
    tilesAlpha: Float,
    carouselAfterRow: Int,
    loneShortCardFillsRow: Boolean = false,
    carousel: @Composable () -> Unit,
) {
    // Main and other tiles never share a row, so a lone I Ching (Siam Si off) still takes the full width.
    val rows = featureRows(features)
    val slot = carouselAfterRow.coerceIn(0, rows.size)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEachIndexed { index, row ->
            if (index == slot) carousel()
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ZenSpacing.screen)
                    .height(IntrinsicSize.Max)
                    .graphicsLayer { alpha = tilesAlpha },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { f ->
                    val cell = Modifier.weight(1f).fillMaxHeight()
                    if (f.main) {
                        MethodCard(f.title, f.tagline, f.hanzi, f.description, f.onClick, cell, f.art)
                    } else if (f.wide) {
                        WideCard(f, cell)
                    } else {
                        CompactCard(f, cell)
                    }
                }
                if (!loneShortCardFillsRow && !row.first().main && !row.first().wide && row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        if (slot == rows.size) carousel()
    }
}

/**
 * A feature worth a whole row (the wish rite): name, badge and two lines on the left, its art large on the right.
 * The words wrap rather than cut off at large text; the card grows taller to fit.
 */
@Composable
private fun WideCard(feature: HomeFeature, modifier: Modifier = Modifier) {
    val palette = ZenColors.current
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(140), label = "press")
    Row(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(10.dp, shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
            .clip(shape)
            .background(palette.card)
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = feature.onClick)
            .clearAndSetSemantics {
                contentDescription = feature.description
                role = Role.Button
            }
            .heightIn(min = 132.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(feature.title, style = MaterialTheme.typography.titleLarge, color = ZenColors.InkBlack, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
                feature.badge?.let { badge ->
                    Spacer(Modifier.width(8.dp))
                    Text(
                        badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.card,
                        maxLines = 1,
                        modifier = Modifier
                            .background(ZenColors.CinnabarRed, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(feature.tagline, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
            Spacer(Modifier.height(10.dp))
            Text(
                feature.hanzi,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                color = ZenColors.CinnabarRed,
                modifier = Modifier
                    .background(ZenColors.CinnabarRed.copy(alpha = if (palette.isDark) 0.18f else 0.1f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        Box(Modifier.size(132.dp).offset(x = 4.dp, y = 6.dp)) { feature.art() }
    }
}

/** A later feature as a short card: name and one line on the left, its art cropped into the right edge. */
@Composable
private fun CompactCard(feature: HomeFeature, modifier: Modifier = Modifier) {
    val palette = ZenColors.current
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(140), label = "press")
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(10.dp, shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
            .clip(shape)
            .background(palette.card)
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = feature.onClick)
            .clearAndSetSemantics {
                contentDescription = feature.description
                role = Role.Button
            }
            .heightIn(min = 96.dp),
    ) {
        Box(Modifier.align(Alignment.BottomEnd).offset(x = 10.dp, y = 8.dp).size(76.dp)) { feature.art() }
        // The words leave room for the art; with large text the card grows taller rather than covering them.
        Column(Modifier.padding(start = 14.dp, end = 60.dp, top = 14.dp, bottom = 14.dp)) {
            Text(feature.title, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(feature.tagline, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Today's hexagram as the sage's speech: a small 3D figure, "today's hexagram", its name, and a tap-to-read cue.
 * The whole cloud is one button that opens the daily page.
 */
@Composable
private fun DailyBubble(hexagram: Hexagram, isYear: Boolean, onClick: () -> Unit) {
    val strings = LocalStrings.current.home
    val lang = LocalAppLanguage.current
    val palette = ZenColors.current
    val name = dailyBubbleName(hexagram, lang)
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .shadow(8.dp, shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
            .clip(shape)
            .background(palette.card)
            .clickable(role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = if (isYear) strings.yearBubbleDescription(name) else strings.dailyBubbleDescription(name)
                role = Role.Button
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HexagramFigure(hexagram.pattern, lineWidth = 24.dp, lineHeight = 4.dp, gap = 3.dp, color = null)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(if (isYear) strings.yearBubbleLabel else strings.dailyBubbleLabel, style = MaterialTheme.typography.labelSmall, color = ZenColors.CinnabarRed, maxLines = 1)
            Text(
                name,
                style = MaterialTheme.typography.titleSmall,
                color = ZenColors.InkBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(strings.dailyBubbleCta, style = MaterialTheme.typography.labelSmall, color = ZenColors.BambooDeep, maxLines = 1)
                Icon(
                    AppIcons.KeyboardArrowRight,
                    contentDescription = null,
                    tint = ZenColors.BambooDeep,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/** Two small puffs from the cloud down to the sage, so the bubble reads as his words. */
@Composable
private fun SpeechPuffs() {
    val card = ZenColors.current.card
    Box(Modifier.fillMaxWidth().height(22.dp).clearAndSetSemantics { }) {
        Box(Modifier.align(Alignment.TopCenter).offset(x = 6.dp, y = 3.dp).size(10.dp).clip(CircleShape).background(card))
        Box(Modifier.align(Alignment.TopCenter).offset(x = 0.dp, y = 15.dp).size(6.dp).clip(CircleShape).background(card))
    }
}

/** TH "๑๑ ไท่ · สันติ" (the first of the meanings), EN "11 · Peace". */
private fun dailyBubbleName(hexagram: Hexagram, lang: AppLanguage): String {
    val number = formatNumber(hexagram.id, lang)
    val meaning = hexagram.meaning(lang).substringBefore(',').trim()
    return when {
        lang == AppLanguage.EN -> "$number · ${hexagram.shortName(lang)}"
        // A long meaning would be cut off in the small cloud; the name alone reads better than half a word.
        meaning.isEmpty() || meaning.length > 8 -> "$number ${hexagram.shortName(lang)}"
        else -> "$number ${hexagram.shortName(lang)} · $meaning"
    }
}

/** How far the sage's speech cloud rises into the name row's empty right side. */
private val BubbleLift = 28.dp

/** How far the rounded sheet rides up over the warm band. */
private val SheetOverlap = 20.dp

/**
 * One way of asking, as a tile: its name, a short line on what happens, the Chinese it comes from in a pill,
 * and its illustration filling the lower corner, cropped by the card's edge. Sinks a little under the finger.
 */
@Composable
private fun MethodCard(
    title: String,
    tagline: String,
    hanzi: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    art: @Composable () -> Unit,
) {
    val palette = ZenColors.current
    val shape = RoundedCornerShape(16.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, tween(140), label = "press")
    Column(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(10.dp, shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
            .clip(shape)
            .background(palette.card)
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
            }
            .heightIn(min = 296.dp),
    ) {
        // Words first, the art under them: with large text the card grows taller instead of the art covering the words.
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 22.dp)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = ZenColors.InkBlack, maxLines = 1)
            Text(tagline, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
            Spacer(Modifier.height(10.dp))
            Text(
                hanzi,
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 2.sp),
                color = ZenColors.CinnabarRed,
                modifier = Modifier
                    .background(ZenColors.CinnabarRed.copy(alpha = if (palette.isDark) 0.18f else 0.1f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .align(Alignment.End)
                .offset(x = 8.dp, y = 6.dp)
                .size(width = 160.dp, height = 156.dp),
            contentAlignment = Alignment.Center,
        ) { art() }
    }
}

/** Stand-in for the hero sage until his 3D picture ships: the 易 seal with a coin leaning on it. */
@Composable
private fun HeroFallback() {
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        CinnabarSeal(text = "易", size = 88.dp, tilt = -8f, modifier = Modifier.align(Alignment.Center).offset(x = 10.dp, y = (-6).dp))
        AncientCoin(face = null, tossKey = 0, size = 58.dp, modifier = Modifier.align(Alignment.BottomStart).offset(x = 6.dp, y = (-6).dp).rotate(-12f))
    }
}

/** Stand-in for the I Ching card's 3D coins: the toss screen's bronze coins, heaped. */
@Composable
private fun CoinCluster(coin: Dp) {
    Box(Modifier.fillMaxSize().clearAndSetSemantics { }) {
        AncientCoin(face = null, tossKey = 0, size = coin, modifier = Modifier.align(Alignment.TopCenter).offset(x = 14.dp, y = 8.dp).rotate(16f))
        AncientCoin(face = null, tossKey = 0, size = coin, modifier = Modifier.align(Alignment.BottomStart).offset(x = 12.dp, y = (-12).dp).rotate(-10f))
        AncientCoin(face = null, tossKey = 0, size = coin, modifier = Modifier.align(Alignment.BottomEnd).offset(x = (-14).dp, y = (-4).dp).rotate(6f))
    }
}
