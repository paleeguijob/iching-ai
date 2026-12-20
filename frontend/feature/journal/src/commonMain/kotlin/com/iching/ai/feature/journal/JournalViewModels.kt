package com.iching.ai.feature.journal

import com.iching.ai.domain.wish.SaveWishStatusUseCase
import com.iching.ai.domain.wish.WishBadge
import com.iching.ai.domain.wish.daysBetween
import com.iching.ai.domain.wish.fulfilled
import com.iching.ai.domain.wish.notYet
import com.iching.ai.domain.wish.toggleTask
import com.iching.ai.domain.wish.wishDay
import com.iching.ai.domain.wish.wishTaskEvent
import com.iching.ai.domain.wish.wishTasks
import com.iching.ai.domain.wish.withdrawn
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.wishBadge
import com.iching.ai.domain.wish.wishReadExpired
import com.iching.ai.navigation.WishRoute
import com.iching.ai.navigation.JournalEntryRoute
import com.iching.ai.navigation.WishFulfilledRoute
import com.iching.ai.ui.strings.WishStrings
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.repository.SiamSiRepository
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.siamsi.SiamSiLevel
import com.iching.ai.domain.siamsi.SiamSiPick
import com.iching.ai.domain.siamsi.SiamSiSet
import com.iching.ai.domain.siamsi.SiamSiStick
import com.iching.ai.domain.usecase.DeleteReadingUseCase
import com.iching.ai.domain.usecase.FilterJournalUseCase
import com.iching.ai.domain.usecase.GetHexagramsUseCase
import com.iching.ai.domain.usecase.GetReadingUseCase
import com.iching.ai.domain.usecase.ObserveJournalUseCase
import com.iching.ai.domain.usecase.SaveOutcomeUseCase
import com.iching.ai.navigation.DivinationRoute
import com.iching.ai.navigation.IChingRoute
import com.iching.ai.navigation.PuaRoute
import com.iching.ai.navigation.SiamSiPickRoute
import com.iching.ai.navigation.SiamSiRoute
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.ui.strings.displayName
import com.iching.ai.ui.strings.formatNumber
import com.iching.ai.session.AppSession
import com.iching.ai.ui.strings.AppLanguageHolder
import com.iching.ai.ui.strings.CommonStrings
import com.iching.ai.ui.strings.JournalStrings
import com.iching.ai.ui.strings.answer
import com.iching.ai.ui.strings.formatMonth
import com.iching.ai.ui.strings.stringsFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Clock

/** A journal row: an I Ching cast has its [primary] hexagram; a Siam Si draw has [siamsi], a moon-block rite [pua]. */
data class JournalEntry(
    val reading: Reading,
    val primary: Hexagram?,
    val relating: Hexagram?,
    val siamsi: SiamSiJournal? = null,
    val pua: PuaRite? = null,
) {
    /** Set on a wish from the wish rite, which also has its cast in [primary]. */
    val wish: WishInfo? get() = reading.wish
}

/** A Siam Si reading in the journal. [set] and [stick] are null when that set is no longer on the device. */
data class SiamSiJournal(val pick: SiamSiPick, val set: SiamSiSet?, val stick: SiamSiStick?, val label: String)

enum class JournalFilter { ALL, ICHING, SIAMSI, WISH, PUA }

fun filterJournal(readings: List<Reading>, filter: JournalFilter): List<Reading> = when (filter) {
    JournalFilter.ALL -> readings
    JournalFilter.ICHING -> readings.filter { it.siamsi == null && it.pua == null && it.wish == null }
    JournalFilter.SIAMSI -> readings.filter { it.siamsi != null }
    JournalFilter.WISH -> readings.filter { it.wish != null }
    JournalFilter.PUA -> readings.filter { it.pua != null }
}

/** "Guanyin slip 17 · Good · Interpreted" in the language of [strings]; [level] is null when the slip itself is no longer on the device. */
fun siamsiRowLabel(
    strings: JournalStrings,
    common: CommonStrings,
    setName: String,
    number: Int,
    level: SiamSiLevel?,
    labelOrig: String?,
    hasInterpretation: Boolean,
): String = strings.siamsiRow(setName, number, labelOrig, level?.let(common::level), hasInterpretation)

/** The row for [reading], or null for a cast whose hexagram cannot be found. */
fun journalEntry(reading: Reading, hexagrams: Map<Int, Hexagram>, sets: Map<String, SiamSiSet>, strings: JournalStrings, common: CommonStrings): JournalEntry? {
    reading.pua?.let { return JournalEntry(reading, primary = null, relating = null, pua = PuaRite.of(it, reading.puaSaks, reading.puaMode)) }
    val pick = reading.siamsi
    if (pick != null) {
        val set = sets[pick.setId]
        val stick = set?.sticks?.firstOrNull { it.number == pick.number }
        val label = siamsiRowLabel(strings, common, set?.name ?: pick.setId, pick.number, stick?.level, stick?.labelOrig, reading.interpretation.isNotBlank())
        return JournalEntry(reading, primary = null, relating = null, siamsi = SiamSiJournal(pick, set, stick, label))
    }
    val primary = hexagrams[reading.primaryId] ?: return null
    return JournalEntry(reading, primary, reading.relatingId?.let(hexagrams::get))
}

/**
 * Where the "Interpret" action in the journal leads for a slip not interpreted yet: back to the slip, on its saved row
 * (and server reading, so a stream cut off by leaving the screen resumes without paying again).
 */
fun siamsiInterpretRoute(reading: Reading): SiamSiRoute? {
    val pick = reading.siamsi ?: return null
    if (reading.interpretation.isNotBlank()) return null
    return SiamSiRoute(pick.setId, reading.question, reading.category?.wire, journalId = reading.id)
}

/** The sets the journal's Siam Si readings come from, loaded once each; missing ones are left out. */
private suspend fun setsFor(readings: List<Reading>, repository: SiamSiRepository): Map<String, SiamSiSet> =
    readings.mapNotNull { it.siamsi?.setId }.distinct().mapNotNull { repository.set(it) }.associateBy { it.id }

/** One month of the timeline, newest first, with its heading. */
data class JournalMonth(val label: String, val entries: List<JournalEntry>)

/** The months of [entries] that [filter] keeps, newest first, each under its heading. */
fun journalMonths(entries: List<JournalEntry>, filter: JournalFilter, lang: AppLanguage): List<JournalMonth> =
    entries
        .filter {
            when (filter) {
                JournalFilter.ALL -> true
                JournalFilter.ICHING -> it.siamsi == null && it.pua == null && it.wish == null
                JournalFilter.SIAMSI -> it.siamsi != null
                JournalFilter.WISH -> it.wish != null
                JournalFilter.PUA -> it.pua != null
            }
        }
        .groupBy { formatMonth(it.reading.createdAtMillis, lang) }
        .map { (label, list) -> JournalMonth(label, list) }

/** How far a reading has come, shown as the coloured line of its row. */
enum class JournalStatus { GUIDED, HERMIT_WAITING, SCRIPTURE, SLIP_INTERPRETED, SLIP_WAITING, PUA, WISH }

/** What the pill at the end of a row does. */
sealed interface JournalAction {
    /** Cast again on the same question, through the I Ching page so the prayer and the day's quota still apply. */
    data class AskAgain(val route: IChingRoute) : JournalAction

    /** The hermit has not spoken on this cast yet: pick it up without paying again. */
    data class HearHermit(val route: DivinationRoute) : JournalAction

    /** Draw again from the same Siam Si set. */
    data class DrawAgain(val route: SiamSiPickRoute) : JournalAction

    /** The slip has no interpretation yet. */
    data class Interpret(val route: SiamSiRoute) : JournalAction

    /** Toss the moon blocks again, on the same question asked the same way. */
    data class TossAgain(val route: PuaRoute) : JournalAction

    /** A wish cast but not paid for: back to screen 8 on the same cast, within the seven days. */
    data class HearSage(val route: WishRoute) : JournalAction

    /** The reminder came round: open the wish so the seeker can say whether it came true. */
    data class AnswerWish(val route: JournalEntryRoute) : JournalAction

    /** The wish came true and the thanks are still to be given. */
    data class GiveThanks(val route: WishFulfilledRoute) : JournalAction
}

fun journalStatus(entry: JournalEntry): JournalStatus {
    val reading = entry.reading
    if (entry.pua != null) return JournalStatus.PUA
    if (entry.wish != null) return JournalStatus.WISH
    if (entry.siamsi != null) return if (reading.interpretation.isNotBlank()) JournalStatus.SLIP_INTERPRETED else JournalStatus.SLIP_WAITING
    return when {
        reading.source != InterpretationSource.SCRIPTURE -> JournalStatus.GUIDED
        reading.serverId != null -> JournalStatus.HERMIT_WAITING
        else -> JournalStatus.SCRIPTURE
    }
}

/** The row's pill, or null where there is nothing to carry on: a year reading, or a slip whose set is gone. */
fun journalAction(entry: JournalEntry, now: Long = Clock.System.now().toEpochMilliseconds()): JournalAction? {
    val reading = entry.reading
    entry.pua?.let {
        return JournalAction.TossAgain(PuaRoute(reading.question, reading.category?.takeIf { c -> c.pickable }?.wire, it.mode.name))
    }
    entry.wish?.let { wish ->
        // A wish's row carries on only where the seeker has something to do: hear the sage on an unpaid cast within
        // the seven days, answer the reminder, or give thanks.
        return when {
            wish.status == WishStatus.CAST ->
                JournalAction.HearSage(WishRoute(journalId = reading.id)).takeIf { !wishReadExpired(reading.createdAtMillis, now) }
            wish.status == WishStatus.FULFILLED -> JournalAction.GiveThanks(WishFulfilledRoute(reading.id))
            wishBadge(wish, now) == WishBadge.ASK -> JournalAction.AnswerWish(JournalEntryRoute(reading.id))
            else -> null
        }
    }
    val slip = entry.siamsi
    if (slip != null) {
        siamsiInterpretRoute(reading)?.takeIf { slip.set != null }?.let { return JournalAction.Interpret(it) }
        return slip.set?.let { JournalAction.DrawAgain(SiamSiPickRoute(it.id)) }
    }
    if (reading.yearOf != null) return null
    if (journalStatus(entry) == JournalStatus.HERMIT_WAITING) {
        return JournalAction.HearHermit(DivinationRoute(reading.question, reading.category?.wire, resumeId = reading.id))
    }
    return JournalAction.AskAgain(IChingRoute(reading.question, reading.category?.takeIf { it.pickable }?.wire))
}

/** Whether "did it come true?" makes sense: not for a laugh or a rite left halfway, which answered nothing. */
fun hasOutcomeQuestion(entry: JournalEntry): Boolean {
    val rite = entry.pua ?: return true
    return rite.outcome == PuaOutcome.YES || rite.outcome == PuaOutcome.NO
}

/** The status line of a wish's row; never the wish itself, which a screen reader would read aloud with it. */
fun wishStatusLabel(entry: JournalEntry, now: Long, strings: WishStrings): String {
    val wish = entry.wish ?: return ""
    return when (wishBadge(wish, now)) {
        WishBadge.UNPAID -> if (wishReadExpired(entry.reading.createdAtMillis, now)) strings.statusExpired else strings.statusUnpaid
        WishBadge.WAITING -> {
            val tasks = wishTasks(entry.reading)
            if (tasks == null || tasks.count == 0) strings.statusWaiting else "${strings.statusWaiting} · ${strings.waitingProgress(tasks.count, tasks.actions.size)}"
        }
        WishBadge.ASK -> if (wish.status == WishStatus.FULFILLED) strings.statusFulfilled else strings.statusAsk
        WishBadge.THANKED -> strings.statusThanked
        WishBadge.WITHDRAWN -> strings.statusWithdrawn
    }
}

/** The wish as the row's title; a wish made in silence is named as one. */
fun wishRowTitle(entry: JournalEntry, strings: WishStrings): String =
    entry.reading.question.takeIf { it.isNotBlank() } ?: strings.silentWishTitle

private val THAI_DIGITS = "๐๑๒๓๔๕๖๗๘๙"

/** Lower case, with Thai digits read as Arabic ones, so "๔๓" and "43" find the same slip. */
private fun searchable(text: String): String =
    text.lowercase().map { c -> THAI_DIGITS.indexOf(c).takeIf { it >= 0 }?.let { '0' + it } ?: c }.joinToString("")

private fun journalHaystack(entry: JournalEntry, lang: AppLanguage, common: CommonStrings): String = searchable(
    buildList {
        add(entry.reading.question)
        listOfNotNull(entry.primary, entry.relating).forEach { h ->
            add(h.displayName(lang)); add(h.nameCn); add(h.pinyin); add(h.shortNameTh); add(h.nameEn); add(h.id.toString())
        }
        entry.siamsi?.let { s ->
            add(s.label); add(s.set?.name ?: s.pick.setId); add(s.pick.number.toString())
        }
        entry.pua?.let { r ->
            val pua = stringsFor(lang).pua
            add(pua.title); add(pua.rowTitle(r)); add(pua.answerLine(r))
            r.outcome?.let { add(pua.answer(it, entry.reading.category, entry.reading.question.isBlank(), entry.reading.createdAtMillis)) }
        }
        entry.reading.category?.let { add(common.category(it)); add(it.labelTh) }
        entry.wish?.let { add(stringsFor(lang).wish.category(it.category)); add(stringsFor(lang).wish.filterWish) }
    }.joinToString(" "),
)

/**
 * Whether [entry] answers the search [query]: its question, either hexagram (number, Chinese, Thai or English name),
 * the slip's set and number, or its topic. Every word of the query must appear somewhere.
 */
fun journalMatches(entry: JournalEntry, query: String, lang: AppLanguage, common: CommonStrings): Boolean {
    val words = searchable(query).split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return true
    val haystack = journalHaystack(entry, lang, common)
    return words.all { it in haystack }
}

sealed interface JournalUiState {
    data object Loading : JournalUiState

    /**
     * [entries] are the readings the plan shows, after the search and the topic chip; [shownCount] counts them
     * before either. [hiddenCount] older readings are kept on the device but shown only to Premium members.
     * [categories] are the topics the shown readings have, for the chips.
     */
    data class Loaded(
        val entries: List<JournalEntry>,
        val shownCount: Int,
        val hiddenCount: Int,
        val journalDays: Int?,
        val categories: List<QuestionCategory> = emptyList(),
        /** Whether any reading, before the search and the chip, is a wish: the wish tab shows only then. */
        val hasWishes: Boolean = false,
        /** The same for moon-block tosses and their tab. */
        val hasPua: Boolean = false,
    ) : JournalUiState {
        val isEmpty: Boolean get() = shownCount == 0 && hiddenCount == 0
    }
}

class JournalViewModel(
    observeJournal: ObserveJournalUseCase,
    private val getHexagrams: GetHexagramsUseCase,
    private val deleteReading: DeleteReadingUseCase,
    private val filterJournal: FilterJournalUseCase,
    session: AppSession,
    private val siamsiSets: SiamSiRepository,
    private val languageHolder: AppLanguageHolder,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _category = MutableStateFlow<QuestionCategory?>(null)
    val category: StateFlow<QuestionCategory?> = _category.asStateFlow()

    private data class IndexedEntry(val entry: JournalEntry, val haystack: String)
    private data class JournalBase(
        val items: List<IndexedEntry>,
        val hiddenCount: Int,
        val journalDays: Int?,
        val categories: List<QuestionCategory>,
        val hasWishes: Boolean,
        val hasPua: Boolean,
    )

    private val base = combine(observeJournal(), session.status, languageHolder.language) { readings, status, lang ->
        val strings = stringsFor(lang)
        val byId = getHexagrams().associateBy { it.id }
        val sets = setsFor(readings, siamsiSets)
        val (visible, hidden) = filterJournal(readings, status.journalDays, Clock.System.now().toEpochMilliseconds())
        val shown = visible.mapNotNull { journalEntry(it, byId, sets, strings.journal, strings.common) }
        JournalBase(
            items = shown.map { IndexedEntry(it, journalHaystack(it, lang, strings.common)) },
            hiddenCount = hidden,
            journalDays = status.journalDays,
            categories = shown.mapNotNull { it.reading.category }.distinct().sortedBy { it.ordinal },
            hasWishes = shown.any { it.wish != null },
            hasPua = shown.any { it.pua != null },
        )
    }

    val state: StateFlow<JournalUiState> = combine(base, _query, _category) { current, query, category ->
        val words = searchable(query).split(' ').filter { it.isNotBlank() }
        val filtered = current.items.asSequence()
            .filter { category == null || it.entry.reading.category == category }
            .filter { item -> words.isEmpty() || words.all { it in item.haystack } }
            .map { it.entry }
            .toList()
        JournalUiState.Loaded(
            entries = filtered,
            shownCount = current.items.size,
            hiddenCount = current.hiddenCount,
            journalDays = current.journalDays,
            categories = current.categories,
            hasWishes = current.hasWishes,
            hasPua = current.hasPua,
        )
    }
        // Decoding and grouping every reading must not hold up the frame that opens this tab.
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), JournalUiState.Loading)

    fun onQueryChange(query: String) {
        _query.value = query
    }

    /** Picking the chip that is already on turns it off. */
    fun onCategorySelected(category: QuestionCategory?) {
        _category.value = if (_category.value == category) null else category
    }

    fun delete(id: Long) {
        viewModelScope.launch { deleteReading(id) }
    }
}

class JournalEntryViewModel(
    private val id: Long,
    private val getReading: GetReadingUseCase,
    private val getHexagrams: GetHexagramsUseCase,
    private val deleteReading: DeleteReadingUseCase,
    private val saveOutcome: SaveOutcomeUseCase,
    private val siamsiSets: SiamSiRepository,
    private val languageHolder: AppLanguageHolder,
    private val log: (String, Map<String, String>) -> Unit = { _, _ -> },
    private val saveWishStatus: SaveWishStatusUseCase? = null,
    private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _entry = MutableStateFlow<JournalEntry?>(null)
    val entry: StateFlow<JournalEntry?> = _entry.asStateFlow()

    private val _missing = MutableStateFlow(false)
    /** The reading is no longer in the journal (deleted, or another account's): its page has nothing to show. */
    val missing: StateFlow<Boolean> = _missing.asStateFlow()

    /** "ยังไม่สมหวัง" was just tapped: the page says when it will ask again. */
    private val _snoozed = MutableStateFlow(false)
    val snoozed: StateFlow<Boolean> = _snoozed.asStateFlow()

    /** Moves the wish on, logs `wish_outcome` (never the wish), then runs [then]. */
    private fun changeWish(outcome: String, change: (WishInfo, Long) -> WishInfo, then: () -> Unit = {}) {
        val current = _entry.value ?: return
        val save = saveWishStatus ?: return
        if (current.wish == null) return
        val at = now()
        viewModelScope.launch {
            val saved = save(current.reading.id) { change(it, at) } ?: return@launch
            // The server may have taken its time: tasks ticked meanwhile are on the page already and stay.
            _entry.update { e -> e?.copy(reading = e.reading.copy(wish = saved.wish?.copy(tasksDone = e.wish?.tasksDone.orEmpty()))) }
            log("wish_outcome", mapOf("outcome" to outcome, "days" to daysBetween(current.reading.createdAtMillis, at).toString()))
            then()
        }
    }

    /** "สมหวังแล้ว": then screen 11, for the thanks. */
    fun wishFulfilled(onDone: () -> Unit) = changeWish("fulfilled", { w, at -> w.fulfilled(at) }, onDone)

    fun wishNotYet() = changeWish("not_yet", { w, at -> w.notYet(at) }) { _snoozed.value = true }

    fun wishWithdrawn() = changeWish("withdrawn", { w, _ -> w.withdrawn() })

    /** Ticks or unticks one of the sage's things to do, shown at once and then saved. */
    fun toggleTask(index: Int) {
        val current = _entry.value ?: return
        val save = saveWishStatus ?: return
        val wish = current.wish ?: return
        if (wish.status != WishStatus.READ) return
        _entry.value = current.copy(reading = current.reading.copy(wish = wish.toggleTask(index)))
        viewModelScope.launch {
            val saved = save(current.reading.id) { it.toggleTask(index) } ?: return@launch
            val (name, params) = wishTaskEvent(saved, index, now())
            log(name, params)
        }
    }

    private var waitingLogged = false

    /** Counted once per page: the seeker came back while the wish waits. */
    private fun logWaiting(reading: Reading) {
        val wish = reading.wish ?: return
        if (waitingLogged || wish.status != WishStatus.READ) return
        waitingLogged = true
        log("wish_waiting_open", mapOf("days" to wishDay(wish.readAtMillis ?: reading.createdAtMillis, now()).toString(), "count" to (wishTasks(reading)?.count ?: 0).toString()))
    }

    /** Reads the entry from the device; called each time its page comes into view. */
    fun load() {
        viewModelScope.launch {
            val reading = getReading(id, languageHolder.language.value)
            if (reading == null) {
                _missing.value = true
                return@launch
            }
            val byId = getHexagrams().associateBy { it.id }
            _entry.value = journalEntry(reading, byId, setsFor(listOf(reading), siamsiSets), languageHolder.strings.journal, languageHolder.strings.common)
            logWaiting(reading)
        }
    }

    /** "Did it come true?" — saved on the device and, when the reading came from the server, there too. */
    fun setOutcome(outcome: Outcome?, note: String?) {
        val current = _entry.value ?: return
        val updated = current.reading.copy(outcome = outcome, outcomeNote = note?.trim()?.ifEmpty { null })
        _entry.value = current.copy(reading = updated)
        viewModelScope.launch { saveOutcome(updated) }
    }

    fun logEvent(name: String, params: Map<String, String>) = log(name, params)

    fun delete(onDone: () -> Unit) {
        val id = _entry.value?.reading?.id ?: return
        viewModelScope.launch {
            deleteReading(id)
            onDone()
        }
    }
}
