package com.iching.ai.feature.siamsi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.data.siamsi.BUNDLED_SIAMSI_SETS
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.SiamSiStatus
import com.iching.ai.domain.repository.SiamSiRepository
import com.iching.ai.domain.siamsi.DivinationMode
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.domain.siamsi.SiamSiSetRef
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.ui.strings.AppLanguageHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Where the Siam Si page goes once the seeker has prayed. */
sealed interface SiamSiNav {
    data class Draw(val route: SiamSiRoute) : SiamSiNav
}

/** What an offline launch assumes when the server last said Siam Si was on: the bundled sets, the free quota. */
private val OFFLINE_STATUS = SiamSiStatus(enabled = true, sets = BUNDLED_SIAMSI_SETS.map { SiamSiSetRef(it, 1) }, drawsPerDay = 1)

/** False for the placeholder the session holds until the server's first answer (and again after sign-out). */
private val AccountStatus.answered: Boolean get() = this !== AccountStatus.UNKNOWN_FREE

/**
 * Siam Si before the draw: whether Home shows it, and the page where the seeker picks a set (starting on the one
 * drawn from last time), prays, and starts the draw.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SiamSiHomeViewModel(
    observeSettings: ObserveSettingsUseCase,
    private val updateSettings: UpdateSettingsUseCase,
    private val repository: SiamSiRepository,
    private val gate: SiamSiDrawGate,
    status: StateFlow<AccountStatus>,
    online: StateFlow<Boolean>,
    private val log: (String, Map<String, String>) -> Unit,
    languageHolder: AppLanguageHolder,
) : ViewModel() {
    private val settings = observeSettings()

    /**
     * The server's word once it has answered; before that (offline, or online but still waiting), what it said
     * last time, so Home opens with the Siam Si card already in place instead of I Ching alone.
     */
    private val siamsi: Flow<SiamSiStatus> = combine(status, online, settings.map { it.siamsiLastEnabled }) { s, on, last ->
        if ((on && s.answered) || !last) s.siamsi else OFFLINE_STATUS
    }.distinctUntilChanged()

    /** The sets the seeker can pick from; null until the first read of the device's copies finishes. */
    private val loadedSets: StateFlow<List<SiamSiSet>?> = combine(siamsi, languageHolder.language) { s, lang -> Triple(s.enabled, s.sets, lang) }
        .distinctUntilChanged()
        // The sets already on the device first, so a slow download never hides Siam Si; then the fresh list.
        // A language change reloads them, since English shows only the sets with a complete English file.
        .flatMapLatest { (enabled, refs, _) ->
            flow {
                if (!enabled) {
                    emit(emptyList())
                    return@flow
                }
                emit(repository.local(refs))
                emit(repository.available(refs))
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val siamsiSets: StateFlow<List<SiamSiSet>> = loadedSets.map { it.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * Home shows Siam Si only when the server allows it and at least one set is on the device. Reading the sets
     * takes a moment at launch, so until then a set bundled with the app stands in for them: the card is there
     * as soon as Home knows anything rather than sliding in beside I Ching. Null for the few frames before the
     * stored settings arrive, while it is not yet known; Home holds both cards back until then.
     */
    val enabled: StateFlow<Boolean?> = combine(siamsi, loadedSets) { s, sets ->
        sets?.isNotEmpty() ?: (s.enabled && s.sets.any { it.id in BUNDLED_SIAMSI_SETS })
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val selectedId = MutableStateFlow<String?>(null)

    /** The set picked on this visit: the one drawn from last time until the seeker picks another; null before any draw. */
    val selectedSet: StateFlow<SiamSiSet?> = combine(selectedId, siamsiSets) { id, sets -> sets.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The set drawn from last time, which the page marks as such; null before any draw. */
    val lastSetId: StateFlow<String?> = settings.map { it.siamsiSetId }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The sets that carry a "new" badge: recently added, and not drawn from yet. */
    val newSetIds: StateFlow<Set<String>> = combine(siamsiSets, settings.map { it.siamsiDrawnSetIds }.distinctUntilChanged()) { sets, drawn ->
        val today = gate.currentDay()
        sets.filter { it.isNew(today, drawn) }.mapTo(mutableSetOf()) { it.id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val _prayer = MutableStateFlow<SiamSiRoute?>(null)

    /** The draw waiting on the prayer dialog, or null when it is closed. */
    val prayer: StateFlow<SiamSiRoute?> = _prayer.asStateFlow()

    private val _limitReached = MutableStateFlow(false)

    /** Today's draws are used up: the page says so instead of opening the prayer. */
    val limitReached: StateFlow<Boolean> = _limitReached.asStateFlow()

    private val nav = Channel<SiamSiNav>(Channel.BUFFERED)
    val navigation: Flow<SiamSiNav> = nav.receiveAsFlow()

    private var starting = false

    init {
        viewModelScope.launch {
            // Only a real server answer is remembered: the placeholder before it says off and would wipe the memory.
            combine(status, online) { s, on -> if (on && s.answered) s.siamsi.enabled else null }.collect { enabledNow ->
                if (enabledNow != null) updateSettings { if (it.siamsiLastEnabled == enabledNow) it else it.copy(siamsiLastEnabled = enabledNow) }
            }
        }
    }

    /** Home's Siam Si card was tapped. */
    fun onChosenFromHome() {
        viewModelScope.launch { updateSettings { it.copy(divinationMode = DivinationMode.SIAMSI) } }
        log("siamsi_mode_selected", mapOf("mode" to DivinationMode.SIAMSI.wire))
    }

    private var visit: String? = null

    /**
     * The page opened: it starts on [setId], else on the set drawn from last time, unless one is picked first.
     * [visit] tells a new visit from the same page rebuilt around a prayer already open, which changes nothing.
     */
    fun onPageOpened(visit: String, setId: String? = null) {
        if (this.visit == visit) return
        this.visit = visit
        selectedId.value = null
        _prayer.value = null
        _limitReached.value = false
        starting = false
        setId?.let(::onSetSelected)
        viewModelScope.launch {
            val last = settings.first().siamsiSetId
            // A set handed in by the caller (the journal's "draw again") wins over the remembered one.
            if (selectedId.value == null) selectedId.value = last
        }
    }

    /** The page is in front again; the draw screen a prayer opened has closed. */
    fun onResumed() {
        starting = false
    }

    fun onSetSelected(id: String) {
        if (selectedId.value == id) return
        selectedId.value = id
        log("siamsi_set_selected", mapOf("set" to id))
    }

    /** Counts the draw (or finds today's used up), then asks for the prayer. Further taps wait for an answer. */
    fun onStart() {
        if (starting) return
        val set = selectedSet.value ?: return
        starting = true
        viewModelScope.launch {
            when (gate.requestDraw()) {
                DrawOutcome.Ready -> {
                    _prayer.value = SiamSiRoute(set.id, question = "")
                    log("prayer_shown", mapOf("placement" to "siamsi"))
                }
                DrawOutcome.LimitReached -> {
                    _limitReached.value = true
                    starting = false
                }
            }
        }
    }

    /** Prayed: the draw opens. The page ignores taps until it comes back ([onResumed]). */
    fun onPrayed() {
        val route = _prayer.value ?: return
        _prayer.value = null
        log("prayer_done", mapOf("placement" to "siamsi"))
        viewModelScope.launch {
            updateSettings {
                it.copy(siamsiSetId = route.setId, siamsiDrawnSetIds = (it.siamsiDrawnSetIds + route.setId).distinct())
            }
            nav.send(SiamSiNav.Draw(route))
        }
    }

    /** Not ready yet: the draw stays counted and pending, so the next start hands it back. */
    fun onPrayerDismissed() {
        if (_prayer.value == null) return
        _prayer.value = null
        starting = false
        log("prayer_dismissed", mapOf("placement" to "siamsi"))
    }

    fun onLimitDismissed() {
        _limitReached.value = false
    }
}
