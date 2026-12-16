package com.iching.ai.feature.share

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.rememberArt

/** The ground of the moon-block card: the dawn sky, light enough for dark ink. */
internal val PUA_GROUND = ShareBackground.DAWN

/** The pictures of the two blocks as they fell, left then right. */
internal fun puaBlockArt(result: PuaResult): Pair<String, String> = when (result) {
    PuaResult.SAK -> ArtPaths.PUA_DOWN to ArtPaths.PUA_UP
    PuaResult.LAUGH -> ArtPaths.PUA_UP to ArtPaths.PUA_UP
    PuaResult.NO -> ArtPaths.PUA_DOWN to ArtPaths.PUA_DOWN
}

/** Everything the moon-block card draws from files. */
internal fun puaCardArt(result: PuaResult): List<String> =
    listOf(PUA_GROUND.path) + puaBlockArt(result).toList().distinct()

/**
 * The moon-block card, 360×640 dp like [ShareCard]: the answer large in the sky, the two blocks as they fell,
 * what it means, and the brand on the clouds. Built from [PuaShareContent], which has no question to show.
 */
@Composable
fun PuaShareCard(content: PuaShareContent, modifier: Modifier = Modifier) {
    val bg = PUA_GROUND
    val (name, says) = content.headline.split(" · ", limit = 2).let { it[0] to it.getOrNull(1) }
    Box(modifier.fillMaxSize()) {
        rememberArt(bg.path)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, filterQuality = FilterQuality.High, modifier = Modifier.fillMaxSize())
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 28.dp).padding(top = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
                        // A long name ("ศักดิ์ครบสาม", "Three sacred") drops a size so it stays on one line.
                        val long = name.length > 8
                        Text(
                            name,
                            fontSize = if (long) 40.sp else 56.sp,
                            lineHeight = if (long) 48.sp else 64.sp,
                            fontWeight = FontWeight.Bold,
                            color = bg.accent,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                        )
            says?.let { Text(it, style = MaterialTheme.typography.titleLarge, color = bg.ink, textAlign = TextAlign.Center) }
            val (left, right) = puaBlockArt(content.result)
            Row(Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(18.dp), verticalAlignment = Alignment.CenterVertically) {
                listOf(left to -10f, right to 12f).forEach { (path, tilt) ->
                    rememberArt(path)?.let {
                        Image(it, contentDescription = null, filterQuality = FilterQuality.High, modifier = Modifier.size(84.dp).rotate(tilt))
                    }
                }
            }
            Text(
                content.faces,
                style = MaterialTheme.typography.labelLarge,
                color = bg.inkSoft,
                modifier = Modifier.background(bg.pill, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            // On a frosted pill like the faces, so it reads even where the hills rise behind it.
            Text(
                content.meaning,
                style = MaterialTheme.typography.titleMedium,
                color = bg.ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.background(bg.pill, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        BrandFoot(
            seal = "筊",
            brand = content.brand,
            pill = bg.pill,
            ink = bg.pillInk,
            sealColor = bg.seal,
            sealGlyph = bg.sealGlyph,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
