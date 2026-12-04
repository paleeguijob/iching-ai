package com.iching.ai.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The two grounds of the asking pages: a warm [field] behind the greeting and the art (the theme's cinnabar
 * folded into its paper, so it stays in key on every theme), and the [sheet] that rides up over it holding
 * the cards and controls, a step away from the cards so they lift off it.
 */
data class WarmColors(val field: Color, val sheet: Color)

@Composable
fun warmColors(): WarmColors {
    val p = ZenColors.current
    return WarmColors(
        field = lerp(p.paperCream, p.cinnabarSoft, if (p.isDark) 0.32f else 0.3f),
        sheet = if (p.isDark) p.paperCream else p.paperShade,
    )
}

/** The rounded top edge of the sheet. */
val WarmSheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

/** A 48dp round button sitting on the warm field: a frosted disc of card colour under the icon. */
@Composable
fun WarmCircleButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(ZenColors.Card.copy(alpha = 0.72f))
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = ZenColors.InkBlack)
    }
}

/** Back button and page name: the one top bar every pushed page uses, on the warm field or the sheet. */
@Composable
fun WarmTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        WarmCircleButton(Icons.AutoMirrored.Outlined.ArrowBack, LocalStrings.current.common.back, onBack)
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack, maxLines = 1, modifier = Modifier.weight(1f))
        trailing()
    }
}

/**
 * The head of a tab's main page: its name on the warm field, the sheet's rounded edge rising under it,
 * the same two grounds as the home page. Sits as the first item of a list that has [bleed] side padding,
 * and reaches past it to the screen edges.
 */
@Composable
fun WarmTabHeader(title: String, subtitle: String, modifier: Modifier = Modifier, bleed: Dp = ZenSpacing.screen) {
    val (field, sheet) = warmColors()
    Column(modifier.fillMaxWidth().bleedHorizontally(bleed)) {
        Column(
            Modifier
                .fillMaxWidth()
                .background(field)
                .statusBarsPadding()
                .padding(horizontal = ZenSpacing.screen)
                .padding(top = ZenSpacing.lg, bottom = ZenSpacing.lg),
        ) {
            Text(title, style = MaterialTheme.typography.displaySmall, color = ZenColors.CinnabarRed, modifier = Modifier.semantics { heading() })
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft)
        }
        Box(Modifier.fillMaxWidth().height(28.dp).background(field)) {
            Box(Modifier.fillMaxSize().clip(WarmSheetShape).background(sheet))
        }
    }
}

/** Lays the content out [by] wider on each side than its slot, cancelling a parent's side padding. */
internal fun Modifier.bleedHorizontally(by: Dp): Modifier = layout { measurable, constraints ->
    val extra = by.roundToPx() * 2
    if (!constraints.hasBoundedWidth || extra == 0) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(placeable.width - extra, placeable.height) { placeable.place(-extra / 2, 0) }
}
