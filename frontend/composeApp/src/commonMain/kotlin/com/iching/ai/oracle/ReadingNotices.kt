package com.iching.ai.oracle

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenSecondaryButton
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

private val REPORT_REASON_IDS = listOf("harmful", "offensive", "wrong", "other")

@Composable
fun ReportDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    val strings = LocalStrings.current.divination
    var selected by rememberSaveable { mutableStateOf(REPORT_REASON_IDS.first()) }
    ZenDialog(
        title = strings.reportTitle,
        confirmLabel = strings.reportSubmit,
        onConfirm = { onSubmit(selected) },
        dismissLabel = LocalStrings.current.common.cancel,
        onDismissRequest = onDismiss,
        content = {
            Column {
                REPORT_REASON_IDS.forEach { id ->
                    Row(
                        Modifier.fillMaxWidth().clickable { selected = id },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == id, onClick = { selected = id }, colors = RadioButtonDefaults.colors(selectedColor = ZenColors.BambooDeep))
                        Text(strings.reportReason(id), style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
                    }
                }
            }
        },
    )
}

/** Shown instead of a reading when the question signals a crisis. */
@Composable
fun SafetyStage(message: String, onDone: () -> Unit) {
    val uri = LocalUriHandler.current
    val strings = LocalStrings.current.divination
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = ZenSpacing.screen, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(AppIcons.Favorite, null, tint = ZenColors.CinnabarRed, modifier = Modifier.size(36.dp))
        Text(message, style = MaterialTheme.typography.bodyLarge, color = ZenColors.InkBlack)
        ZenPrimaryButton(strings.helplineLabel, onClick = { runCatching { uri.openUri(strings.helplineUri) } }, modifier = Modifier.fillMaxWidth(), color = ZenColors.CinnabarRed)
        ZenSecondaryButton(strings.emergencyLabel, onClick = { runCatching { uri.openUri(strings.emergencyUri) } }, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = onDone) { Text(strings.backHome, color = ZenColors.InkSoft) }
        CinnabarSeal(text = "安", size = 44.dp)
    }
}
