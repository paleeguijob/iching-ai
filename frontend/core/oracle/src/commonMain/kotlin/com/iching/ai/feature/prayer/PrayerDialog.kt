package com.iching.ai.feature.prayer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iching.ai.platform.SpeechState
import com.iching.ai.platform.rememberSpeechPlayer
import com.iching.ai.ui.components.ZenPrimaryButton
import com.iching.ai.ui.components.ZenTextButton
import com.iching.ai.ui.components.ZenDialog
import com.iching.ai.ui.icons.AppIcons
import com.iching.ai.ui.layout.LocalWindowLayout
import com.iching.ai.ui.layout.PageDialog
import com.iching.ai.ui.layout.dialogBounds
import com.iching.ai.ui.strings.LocalStrings
import com.iching.ai.ui.strings.PrayerText
import com.iching.ai.ui.theme.ZenColors
import com.iching.ai.ui.theme.ZenSpacing

/**
 * The prayer said before every reading: the words to say, a voice that can read them aloud, and the button that
 * starts the toss or the shake. Closing it (button, Back, or a tap outside) spends nothing.
 */
@Composable
fun PrayerDialog(prayer: PrayerText, confirm: String, onPrayed: () -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current.prayer
    val player = rememberSpeechPlayer()
    val speech by player.state.collectAsStateWithLifecycle()
    var noVoice by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(player) { player.prepare() }
    DisposableEffect(player) { onDispose { player.stop() } }

    val content: @Composable () -> Unit = {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .fillMaxWidth()
                .background(ZenColors.PaperCream, RoundedCornerShape(24.dp))
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Incense()
            Spacer(Modifier.height(10.dp))
            Text(strings.title, style = MaterialTheme.typography.headlineMedium, color = ZenColors.InkBlack, textAlign = TextAlign.Center)
            Text(strings.how, style = MaterialTheme.typography.bodySmall, color = ZenColors.InkSoft, textAlign = TextAlign.Center)
            Spacer(Modifier.height(ZenSpacing.md))
            PrayerWords(prayer)
            Spacer(Modifier.height(ZenSpacing.md))
            val speaking = speech != SpeechState.IDLE
            OutlinedButton(
                onClick = {
                    if (speaking) player.stop() else player.speak(prayer.spoken, onUnavailable = { noVoice = true })
                },
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, ZenColors.current.outline),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = ZenColors.InkBlack),
            ) {
                Icon(
                    if (speaking) AppIcons.Stop else AppIcons.VolumeUp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(if (speaking) strings.listenStop else strings.listen, style = MaterialTheme.typography.labelLarge)
            }
            Spacer(Modifier.height(ZenSpacing.md))
            ZenPrimaryButton(
                text = confirm,
                onClick = {
                    player.stop()
                    onPrayed()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            ZenTextButton(strings.notReady, onClick = onDismiss)
        }
    }
    if (dialogBounds(LocalWindowLayout.current) != null) {
        PageDialog(onDismiss, content = content)
    } else {
        Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false), content = content)
    }

    if (noVoice) {
        val divination = LocalStrings.current.divination
        ZenDialog(
            title = divination.noVoiceTitle,
            body = divination.noVoiceBody,
            confirmLabel = divination.openSettings,
            onConfirm = {
                noVoice = false
                player.openVoiceSettings()
            },
            dismissLabel = divination.notNow,
            onDismissRequest = { noVoice = false },
        )
    }
}

/** The words on a paper panel; the parts the seeker fills in themselves are in cinnabar. */
@Composable
private fun PrayerWords(prayer: PrayerText) {
    val blank = ZenColors.CinnabarRed
    val text = buildAnnotatedString {
        prayer.lines.forEachIndexed { i, line ->
            if (i > 0) append("\n")
            line.forEach { part ->
                if (part.blank) withStyle(SpanStyle(color = blank)) { append(part.text) } else append(part.text)
            }
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp),
        color = ZenColors.InkBlack,
        modifier = Modifier
            .fillMaxWidth()
            .background(ZenColors.Scroll, RoundedCornerShape(14.dp))
            .border(1.dp, ZenColors.ScrollEdge, RoundedCornerShape(14.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

/** A stick of incense seen from above the dialog: a thin rising line over a slowly breathing ember. */
@Composable
private fun Incense() {
    val glow = rememberInfiniteTransition(label = "ember").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Reverse),
        label = "ember",
    )
    val smoke = ZenColors.InkFaint
    val ember = ZenColors.CinnabarSoft
    Spacer(
        Modifier
            .size(width = 16.dp, height = 34.dp)
            .drawWithCache {
                val x = size.width / 2
                val stickEndY = size.height - 6.dp.toPx()
                val emberCenter = Offset(x, size.height - 4.dp.toPx())
                val smokeBrush = Brush.verticalGradient(listOf(Color.Transparent, smoke.copy(alpha = 0.7f)), endY = stickEndY)
                val strokeWidth = 2.dp.toPx()
                val haloRadius = 7.dp.toPx()
                val coreRadius = 3.dp.toPx()
                onDrawBehind {
                    val g = glow.value
                    drawLine(
                        smokeBrush,
                        start = Offset(x, 0f),
                        end = Offset(x, stickEndY),
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(ember.copy(alpha = 0.25f * g), radius = haloRadius, center = emberCenter)
                    drawCircle(ember.copy(alpha = g), radius = coreRadius, center = emberCenter)
                }
            },
    )
}
