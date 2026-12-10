package com.iching.ai.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.launch

/**
 * A label that holds a term of the book ("ตอนนี้ (กวาหลัก)"): a small info mark beside it, and a tap shows
 * [explanation] in a bubble, so a seeker new to the I Ching learns the word where they meet it.
 * Screen readers hear the explanation with the label.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TermLabel(
    text: String,
    explanation: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val state = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            PlainTooltip(
                modifier = Modifier.widthIn(max = 260.dp),
                containerColor = ZenColors.InkBlack,
                contentColor = ZenColors.Card,
            ) {
                Text(explanation, style = MaterialTheme.typography.bodySmall)
            }
        },
        state = state,
    ) {
        Row(
            modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { scope.launch { state.show() } }
                .clearAndSetSemantics {
                    contentDescription = "$text. $explanation"
                    role = Role.Button
                }
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Wraps rather than clips in a narrow chip; the mark stays beside the last line.
            Text(text, style = style, color = color, maxLines = 2, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(3.dp))
            Icon(AppIcons.Info, contentDescription = null, tint = color.copy(alpha = 0.7f), modifier = Modifier.size(12.dp))
        }
    }
}
