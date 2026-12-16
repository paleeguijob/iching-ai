package com.iching.ai.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.feature.prayer.PrayerDialog
import com.iching.ai.oracle.PreCastSheet
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.PaperBackground
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.ZenChip
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.layout.BookPanes
import com.iching.ai.ui.layout.LayoutMode
import com.iching.ai.ui.layout.LocalLayoutMode
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The home screen's question box for "ask the hermit about this year": the category is fixed to
 * new year and the pre-cast offer works as it does at home. [onCast] opens the year reading.
 */
@Composable
fun AskYearScreen(
    viewModel: HomeViewModel,
    onBack: () -> Unit,
    onCast: (String) -> Unit,
    onOpenPaywall: () -> Unit,
) {
    val sheet by viewModel.sheet.collectAsStateWithLifecycle()
    val deciding by viewModel.deciding.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.castRequests.collect { onCast(it.question) }
    }
    val prayer by viewModel.prayer.collectAsStateWithLifecycle()
    prayer?.let { request ->
        PrayerDialog(
            prayer = LocalStrings.current.prayer.iching(request.question),
            confirm = LocalStrings.current.prayer.prayedIching,
            onPrayed = viewModel::onPrayed,
            onDismiss = viewModel::onPrayerDismissed,
        )
    }
    sheet?.let { ui ->
        PreCastSheet(
            ui = ui,
            onWatchAd = viewModel::onWatchAd,
            onBuyCoins = viewModel::onBuyCoins,
            onScriptureOnly = viewModel::onScriptureOnly,
            onPremium = {
                viewModel.onPremium()
                onOpenPaywall()
            },
            onCastFromReady = viewModel::onCastFromReady,
            onDismiss = viewModel::onSheetDismissed,
        )
    }
    val yearSample = LocalStrings.current.common.categorySample(QuestionCategory.NEWYEAR)
    var question by rememberSaveable { mutableStateOf(yearSample) }

    val form: @Composable () -> Unit = {
        QuestionField(question, onChange = { question = it })
        Spacer(Modifier.height(12.dp))
        ZenChip(LocalStrings.current.common.category(QuestionCategory.NEWYEAR), selected = true, onClick = {})
        Spacer(Modifier.height(24.dp))
        ZenPrimaryButton(
            text = startButtonText(deciding, LocalStrings.current.home),
            onClick = { viewModel.onStart(question.trim(), QuestionCategory.NEWYEAR) },
            enabled = !deciding,
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (LocalLayoutMode.current == LayoutMode.BOOK) {
        // The left page shows the year's hexagram the question is about.
        LaunchedEffect(viewModel) { viewModel.refreshDay() }
        val year by viewModel.yearHexagram.collectAsStateWithLifecycle()
        BookPanes(
            left = {
                Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = ZenSpacing.screen)) {
                    WarmTopBar(LocalStrings.current.home.askYearTitle, onBack = onBack)
                    BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).navigationBarsPadding().padding(vertical = ZenSpacing.lg),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) { year?.let { HexagramHeading(it) } }
                    }
                }
            },
            right = {
                BoxWithConstraints(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.lg),
                        verticalArrangement = Arrangement.Center,
                    ) { form() }
                }
            },
        )
        return
    }
    PaperBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState())) {
            WarmTopBar(LocalStrings.current.home.askYearTitle, onBack = onBack, modifier = Modifier.padding(horizontal = ZenSpacing.screen).padding(bottom = 8.dp))
            Column(Modifier.padding(horizontal = ZenSpacing.screen)) {
                Spacer(Modifier.height(24.dp))
                form()
                Spacer(Modifier.height(48.dp))
            }
        }
    }
}

@Composable
private fun HexagramHeading(hexagram: Hexagram) {
    val lang = LocalAppLanguage.current
    HexagramFigure(hexagram.pattern, lineWidth = 132.dp, lineHeight = 15.dp, gap = 14.dp)
    Spacer(Modifier.height(18.dp))
    Text(hexagram.nameCn, style = MaterialTheme.typography.displayMedium, color = ZenColors.InkBlack)
    Text(
        "${LocalStrings.current.common.number(hexagram.id)} · ${hexagram.shortName(lang)}",
        style = MaterialTheme.typography.titleSmall,
        color = ZenColors.InkBlack,
    )
    val meaning = hexagram.meaning(lang)
    if (meaning.isNotEmpty()) {
        Text(meaning, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
    }
}
