package com.iching.ai.feature.divination

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.CastResult
import com.iching.ai.domain.model.CoinFace
import com.iching.ai.domain.model.CoinToss
import com.iching.ai.domain.model.FollowUpTurn
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StoreProduct
import com.iching.ai.domain.model.campaignIdFor
import com.iching.ai.domain.oracle.ScriptureReadingComposer
import com.iching.ai.domain.repository.DivinationEvent
import com.iching.ai.domain.repository.FailureReason
import com.iching.ai.domain.repository.LimitReason
import com.iching.ai.domain.repository.OracleApi
import com.iching.ai.domain.usecase.GetReadingUseCase
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.ResolveCastUseCase
import com.iching.ai.domain.usecase.SaveReadingUseCase
import com.iching.ai.domain.usecase.TossCoinsUseCase
import com.iching.ai.oracle.FollowUpState
import com.iching.ai.oracle.FollowUpUi
import com.iching.ai.oracle.followUpsLeft
import com.iching.ai.session.AdResult
import com.iching.ai.session.AppSession
import com.iching.ai.session.PurchaseResult
import com.iching.ai.ui.strings.AppLanguageHolder
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

enum class DivinationPhase { CASTING, REVEAL, INTERPRETING, COMPLETE, SAFETY }

/** Why the scroll shows raw scripture instead of the hermit's words. */
sealed interface ReadingNotice {
    data class Limited(val reason: LimitReason, val retryAfterSeconds: Int?) : ReadingNotice
    data class Failed(val reason: FailureReason) : ReadingNotice

    /** The server could not be reached; the coins were cast on this device. */
    data object Offline : ReadingNotice
}

/**
 * A free seeker with nothing left today (no daily reading, no ad, no coin) is offered Premium or a coin pack.
 * While an ad can still unlock this cast, the ad comes first; Premium is never offered coins here.
 */
fun offersQuotaUpsell(notice: ReadingNotice?, status: AccountStatus, canRetry: Boolean): Boolean =
    notice is ReadingNotice.Limited && notice.reason == LimitReason.QUOTA &&
        status.aiEnabled && !status.premium && status.readingsLeft == 0 &&
        !(status.adsWatchableLeft > 0 && canRetry)

/** What the out-of-quota card sells; null fields are hidden until the store answers. */
data class QuotaUpsell(val coins: StoreProduct? = null, val premiumTrial: String? = null, val buyingCoins: Boolean = false)

data class DivinationUiState(
    val question: String,
    val category: QuestionCategory? = null,
    val tosses: List<CoinToss> = emptyList(),
    /** The toss currently in the air; drives the coin animation. */
    val currentToss: CoinToss? = null,
    val tossKey: Int = 0,
    val isTossing: Boolean = false,
    /** Waiting for the server to cast (first toss only). */
    val awaitingCast: Boolean = false,
    val phase: DivinationPhase = DivinationPhase.CASTING,
    val cast: CastResult? = null,
    val interpretation: String = "",
    val shareSummary: String? = null,
    val source: InterpretationSource? = null,
    val notice: ReadingNotice? = null,
    val serverReadingId: String? = null,
    val savedReadingId: Long? = null,
    val createdAtMillis: Long = 0,
    val soundEnabled: Boolean = true,
    val safetyMessage: String? = null,
    val status: AccountStatus = AccountStatus.UNKNOWN_FREE,
    val isWatchingAd: Boolean = false,
    val upsell: QuotaUpsell = QuotaUpsell(),
    val message: String? = null,
    val followUps: List<FollowUpUi> = emptyList(),
    val followUpBusy: Boolean = false,
    val reported: Boolean = false,
    val error: String? = null,
    /** The year hexagram is interpreted as it is: no coins are tossed. */
    val year: Boolean = false,
) {
    val tossesDone: Int get() = tosses.size
    val canToss: Boolean get() = phase == DivinationPhase.CASTING && !isTossing && tosses.size < 6
    val isAiReading: Boolean get() = source == InterpretationSource.AI && serverReadingId != null

    /**
     * Leaving now would cut a reading short: the coins are being cast or the hermit is still speaking.
     * The reading is in the journal by then whenever the server cast it, so it can be resumed there.
     */
    val leavingInterrupts: Boolean
        get() = (phase == DivinationPhase.CASTING && (isTossing || tosses.isNotEmpty())) ||
            phase == DivinationPhase.REVEAL || phase == DivinationPhase.INTERPRETING
    val followUpsLeft: Int get() = followUpsLeft(status.followUpsPerReading, followUps)
    val followUp: FollowUpState get() = FollowUpState(status.premium, followUps, followUpBusy, followUpsLeft)
}

private sealed interface CastSource {
    data class Server(val event: DivinationEvent.Cast) : CastSource
    data class Local(val tosses: List<CoinToss>, val reason: ReadingNotice) : CastSource
    data class Safety(val message: String) : CastSource
    /** Year mode only: the server has no cast to show, so there is nothing to reveal. */
    data class Unavailable(val notice: ReadingNotice) : CastSource
}

private sealed interface StreamOutcome {
    data object Done : StreamOutcome
    data class Scripture(val notice: ReadingNotice) : StreamOutcome
}

/**
 * One reading: casting the coins and streaming the hermit's words, or, given [resumeReadingId], asking
 * the hermit again about a cast already in the journal (one left before its interpretation finished).
 */
class DivinationViewModel(
    question: String,
    category: QuestionCategory?,
    private val tossCoins: TossCoinsUseCase,
    private val resolveCast: ResolveCastUseCase,
    private val saveReading: SaveReadingUseCase,
    private val api: OracleApi,
    private val session: AppSession,
    observeSettings: ObserveSettingsUseCase,
    private val languageHolder: AppLanguageHolder,
    resumeReadingId: Long? = null,
    getReading: GetReadingUseCase? = null,
    /** The year of the year hexagram to read; null for an ordinary reading. */
    private val yearOf: Int? = null,
) : ViewModel() {

    private val year = yearOf != null

    private val _state = MutableStateFlow(
        DivinationUiState(question = question.trim(), category = if (year) QuestionCategory.NEWYEAR else category, year = year),
    )
    val state: StateFlow<DivinationUiState> = _state.asStateFlow()

    private val castSource = CompletableDeferred<CastSource>()
    private var requestJob: Job? = null
    private var autoTossJob: Job? = null

    /** Model text received so far; shown once the hexagram has been revealed. */
    private var streamText = StringBuilder()
    private var outcome: StreamOutcome? = null
    private var upsellShown = false
    private var upsellPremiumTapped = false

    /** What the current year request is paid with, as the server will charge it: premium, free, ad or coin. */
    private var yearCharge = ""

    /** The journal entry this reading continues; its outcome and notes are kept on every save. */
    private var savedBase: Reading? = null
    private val persistLock = Mutex()

    init {
        viewModelScope.launch {
            observeSettings().collect { s -> _state.update { it.copy(soundEnabled = s.soundEnabled) } }
        }
        viewModelScope.launch {
            session.status.collect { s ->
                if (s.premium && upsellPremiumTapped && !_state.value.status.premium) {
                    session.log("quota_upsell_purchase", mapOf("option" to "premium", "placement" to "reading"))
                }
                _state.update { it.copy(status = s) }
            }
        }
        if (resumeReadingId != null && getReading != null) {
            resume(resumeReadingId, getReading)
        } else if (year) {
            startYear()
        } else {
            session.log("reading_started", mapOf("category" to (category?.wire ?: "none")))
        }
    }

    private fun resume(id: Long, getReading: GetReadingUseCase) {
        _state.update { it.copy(phase = DivinationPhase.INTERPRETING) }
        viewModelScope.launch {
            val reading = getReading(id, languageHolder.language.value)
            val serverId = reading?.serverId
            if (reading == null || serverId == null) {
                _state.update { it.copy(phase = DivinationPhase.COMPLETE, error = languageHolder.strings.divination.recordNotFound) }
                return@launch
            }
            savedBase = reading
            val cast = resolveCast(reading.lines)
            _state.update {
                it.copy(
                    question = reading.question,
                    category = reading.category,
                    tosses = reading.lines.map { line -> CoinToss(facesFor(line.value)) },
                    cast = cast,
                    serverReadingId = serverId,
                    savedReadingId = reading.id,
                    createdAtMillis = reading.createdAtMillis,
                )
            }
            session.log("reading_resumed")
            requestJob = viewModelScope.launch { consume(api.interpretAgain(serverId), fromCast = false) }
        }
    }

    // ---------- the year hexagram ----------

    /** No toss: the server answers with the year hexagram's cast, which is revealed straight away. */
    private fun startYear() {
        session.log("reading_started", mapOf("category" to QuestionCategory.NEWYEAR.wire))
        yearCharge = chargeFor(session.status.value)
        val question = _state.value.question
        requestJob = viewModelScope.launch { consume(api.divineYear(question), fromCast = true) }
        viewModelScope.launch {
            val source = withTimeoutOrNull(CAST_TIMEOUT_MILLIS) { castSource.await() }
                ?: CastSource.Unavailable(ReadingNotice.Offline).also {
                    if (castSource.complete(it)) requestJob?.cancel()
                }
            when (source) {
                is CastSource.Server -> finishCast()
                is CastSource.Safety -> _state.update { it.copy(phase = DivinationPhase.SAFETY, safetyMessage = source.message) }
                is CastSource.Unavailable -> _state.update {
                    it.copy(phase = DivinationPhase.COMPLETE, notice = source.notice, error = yearUnavailableMessage(source.notice))
                }
                is CastSource.Local -> Unit
            }
        }
    }

    private fun yearUnavailableMessage(notice: ReadingNotice) =
        if (notice is ReadingNotice.Failed && notice.reason == FailureReason.NO_YEAR_HEXAGRAM) {
            languageHolder.strings.divination.yearHexagramMissing
        } else {
            languageHolder.strings.divination.hermitUnreachable
        }

    /** Mirrors the server's order: Premium, then the day's free reading, then an ad credit, then a coin. */
    private fun chargeFor(status: AccountStatus) = when {
        status.premium -> "premium"
        status.includedLeft > 0 -> "free"
        status.adCreditsLeft > 0 -> "ad"
        else -> "coin"
    }

    // ---------- casting ----------

    fun onToss() {
        if (!_state.value.canToss) return
        if (requestJob == null) startDivination()
        val index = _state.value.tosses.size
        _state.update { it.copy(isTossing = true, awaitingCast = index == 0) }
        viewModelScope.launch {
            val source = withTimeoutOrNull(CAST_TIMEOUT_MILLIS) { castSource.await() } ?: fallBackToLocalCast(ReadingNotice.Offline)
            if (source is CastSource.Safety) {
                _state.update { it.copy(isTossing = false, awaitingCast = false, phase = DivinationPhase.SAFETY, safetyMessage = source.message) }
                return@launch
            }
            val toss = when (source) {
                is CastSource.Server -> CoinToss(source.event.coins.getOrNull(index) ?: facesFor(source.event.lines[index].value))
                is CastSource.Local -> source.tosses[index]
                is CastSource.Safety, is CastSource.Unavailable -> return@launch
            }
            _state.update { it.copy(currentToss = toss, tossKey = it.tossKey + 1, awaitingCast = false) }
            delay(TOSS_ANIMATION_MILLIS)
            _state.update { it.copy(tosses = it.tosses + toss, isTossing = false) }
            if (_state.value.tosses.size == 6) {
                // Leave the settled coins and the sixth line on screen before moving on.
                delay(LAST_TOSS_HOLD_MILLIS)
                finishCast()
            }
        }
    }

    /** Tosses every remaining line in sequence, for seekers who prefer not to tap six times. */
    fun onTossRemaining() {
        if (autoTossJob?.isActive == true) return
        autoTossJob = viewModelScope.launch {
            while (_state.value.tosses.size < 6 && _state.value.phase == DivinationPhase.CASTING) {
                if (_state.value.canToss) onToss()
                delay(250)
            }
        }
    }

    private fun startDivination() {
        val s = _state.value
        requestJob = viewModelScope.launch { consume(api.divine(s.question, s.category), fromCast = true) }
    }

    private suspend fun fallBackToLocalCast(reason: ReadingNotice): CastSource {
        val local = CastSource.Local(List(6) { tossCoins() }, reason)
        if (castSource.complete(local)) {
            outcome = StreamOutcome.Scripture(reason)
            requestJob?.cancel()
        }
        // Already completed one way or the other, so this returns at once.
        return castSource.await()
    }

    /** Server lines are authoritative; coin faces are only for the animation. */
    private fun facesFor(lineValue: Int): List<CoinFace> = when (lineValue) {
        6 -> listOf(CoinFace.TAILS, CoinFace.TAILS, CoinFace.TAILS)
        7 -> listOf(CoinFace.HEADS, CoinFace.TAILS, CoinFace.TAILS)
        8 -> listOf(CoinFace.HEADS, CoinFace.HEADS, CoinFace.TAILS)
        else -> listOf(CoinFace.HEADS, CoinFace.HEADS, CoinFace.HEADS)
    }

    private suspend fun finishCast() {
        try {
            val source = castSource.await()
            val lines = when (source) {
                is CastSource.Server -> source.event.lines
                is CastSource.Local -> source.tosses.map { it.line }
                is CastSource.Safety, is CastSource.Unavailable -> return
            }
            val cast = resolveCast(lines)
            _state.update {
                it.copy(
                    cast = cast,
                    phase = DivinationPhase.REVEAL,
                    serverReadingId = (source as? CastSource.Server)?.event?.readingId,
                    createdAtMillis = it.createdAtMillis.takeIf { t -> t > 0 } ?: Clock.System.now().toEpochMilliseconds(),
                )
            }
            delay(REVEAL_MILLIS)
            _state.update { it.copy(phase = DivinationPhase.INTERPRETING, interpretation = streamText.toString()) }
            settleIfReady()
        } catch (e: Exception) {
            _state.update { it.copy(error = e.message ?: languageHolder.strings.divination.scriptureUnavailable) }
        }
    }

    // ---------- streaming ----------

    private suspend fun consume(events: Flow<DivinationEvent>, fromCast: Boolean) {
        var sawCast = !fromCast
        events.collect { event ->
            when (event) {
                // Only the Siam Si endpoint sends this; an I Ching reading learns its id from Cast.
                is DivinationEvent.Created -> Unit
                is DivinationEvent.Cast -> {
                    sawCast = true
                    if (castSource.complete(CastSource.Server(event)) && fromCast) saveCast(event)
                }
                is DivinationEvent.Delta -> {
                    streamText.append(event.text)
                    if (_state.value.phase == DivinationPhase.INTERPRETING) {
                        _state.update { it.copy(interpretation = streamText.toString()) }
                    }
                }
                is DivinationEvent.Done -> {
                    session.updateStatus(event.status)
                    session.onReadingCompleted()
                    _state.update { it.copy(shareSummary = event.shareSummary) }
                    outcome = StreamOutcome.Done
                    settleIfReady()
                }
                is DivinationEvent.Limited -> {
                    session.updateStatus(event.status)
                    outcome = StreamOutcome.Scripture(ReadingNotice.Limited(event.reason, event.retryAfterSeconds))
                    settleIfReady()
                }
                is DivinationEvent.Safety -> castSource.complete(CastSource.Safety(event.message))
                is DivinationEvent.Failed -> {
                    if (!sawCast && year) {
                        // There is no cast to fall back on: the year hexagram is the server's.
                        val notice = if (event.reason == FailureReason.NETWORK) ReadingNotice.Offline else ReadingNotice.Failed(event.reason)
                        castSource.complete(CastSource.Unavailable(notice))
                    } else if (!sawCast) {
                        // Never reached the server's cast: divine on this device instead.
                        fallBackToLocalCast(if (event.reason == FailureReason.NETWORK) ReadingNotice.Offline else ReadingNotice.Failed(event.reason))
                    } else {
                        outcome = StreamOutcome.Scripture(ReadingNotice.Failed(event.reason))
                        settleIfReady()
                    }
                }
            }
        }
        if (outcome == null && sawCast) {
            outcome = StreamOutcome.Scripture(ReadingNotice.Failed(FailureReason.NETWORK))
            settleIfReady()
        }
    }

    /** Completes the reading once both the reveal animation and the stream have finished. */
    private suspend fun settleIfReady() {
        val s = _state.value
        val result = outcome ?: return
        val cast = s.cast ?: return
        if (s.phase != DivinationPhase.INTERPRETING) return
        when (result) {
            StreamOutcome.Done -> _state.update {
                it.copy(interpretation = streamText.toString().trim(), source = InterpretationSource.AI, notice = null, phase = DivinationPhase.COMPLETE)
            }
            is StreamOutcome.Scripture -> _state.update {
                it.copy(
                    interpretation = ScriptureReadingComposer.compose(cast, languageHolder.language.value),
                    source = InterpretationSource.SCRIPTURE,
                    notice = result.notice,
                    phase = DivinationPhase.COMPLETE,
                )
            }
        }
        session.log("reading_completed", mapOf("source" to (_state.value.source?.name ?: "")))
        if (year && result == StreamOutcome.Done) {
            session.log("year_ai_done", mapOf("campaign_id" to campaignIdFor(session.status.value.campaign, yearOf ?: 0), "charge" to yearCharge))
        }
        persist()
    }

    /** Asks the server to interpret the same cast again (after an ad, a purchase or a failure). */
    fun onInterpretAgain() {
        val id = _state.value.serverReadingId ?: return
        if (_state.value.phase != DivinationPhase.COMPLETE || requestJob?.isActive == true) return
        streamText = StringBuilder()
        outcome = null
        if (year) yearCharge = chargeFor(session.status.value)
        _state.update { it.copy(phase = DivinationPhase.INTERPRETING, interpretation = "", source = null, notice = null, message = null) }
        requestJob = viewModelScope.launch { consume(api.interpretAgain(id), fromCast = false) }
    }

    fun onWatchAd() {
        if (_state.value.isWatchingAd) return
        _state.update { it.copy(isWatchingAd = true, message = null) }
        viewModelScope.launch {
            val result = session.watchAdForReading()
            _state.update { it.copy(isWatchingAd = false) }
            when (result) {
                is AdResult.Granted -> onInterpretAgain()
                AdResult.NotCompleted -> _state.update { it.copy(message = languageHolder.strings.common.adMustFinish) }
                AdResult.LimitReached -> _state.update { it.copy(message = languageHolder.strings.common.adLimitReached) }
                is AdResult.Error -> _state.update { it.copy(message = languageHolder.strings.common.adUnavailable) }
            }
        }
    }

    /** The out-of-quota card is on screen: count it once and fetch the coin price and trial from the store. */
    fun onQuotaUpsellShown() {
        if (upsellShown) return
        upsellShown = true
        session.log("quota_upsell_shown", mapOf("placement" to "reading"))
        viewModelScope.launch {
            val products = runCatching { session.products() }.getOrElse { emptyList() }
            _state.update {
                it.copy(
                    upsell = it.upsell.copy(
                        coins = products.firstOrNull { p -> p.kind == ProductKind.COINS },
                        premiumTrial = products.firstOrNull { p -> p.kind == ProductKind.YEARLY }?.let(languageHolder.strings.paywall::trialLabel),
                    ),
                )
            }
        }
    }

    fun onUpsellPremium() {
        upsellPremiumTapped = true
        session.log("quota_upsell_tap", mapOf("option" to "premium", "placement" to "reading"))
    }

    /** Buys the coin pack straight from the store; the card then offers this cast's reading. */
    fun onUpsellBuyCoins() {
        val upsell = _state.value.upsell
        val coins = upsell.coins ?: return
        if (upsell.buyingCoins) return
        session.log("quota_upsell_tap", mapOf("option" to "coins", "placement" to "reading"))
        _state.update { it.copy(upsell = it.upsell.copy(buyingCoins = true), message = null) }
        viewModelScope.launch {
            val result = session.purchase(coins)
            if (result is PurchaseResult.Success) session.log("quota_upsell_purchase", mapOf("option" to "coins", "placement" to "reading"))
            _state.update {
                it.copy(
                    upsell = it.upsell.copy(buyingCoins = false),
                    message = when (result) {
                        is PurchaseResult.Success -> languageHolder.strings.paywall.coinsReceived
                        PurchaseResult.Cancelled -> null
                        PurchaseResult.Pending -> languageHolder.strings.paywall.pending
                        PurchaseResult.AwaitingPayment -> languageHolder.strings.paywall.awaitingPayment
                        is PurchaseResult.Error -> languageHolder.strings.common.paymentFailed
                    },
                )
            }
        }
    }

    /** Called when the seeker returns from the paywall: if they bought something, unlock this reading. */
    fun onReturnedFromPaywall() {
        val s = _state.value
        if (s.notice is ReadingNotice.Limited && s.status.readingsLeft > 0) onInterpretAgain()
    }

    // ---------- follow-up (Premium) ----------

    fun onSendFollowUp(message: String) {
        val s = _state.value
        val id = s.serverReadingId ?: return
        val text = message.trim().take(300)
        if (text.isEmpty() || s.followUpBusy || s.followUpsLeft <= 0) return
        _state.update { it.copy(followUpBusy = true, followUps = it.followUps + FollowUpUi(text, "", streaming = true), message = null) }
        session.log("follow_up_sent")
        viewModelScope.launch {
            var answer = StringBuilder()
            fun setAnswer(value: String, streaming: Boolean) = _state.update {
                it.copy(followUps = it.followUps.dropLast(1) + FollowUpUi(text, value, streaming))
            }
            api.followUp(id, text).collect { event ->
                when (event) {
                    is DivinationEvent.Created -> Unit
                    is DivinationEvent.Delta -> {
                        answer.append(event.text)
                        setAnswer(answer.toString(), true)
                    }
                    is DivinationEvent.Done -> setAnswer(answer.toString().trim(), false)
                    is DivinationEvent.Safety -> {
                        answer = StringBuilder(event.message)
                        setAnswer(event.message, false)
                    }
                    is DivinationEvent.Limited -> {
                        _state.update { it.copy(followUps = it.followUps.dropLast(1), message = languageHolder.strings.divination.followUpLimitReached) }
                    }
                    is DivinationEvent.Failed -> {
                        _state.update { it.copy(followUps = it.followUps.dropLast(1), message = followUpError(event.reason)) }
                    }
                    is DivinationEvent.Cast -> Unit
                }
            }
            // A stream that ended without "done" keeps whatever arrived.
            _state.update { st ->
                st.copy(followUpBusy = false, followUps = st.followUps.map { if (it.streaming) it.copy(streaming = false) else it })
            }
            persist()
        }
    }

    private fun followUpError(reason: FailureReason) = when (reason) {
        FailureReason.PREMIUM_REQUIRED -> languageHolder.strings.divination.followUpNeedsPremium
        FailureReason.NETWORK -> languageHolder.strings.divination.followUpNoNetwork
        else -> languageHolder.strings.divination.followUpFailed
    }

    // ---------- report ----------

    fun onReport(reason: String) {
        val id = _state.value.serverReadingId ?: return
        viewModelScope.launch {
            val ok = runCatching { api.report(id, reason, "") }.isSuccess
            _state.update {
                it.copy(reported = ok, message = languageHolder.strings.divination.let { d -> if (ok) d.reportThanks else d.reportFailed })
            }
            if (ok) session.log("report_sent", mapOf("reason" to reason))
        }
    }

    fun logEvent(name: String, params: Map<String, String>) = session.log(name, params)

    fun onMessageShown() = _state.update { it.copy(message = null) }

    /**
     * The server has cast and is charging for this reading, so it goes into the journal now: a seeker
     * who leaves before the hermit finishes can still find the cast there and ask for the reading again.
     * Saved without words, like a reading synced from the server, so the journal shows the scripture.
     */
    private suspend fun saveCast(event: DivinationEvent.Cast) {
        try {
            val cast = resolveCast(event.lines)
            val now = Clock.System.now().toEpochMilliseconds()
            _state.update { it.copy(createdAtMillis = it.createdAtMillis.takeIf { t -> t > 0 } ?: now) }
            persist(cast, event.readingId, interpretation = "", source = InterpretationSource.SCRIPTURE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            session.log("reading_early_save_failed")
        }
    }

    /** Writes the reading to the Destiny Journal; later changes update the same entry. */
    private suspend fun persist() {
        val s = _state.value
        persist(s.cast ?: return, s.serverReadingId, s.interpretation, s.source ?: InterpretationSource.SCRIPTURE)
    }

    private suspend fun persist(cast: CastResult, serverId: String?, interpretation: String, source: InterpretationSource) =
        persistLock.withLock {
            val s = _state.value
            val fields = Reading(
                id = s.savedReadingId ?: 0,
                question = s.question,
                createdAtMillis = s.createdAtMillis,
                lines = cast.lines,
                primaryId = cast.primary.id,
                relatingId = cast.relating?.id,
                // Scripture text is composed in the language in force when it is opened, never stored.
                interpretation = if (source == InterpretationSource.SCRIPTURE) "" else interpretation,
                source = source,
                serverId = serverId,
                category = s.category,
                yearOf = yearOf ?: savedBase?.yearOf,
                followUps = s.followUps.filter { !it.streaming && it.answer.isNotBlank() }.map { FollowUpTurn(it.question, it.answer) },
            )
            val base = savedBase
            val reading = if (base == null) fields else fields.copy(
                outcome = base.outcome,
                outcomeNote = base.outcomeNote,
                followUps = fields.followUps.ifEmpty { base.followUps },
            )
            val id = saveReading(reading)
            savedBase = reading.copy(id = id)
            _state.update { it.copy(savedReadingId = id) }
        }

    companion object {
        const val TOSS_ANIMATION_MILLIS = 1350L
        const val LAST_TOSS_HOLD_MILLIS = 1500L
        const val REVEAL_MILLIS = 2200L
        const val CAST_TIMEOUT_MILLIS = 12_000L
    }
}
