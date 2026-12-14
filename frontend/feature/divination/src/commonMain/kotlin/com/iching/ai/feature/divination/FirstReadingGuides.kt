package com.iching.ai.feature.divination

import com.iching.ai.ui.strings.LocalStrings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.ui.components.ZenCard
import com.iching.ai.ui.theme.ZenColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Which plain-language notes this reading shows. Read once when the screen opens and kept when folding the
 * phone rebuilds it, so a note does not vanish halfway through the reading that marked it seen.
 */
@Stable
class FirstReadingGuides internal constructor(
    private val scope: CoroutineScope,
    private val update: UpdateSettingsUseCase,
    loaded: MutableState<Boolean>,
    cast: MutableState<Boolean>,
    reading: MutableState<Boolean>,
) {
    private var loaded by loaded
    var cast by cast
        private set
    var reading by reading
        private set

    internal suspend fun load(settings: Flow<AppSettings>) {
        if (loaded) return
        val now = settings.first()
        cast = !now.castGuideSeen
        reading = !now.readingGuideSeen
        loaded = true
    }

    /** The first full cast is done; later casts go without the notes. Leaving mid-cast keeps them. */
    internal fun onCastDone() {
        scope.launch { update { it.copy(castGuideSeen = true) } }
    }

    /** Seen once it shows: it stays on this reading until dismissed, and never comes back. */
    fun onReadingGuideShown() {
        scope.launch { update { it.copy(readingGuideSeen = true) } }
    }

    fun dismissReading() {
        reading = false
    }
}

@Composable
internal fun rememberFirstReadingGuides(castDone: Boolean): FirstReadingGuides {
    val observe = koinInject<ObserveSettingsUseCase>()
    val update = koinInject<UpdateSettingsUseCase>()
    val scope = rememberCoroutineScope()
    val loaded = rememberSaveable { mutableStateOf(false) }
    val cast = rememberSaveable { mutableStateOf(false) }
    val reading = rememberSaveable { mutableStateOf(false) }
    val guides = remember { FirstReadingGuides(scope, update, loaded, cast, reading) }
    LaunchedEffect(Unit) { guides.load(observe()) }
    LaunchedEffect(castDone, guides.cast) {
        if (castDone && guides.cast) guides.onCastDone()
    }
    return guides
}

/** Under the cast on a newcomer's first reading: what the one or two hexagrams mean and where the full text is. */
@Composable
internal fun HowToReadNote(hasRelating: Boolean, onDismiss: () -> Unit) {
    val strings = LocalStrings.current.divination
    val reading = LocalStrings.current.reading
    ZenCard(contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 4.dp)) {
        Column(Modifier.fillMaxWidth().padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(strings.howToReadTitle, style = MaterialTheme.typography.titleSmall, color = ZenColors.InkBlack)
            Term(reading.primaryLabel, strings.termPrimaryMeaning)
            if (hasRelating) {
                Term(reading.relatingLabel, strings.termRelatingMeaning)
            } else {
                Text(
                    strings.noChangingLines,
                    style = MaterialTheme.typography.bodySmall,
                    color = ZenColors.InkSoft,
                )
            }
            Text(
                strings.tapToReadFull,
                style = MaterialTheme.typography.bodySmall,
                color = ZenColors.InkSoft,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onDismiss) {
                Text(LocalStrings.current.common.gotIt, style = MaterialTheme.typography.labelLarge, color = ZenColors.BambooDeep)
            }
        }
    }
}

@Composable
private fun Term(term: String, meaning: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(color = ZenColors.BambooDeep)) { append(term) }
            append("  ")
            append(meaning)
        },
        style = MaterialTheme.typography.bodySmall,
        color = ZenColors.InkSoft,
    )
}
