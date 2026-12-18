package com.iching.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.theme.ZenColors

/**
 * Pill toggle: ink-filled when selected, a hairline outline when not. The pill is drawn 36 dp tall with its label in
 * the middle, and takes taps over the full 48 dp around it. [role] is RadioButton for a pick-one set, Checkbox for a
 * pill that a second tap takes back.
 */
@Composable
fun ZenChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, role: Role = Role.RadioButton) {
    Box(
        modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .clip(CircleShape)
            .background(if (selected) ZenColors.InkBlack else Color.Transparent)
            .border(1.dp, if (selected) ZenColors.InkBlack else ZenColors.current.outlineVariant, CircleShape)
            .selectable(selected = selected, role = role, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ZenColors.PaperCream else ZenColors.InkSoft,
        )
    }
}
