package com.iching.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.iching.ai.ui.theme.ZenColors

/** Marks the row of a list whose detail stands beside it on two pages. */
@Composable
fun Modifier.shownInDetail(shown: Boolean): Modifier =
    if (shown) background(ZenColors.CinnabarRed.copy(alpha = 0.10f)).semantics { selected = true } else this
