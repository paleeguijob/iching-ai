package com.iching.ai.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors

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
