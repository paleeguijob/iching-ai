package com.iching.ai.feature.reading

import com.iching.ai.ui.components.SageAvatar
import com.iching.ai.ui.theme.ZenSpacing
import com.iching.ai.ui.components.TermLabel
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.components.ZenCardDivider
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.oracle.ReadingSection
import com.iching.ai.domain.oracle.parseReading
import com.iching.ai.ui.components.CinnabarSeal
import com.iching.ai.ui.components.HexagramFigure
import com.iching.ai.ui.components.InkDivider
import com.iching.ai.ui.components.SectionLabel
import com.iching.ai.ui.components.TypewriterText
import com.iching.ai.ui.strings.meaning
import com.iching.ai.ui.strings.shortName
import com.iching.ai.ui.strings.LocalAppLanguage
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.ReadingStrings
import com.iching.ai.ui.strings.formatDate
import com.iching.ai.ui.strings.formatNumber
import com.iching.ai.ui.strings.formatTime
import com.iching.ai.ui.theme.ZenColors

/** Question header plus the primary → relating hexagram pair. */
@Composable
fun CastSummary(
    question: String,
    lines: List<LineType>,
    primary: Hexagram,
    relating: Hexagram?,
    createdAtMillis: Long?,
    modifier: Modifier = Modifier,
    onHexagramClick: ((Int) -> Unit)? = null,
) {
    val strings = LocalStrings.current.reading
    val lang = LocalAppLanguage.current
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        if (createdAtMillis != null && createdAtMillis > 0) {
            Text(
                "${formatDate(createdAtMillis, lang)} · ${formatTime(createdAtMillis, lang)}",
                style = MaterialTheme.typography.labelMedium,
                color = ZenColors.InkFaint,
            )
            Spacer(Modifier.height(10.dp))
        }
        Text(
            if (question.isBlank()) strings.unspokenQuestion else "“$question”",
            style = MaterialTheme.typography.titleMedium.copy(fontStyle = FontStyle.Italic),
            color = ZenColors.InkSoft,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
        Spacer(Modifier.height(ZenSpacing.lg))
        ZenCard(contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.Center) {
                HexagramCard(primary, lines, label = strings.primaryLabel, explanation = LocalStrings.current.divination.termPrimaryMeaning, onClick = onHexagramClick)
                if (relating != null) {
                    Icon(
                        Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = strings.changesInto,
                        tint = ZenColors.CinnabarRed.copy(alpha = 0.7f),
                        // Level with the middle of the hexagram figures.
                        modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 64.dp).size(20.dp),
                    )
                    HexagramCard(relating, null, label = strings.relatingLabel, explanation = LocalStrings.current.divination.termRelatingMeaning, onClick = onHexagramClick)
                }
            }
        }
    }
}

@Composable
private fun HexagramCard(hexagram: Hexagram, lines: List<LineType>?, label: String, explanation: String, onClick: ((Int) -> Unit)?) {
    val lang = LocalAppLanguage.current
    Column(
        Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable { onClick(hexagram.id) } else Modifier)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TermLabel(label, explanation, style = MaterialTheme.typography.labelSmall, color = ZenColors.BambooDeep)
        Spacer(Modifier.height(6.dp))
        HexagramFigure(
            pattern = hexagram.pattern,
            lines = lines,
            lineWidth = 74.dp,
            lineHeight = 9.dp,
            gap = 8.dp,
        )
        Spacer(Modifier.height(12.dp))
        Text(hexagram.nameCn, style = MaterialTheme.typography.headlineMedium, color = ZenColors.InkBlack)
        Text(
            "${formatNumber(hexagram.id, lang)} · ${hexagram.shortName(lang)}",
            style = MaterialTheme.typography.titleSmall,
            color = ZenColors.InkBlack,
        )
        val meaning = hexagram.meaning(lang)
        if (meaning.isNotEmpty()) {
            Text(
                meaning,
                style = MaterialTheme.typography.bodySmall,
                color = ZenColors.InkSoft,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
        }
    }
}

internal data class SheetHeader(val label: String, val showAiBadge: Boolean)

/** Scripture-only readings are the book's own words; everything else is the hermit's and is marked AI. */
internal fun sheetHeader(source: InterpretationSource?, strings: ReadingStrings): SheetHeader =
    if (source == InterpretationSource.SCRIPTURE) SheetHeader(strings.sheetScripture, showAiBadge = false)
    else SheetHeader(strings.sheetHermit, showAiBadge = true)

/**
 * The hermit's words on a plain paper sheet with a cinnabar rule along the top.
 * [animate] types the text out; the seal appears once [isComplete].
 */
@Composable
fun OracleSheet(
    text: String,
    isComplete: Boolean,
    animate: Boolean,
    source: InterpretationSource?,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current.reading
    var revealed by rememberSaveable { mutableStateOf(!animate) }
    // Asking the hermit again clears the text: the seal waits for the new words too.
    if (text.isEmpty() && animate) revealed = false
    val header = sheetHeader(source, strings)
    val parts = remember(text) { parseReading(text) }
    var messageRevealed by rememberSaveable { mutableStateOf(!animate) }
    if (text.isEmpty() && animate) messageRevealed = false
    ZenCard(
        modifier = modifier.animateContentSize(tween(300)),
        accentTop = true,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (header.showAiBadge) {
                SageAvatar()
                Spacer(Modifier.width(10.dp))
            }
            SectionLabel(header.label, color = ZenColors.CinnabarRed, modifier = Modifier.weight(1f))
            if (header.showAiBadge) {
                Text(
                    "AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = ZenColors.InkFaint,
                    modifier = Modifier
                        .border(1.dp, ZenColors.current.outlineVariant, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 1.dp),
                )
            }
        }
        Spacer(Modifier.height(ZenSpacing.md))
        if (text.isEmpty()) {
            Text(
                strings.hermitStudying,
                style = MaterialTheme.typography.bodyLarge.copy(fontStyle = FontStyle.Italic),
                color = ZenColors.InkFaint,
            )
        } else {
            if (parts.message.isNotEmpty()) {
                TypewriterText(
                    text = parts.message,
                    animate = animate,
                    style = MaterialTheme.typography.bodyLarge,
                    onRevealed = {
                        // Called whenever the typing catches up with the stream; the message is only finished
                        // once a card has started after it or the reading is complete.
                        if (parts.sections.isNotEmpty() || isComplete) messageRevealed = true
                        if (isComplete) revealed = true
                    },
                )
            } else if (isComplete) {
                revealed = true
            }
            // Cards wait for the message to finish typing, then arrive one by one as the stream brings them.
            AnimatedVisibility(
                visible = parts.sections.isNotEmpty() && (!animate || messageRevealed || parts.message.isEmpty()),
                enter = fadeIn(tween(500)),
            ) {
                ReadingSectionRows(parts.sections, Modifier.padding(top = ZenSpacing.md))
            }
        }
        AnimatedVisibility(
            visible = isComplete && revealed,
            enter = fadeIn(tween(900)) + scaleIn(tween(500), initialScale = 1.6f),
            modifier = Modifier.align(Alignment.End),
        ) {
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                CinnabarSeal(text = "武當", size = 44.dp)
            }
        }
    }
}

/** The reading's cards, laid out like the Siam Si topic rows: heading on the left, its words beside it. */
@Composable
private fun ReadingSectionRows(sections: List<ReadingSection>, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current.reading
    Column(modifier.animateContentSize(tween(300))) {
        sections.forEach { section ->
            ZenCardDivider()
            Row(Modifier.padding(vertical = 11.dp), verticalAlignment = Alignment.Top) {
                Text(
                    strings.sectionTitle(section),
                    style = MaterialTheme.typography.labelMedium,
                    color = ZenColors.InkBlack,
                    modifier = Modifier.width(92.dp),
                )
                Text(section.text, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Required by App Store / Google Play rules for generative AI: label the content and offer a report button. */
@Composable
fun AiContentLabel(source: InterpretationSource?, onReport: (() -> Unit)?, reported: Boolean = false, label: String? = null) {
    val strings = LocalStrings.current.reading
    Column(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label ?: if (source == InterpretationSource.AI) {
                strings.aiDisclaimer
            } else {
                strings.scriptureDisclaimer
            },
            style = MaterialTheme.typography.labelSmall,
            color = ZenColors.InkFaint,
            textAlign = TextAlign.Center,
        )
        if (onReport != null) {
            TextButton(onClick = onReport, enabled = !reported) {
                Icon(Icons.Outlined.Info, null, tint = ZenColors.InkFaint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (reported) strings.reported else strings.reportAction,
                    style = MaterialTheme.typography.labelSmall,
                    color = ZenColors.InkFaint,
                )
            }
        }
    }
}

/** Collapsible original scripture: judgment, image and the changing lines. */
@Composable
fun ScriptureSection(primary: Hexagram, relating: Hexagram?, changingPositions: List<Int>) {
    val strings = LocalStrings.current.reading
    val lang = LocalAppLanguage.current
    var expanded by rememberSaveable { mutableStateOf(false) }
    ZenCard(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(strings.scriptureTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = ZenColors.InkSoft)
        }
        AnimatedVisibility(expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(bottom = 16.dp)) {
                ScriptureBlock(strings.judgment, primary.judgment)
                ScriptureBlock(strings.image, primary.image)
                changingPositions.forEach { position ->
                    ScriptureBlock(LocalStrings.current.library.linePosition(position), primary.lines[position - 1], accent = ZenColors.CinnabarRed)
                }
                if (changingPositions.size == 6) primary.allLines?.let { ScriptureBlock(strings.allLinesChange, it, ZenColors.CinnabarRed) }
                relating?.let { ScriptureBlock(strings.relatingHeading(it.shortName(lang)), it.judgment, ZenColors.BambooDeep) }
            }
        }
    }
}

@Composable
fun ScriptureBlock(title: String, body: String, accent: Color = ZenColors.BambooDeep) {
    Column {
        SectionLabel(title, color = accent)
        Spacer(Modifier.height(6.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = ZenColors.InkBlack)
    }
}
