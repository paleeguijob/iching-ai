package com.iching.ai.feature.siamsi

import com.iching.ai.ui.components.warmColors
import com.iching.ai.ui.components.WarmTopBar
import com.iching.ai.ui.components.WarmSheetShape
import com.iching.ai.ui.components.Illustration
import com.iching.ai.ui.components.FloatingArt
import com.iching.ai.ui.components.ArtPaths
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.feature.prayer.PrayerDialog
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/** The prefix the set files put on every book's name; the screens show the name without it. Thai data key, never displayed as is. */
private const val SET_NAME_PREFIX = "เซียมซี"

/** The set's name without the leading "Siam Si" word. */
internal fun SiamSiSet.nameWithoutPrefix(): String = name.removePrefix(SET_NAME_PREFIX)

/**
 * The Siam Si page, opened from Home: the seeker picks a set (none is chosen on arrival, on every visit), starts,
 * prays, and the draw opens. There is no question box and no ad here; the ad comes before the slip opens.
 */
@Composable
fun SiamSiPickScreen(
    viewModel: SiamSiHomeViewModel,
    onBack: () -> Unit,
    onDraw: (SiamSiRoute) -> Unit,
    onOpenPaywall: () -> Unit,
    initialSetId: String? = null,
) {
    val strings = LocalStrings.current.siamsi
    val sets by viewModel.siamsiSets.collectAsStateWithLifecycle()
    val selected by viewModel.selectedSet.collectAsStateWithLifecycle()
    val prayer by viewModel.prayer.collectAsStateWithLifecycle()
    val limitReached by viewModel.limitReached.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onPageOpened()
        // The journal's "draw again" comes with the set already chosen.
        initialSetId?.let(viewModel::onSetSelected)
    }
    LaunchedEffect(viewModel) {
        viewModel.navigation.collect { if (it is SiamSiNav.Draw) onDraw(it.route) }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()
        onPauseOrDispose { }
    }
    prayer?.let { route ->
        val set = sets.firstOrNull { it.id == route.setId }
        PrayerDialog(
            prayer = LocalStrings.current.prayer.siamsi(set?.name ?: strings.titleSiamsi),
            confirm = LocalStrings.current.prayer.prayedSiamsi,
            onPrayed = viewModel::onPrayed,
            onDismiss = viewModel::onPrayerDismissed,
        )
    }
    if (limitReached) {
        AlertDialog(
            onDismissRequest = viewModel::onLimitDismissed,
            title = { Text(strings.gateLimit, style = MaterialTheme.typography.titleMedium) },
            text = { Text(strings.limitBody, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = viewModel::onLimitDismissed) { Text(strings.limitOk, color = ZenColors.BambooDeep) } },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.onLimitDismissed()
                    onOpenPaywall()
                }) { Text(strings.limitPremium, color = ZenColors.InkSoft) }
            },
        )
    }

    val (field, sheet) = warmColors()
    Column(Modifier.fillMaxSize().background(field)) {
        Column(Modifier.statusBarsPadding().padding(horizontal = ZenSpacing.screen)) {
            WarmTopBar(title = strings.titleSiamsi, onBack = onBack)
            Row(Modifier.fillMaxWidth().padding(top = ZenSpacing.sm, bottom = ZenSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        strings.setSheetTitle,
                        style = MaterialTheme.typography.displaySmall,
                        color = ZenColors.CinnabarRed,
                        modifier = Modifier.semantics { heading() },
                    )
                    Text(strings.pickCaption, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack.copy(alpha = 0.72f))
                }
                FloatingArt(Modifier.size(width = 96.dp, height = 120.dp), phaseMillis = 600) {
                    Illustration(path = ArtPaths.SIAMSI, contentDescription = null, modifier = Modifier.fillMaxSize()) {
                        SmallCylinder(height = 112.dp, modifier = Modifier.rotate(8f))
                    }
                }
            }
        }
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(WarmSheetShape)
                .background(sheet)
                .navigationBarsPadding(),
        ) {
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = ZenSpacing.screen)
                    .padding(top = ZenSpacing.lg),
            ) {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(ZenSpacing.sm + 4.dp)) {
                    sets.forEach { set ->
                        SetCard(set, selected = set.id == selected?.id, onClick = { viewModel.onSetSelected(set.id) })
                    }
                }
                Spacer(Modifier.height(ZenSpacing.md))
                Text(
                    strings.setSheetSubtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZenColors.InkSoft,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(ZenSpacing.md))
            }
            ZenPrimaryButton(
                text = if (selected == null) strings.pickFirst else strings.startDraw,
                onClick = viewModel::onStart,
                enabled = selected != null,
                modifier = Modifier.fillMaxWidth().padding(horizontal = ZenSpacing.screen, vertical = ZenSpacing.md),
            )
        }
    }
}

/** A set to draw from: its name, its source and number of slips, and a radio mark. The chosen one lifts, edged in cinnabar. */
@Composable
private fun SetCard(set: SiamSiSet, selected: Boolean, onClick: () -> Unit) {
    val strings = LocalStrings.current.siamsi
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (selected) Modifier.shadow(8.dp, shape, ambientColor = ZenColors.CardShadow, spotColor = ZenColors.CardShadow) else Modifier)
            .clip(shape)
            .background(ZenColors.Card)
            .then(if (selected) Modifier.border(1.5.dp, ZenColors.CinnabarRed, shape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 88.dp)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioMark(selected)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(set.name, style = MaterialTheme.typography.titleMedium, color = ZenColors.InkBlack)
            Text(strings.setSource(set.sourceTitle, set.count), style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft)
        }
    }
}

@Composable
private fun RadioMark(selected: Boolean) {
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .border(1.5.dp, if (selected) ZenColors.CinnabarRed else ZenColors.current.outline, CircleShape)
            .padding(5.dp)
            .clip(CircleShape)
            .background(if (selected) ZenColors.CinnabarRed else Color.Transparent),
    )
}

/** The Siam Si screen's cylinder drawn small and still, standing in for the 3D cylinder until it ships. */
@Composable
internal fun SmallCylinder(height: Dp, modifier: Modifier = Modifier) {
    // The cylinder lays itself out at its full size; it is scaled down to [height] here.
    val full = 370.dp
    val scale = height / full
    Box(modifier.size(width = height * 0.62f, height = height), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .requiredSize(width = 240.dp, height = full)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clearAndSetSemantics { },
        ) {
            SiamSiCylinder(shaking = false, onHoldChange = {})
        }
    }
}
