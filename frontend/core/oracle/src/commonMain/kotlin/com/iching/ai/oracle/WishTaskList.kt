package com.iching.ai.oracle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** The sage's things to do, each with its tick; without [onToggle] (a wish that is over) the ticks are only shown. */
@Composable
fun WishTaskList(actions: List<String>, done: Set<Int>, onToggle: ((Int) -> Unit)?) {
    val strings = LocalStrings.current.wish
    Column {
        if (onToggle != null) {
            Text(strings.tasksHint, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, modifier = Modifier.padding(bottom = ZenSpacing.xs))
        }
        actions.forEachIndexed { i, action ->
            val ticked = i in done
            val tick = if (onToggle != null) {
                Modifier.toggleable(value = ticked, role = Role.Checkbox, onValueChange = { onToggle(i) })
            } else {
                Modifier.semantics(mergeDescendants = true) {
                    role = Role.Checkbox
                    toggleableState = ToggleableState(ticked)
                }
            }
            Row(
                Modifier.fillMaxWidth().then(tick).heightIn(min = 48.dp).padding(vertical = ZenSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(ZenSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = ticked,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = ZenColors.BambooDeep, uncheckedColor = ZenColors.InkSoft, checkmarkColor = ZenColors.Card),
                )
                Text(
                    "${strings.actionNumber(i + 1)}  $action",
                    style = MaterialTheme.typography.bodyLarge,
                    color = ZenColors.InkBlack,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
