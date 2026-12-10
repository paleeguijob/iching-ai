package com.iching.ai.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.iching.ai.domain.model.AppTheme
import com.iching.ai.resources.Res
import com.iching.ai.resources.charm_400
import com.iching.ai.resources.plex_thai_looped_400
import com.iching.ai.resources.plex_thai_looped_500
import com.iching.ai.resources.plex_thai_looped_600
import com.iching.ai.resources.charm_700
import org.jetbrains.compose.resources.Font

/** The selected theme's colours. Backed by snapshot state, so screens recompose when the theme changes. */
object ZenColors {
    private var palette by mutableStateOf(InkPaperPalette)

    fun useTheme(theme: AppTheme) {
        val next = paletteFor(theme)
        if (palette != next) palette = next
    }

    val current: ZenPalette get() = palette
    val PaperCream get() = palette.paperCream
    val PaperMid get() = palette.paperMid
    val PaperShade get() = palette.paperShade
    val PaperDeep get() = palette.paperDeep
    val InkBlack get() = palette.inkBlack
    val InkSoft get() = palette.inkSoft
    val InkFaint get() = palette.inkFaint
    val BambooGreen get() = palette.bambooGreen
    val BambooDeep get() = palette.bambooDeep
    val CinnabarRed get() = palette.cinnabarRed
    val CinnabarSoft get() = palette.cinnabarSoft
    val Scroll get() = palette.scroll
    val ScrollEdge get() = palette.scrollEdge
    val ScrollWood get() = palette.scrollWood
    val ScrollRollerLight get() = palette.scrollRollerLight
    val ScrollRollerDark get() = palette.scrollRollerDark
    val Card get() = palette.card
    val CardShadow get() = palette.cardShadow
}

@Composable
fun bodyFontFamily() = FontFamily(
    Font(Res.font.plex_thai_looped_400, FontWeight.Normal),
    Font(Res.font.plex_thai_looped_500, FontWeight.Medium),
    Font(Res.font.plex_thai_looped_600, FontWeight.SemiBold),
    // Plex has no bold of its own; SemiBold stands in, so Bold never synthesises a smudged weight.
    Font(Res.font.plex_thai_looped_600, FontWeight.Bold),
)

@Composable
fun displayFontFamily() = FontFamily(
    Font(Res.font.charm_400, FontWeight.Normal),
    Font(Res.font.charm_700, FontWeight.Bold),
)

@Composable
private fun zenTypography(): Typography {
    val body = bodyFontFamily()
    val display = displayFontFamily()
    return remember(body, display) {
        Typography(
            displayLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 46.sp, lineHeight = 64.sp),
            displayMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 52.sp),
            displaySmall = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 44.sp),
            headlineLarge = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 44.sp),
            headlineMedium = TextStyle(fontFamily = display, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 38.sp),
            headlineSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 32.sp),
            titleLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 32.sp),
            titleMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 28.sp),
            titleSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 24.sp),
            bodyLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 31.sp),
            bodyMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 27.sp),
            bodySmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 21.sp),
            labelLarge = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 22.sp),
            labelMedium = TextStyle(fontFamily = body, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 19.sp),
            labelSmall = TextStyle(fontFamily = body, fontWeight = FontWeight.Normal, fontSize = 11.5.sp, lineHeight = 17.sp),
        )
    }
}

private val ZenShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
)

@Composable
fun ZenTheme(theme: AppTheme? = null, content: @Composable () -> Unit) {
    if (theme != null) ZenColors.useTheme(theme)
    val palette = ZenColors.current
    SystemBarsEffect(darkIcons = !palette.isDark)
    val colors = remember(palette) {
        lightColorScheme(
            primary = palette.inkBlack,
            onPrimary = palette.paperCream,
            primaryContainer = palette.paperDeep,
            onPrimaryContainer = palette.inkBlack,
            secondary = palette.bambooGreen,
            onSecondary = if (palette.isDark) palette.paperCream else Color.White,
            secondaryContainer = palette.secondaryContainer,
            onSecondaryContainer = palette.bambooDeep,
            tertiary = palette.cinnabarRed,
            onTertiary = palette.paperCream,
            background = palette.paperCream,
            onBackground = palette.inkBlack,
            surface = palette.paperCream,
            onSurface = palette.inkBlack,
            surfaceVariant = palette.paperShade,
            onSurfaceVariant = palette.inkSoft,
            surfaceContainer = palette.paperShade,
            surfaceContainerLowest = palette.card,
            surfaceContainerLow = palette.surfaceLow,
            surfaceContainerHigh = palette.paperDeep,
            outline = palette.outline,
            outlineVariant = palette.outlineVariant,
            error = palette.cinnabarRed,
        )
    }
    MaterialTheme(
        colorScheme = colors,
        typography = zenTypography(),
        shapes = ZenShapes,
    ) {
        // The app has no Surface to set this: without it, uncoloured Text falls back to black on every theme.
        CompositionLocalProvider(LocalContentColor provides palette.inkBlack, content = content)
    }
}
