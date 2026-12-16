package com.iching.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iching.ai.ui.layout.intoStrip
import com.iching.ai.ui.theme.ZenColors

/** Cream paper with a faint ensō in the corner; [showMountains] adds ink-wash hills along the bottom. */
@Composable
fun PaperBackground(
    modifier: Modifier = Modifier,
    showMountains: Boolean = false,
    /** Off for a page that stands on another page's ground. */
    painted: Boolean = true,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier.fillMaxSize()) {
        // Never changes while a screen is up, so it stays in a texture instead of being repainted
        // behind every frame of whatever moves in front of it.
        if (painted) Spacer(
            Modifier
                .fillMaxSize()
                .intoStrip()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithCache {
                    val paper = Brush.verticalGradient(listOf(ZenColors.PaperCream, ZenColors.PaperMid, ZenColors.PaperShade))
                    // Ensō — the Zen circle, left slightly open.
                    val r = size.minDimension * 0.34f
                    val ensoColor = ZenColors.InkBlack.copy(alpha = 0.018f)
                    val ensoStroke = Stroke(width = r * 0.16f, cap = StrokeCap.Round)
                    val back = mountains(0.80f, 0.028f, ZenColors.BambooGreen)
                    val front = mountains(0.87f, 0.038f, ZenColors.InkBlack)
                    onDrawBehind {
                        drawRect(paper)
                        drawArc(
                            color = ensoColor,
                            startAngle = -60f,
                            sweepAngle = 320f,
                            useCenter = false,
                            topLeft = Offset(size.width - r * 1.35f, -r * 0.55f),
                            size = Size(r * 2, r * 2),
                            style = ensoStroke,
                        )
                        if (showMountains) {
                            drawPath(back.first, back.second)
                            drawPath(front.first, front.second)
                        }
                    }
                }
        )
        content()
    }
}

private fun CacheDrawScope.mountains(baseline: Float, alpha: Float, color: Color): Pair<Path, Brush> {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * baseline)
        cubicTo(w * 0.12f, h * (baseline - 0.07f), w * 0.2f, h * (baseline - 0.11f), w * 0.3f, h * (baseline - 0.03f))
        cubicTo(w * 0.38f, h * (baseline + 0.02f), w * 0.46f, h * (baseline - 0.13f), w * 0.58f, h * (baseline - 0.06f))
        cubicTo(w * 0.7f, h * (baseline + 0.01f), w * 0.8f, h * (baseline - 0.09f), w * 0.9f, h * (baseline - 0.04f))
        cubicTo(w * 0.95f, h * (baseline - 0.02f), w, h * (baseline - 0.03f), w, h * (baseline - 0.02f))
        lineTo(w, h)
        close()
    }
    return path to Brush.verticalGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.2f)))
}

/** Square cinnabar seal stamp with Chinese characters arranged in columns, right to left. */
@Composable
fun CinnabarSeal(
    text: String = "易經",
    size: Dp = 56.dp,
    modifier: Modifier = Modifier,
    tilt: Float = -6f,
    color: Color = ZenColors.CinnabarRed,
    glyphColor: Color = ZenColors.PaperCream,
) {
    Box(
        modifier
            .rotate(tilt)
            .size(size)
            .background(color.copy(alpha = 0.92f), RoundedCornerShape(size * 0.12f))
            .border(size * 0.04f, glyphColor.copy(alpha = 0.5f), RoundedCornerShape(size * 0.1f))
            .padding(size * 0.05f),
        contentAlignment = Alignment.Center,
    ) {
        // One glyph fills the seal; two stack in a column; four sit in two columns read right to left.
        val columns = if (text.length > 2) text.chunked(2).reversed() else listOf(text)
        val glyphScale = when (text.length) {
            1 -> 0.52f
            2 -> 0.34f
            else -> 0.3f
        }
        val glyphStyle = TextStyle(
            color = glyphColor,
            fontSize = (size.value * glyphScale).sp,
            lineHeight = (size.value * glyphScale * 1.08f).sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
        )
        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            columns.forEach { column ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    column.forEach { ch -> Text(ch.toString(), style = glyphStyle) }
                }
            }
        }
    }
}

@Composable
fun ZenPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = ZenColors.InkBlack,
    showSeal: Boolean = true,
    /** Small inline variant (e.g. "อัปเกรด" in a card row): shorter, smaller text; still grows with font scale. */
    compact: Boolean = false,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = if (compact) 36.dp else 50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = color,
            contentColor = ZenColors.PaperCream,
            disabledContainerColor = color.copy(alpha = 0.25f),
            disabledContentColor = ZenColors.PaperCream,
        ),
        contentPadding = if (compact) PaddingValues(horizontal = 16.dp, vertical = 6.dp) else PaddingValues(horizontal = 28.dp, vertical = 8.dp),
    ) {
        if (showSeal) {
            Box(Modifier.size(8.dp).background(ZenColors.CinnabarSoft, RoundedCornerShape(2.dp)))
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text,
            style = if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ZenSecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(12.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, ZenColors.current.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = ZenColors.InkBlack),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/** Quiet action under a primary button, e.g. "โยนต่อเนื่องจนครบ". */
@Composable
fun ZenTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
    }
}

/** Small spaced label above a group, e.g. "กวาหลัก". */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = ZenColors.BambooDeep) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = color, modifier = modifier)
}

/** Thin ink divider that fades at both ends. */
@Composable
fun InkDivider(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, ZenColors.InkBlack.copy(alpha = 0.18f), Color.Transparent)
                )
            )
    )
}
