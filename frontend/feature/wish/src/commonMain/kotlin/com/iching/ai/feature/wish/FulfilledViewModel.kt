package com.iching.ai.feature.wish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.wish.keptVow
import com.iching.ai.domain.wish.daysBetween
import com.iching.ai.domain.wish.thanked
import com.iching.ai.platform.ZenSound
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Screen 11 as it stands: what was promised, how long the wish took, and whether the thanks are given. */
data class FulfilledUi(
    val category: WishCategory,
    val vow: WishVow?,
    val vowText: String?,
    val days: Int,
    val thanked: Boolean,
)

/** Screen 11: thanks for a wish that came true. No AI and no charge. Analytics get the days, never the wish. */
class FulfilledViewModel(
    private val journalId: Long,
    private val load: suspend (Long) -> Reading?,
    private val saveStatus: suspend (Long, (WishInfo) -> WishInfo) -> Reading?,
    private val log: (String, Map<String, String>) -> Unit,
    private val now: () -> Long,
    soundEnabled: Flow<Boolean> = flowOf(true),
) : ViewModel() {
    private val sound = WishSounds(soundEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true))
    /** The chime when the thanks are given. */
    val sounds: SharedFlow<ZenSound> = sound.played

    private val _state = MutableStateFlow<FulfilledUi?>(null)
    val state: StateFlow<FulfilledUi?> = _state.asStateFlow()
    private var lighting = false

    private val _missing = MutableStateFlow(false)
    /** The wish is no longer in the journal: its page has nothing to show. */
    val missing: StateFlow<Boolean> = _missing.asStateFlow()

    init {
        viewModelScope.launch {
            val row = load(journalId)
            val wish = row?.wish
            if (wish == null) {
                _missing.value = true
                return@launch
            }
            _state.value = FulfilledUi(
                category = wish.category,
                vow = wish.keptVow,
                vowText = wish.vowText,
                days = daysBetween(row.createdAtMillis, wish.fulfilledAtMillis ?: now()),
                thanked = wish.status == WishStatus.THANKED,
            )
        }
    }

    internal fun track(name: String, params: Map<String, String>) = log(name, params)

    /** "จุดธูปขอบคุณ": closes the wish as thanked, once. */
    fun lightThanks() {
        val ui = _state.value ?: return
        if (ui.thanked || lighting) return
        lighting = true
        viewModelScope.launch {
            if (saveStatus(journalId) { it.thanked(now()) } == null) {
                _missing.value = true
                return@launch
            }
            _state.value = ui.copy(thanked = true)
            sound.play(ZenSound.WIND_CHIME)
            log("wish_outcome", mapOf("outcome" to "thanked", "days" to ui.days.toString()))
        }
    }
}
