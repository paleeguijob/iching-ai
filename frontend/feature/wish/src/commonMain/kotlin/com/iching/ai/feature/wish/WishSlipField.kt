package com.iching.ai.feature.wish

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.wish.MAX_WISH_CHARS
import com.iching.ai.ui.components.ArtPaths
import com.iching.ai.ui.components.rememberArt
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import kotlin.math.ceil

/** Dp per pixel of the slip art: the rods, frame and seal keep this size whatever the length of the wish. */
private const val SLIP_SCALE = 0.42f

/**
 * The wish written on the red wish slip, with how many of its 300 characters are used. The slip grows with the wish:
 * only its plain middle stretches (see [slipSlices]), and the words stay on the paper, above the seal.
 */
@Composable
fun WishSlipField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current.wish
    val art = rememberArt(ArtPaths.WISH_SLIP)
    val k = SLIP_SCALE
    val paper = slipPaper(width = 0f, height = 0f, scale = k)
    Box(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val image = art ?: return@drawBehind
                slipSlices(size.width, size.height, k * density).forEach { s ->
                    if (s.dst.width < 0.5f || s.dst.height < 0.5f) return@forEach
                    drawImage(
                        image,
                        srcOffset = IntOffset(s.src.left, s.src.top),
                        srcSize = IntSize(s.src.width, s.src.height),
                        dstOffset = IntOffset(s.dst.left.toInt(), s.dst.top.toInt()),
                        // Rounded up so neighbouring pieces meet without a hairline gap.
                        dstSize = IntSize(ceil(s.dst.width).toInt() + 1, ceil(s.dst.height).toInt() + 1),
                    )
                }
            },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(
                start = paper.left.dp,
                top = paper.top.dp,
                // slipPaper(0, 0) gives the right and bottom insets as negative edges.
                end = (-paper.right).dp,
                bottom = (-paper.bottom).dp,
            ),
        ) {
            TextField(
                value = value,
                onValueChange = { if (it.length <= MAX_WISH_CHARS) onValueChange(it) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
                placeholder = { Text(strings.wishHint, color = ZenColors.InkFaint) },
                textStyle = MaterialTheme.typography.bodyLarge,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = ZenColors.InkBlack,
                    unfocusedTextColor = ZenColors.InkBlack,
                    cursorColor = ZenColors.CinnabarRed,
                ),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
            Text(
                strings.count(value.length, MAX_WISH_CHARS),
                style = MaterialTheme.typography.labelSmall,
                color = ZenColors.InkFaint,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}
