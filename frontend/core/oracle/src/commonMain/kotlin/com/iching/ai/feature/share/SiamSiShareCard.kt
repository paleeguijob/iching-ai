package com.iching.ai.feature.share

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iching.ai.ui.components.rememberArt
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.InkPaperPalette

/**
 * The Siam Si card, 360×640 dp like [ShareCard], always in ink on paper whatever the theme: set, number,
 * level, poem and source in the ivory sky of its picture, the cylinder and incense below, the brand on the
 * cloud. Built from [SiamSiShareContent], which has no question to show.
 */
@Composable
fun SiamSiShareCard(content: SiamSiShareContent, modifier: Modifier = Modifier) {
    val p = InkPaperPalette
    // A long poem (eight lines of Chinese over its Thai) sets smaller, so it never runs into the cylinder.
    val long = content.poemOrig.size + content.poemTh.size > 8
    Box(modifier.fillMaxSize().background(p.paperCream)) {
        rememberArt(ShareBackground.SIAMSI)?.let {
            Image(
                it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Grouped so only the blocks are spaced, not every line.
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(top = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // The number beside the set's name, so the poem has the sky to itself above the cylinder.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(content.number, fontSize = 52.sp, lineHeight = 58.sp, color = p.cinnabarRed)
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(content.setName, style = MaterialTheme.typography.titleMedium, color = p.inkBlack)
                    Text(
                        listOfNotNull(LocalStrings.current.share.slipLabel + " " + content.number, content.labelOrig).joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = p.inkSoft,
                    )
                }
            }
            Text(
                content.level,
                style = MaterialTheme.typography.labelLarge,
                color = p.inkBlack,
                modifier = Modifier.background(Color(0xB3FFFFFF), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 4.dp),
            )
            if (content.poemOrig.isNotEmpty()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    content.poemOrig.forEach {
                        Text(
                            it,
                            fontFamily = FontFamily.Serif,
                            fontSize = if (long) 16.sp else 18.sp,
                            lineHeight = if (long) 22.sp else 25.sp,
                            color = p.inkBlack,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                content.poemTh.forEach {
                    Text(
                        it,
                        style = if (content.poemOrig.isEmpty()) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall,
                        color = if (content.poemOrig.isEmpty()) p.inkBlack else p.inkSoft,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                content.source,
                style = MaterialTheme.typography.labelSmall,
                color = p.inkSoft,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            )
            BrandFoot(
                seal = "籤",
                brand = LocalStrings.current.share.brandSiamsi,
                pill = Color(0xC8FFFBF3),
                ink = p.inkBlack,
                sealColor = p.cinnabarRed,
                sealGlyph = p.paperCream,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}
