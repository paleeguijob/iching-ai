package com.iching.ai.ui.components

import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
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
        field = lerp(p.paperCream, p.fieldTint, p.fieldMix),
        sheet = if (p.isDark) p.paperCream else p.paperShade,
    )
}

/** The rounded top edge of the sheet. */
private val WarmSheetCorner = 28.dp
val WarmSheetShape = RoundedCornerShape(topStart = WarmSheetCorner, topEnd = WarmSheetCorner)

/** Where a scrolling sheet's top edge sits in its column's content; [sheetBackdrop] reads it. */
class SheetEdge {
    internal var topInContent by mutableFloatStateOf(Float.NaN)
}

/** Put on the sheet: records its top edge for [sheetBackdrop]. */
fun Modifier.sheetEdge(edge: SheetEdge): Modifier = onGloballyPositioned { edge.topInContent = it.positionInParent().y }

/**
 * Paints [color] from just under the sheet's rounded top edge down to the bottom of the box, moving with
 * [scroll], so a short page or an overscroll never shows the field below the sheet, and nothing above the
 * sheet (a see-through card) ever sits half on the field and half on the sheet colour.
 */
fun Modifier.sheetBackdrop(edge: SheetEdge, scroll: ScrollState, color: Color): Modifier = drawBehind {
    val top = edge.topInContent
    if (top.isNaN()) return@drawBehind
    val y = (top - scroll.value + WarmSheetCorner.toPx()).coerceAtLeast(0f)
    if (y < size.height) drawRect(color, topLeft = Offset(0f, y), size = Size(size.width, size.height - y))
}

/**
 * Paints [color] above the element, as tall as the screen, so pulling a scrolling page past its top
 * (iOS bounces the whole page down) shows more of the head's own colour instead of the ground behind it.
 * The scroll container clips it, so it is only ever seen in that gap. Put it before the head's background.
 */
fun Modifier.extendColorAbove(color: Color): Modifier = drawBehind {
    val reach = 4000.dp.toPx()
    drawRect(color, topLeft = Offset(0f, -reach), size = Size(size.width, reach))
}

/** A 48dp round button sitting on the warm field: a frosted disc of card colour under the icon. */
@Composable
fun WarmCircleButton(icon: ImageVector, contentDescription: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // The touch target stays 48dp; the drawn circle is smaller, so the button does not outweigh the page name beside it.
    Box(
        modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(ZenColors.Card.copy(alpha = 0.72f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = contentDescription, tint = ZenColors.InkBlack, modifier = Modifier.size(22.dp))
        }
    }
}

/** Back button and page name: the one top bar every pushed page uses, on the warm field or the sheet. */
@Composable
fun WarmTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** The leading button: back by default; a page that closes rather than goes back passes a cross. */
    backIcon: ImageVector = Icons.AutoMirrored.Outlined.ArrowBack,
    backLabel: String = LocalStrings.current.common.back,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        WarmCircleButton(backIcon, backLabel, onBack)
        Spacer(Modifier.width(8.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = ZenColors.InkBlack,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing()
    }
}

/**
 * The head of a tab's main page: its name on the warm field, the sheet's rounded edge rising under it,
 * the same two grounds as the home page. Sits as the first item of a list whose side padding is
 * [safeSidePadding] of [bleed], and reaches past it to the screen edges; its words stay clear of the side safe areas.
 */
@Composable
fun WarmTabHeader(title: String, subtitle: String, modifier: Modifier = Modifier, bleed: Dp = ZenSpacing.screen) {
    val (field, sheet) = warmColors()
    Column(modifier.fillMaxWidth().bleedPastSafeSides(bleed)) {
        Column(
            Modifier
                .fillMaxWidth()
                .extendColorAbove(field)
                .background(field)
                .safeTopPadding()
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

/**
 * Lays the content out [by] plus the side safe area wider on each side than its slot, cancelling a parent's
 * [safeSidePadding] of [by], so its ground reaches both screen edges. Pad the words inside with [safeTopPadding].
 */
@Composable
internal fun Modifier.bleedPastSafeSides(by: Dp): Modifier {
    val sides = safeSidePadding(by)
    val direction = LocalLayoutDirection.current
    return bleedHorizontally(left = sides.calculateLeftPadding(direction), right = sides.calculateRightPadding(direction))
}

/** Lays the content out [left] and [right] wider than its slot on those sides, cancelling a parent's side padding. */
private fun Modifier.bleedHorizontally(left: Dp, right: Dp): Modifier = layout { measurable, constraints ->
    val leftPx = left.roundToPx()
    val extra = leftPx + right.roundToPx()
    if (!constraints.hasBoundedWidth || extra == 0) {
        val placeable = measurable.measure(constraints)
        return@layout layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
    val placeable = measurable.measure(constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra))
    layout(placeable.width - extra, placeable.height) { placeable.place(-leftPx, 0) }
}
