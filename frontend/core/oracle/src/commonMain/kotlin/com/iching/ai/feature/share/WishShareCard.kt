package com.iching.ai.feature.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.rememberArt

/** The ground of the wish card: the dawn sky, as the moon-block card. */
internal val WISH_GROUND = ShareBackground.DAWN

/** Everything the wish card draws from files. */
internal fun wishCardArt(): List<String> = listOf(WISH_GROUND.path, ArtPaths.SAGE_BLESSING)

/**
 * The wish card, 360×640 dp like [ShareCard]: the blessing sage, the hexagram's Chinese name large, the hexagram and
 * the wish's category, and a blessing. Built from [WishShareContent], which has no wish to show.
 */
@Composable
fun WishShareCard(content: WishShareContent, modifier: Modifier = Modifier) {
    val bg = WISH_GROUND
    Box(modifier.fillMaxSize()) {
        rememberArt(bg.path)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, filterQuality = FilterQuality.High, modifier = Modifier.fillMaxSize())
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(top = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(content.label, style = MaterialTheme.typography.labelLarge, color = bg.inkSoft)
            Text(content.nameCn, fontSize = 56.sp, lineHeight = 64.sp, fontWeight = FontWeight.Bold, color = bg.accent, maxLines = 1)
            Text(content.hexagram, style = MaterialTheme.typography.titleLarge, color = bg.ink, textAlign = TextAlign.Center)
            Text(
                content.category,
                style = MaterialTheme.typography.labelLarge,
                color = bg.inkSoft,
                modifier = Modifier.background(bg.pill, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            rememberArt(ArtPaths.SAGE_BLESSING)?.let {
                Image(it, contentDescription = null, filterQuality = FilterQuality.High, modifier = Modifier.size(170.dp))
            }
            Text(
                content.blessing,
                style = MaterialTheme.typography.titleMedium,
                color = bg.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.background(bg.pill, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        BrandFoot(
            seal = "願",
            brand = content.brand,
            pill = bg.pill,
            ink = bg.pillInk,
            sealColor = bg.seal,
            sealGlyph = bg.sealGlyph,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** Everything the "came true" card draws from files. */
internal fun wishFulfilledCardArt(): List<String> = listOf(WISH_GROUND.path, ArtPaths.SAGE_THANKS)

/** The "came true" card: the thanking sage, the category large, and the days from wish to fulfilment. */
@Composable
fun WishFulfilledShareCard(content: WishFulfilledShareContent, modifier: Modifier = Modifier) {
    val bg = WISH_GROUND
    Box(modifier.fillMaxSize()) {
        rememberArt(bg.path)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, filterQuality = FilterQuality.High, modifier = Modifier.fillMaxSize())
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(top = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(content.label, style = MaterialTheme.typography.titleMedium, color = bg.inkSoft)
            Text(content.category, fontSize = 40.sp, lineHeight = 48.sp, fontWeight = FontWeight.Bold, color = bg.accent, textAlign = TextAlign.Center)
            Text(
                content.days,
                style = MaterialTheme.typography.titleMedium,
                color = bg.ink,
                modifier = Modifier.background(bg.pill, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
            )
            rememberArt(ArtPaths.SAGE_THANKS)?.let {
                Image(it, contentDescription = null, filterQuality = FilterQuality.High, modifier = Modifier.size(200.dp))
            }
        }
        BrandFoot(
            seal = "願",
            brand = content.brand,
            pill = bg.pill,
            ink = bg.pillInk,
            sealColor = bg.seal,
            sealGlyph = bg.sealGlyph,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
