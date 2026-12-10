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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.Trigram
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.rememberArt
import com.iching.ai.ui.components.ArtPaths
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

    // Light skies: dark inks.
    SPRING(
        "files/art/share_bg_spring.jpg",
        ink = Color(0xFF3E2A2C), inkSoft = Color(0xFF6A4E50), accent = Color(0xFFA8402F),
        pill = Color(0xC8FFF8F4), pillInk = Color(0xFF3E2A2C), seal = Color(0xFFA8402F), sealGlyph = Color(0xFFFFF6EA),
    ),
    LOTUS(
        "files/art/share_bg_lotus.jpg",
        ink = Color(0xFF26372B), inkSoft = Color(0xFF4F6155), accent = Color(0xFFA0402A),
        pill = Color(0xC8FBFCF5), pillInk = Color(0xFF26372B), seal = Color(0xFFA0402A), sealGlyph = Color(0xFFFFF6EA),
    ),
    BAMBOO(
        "files/art/share_bg_bamboo.jpg",
        ink = Color(0xFF1C2825), inkSoft = Color(0xFF34443F), accent = Color(0xFF7E3220),
        pill = Color(0xC8F4F7F5), pillInk = Color(0xFF1C2825), seal = Color(0xFF8E3A24), sealGlyph = Color(0xFFF4F7F5),
    ),
    AUTUMN(
        "files/art/share_bg_autumn.jpg",
        ink = Color(0xFF3B2A1E), inkSoft = Color(0xFF654B3B), accent = Color(0xFF9E3D1D),
        pill = Color(0xC8FFFAF2), pillInk = Color(0xFF3B2A1E), seal = Color(0xFF9E3D1D), sealGlyph = Color(0xFFFFF6EA),
    ),
    WATERFALL(
        "files/art/share_bg_waterfall.jpg",
        ink = Color(0xFF1D303C), inkSoft = Color(0xFF445A68), accent = Color(0xFF9C3F28),
        pill = Color(0xC8F7FBFD), pillInk = Color(0xFF1D303C), seal = Color(0xFF9C3F28), sealGlyph = Color(0xFFF7FBFD),
    ),
    WINTER(
        "files/art/share_bg_winter.jpg",
        ink = Color(0xFF2A2C44), inkSoft = Color(0xFF4D5068), accent = Color(0xFF983629),
        pill = Color(0xC8FBFAFF), pillInk = Color(0xFF2A2C44), seal = Color(0xFF983629), sealGlyph = Color(0xFFFBFAFF),
    ),

    // The sunset sky is a mid amber, too light for pale text: it takes dark inks too.
    SUNSET(
        "files/art/share_bg_sunset.jpg",
        ink = Color(0xFF2E170C), inkSoft = Color(0xFF4A2818), accent = Color(0xFF6E1A0E),
        pill = Color(0xC8FFF3E6), pillInk = Color(0xFF2E170C), seal = Color(0xFF7E2214), sealGlyph = Color(0xFFFFF1DE),
    ),

    // Night skies: pale inks.
    MOONFEST(
        "files/art/share_bg_moonfest.jpg",
        ink = Color(0xFFF5EDDC), inkSoft = Color(0xFFCFCBDD), accent = Color(0xFFF2CB8A),
        pill = Color(0x99202348), pillInk = Color(0xFFF5EDDC), seal = Color(0xFFC8553A), sealGlyph = Color(0xFFF5EDDC),
    ),
    KRATHONG(
        "files/art/share_bg_krathong.jpg",
        ink = Color(0xFFF5EDDC), inkSoft = Color(0xFFCCCAE0), accent = Color(0xFFF5C98A),
        pill = Color(0x991A1E48), pillInk = Color(0xFFF5EDDC), seal = Color(0xFFC8553A), sealGlyph = Color(0xFFF5EDDC),
    ),
    INK_NIGHT(
        "files/art/share_bg_inknight.jpg",
        ink = Color(0xFFEDF2EA), inkSoft = Color(0xFFBCCBC4), accent = Color(0xFFE9C68C),
        pill = Color(0x990F1D24), pillInk = Color(0xFFEDF2EA), seal = Color(0xFFB8503A), sealGlyph = Color(0xFFEDF2EA),
    ),
    ;

    companion object {
        /** The Siam Si card's ground: the cylinder and the incense under an ivory sky. */
        const val SIAMSI = "files/art/share_bg_siamsi.jpg"

        /** The grounds a hexagram card is dealt from; the new-year ground belongs to its own card. */
        val everyday: List<ShareBackground> get() = entries.filter { it != NEW_YEAR }

        /**
         * The everyday ground for the card named by [key]. Spread over them as if at random, but the same key always
         * gets the same ground, so a card opened again looks as it did the first time.
         */
        fun forCard(key: String): ShareBackground {
            val grounds = everyday
            return grounds[(spread(key) % grounds.size.toUInt()).toInt()]
        }

        /**
         * FNV-1a over the key, then a Murmur3 finish, so keys that differ by a character still land far apart.
         * String.hashCode taken modulo a small even count bunches them onto a few grounds.
         */
        private fun spread(key: String): UInt {
            var h = 2166136261u
            for (c in key) {
                h = (h xor c.code.toUInt()) * 16777619u
            }
            h = h xor (h shr 16)
            h *= 0x85EBCA6Bu
            h = h xor (h shr 13)
            h *= 0xC2B2AE35u
            return h xor (h shr 16)
        }
    }
}

/** The 3D emblem of a trigram, shown in pairs (upper over lower) on the card. */
fun trigramArt(trigram: Trigram): String = ArtPaths.trigram(trigram)

/** What names a card for its ground: the same reading or day's card gives the same key every time it opens. */
val ShareCardContent.groundKey: String get() = "$source|${hexagram.id}|$body"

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
            Image(
                it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = Modifier.fillMaxSize(),
            )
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
                Image(
                    it,
                    contentDescription = null,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier.size(40.dp),
                )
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

/** The seal and the app's name in a frosted pill on the clouds. */
@Composable
internal fun BrandFoot(
    seal: String,
    brand: String,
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
