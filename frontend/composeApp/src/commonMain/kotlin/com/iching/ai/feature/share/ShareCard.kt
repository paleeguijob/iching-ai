package com.iching.ai.feature.share

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.Trigram
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.rememberArt
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName

/**
 * The 3D grounds a card can stand on, each with the inks that read on its empty sky. Fixed, not the selected
 * theme, so shared cards look like one brand. The picture fills the lower part; the text goes in the sky.
 */
enum class ShareBackground(
    val path: String,
    val ink: Color,
    val inkSoft: Color,
    val accent: Color,
    /** The frosted pill the brand sits in, over the clouds at the foot of the picture. */
    val pill: Color,
    val pillInk: Color,
    val seal: Color,
    val sealGlyph: Color,
) {
    DAWN(
        "files/art/share_bg_dawn.jpg",
        ink = Color(0xFF3A2A22), inkSoft = Color(0xFF6B5446), accent = Color(0xFFA8452B),
        pill = Color(0xC8FFFBF3), pillInk = Color(0xFF3A2A22), seal = Color(0xFFA8452B), sealGlyph = Color(0xFFFFF6EA),
    ),
    NIGHT(
        "files/art/share_bg_night.jpg",
        ink = Color(0xFFF3EAD8), inkSoft = Color(0xFFC8C4BA), accent = Color(0xFFF0B985),
        pill = Color(0x991B2230), pillInk = Color(0xFFF3EAD8), seal = Color(0xFFC8553A), sealGlyph = Color(0xFFF3EAD8),
    ),
    NEW_YEAR(
        "files/art/share_bg_newyear.jpg",
        ink = Color(0xFFF6DE97), inkSoft = Color(0xFFE6C27E), accent = Color(0xFFFFE6B0),
        pill = Color(0xD98E1B16), pillInk = Color(0xFFF6DE97), seal = Color(0xFFF2D488), sealGlyph = Color(0xFF8E1B16),
    ),
    ;

    companion object {
        /** The Siam Si card's ground: the cylinder and the incense under an ivory sky. */
        const val SIAMSI = "files/art/share_bg_siamsi.jpg"
    }
}

/** The 3D emblem of a trigram, shown in pairs (upper over lower) on the card. */
fun trigramArt(trigram: Trigram): String = "files/art/tri_" + when (trigram) {
    Trigram.QIAN -> "heaven"
    Trigram.KUN -> "earth"
    Trigram.ZHEN -> "thunder"
    Trigram.KAN -> "water"
    Trigram.GEN -> "mountain"
    Trigram.XUN -> "wind"
    Trigram.LI -> "fire"
    Trigram.DUI -> "lake"
} + ".png"

/** Which ground [content] stands on: the new-year card always on its own, the others on [chosen]. */
fun ShareCardContent.backgroundFor(chosen: ShareBackground): ShareBackground =
    if (style == CardStyle.NEW_YEAR) ShareBackground.NEW_YEAR else chosen

/**
 * The card itself: 360×640 dp, rendered at density 3 by [ShareCardSheet] to give 1080×1920 px. The 3D
 * picture fills it; in its empty sky go the name with the hexagram and its number, the two trigrams as
 * emblems (so each of the 64 reads as its own picture), and the message. The brand sits on the clouds below.
 * The sheet decodes the art before it shows the card, so the shared pixels never miss a picture.
 */
@Composable
fun ShareCard(content: ShareCardContent, background: ShareBackground, modifier: Modifier = Modifier) {
    val hexagram = content.hexagram
    val lang = LocalAppLanguage.current
    val strings = LocalStrings.current
    val bg = content.backgroundFor(background)
    Box(modifier.fillMaxSize().background(bg.pill)) {
        rememberArt(bg.path)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 30.dp)) {
            content.yearLabel?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = bg.ink,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                )
            }
            Row(verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(hexagram.nameCn, style = MaterialTheme.typography.displayLarge, color = bg.ink)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            hexagram.shortName(lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = bg.ink,
                            modifier = Modifier.padding(bottom = 12.dp),
                        )
                    }
                    val meaning = hexagram.meaning(lang)
                    if (meaning.isNotEmpty()) {
                        Text(
                            meaning,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = bg.accent,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 8.dp)) {
                    HexagramFigure(hexagram.pattern, lineWidth = 50.dp, lineHeight = 8.dp, gap = 4.dp)
                    Text(
                        strings.share.number(hexagram.id),
                        style = MaterialTheme.typography.titleLarge,
                        color = bg.ink,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            TrigramPair(hexagram.upperTrigram, hexagram.lowerTrigram, bg)
            Spacer(Modifier.height(14.dp))
            // The short reading settles in when the hermit has finished; until then a line says he is writing.
            Crossfade(content.waiting, animationSpec = tween(600), label = "card body") { waiting ->
                if (waiting) {
                    val pulse by rememberInfiniteTransition(label = "waiting").animateFloat(
                        initialValue = 0.45f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                        label = "pulse",
                    )
                    Text(
                        strings.share.waiting,
                        style = MaterialTheme.typography.bodyLarge,
                        color = bg.inkSoft,
                        modifier = Modifier.graphicsLayer { alpha = pulse },
                    )
                } else {
                    Text(
                        content.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = bg.ink,
                        maxLines = if (content.judgment != null) 4 else 5,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            content.judgment?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = bg.inkSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        BrandFoot(
            seal = "易",
            brand = strings.share.brand,
            aiLabel = if (content.aiLabel) strings.share.aiLabel else null,
            pill = bg.pill,
            ink = bg.pillInk,
            sealColor = bg.seal,
            sealGlyph = bg.sealGlyph,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

/** The upper and lower trigram as two 3D emblems, then their natures in words: "Earth over Fire". */
@Composable
private fun TrigramPair(upper: Trigram, lower: Trigram, bg: ShareBackground) {
    val strings = LocalStrings.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        listOf(upper, lower).forEach { trigram ->
            rememberArt(trigramArt(trigram))?.let {
                Image(it, contentDescription = null, modifier = Modifier.size(40.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            strings.share.trigramPair(strings.common.trigramNature(upper), strings.common.trigramNature(lower)),
            style = MaterialTheme.typography.labelLarge,
            color = bg.inkSoft,
        )
    }
}

/** The seal and the app's name in a frosted pill on the clouds, with the AI label above when it applies. */
@Composable
internal fun BrandFoot(
    seal: String,
    brand: String,
    aiLabel: String?,
    pill: Color,
    ink: Color,
    sealColor: Color,
    sealGlyph: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().padding(bottom = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        aiLabel?.let {
            Text(
                it,
                style = MaterialTheme.typography.labelSmall,
                color = ink,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(pill, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }
        Row(
            Modifier.background(pill, RoundedCornerShape(percent = 50)).padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CinnabarSeal(text = seal, size = 26.dp, tilt = -6f, color = sealColor, glyphColor = sealGlyph)
            Spacer(Modifier.width(8.dp))
            Text(brand, style = MaterialTheme.typography.titleSmall, color = ink)
        }
    }
}
