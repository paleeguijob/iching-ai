package com.iching.ai.feature.wish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.CoinFace
import com.iching.ai.domain.model.CoinToss
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.domain.repository.ApiException
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.LimitReason
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.tossPua
import com.iching.ai.domain.wish.Festival
import com.iching.ai.domain.wish.Offering
import com.iching.ai.domain.wish.RiteStep
import com.iching.ai.domain.wish.WishCast
import com.iching.ai.domain.wish.WishCastResult
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishPayState
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.reminderMonths
import com.iching.ai.domain.wish.toggleTask
import com.iching.ai.domain.wish.wire
import com.iching.ai.domain.wish.wishPayState
import com.iching.ai.domain.wish.wishRemindAt
import com.iching.ai.domain.wish.wishTaskEvent
import com.iching.ai.oracle.reportInterpretation
import com.iching.ai.platform.ZenSound
import com.iching.ai.session.PurchaseResult
import com.iching.ai.domain.wish.WishRite
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.wish.offeringsFor
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The six lines of a wish's cast as they are tossed on screen 8; the server already decided them. */
data class WishToss(
    val tosses: List<CoinToss> = emptyList(),
    val currentToss: CoinToss? = null,
    val tossKey: Int = 0,
    val isTossing: Boolean = false,
) {
    val done: Boolean get() = tosses.size == LINES
}

/** The sage's reading on screen 9, as it streams. */
data class WishReadingUi(
    val text: String = "",
    val streaming: Boolean = false,
    val done: Boolean = false,
    val failure: FailureReason? = null,
    /** The model's one line for the share card; null when it wrote none. */
    val shareSummary: String? = null,
    /** The months of the reminder the seeker chose; null for none. */
    val reminderMonths: Int? = DEFAULT_REMINDER_MONTHS,
    val reported: Boolean = false,
    /** A reminder is set but the app may not notify: the seeker is told so in place of the confirmation. */
    val reminderBlocked: Boolean = false,
    /** The sage's tasks the seeker has ticked, counted from 0. */
    val tasksDone: Set<Int> = emptySet(),
)

private const val LINES = 6
private const val TOSS_ANIMATION_MILLIS = 900L
/** Screen 9 starts on "๑ เดือน" (spec 4.9). */
const val DEFAULT_REMINDER_MONTHS = 1

/**
 * The wish rite up to the free cast. Analytics see the category, the festival and each step, never the wish or
 * the vow's words.
 */
class WishViewModel(
    private val api: OracleApi,
    private val festival: () -> Festival?,
    private val log: (String, Map<String, String>) -> Unit,
    private val random: Random = Random,
    /** The account as the session last heard it; the pay card follows it. */
    private val status: StateFlow<AccountStatus> = MutableStateFlow(AccountStatus.UNKNOWN_FREE),
    private val updateStatus: (AccountStatus?) -> Unit = {},
    private val products: suspend () -> List<StoreProduct> = { emptyList() },
    private val purchase: suspend (StoreProduct) -> PurchaseResult = { PurchaseResult.Cancelled },
    /** Saves the wish in the journal and answers its id. */
    private val save: suspend (Reading) -> Long = { 0L },
    private val now: () -> Long = { 0L },
    private val hexagram: suspend (Int) -> Hexagram? = { null },
    /** Reads a wish back from the journal, for [resume]. */
    private val load: suspend (Long) -> Reading? = { null },
    /** Changes a wish kept in the journal, on the device with its alarms and then the server; answers it as saved. */
    private val saveStatus: suspend (Long, (WishInfo) -> WishInfo) -> Reading? = { _, _ -> null },
    /** Sets the device's own reminder for a wish just read, before anything else may take its time. */
    private val remind: suspend (Reading) -> Unit = {},
    /** Whether notifications may show, asking the system for them first if they were never allowed. */
    private val notificationsAllowed: suspend () -> Boolean = { true },
    soundEnabled: Flow<Boolean> = flowOf(true),
) : ViewModel() {
    private val sound = WishSounds(soundEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true))
    /** Each sound of the rite as its moment comes. */
    val sounds: SharedFlow<ZenSound> = sound.played

    private val _rite = MutableStateFlow(WishRite())
    val rite: StateFlow<WishRite> = _rite.asStateFlow()

    private val _cast = MutableStateFlow<WishCast?>(null)
    val cast: StateFlow<WishCast?> = _cast.asStateFlow()

    private val _castError = MutableStateFlow<FailureReason?>(null)
    val castError: StateFlow<FailureReason?> = _castError.asStateFlow()

    /** The caring message for a crisis wish, shown in place of the cast. */
    private val _safety = MutableStateFlow<String?>(null)
    val safety: StateFlow<String?> = _safety.asStateFlow()

    /** The blocks in the air: decided before they fall, applied when they land. */
    private val _landing = MutableStateFlow<PuaResult?>(null)
    val landing: StateFlow<PuaResult?> = _landing.asStateFlow()

    private val _toss = MutableStateFlow(WishToss())
    val toss: StateFlow<WishToss> = _toss.asStateFlow()

    val payState: StateFlow<WishPayState> =
        status.map(::wishPayState).stateIn(viewModelScope, SharingStarted.Eagerly, wishPayState(status.value))

    private val _reading = MutableStateFlow(WishReadingUi())
    val reading: StateFlow<WishReadingUi> = _reading.asStateFlow()

    /** A coin purchase is with the store. */
    private val _buying = MutableStateFlow(false)
    val buying: StateFlow<Boolean> = _buying.asStateFlow()

    /** The primary hexagram of the cast, for its name and judgment on screen 8. */
    private val _castHexagram = MutableStateFlow<Hexagram?>(null)
    val castHexagram: StateFlow<Hexagram?> = _castHexagram.asStateFlow()

    /** The store's price of ten coins; null until the store answers, and the button then says no price. */
    private val _coinPrice = MutableStateFlow<String?>(null)
    val coinPrice: StateFlow<String?> = _coinPrice.asStateFlow()

    /** The wish as kept in the journal, once cast. */
    private var journal: Reading? = null
    private var paywallLogged = false

    private val _journalId = MutableStateFlow<Long?>(null)
    /** The wish's row in the journal once it is cast: what the screen opens again if the system closes the app. */
    val journalId: StateFlow<Long?> = _journalId.asStateFlow()

    private val _missing = MutableStateFlow(false)
    /** The wish to reopen is no longer in the journal. */
    val missing: StateFlow<Boolean> = _missing.asStateFlow()

    /** Kept from the rite's start, so a festival that ends mid-rite does not change the tray under the seeker. */
    private var festivalAtStart: Festival? = festival()
    val tray: List<Offering> get() = offeringsFor(festivalAtStart)

    private fun step(name: String, skipped: Boolean) =
        log("wish_step", mapOf("step" to name, "skipped" to skipped.toString()))

    fun choose(category: WishCategory) {
        if (_rite.value.step != RiteStep.CHOOSE) return
        festivalAtStart = festival()
        _rite.update { it.choose(category) }
        log("wish_start", mapOf("category" to category.wire, "festival" to (festivalAtStart?.id ?: "none")))
    }

    fun place(offering: Offering) {
        val before = _rite.value
        _rite.update { it.place(offering, tray) }
        if (_rite.value.placed != before.placed) sound.play(ZenSound.OFFERING_SET)
        if (before.step == RiteStep.OFFERINGS && _rite.value.step == RiteStep.INCENSE) step("offerings", skipped = false)
    }

    fun skipOfferings() {
        if (_rite.value.step != RiteStep.OFFERINGS) return
        _rite.update { it.skipOfferings() }
        step("offerings", skipped = true)
    }

    fun light() = _rite.update { it.light() }

    fun plant() {
        val before = _rite.value
        _rite.update { it.plant() }
        if (before.step == RiteStep.INCENSE && _rite.value.step == RiteStep.WISH) step("incense", skipped = false)
    }

    /** A blank [text] is a wish made in silence. */
    fun submitWish(text: String, vow: WishVow?, vowText: String?) {
        if (_rite.value.step != RiteStep.WISH) return
        _safety.value = null
        _rite.update { it.submitWish(text, vow, vowText) }
        step("wish", skipped = text.isBlank())
    }

    fun editWish() {
        if (_landing.value != null) return
        _rite.update { it.editWish() }
    }

    /** Throws the blocks; nothing happens while they are still in the air. */
    fun toss() {
        if (_rite.value.step != RiteStep.PUA || _landing.value != null) return
        _landing.value = tossPua(random)
    }

    /** The blocks hit the table, a moment before they lie still. */
    fun touchdown() {
        if (_landing.value != null) sound.play(ZenSound.PUA_DROP)
    }

    fun onLanded() {
        val result = _landing.value ?: return
        _landing.value = null
        _rite.update { it.toss(result) }
        log("wish_pua", mapOf("result" to result.name.lowercase(), "toss" to _rite.value.tosses.size.toString()))
        if (_rite.value.step == RiteStep.ACCEPTED) step("pua", skipped = false)
    }

    /** On from the sak to the gods' yes. */
    fun receiveBlessing() {
        val before = _rite.value
        _rite.update { it.receiveBlessing() }
        if (_rite.value.blessed && !before.blessed) sound.play(ZenSound.WIND_CHIME)
    }

    /** The free cast, once the gods accepted the wish; a second call while it runs does nothing. */
    fun castNow() {
        val r = _rite.value
        if (r.step != RiteStep.ACCEPTED) return
        _rite.value = r.startCast()
        _castError.value = null
        step("accepted", skipped = false)
        viewModelScope.launch {
            try {
                when (val res = api.castWish(r.category!!, r.wish, r.vow, r.vowText, r.tosses.size)) {
                    is WishCastResult.Cast -> {
                        keep(r, res.cast)
                        _castHexagram.value = runCatching { hexagram(res.cast.primaryId) }.getOrNull()
                        _cast.value = res.cast
                        step("cast", skipped = false)
                        launch { _coinPrice.value = runCatching { products().firstOrNull { it.kind == ProductKind.COINS }?.price }.getOrNull() }
                        _rite.update { it.copy(step = RiteStep.PAY) }
                    }
                    is WishCastResult.Safety -> {
                        _safety.value = res.message
                        _rite.update { it.backToWish() }
                    }
                }
            } catch (e: ApiException) {
                _castError.value = e.reason
                _rite.update { it.copy(step = RiteStep.ACCEPTED) }
            }
        }
    }

    // ---------- screen 8: the cast and the pay card ----------

    private var resumed = false

    /** Takes up a rite the system closed before its cast; one already under way here is left alone. */
    fun restore(rite: WishRite) {
        if (resumed || _rite.value.step != RiteStep.CHOOSE || rite.step == RiteStep.PAY) return
        _rite.value = rite
    }

    /**
     * Opens a wish kept in the journal where it was left: the pay card on its own cast when it was not read
     * (the server still knows the cast for seven days), its reading when it was.
     * Once per ViewModel, and never over a wish it cast itself.
     */
    fun resume(journalId: Long) {
        if (resumed) return
        resumed = true
        viewModelScope.launch {
            val row = load(journalId)
            val wish = row?.wish
            val serverId = row?.serverId
            if (wish == null || serverId == null) {
                _missing.value = true
                return@launch
            }
            journal = row
            _journalId.value = row.id
            _rite.value = WishRite(
                step = RiteStep.PAY,
                category = wish.category,
                wish = row.question,
                vow = wish.vow,
                vowText = wish.vowText,
                tosses = List(wish.puaTosses) { PuaResult.SAK },
            )
            val c = WishCast(serverId, row.lines, row.primaryId, row.relatingId, wish.festivalId)
            _toss.value = WishToss(tosses = List(LINES) { CoinToss(facesFor(c, it)) })
            if (wish.status != WishStatus.CAST) {
                _reading.value = WishReadingUi(text = row.interpretation, done = true, reminderMonths = wish.reminderMonths(row.createdAtMillis), tasksDone = wish.tasksDone)
            }
            _castHexagram.value = runCatching { hexagram(row.primaryId) }.getOrNull()
            _cast.value = c
            if (wish.status == WishStatus.CAST && wishPayState(status.value) is WishPayState.NeedCoins) startRead(quiet = true)
            _coinPrice.value = runCatching { products().firstOrNull { it.kind == ProductKind.COINS }?.price }.getOrNull()
        }
    }

    /** The wish goes into the journal as soon as it is cast, so a seeker who stops here can come back to it. */
    private suspend fun keep(r: WishRite, cast: WishCast) {
        val row = Reading(
            question = r.wish,
            createdAtMillis = now(),
            lines = cast.lines,
            primaryId = cast.primaryId,
            relatingId = cast.relatingId,
            interpretation = "",
            source = InterpretationSource.SCRIPTURE,
            serverId = cast.readingId,
            wish = WishInfo(
                category = r.category!!,
                vow = r.vow,
                vowText = r.vowText,
                puaTosses = r.tosses.size,
                festivalId = cast.festivalId,
                status = WishStatus.CAST,
                remindAtMillis = null,
                readAtMillis = null,
                fulfilledAtMillis = null,
                thankedAtMillis = null,
            ),
        )
        val id = save(row)
        journal = row.copy(id = id)
        resumed = true
        _journalId.value = id
    }

    private suspend fun persist(change: (Reading) -> Reading) {
        val row = journal ?: return
        val next = change(row)
        journal = next
        save(next)
    }

    /** Animates the next of the six lines the server cast; nothing while one is in the air or all six are down. */
    fun tossLine() {
        val c = _cast.value ?: return
        val t = _toss.value
        if (t.isTossing || t.done) return
        val toss = CoinToss(facesFor(c, t.tosses.size))
        _toss.value = t.copy(currentToss = toss, tossKey = t.tossKey + 1, isTossing = true)
        sound.play(ZenSound.COIN_TOSS)
        viewModelScope.launch {
            delay(TOSS_ANIMATION_MILLIS)
            _toss.update { it.copy(tosses = it.tosses + toss, isTossing = false) }
        }
    }

    /** Tosses whatever lines are left at once. */
    fun tossRemaining() {
        val c = _cast.value ?: return
        if (_toss.value.isTossing) return
        _toss.update { t -> t.copy(tosses = List(LINES) { CoinToss(facesFor(c, it)) }, currentToss = null) }
    }

    /** Counted once per cast, when the pay card first shows. */
    fun paywallShown() {
        if (paywallLogged) return
        paywallLogged = true
        log("wish_paywall_shown", mapOf("state" to wishPayState(status.value).wire))
    }

    // ---------- screen 9: the sage's reading ----------

    /** Asks the sage; a second call while one streams, or once it is read, does nothing. */
    fun read() = startRead(quiet = false)

    /**
     * [quiet]: a wish reopened with too few units may already be paid for (its stream dropped, and the server kept
     * the charge). The server is asked once, out of sight and for paid words only: it reads if so, and otherwise
     * answers "quota" and takes nothing, so the pay card stays. The balance may only look empty here, because the
     * account is not heard from yet when the system reopens the app.
     */
    private fun startRead(quiet: Boolean) {
        val c = _cast.value ?: return
        val r = _reading.value
        if (r.streaming || r.done) return
        // From the account itself: [payState] trails it by a dispatch, and a purchase just changed it.
        val pay = wishPayState(status.value)
        if (pay == WishPayState.AiOff || (pay is WishPayState.NeedCoins && !quiet)) return
        if (!quiet) _reading.update { it.copy(text = "", streaming = true, failure = null) }
        val text = StringBuilder()
        viewModelScope.launch {
            try {
                api.readWish(c.readingId, paidOnly = quiet).collect { event -> onReadEvent(event, text, pay, quiet) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: ApiException) {
                if (!quiet) _reading.update { it.copy(text = "", streaming = false, failure = e.reason) }
            } catch (e: Exception) {
                if (!quiet) _reading.update { it.copy(text = "", streaming = false, failure = FailureReason.NETWORK) }
            }
            // A quiet ask that came to nothing leaves alone a reading the seeker has paid for meanwhile.
            if (_reading.value.streaming && (!quiet || text.isNotEmpty())) _reading.update { it.copy(streaming = false) }
        }
    }

    private suspend fun onReadEvent(event: DivinationEvent, text: StringBuilder, pay: WishPayState, quiet: Boolean = false) {
        when (event) {
            is DivinationEvent.Delta -> {
                text.append(event.text)
                _reading.update { it.copy(text = text.toString(), streaming = true) }
            }
            is DivinationEvent.Done -> {
                updateStatus(event.status)
                val words = text.toString().trim()
                val at = now()
                val remindAt = wishRemindAt(at, DEFAULT_REMINDER_MONTHS)
                persist {
                    it.copy(interpretation = words, source = InterpretationSource.AI, wish = it.wish?.copy(status = WishStatus.READ, readAtMillis = at, remindAtMillis = remindAt))
                }
                // Done only once kept, so a task ticked at once finds the wish read.
                _reading.update { it.copy(text = words, streaming = false, done = true, shareSummary = event.shareSummary) }
                sound.play(ZenSound.WIND_CHIME)
                journal?.let { remind(it) }
                checkNotifications(DEFAULT_REMINDER_MONTHS)
                // The reminder starts on "๑ เดือน" (spec 4.9) whether or not the seeker touches it.
                journal?.let { row -> saveStatus(row.id) { it } }
                log(
                    "wish_read",
                    mapOf(
                        "charge" to chargeOf(pay),
                        "festival" to (_cast.value?.festivalId ?: "none"),
                        "silent" to _rite.value.wish.isBlank().toString(),
                    ),
                )
            }
            is DivinationEvent.Limited -> {
                updateStatus(event.status)
                if (quiet) return
                val failure = when (event.reason) {
                    LimitReason.QUOTA, LimitReason.AI_DISABLED -> null
                    LimitReason.RATE_LIMITED, LimitReason.FOLLOW_UP_LIMIT -> FailureReason.RATE_LIMITED
                }
                _reading.update { it.copy(text = "", streaming = false, failure = failure) }
            }
            is DivinationEvent.Failed -> _reading.update { it.copy(text = "", streaming = false, failure = event.reason.takeUnless { quiet }) }
            is DivinationEvent.Safety -> _reading.update { it.copy(text = event.message, streaming = false) }
            is DivinationEvent.Created, is DivinationEvent.Cast -> Unit
        }
    }

    private fun chargeOf(pay: WishPayState) = when (pay) {
        is WishPayState.PremiumDaily -> "daily"
        WishPayState.PremiumMixed -> "mixed"
        else -> "coins"
    }

    /** Buys ten coins from the store, then reads at once when they are enough: the seeker tapped to hear the sage. */
    fun buyCoins() {
        if (_buying.value) return
        _buying.value = true
        log("quota_upsell_tap", mapOf("source" to "wish"))
        viewModelScope.launch {
            try {
                val pack = products().firstOrNull { it.kind == ProductKind.COINS } ?: return@launch
                val result = purchase(pack)
                if (result is PurchaseResult.Success) {
                    updateStatus(result.status)
                    log("wish_coins_purchase", mapOf("coins" to result.coinsAdded.toString()))
                    if (wishPayState(result.status) !is WishPayState.NeedCoins) read()
                }
            } finally {
                _buying.value = false
            }
        }
    }

    /** Changes the wish from the row as it stands, so a tick and a reminder never write over each other. */
    private suspend fun changeWish(change: (WishInfo) -> WishInfo): Reading? {
        val id = journal?.id ?: return null
        return saveStatus(id, change)?.also { journal = it }
    }

    /** Ticks or unticks one of the sage's things to do. */
    fun toggleTask(index: Int) {
        if (!_reading.value.done) return
        // Shown at once: the server may take its time to hear of it.
        _reading.update { it.copy(tasksDone = if (index in it.tasksDone) it.tasksDone - index else it.tasksDone + index) }
        viewModelScope.launch {
            changeWish { it.toggleTask(index) }?.let { saved ->
                val (name, params) = wishTaskEvent(saved, index, now())
                log(name, params)
            }
        }
    }

    /** Sets or clears the reminder, on the server and in the journal, and the device's alarms with it. */
    fun setReminder(months: Int?) {
        if (_cast.value == null) return
        val from = journal?.wish?.readAtMillis ?: now()
        val at = months?.let { wishRemindAt(from, it) }
        _reading.update { it.copy(reminderMonths = months) }
        viewModelScope.launch {
            checkNotifications(months)
            changeWish { it.copy(remindAtMillis = at) }
            log("wish_reminder_set", mapOf("months" to (months?.toString() ?: "none")))
        }
    }

    /**
     * A reminder needs notifications: asked for here, the moment one is set (the system asks only once). Refused,
     * the seeker sees why no reminder will come instead of a confirmation they would wait on in vain.
     */
    private suspend fun checkNotifications(months: Int?) {
        val blocked = months != null && !runCatching { notificationsAllowed() }.getOrDefault(false)
        _reading.update { it.copy(reminderBlocked = blocked) }
    }

    /** For the share sheet, which counts its own share. */
    internal fun track(name: String, params: Map<String, String>) = log(name, params)

    /** When the gods accepted the wish, for screen 9's line under it. */
    val castAtMillis: Long get() = journal?.createdAtMillis ?: now()

    /** Reports the sage's reading once. */
    fun report(reason: String) {
        val c = _cast.value ?: return
        if (_reading.value.reported) return
        viewModelScope.launch {
            val ok = reportInterpretation(api, c.readingId, reason, log, mapOf("placement" to "wish"))
            if (ok) _reading.update { it.copy(reported = true) }
        }
    }

    /** Server coins as faces; a cast without coins falls back to faces that give the same line. */
    private fun facesFor(cast: WishCast, index: Int): List<CoinFace> =
        cast.coins.getOrNull(index)?.takeIf { it.size == 3 } ?: when (cast.lines[index]) {
            LineType.OLD_YIN -> listOf(CoinFace.TAILS, CoinFace.TAILS, CoinFace.TAILS)
            LineType.YOUNG_YANG -> listOf(CoinFace.HEADS, CoinFace.TAILS, CoinFace.TAILS)
            LineType.YOUNG_YIN -> listOf(CoinFace.HEADS, CoinFace.HEADS, CoinFace.TAILS)
            LineType.OLD_YANG -> listOf(CoinFace.HEADS, CoinFace.HEADS, CoinFace.HEADS)
        }
}
