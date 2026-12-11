package com.iching.ai.feature.poster

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.iching.ai.domain.model.HomeBanner
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged

/** Banner artwork is 5:1, e.g. 1080×216: a slim strip under the tiles, like a store promo bar. */
const val BANNER_ASPECT = 5f

private const val AUTO_ADVANCE_MILLIS = 4_000L

/**
 * Home's banner carousel: one full-width artwork at a time with a soft shadow, dots under it, moving on by itself
 * every few seconds and wrapping round at the end. A finger on it pauses the turning until it lets go.
 * [horizontalInset] is the screen's side padding: the pager spans the whole width so the shadow is not cut off.
 */
@Composable
fun BannerCarousel(
    banners: List<HomeBanner>,
    onShown: (String) -> Unit,
    onTap: (HomeBanner) -> Unit,
    horizontalInset: Dp,
    modifier: Modifier = Modifier,
) {
    if (banners.isEmpty()) return
    val pager = rememberPagerState { banners.size }
    val dragged by pager.interactionSource.collectIsDraggedAsState()
    val palette = ZenColors.current

    // Counted once the page has settled, so a banner swiped straight past does not count as seen.
    LaunchedEffect(pager, banners) {
        snapshotFlow { pager.settledPage }.distinctUntilChanged().collect { page -> banners.getOrNull(page)?.let { onShown(it.id) } }
    }
    // Restarted after each drag and each page change, so the full pause always follows the last move.
    LaunchedEffect(pager, banners.size, dragged, pager.settledPage) {
        if (banners.size < 2 || dragged) return@LaunchedEffect
        delay(AUTO_ADVANCE_MILLIS)
        pager.animateScrollToPage((pager.currentPage + 1) % banners.size)
    }

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = horizontalInset),
            // As wide as the side inset, so the neighbours wait just off screen instead of peeking in at the edges.
            pageSpacing = horizontalInset,
            key = { banners[it].id },
            modifier = Modifier.fillMaxWidth(),
        ) { page ->
            val banner = banners[page]
            val shape = RoundedCornerShape(12.dp)
            val tap = if (banner.link != null) Modifier.clickable(role = Role.Button) { onTap(banner) } else Modifier
            Box(
                Modifier
                    // Room for the shadow above and below, which the pager would otherwise clip.
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .aspectRatio(BANNER_ASPECT)
                    .shadow(10.dp, shape, ambientColor = palette.cardShadow, spotColor = palette.cardShadow)
                    .clip(shape)
                    .background(palette.paperShade)
                    .then(tap)
                    .clearAndSetSemantics {
                        contentDescription = banner.alt
                        if (banner.link != null) role = Role.Button
                    },
            ) {
                AsyncImage(
                    model = banner.imageUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        if (banners.size > 1) {
            Row(
                Modifier.padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(banners.size) { i ->
                    val on = i == pager.currentPage
                    val width by animateDpAsState(if (on) 16.dp else 6.dp, label = "dot")
                    val color by animateColorAsState(if (on) ZenColors.CinnabarRed else palette.outline, label = "dotColor")
                    Box(Modifier.height(6.dp).width(width).clip(RoundedCornerShape(50)).background(color).clearAndSetSemantics { })
                }
            }
        }
    }
}
