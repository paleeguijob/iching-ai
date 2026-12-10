package com.iching.ai.ui.theme

import androidx.compose.ui.graphics.Color
import com.iching.ai.domain.model.AppTheme

data class ZenPalette(
    val paperCream: Color,
    val paperMid: Color,
    val paperShade: Color,
    val paperDeep: Color,
    val inkBlack: Color,
    val inkSoft: Color,
    val inkFaint: Color,
    val bambooGreen: Color,
    val bambooDeep: Color,
    val cinnabarRed: Color,
    val cinnabarSoft: Color,
    val scroll: Color,
    val scrollEdge: Color,
    val scrollWood: Color,
    val scrollRollerLight: Color,
    val scrollRollerDark: Color,
    val secondaryContainer: Color,
    val surfaceLow: Color,
    val outline: Color,
    val outlineVariant: Color,
    /** Raised surface for ZenCard. */
    val card: Color,
    val cardShadow: Color,
    val isDark: Boolean = false,
    /** What the warm head of the main pages is washed with, and how strongly, over [paperCream]. */
    val fieldTint: Color = cinnabarSoft,
    val fieldMix: Float = 0.3f,
    /** Siam Si cylinder and sticks: lacquered wood and pale bamboo, readable on light and dark paper. */
    val wood: Color = Color(0xFFB88A57),
    val woodDeep: Color = Color(0xFF8A6238),
    val woodLight: Color = Color(0xFFD2A874),
    val stickLight: Color = Color(0xFFE7C99C),
    val stickDeep: Color = Color(0xFFC79A63),
    /** Bronze shared by the coins and the 3D hexagram bars: lit edge, body, shaded edge. */
    val bronzeLight: Color = Color(0xFFD9BE8A),
    val bronze: Color = Color(0xFFB08D57),
    val bronzeDark: Color = Color(0xFF7A5C33),
    /** The 籤 carved on the cylinder. */
    val woodLabel: Color = Color(0xFFFFF8EC),
    /** The pua blocks: red lacquer, the light and the shaded side. */
    val puaLight: Color = Color(0xFFD4683F),
    val puaDeep: Color = Color(0xFF9C4221),
    /** The face-down block: a darker lacquer, top and bottom. */
    val puaShade: Color = Color(0xFFB8502C),
    val puaDark: Color = Color(0xFF7A3218),
)

/** Palette from the spec: Zen minimalist ink on paper. Share cards always use this one. */
val InkPaperPalette = ZenPalette(
    paperCream = Color(0xFFFAF9F6),
    paperMid = Color(0xFFF7F4EC),
    paperShade = Color(0xFFF1EEE6),
    paperDeep = Color(0xFFE7E1D3),
    inkBlack = Color(0xFF2D3748),
    inkSoft = Color(0xFF5A6578),
    inkFaint = Color(0xFF9AA1AD),
    bambooGreen = Color(0xFF8F9779),
    bambooDeep = Color(0xFF6B7357),
    cinnabarRed = Color(0xFF9C4221),
    cinnabarSoft = Color(0xFFC9785A),
    scroll = Color(0xFFF6F0E1),
    scrollEdge = Color(0xFFF3EBD7),
    scrollWood = Color(0xFF5B4636),
    scrollRollerLight = Color(0xFF7A5E48),
    scrollRollerDark = Color(0xFF3E2E22),
    secondaryContainer = Color(0xFFE6E8DC),
    surfaceLow = Color(0xFFF6F4EE),
    outline = Color(0xFFCFC8B8),
    outlineVariant = Color(0xFFE3DDCF),
    card = Color(0xFFFFFFFF),
    cardShadow = Color(0x122D3748),
)

private val BambooPalette = ZenPalette(
    paperCream = Color(0xFFF6F9F1),
    paperMid = Color(0xFFF0F5E8),
    paperShade = Color(0xFFE9F0DF),
    paperDeep = Color(0xFFDCE6CE),
    inkBlack = Color(0xFF26352B),
    inkSoft = Color(0xFF4C5F50),
    inkFaint = Color(0xFF8C9B8E),
    bambooGreen = Color(0xFF7A9A6A),
    bambooDeep = Color(0xFF4F7048),
    cinnabarRed = Color(0xFF9C4221),
    cinnabarSoft = Color(0xFFC9785A),
    scroll = Color(0xFFF2F5E5),
    scrollEdge = Color(0xFFE9EED8),
    scrollWood = Color(0xFF4A5A3C),
    scrollRollerLight = Color(0xFF66785A),
    scrollRollerDark = Color(0xFF34402A),
    secondaryContainer = Color(0xFFDFE9D2),
    surfaceLow = Color(0xFFF1F5EA),
    outline = Color(0xFFC3CFB4),
    outlineVariant = Color(0xFFDBE3CE),
    card = Color(0xFFFBFDF7),
    cardShadow = Color(0x1226352B),
    // Bamboo keeps a green head, so picking it reads as a change of theme and not just of paper.
    fieldTint = Color(0xFF7A9A6A),
    fieldMix = 0.28f,
)

private val CinnabarDawnPalette = ZenPalette(
    paperCream = Color(0xFFFCF5EF),
    paperMid = Color(0xFFF9EEE5),
    paperShade = Color(0xFFF6E9DE),
    paperDeep = Color(0xFFECD8C8),
    inkBlack = Color(0xFF3A2A26),
    inkSoft = Color(0xFF6B524B),
    inkFaint = Color(0xFFA8958D),
    bambooGreen = Color(0xFFA08A5E),
    bambooDeep = Color(0xFF7A6A45),
    cinnabarRed = Color(0xFFA83A1F),
    cinnabarSoft = Color(0xFFD98A6C),
    scroll = Color(0xFFFAF0E0),
    scrollEdge = Color(0xFFF6E6D0),
    scrollWood = Color(0xFF6B3F2E),
    scrollRollerLight = Color(0xFF8A5844),
    scrollRollerDark = Color(0xFF4A2A1E),
    secondaryContainer = Color(0xFFF0E3CF),
    surfaceLow = Color(0xFFFAF0E8),
    outline = Color(0xFFD9C4B2),
    outlineVariant = Color(0xFFEBDCCD),
    card = Color(0xFFFFFBF7),
    cardShadow = Color(0x123A2A26),
)

private val InkNightPalette = ZenPalette(
    paperCream = Color(0xFF171B22),
    paperMid = Color(0xFF1B2028),
    paperShade = Color(0xFF20252E),
    paperDeep = Color(0xFF2B313C),
    inkBlack = Color(0xFFE8E4DA),
    inkSoft = Color(0xFFB4B2AB),
    inkFaint = Color(0xFF7C8088),
    bambooGreen = Color(0xFF8E9A76),
    bambooDeep = Color(0xFFB6C29C),
    cinnabarRed = Color(0xFFE08A63),
    cinnabarSoft = Color(0xFFC9785A),
    scroll = Color(0xFF232832),
    scrollEdge = Color(0xFF1D222B),
    scrollWood = Color(0xFF14110D),
    scrollRollerLight = Color(0xFF3A3028),
    scrollRollerDark = Color(0xFF0E0C09),
    secondaryContainer = Color(0xFF2E3529),
    surfaceLow = Color(0xFF1B2028),
    outline = Color(0xFF454C58),
    outlineVariant = Color(0xFF323843),
    card = Color(0xFF222833),
    cardShadow = Color(0x59000000),
    isDark = true,
    // A faint warmth over the night ink: at full strength it turned to a muddy brown against the slate.
    fieldMix = 0.14f,
    wood = Color(0xFF9C7448),
    woodDeep = Color(0xFF6E4E2D),
    woodLight = Color(0xFFB88A57),
)

/** Deep cinnabar red with pale gold ink; dark, so the status bar icons turn light like ink night. */
private val CinnabarGoldPalette = ZenPalette(
    paperCream = Color(0xFF4A0F0C),
    paperMid = Color(0xFF531310),
    paperShade = Color(0xFF5C1713),
    paperDeep = Color(0xFF6E211A),
    inkBlack = Color(0xFFF6E3A6),
    inkSoft = Color(0xFFDCC48C),
    inkFaint = Color(0xFFAD8F63),
    bambooGreen = Color(0xFFC9A24B),
    bambooDeep = Color(0xFFE6C56E),
    cinnabarRed = Color(0xFFFFB08A),
    cinnabarSoft = Color(0xFFD9805F),
    scroll = Color(0xFF5A1814),
    scrollEdge = Color(0xFF4F120F),
    scrollWood = Color(0xFF2E0907),
    scrollRollerLight = Color(0xFF8A5A2B),
    scrollRollerDark = Color(0xFF260705),
    secondaryContainer = Color(0xFF6A2A1C),
    surfaceLow = Color(0xFF53130F),
    outline = Color(0xFF8A4B33),
    outlineVariant = Color(0xFF6B2E22),
    card = Color(0xFF5E1813),
    cardShadow = Color(0x59000000),
    isDark = true,
    fieldMix = 0.32f,
)

fun paletteFor(theme: AppTheme): ZenPalette = when (theme) {
    AppTheme.INK_PAPER -> InkPaperPalette
    AppTheme.BAMBOO -> BambooPalette
    AppTheme.CINNABAR_DAWN -> CinnabarDawnPalette
    AppTheme.INK_NIGHT -> InkNightPalette
    AppTheme.CINNABAR_GOLD -> CinnabarGoldPalette
}
