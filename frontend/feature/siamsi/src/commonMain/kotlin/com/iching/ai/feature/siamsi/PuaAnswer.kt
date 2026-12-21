package com.iching.ai.feature.siamsi

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.siamsi.PUA_SAKS_NEEDED
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing
import kotlin.math.cos
import kotlin.math.sin

/** A big matter's three saks: a red circle with a tick for each one won, a faint numbered one for each still to come. */
@Composable
internal fun SakCircles(saks: Int, modifier: Modifier = Modifier) {
    val common = LocalStrings.current.common
    // The card under the blocks says the count in words.
    Row(modifier.clearAndSetSemantics {}, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        repeat(PUA_SAKS_NEEDED) { i ->
            val won = i < saks
            Box(
                Modifier
                    .size(34.dp)
                    .then(
                        if (won) Modifier.background(ZenColors.CinnabarRed, CircleShape)
                        else Modifier.border(1.5.dp, ZenColors.current.outline, CircleShape),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (won) Icon(AppIcons.Check, contentDescription = null, tint = ZenColors.PaperCream, modifier = Modifier.size(18.dp))
                else Text(common.number(i + 1), style = MaterialTheme.typography.labelLarge, color = ZenColors.InkSoft)
            }
        }
    }
}

/** A big matter between two tosses: how many saks so far and how many are left. */
@Composable
internal fun SakCard(saks: Int, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current.pua
    ZenCard(modifier) {
        Text(
            strings.sakCount(saks),
            style = MaterialTheme.typography.titleLarge,
            color = ZenColors.CinnabarRed,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(ZenSpacing.xs))
        Text(
            strings.saksLeft(PUA_SAKS_NEEDED - saks),
            style = MaterialTheme.typography.bodyLarge,
            color = ZenColors.InkBlack,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private const val SPARKS = 22
private const val SPARK_MILLIS = 1_300

/** Gold sparks flung from the blocks when a yes lands, once for each rite ([startedAt]), never again on a rebuilt screen. */
@Composable
internal fun GoldSparks(startedAt: Long, modifier: Modifier = Modifier) {
    var played by rememberSaveable(startedAt) { mutableStateOf(false) }
    val flight = remember(startedAt) { Animatable(if (played) 1f else 0f) }
    LaunchedEffect(startedAt) {
        if (played) return@LaunchedEffect
        played = true
        flight.animateTo(1f, tween(SPARK_MILLIS, easing = LinearOutSlowInEasing))
    }
    val gold = ZenColors.current.bronzeLight
    Canvas(modifier) {
        val t = flight.value
        if (t >= 1f) return@Canvas
        val from = Offset(size.width / 2, size.height * 0.36f)
        repeat(SPARKS) { i ->
            val reach = (90 + i * 5).dp.toPx() * t
            drawCircle(gold, radius = 3.5.dp.toPx(), center = from + Offset(cos(i * 0.9f) * reach, sin(i * 0.9f) * reach), alpha = 1f - t)
        }
    }
}
