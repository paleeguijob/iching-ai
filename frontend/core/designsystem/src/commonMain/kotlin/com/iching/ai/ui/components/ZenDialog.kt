package com.iching.ai.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.theme.ZenColors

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
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = ZenColors.PaperCream,
        titleContentColor = ZenColors.InkBlack,
        textContentColor = ZenColors.InkSoft,
        icon = art?.let { path -> { Illustration(path, contentDescription = null, modifier = Modifier.size(104.dp)) {} } },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = when {
            content != null -> content
            body != null -> { { Text(body, style = MaterialTheme.typography.bodyMedium) } }
            else -> null
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) ZenColors.CinnabarRed else ZenColors.BambooDeep)
            }
        },
        dismissButton = dismissLabel?.let { label ->
            { TextButton(onClick = onDismiss) { Text(label, color = ZenColors.InkSoft) } }
        },
    )
}
