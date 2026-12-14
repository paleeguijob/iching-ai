package com.iching.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.PageDialog
import com.iching.ai.ui.layout.dialogBounds
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The app's one dialog, so every question asked over a page reads the same: cream paper, ink title, soft body,
 * the answer that keeps the seeker where they are in bamboo, one that removes or ends something in cinnabar
 * ([destructive]), and the way out always in soft ink. [art] puts one of the 3D illustrations above the title.
 * Pass [content] instead of [body] for more than a sentence (a list of choices).
 */
@Composable
fun ZenDialog(
    title: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
    body: String? = null,
    dismissLabel: String? = null,
    onDismiss: () -> Unit = onDismissRequest,
    destructive: Boolean = false,
    art: String? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val icon: (@Composable () -> Unit)? = art?.let { path -> { Illustration(path, contentDescription = null, modifier = Modifier.size(104.dp)) {} } }
    val text: (@Composable () -> Unit)? = when {
        content != null -> content
        body != null -> { { Text(body, style = MaterialTheme.typography.bodyMedium) } }
        else -> null
    }
    val confirm: @Composable () -> Unit = {
        TextButton(onClick = onConfirm) {
            Text(confirmLabel, color = if (destructive) ZenColors.CinnabarRed else ZenColors.BambooDeep)
        }
    }
    val dismiss: (@Composable () -> Unit)? = dismissLabel?.let { label ->
        { TextButton(onClick = onDismiss) { Text(label, color = ZenColors.InkSoft) } }
    }
    if (dialogBounds(LocalWindowLayout.current) != null) {
        PageDialog(onDismissRequest) { DialogPaper(title, icon, text, confirm, dismiss) }
        return
    }
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = ZenColors.PaperCream,
        titleContentColor = ZenColors.InkBlack,
        textContentColor = ZenColors.InkSoft,
        icon = icon,
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = text,
        confirmButton = confirm,
        dismissButton = dismiss,
    )
}

/** The same paper as the platform's alert, for a page that places its own dialogs. */
@Composable
private fun DialogPaper(
    title: String,
    icon: (@Composable () -> Unit)?,
    text: (@Composable () -> Unit)?,
    confirm: @Composable () -> Unit,
    dismiss: (@Composable () -> Unit)?,
) {
    Column(
        Modifier
            .padding(ZenSpacing.screen)
            .widthIn(min = 280.dp, max = 420.dp)
            .clip(AlertDialogDefaults.shape)
            .background(ZenColors.PaperCream)
            .padding(24.dp),
    ) {
        icon?.let { Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp)) { it() } }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = ZenColors.InkBlack,
            modifier = Modifier.align(if (icon != null) Alignment.CenterHorizontally else Alignment.Start).semantics { heading() },
        )
        text?.let {
            CompositionLocalProvider(LocalContentColor provides ZenColors.InkSoft) {
                Box(Modifier.padding(top = 16.dp).weight(1f, fill = false).verticalScroll(rememberScrollState())) { it() }
            }
        }
        FlowRow(Modifier.align(Alignment.End).padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dismiss?.invoke()
            confirm()
        }
    }
}
