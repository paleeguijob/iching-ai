package com.iching.ai.feature.settings

import com.iching.ai.ui.components.WarmTopBar
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenCardDivider
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.layout.TitledPages
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** Settings > Language. Choosing swaps the language app-wide, which also returns the app to Home. */
@Composable
fun LanguageSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val strings = LocalStrings.current
    val selected = LocalAppLanguage.current
    val topBar: @Composable () -> Unit = {
        WarmTopBar(strings.settings.language, onBack = onBack, modifier = Modifier.statusBarsPadding().padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp))
    }
    val choices: @Composable (Modifier) -> Unit = { modifier ->
        ZenCard(modifier.padding(horizontal = ZenSpacing.screen), contentPadding = PaddingValues(0.dp)) {
            LanguageRow(strings.onboarding.languageThai, selected == AppLanguage.TH) { viewModel.setLanguage(AppLanguage.TH) }
            ZenCardDivider()
            LanguageRow(strings.onboarding.languageEnglish, selected == AppLanguage.EN) { viewModel.setLanguage(AppLanguage.EN) }
        }
    }
    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        TitledPages(topBar) { choices(Modifier.padding(top = 20.dp)) }
        return
    }
    PaperBackground(showMountains = false) {
        Column(Modifier.fillMaxSize()) {
            topBar()
            choices(Modifier.padding(vertical = ZenSpacing.xs))
        }
    }
}

@Composable
private fun LanguageRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        if (selected) Icon(AppIcons.Check, contentDescription = null, tint = ZenColors.CinnabarRed)
    }
}
