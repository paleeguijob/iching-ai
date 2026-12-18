package com.iching.ai.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.AccountStatus
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.HomeBanner
import com.iching.ai.domain.model.PosterLink
import com.iching.ai.domain.model.ProductKind
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.StreakState
import com.iching.ai.domain.model.withFirstOpen
import com.iching.ai.domain.model.withPosterSeen
import com.iching.ai.domain.model.withReviewRequested
import com.iching.ai.domain.oracle.bangkokEpochDay
import com.iching.ai.domain.usecase.GetDailyHexagramUseCase
import com.iching.ai.domain.usecase.ObserveSettingsUseCase
import com.iching.ai.domain.usecase.UpdateSettingsUseCase
import com.iching.ai.feature.campaign.StreakWeek
import com.iching.ai.feature.campaign.streakWeek
import com.iching.ai.feature.poster.PosterImages
import com.iching.ai.feature.poster.PosterPopup
import com.iching.ai.feature.poster.posterPopup
import com.iching.ai.feature.review.shouldRequestReview
import com.iching.ai.oracle.PreCastOffer
import com.iching.ai.oracle.PreCastSheetKind
import com.iching.ai.oracle.PreCastSheetUi
import com.iching.ai.oracle.preCastOffer
import com.iching.ai.session.AdResult
import com.iching.ai.session.AppSession
import com.iching.ai.session.PurchaseResult
import com.iching.ai.ui.strings.AppLanguageHolder
import kotlin.time.Clock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** Home's year tile; [year] is the campaign's Gregorian year, null when the server reports no campaign. */
data class YearTile(val year: Int?)

/**
 * Whether Home shows the moon-blocks tile: the server's switch once it has answered, what it said last time before
 * that (or offline), and only in Thai until the English text has been reviewed.
 */
internal fun puaTileShown(status: AccountStatus, online: Boolean, lastEnabled: Boolean, language: AppLanguage): Boolean =
    language == AppLanguage.TH && if (online) status.puaEnabled else lastEnabled

/** The wish rite's tile, like the moon blocks': the server's switch, its last word offline, Thai only. */
internal fun wishTileShown(status: AccountStatus, online: Boolean, lastEnabled: Boolean, language: AppLanguage): Boolean =
    language == AppLanguage.TH && if (online) status.wish.enabled else lastEnabled

private const val WISH_NEW_MILLIS = 30L * 86_400_000L

/** The tile wears "ใหม่" from the first time it shows (0 = now) for thirty days. */
internal fun wishTileIsNew(firstSeenMillis: Long, now: Long): Boolean =
    firstSeenMillis == 0L || now - firstSeenMillis < WISH_NEW_MILLIS

/** Home's wish tile: [festival] swaps in the festival art; [isNew] shows the "ใหม่" badge. */
data class WishTile(val festival: Boolean, val isNew: Boolean)

/** A cast the home screen should open, with the question and category as they were when Start was tapped. */
data class CastRequest(val question: String, val category: QuestionCategory?)

private const val STATUS_WAIT_MILLIS = 1_500L

class HomeViewModel(
    private val getDaily: GetDailyHexagramUseCase,
    private val observeSettings: ObserveSettingsUseCase,
    private val session: AppSession,
    private val updateSettings: UpdateSettingsUseCase,
    private val images: PosterImages,
    private val languageHolder: AppLanguageHolder,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    /** The account's year hexagram, or null while it has none (or the server cannot be reached). */
    private val loadYearHexagram: suspend () -> Hexagram? = { null },
) : ViewModel() {

    private val _dailyHexagram = MutableStateFlow<Hexagram?>(null)
    private val today = MutableStateFlow(bangkokEpochDay(nowMillis()))

    /** A contemplation for today, the same for everyone on a given date. */
    val dailyHexagram: StateFlow<Hexagram?> = _dailyHexagram.asStateFlow()

    private val _yearHexagram = MutableStateFlow<Hexagram?>(null)

    /** Once cast, the year hexagram takes the sage's speech cloud in place of today's. */
    val yearHexagram: StateFlow<Hexagram?> = _yearHexagram.asStateFlow()

    /** The last seven days of opening the daily hexagram, shown under today's card. */
    val streakWeek: StateFlow<StreakWeek> = combine(observeSettings(), today, languageHolder.language) { settings, day, _ ->
        streakWeek(settings.streak, day, languageHolder.strings.home, languageHolder.strings.common)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), streakWeek(StreakState(), today.value, languageHolder.strings.home, languageHolder.strings.common))

    val status: StateFlow<AccountStatus> = session.status

    /** Refreshed on resume with [today], so a poster that ends while home stays open drops off. */
    private val now = MutableStateFlow(nowMillis())

    /** Poster images already in the cache; the popup waits for its image so it never shows an empty frame. */
    private val readyImages = MutableStateFlow<Set<String>>(emptySet())
    private val loadingImages = mutableSetOf<String>()
    private val _popup = MutableStateFlow<PosterPopup?>(null)

    /** The poster popup, held from the moment it qualifies until the seeker closes or taps it. */
    val popup: StateFlow<PosterPopup?> = _popup.asStateFlow()

    /** Home's banner carousel; one that ends while home stays open drops off on the next resume. */
    val banners: StateFlow<List<HomeBanner>> = combine(session.status, now) { status, millis ->
        status.banners.filter { millis < it.endsAtMillis }
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Home's year tile: shown while the year campaign runs, or once this account has cast its year hexagram (so it
     * stays a way back to it). Hidden otherwise, so nobody taps into the year page's "not running" state.
     */
    val yearTile: StateFlow<YearTile?> = combine(session.status, _yearHexagram) { status, cast ->
        val campaign = status.campaign
        if (campaign?.active == true || cast != null) YearTile(campaign?.year) else null
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Home's moon-blocks tile; see [puaTileShown]. */
    val puaTile: StateFlow<Boolean> = combine(session.status, session.online, observeSettings(), languageHolder.language) { status, online, settings, lang ->
        puaTileShown(status, online, settings.puaLastEnabled, lang)
    }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Home's wish tile, or null while hidden; see [wishTileShown]. */
    val wishTile: StateFlow<WishTile?> = combine(session.status, session.online, observeSettings(), languageHolder.language) { status, online, settings, lang ->
        if (!wishTileShown(status, online, settings.wishLastEnabled, lang)) null
        else WishTile(festival = status.wish.festival != null, isNew = wishTileIsNew(settings.wishTileFirstSeenMillis, nowMillis()))
    }
        .onEach { tile ->
            if (tile != null) updateSettings { if (it.wishTileFirstSeenMillis != 0L) it else it.copy(wishTileFirstSeenMillis = nowMillis()) }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Every tap on a Home tile, so new features can be weighed against I Ching and Siam Si. */
    fun onFeatureTapped(featureId: String) {
        session.log("feature_tile_tapped", mapOf("feature_id" to featureId))
    }

    /** How many rows of feature tiles sit above the carousel, as the server says. */
    val bannerAfterRow: StateFlow<Int> = session.status.map { it.bannerAfterRow }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), session.status.value.bannerAfterRow)

    /** Banners already counted as seen in this run, so swiping back and forth logs each one once. */
    private val bannersSeen = mutableSetOf<String>()

    /** Called when a banner settles on screen. */
    fun onBannerShown(id: String) {
        if (bannersSeen.add(id)) session.log("banner_shown", mapOf("banner_id" to id))
    }

    /** Logs the tap and returns where the banner leads, if anywhere. */
    fun onBannerTapped(banner: HomeBanner): PosterLink? {
        session.log("banner_tapped", mapOf("banner_id" to banner.id))
        return banner.link
    }

    init {
        viewModelScope.launch { updateSettings { it.withFirstOpen(today.value) } }
        viewModelScope.launch {
            session.status.map { it.poster?.imageUrl }.distinctUntilChanged().collect { url -> url?.let(::preload) }
        }
        viewModelScope.launch {
            // No default settings seed: one would pop a poster that already showed in an earlier launch.
            combine(session.status, observeSettings(), today, now, readyImages) { status, settings, day, millis, ready ->
                posterPopup(status, settings, day, millis, ready)
            }.collect { next -> if (next != null && _popup.value == null) _popup.value = next }
        }
        viewModelScope.launch {
            // Remembered so an offline launch still shows (or hides) the moon-blocks tile as the server last said.
            combine(session.status, session.online) { s, online -> s.puaEnabled.takeIf { online } }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled != null) updateSettings { if (it.puaLastEnabled == enabled) it else it.copy(puaLastEnabled = enabled) }
                }
        }
        viewModelScope.launch {
            combine(session.status, session.online) { s, online -> s.wish.enabled.takeIf { online } }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled != null) updateSettings { if (it.wishLastEnabled == enabled) it else it.copy(wishLastEnabled = enabled) }
                }
        }
    }

    private fun preload(url: String) {
        if (url in readyImages.value || !loadingImages.add(url)) return
        viewModelScope.launch {
            val ok = try {
                images.preload(url)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                false
            } finally {
                loadingImages.remove(url)
            }
            if (ok) readyImages.update { it + url }
        }
    }

    private var displayedId: String? = null

    /**
     * Called by home once the popup is actually on screen. Holding it is not enough: this view model lives on under
     * the daily page and behind sheets, and spending the poster there would lose it if the app closes first.
     */
    fun onPopupDisplayed(id: String) {
        if (displayedId == id) return
        displayedId = id
        session.log("poster_shown", popupParams(id))
        viewModelScope.launch { updateSettings { it.withPosterSeen(id) } }
    }

    /**
     * Back from a finished reading: asks the store's rating sheet when [shouldRequestReview] allows. The day is saved
     * once the store took the request (it never says whether the sheet showed); a request that never reached the
     * store, e.g. with no foreground activity, leaves the cooldown free.
     */
    private fun maybeAskForReview() {
        if (!session.takeReadingFinished()) return
        val posterThisRun = displayedId != null || _popup.value != null
        viewModelScope.launch {
            val day = bangkokEpochDay(nowMillis())
            if (!shouldRequestReview(observeSettings().first(), day, posterThisRun)) return@launch
            if (!session.requestReview()) return@launch
            updateSettings { it.withReviewRequested(day) }
            session.log("review_prompt_requested")
        }
    }

    fun onPopupClosed() {
        val shown = _popup.value ?: return
        _popup.value = null
        session.log("poster_closed", popupParams(shown.id))
    }

    /** Clears the popup and returns where it leads, if anywhere. */
    fun onPopupTapped(): PosterLink? {
        val shown = _popup.value ?: return null
        _popup.value = null
        session.log("poster_tapped", popupParams(shown.id))
        return shown.link
    }

    private fun popupParams(id: String) = mapOf("poster_id" to id, "surface" to "popup")

    private val _sheet = MutableStateFlow<PreCastSheetUi?>(null)

    /** The pre-cast offer on screen, or null. Lives here so it survives a trip to the paywall. */
    val sheet: StateFlow<PreCastSheetUi?> = _sheet.asStateFlow()

    private val _deciding = MutableStateFlow(false)

    /** True while the status is refreshed after a tap on Start; the button waits meanwhile. */
    val deciding: StateFlow<Boolean> = _deciding.asStateFlow()

    private val casts = Channel<CastRequest>(Channel.BUFFERED)

    /** One-shot: each request opens the casting screen once. */
    val castRequests: Flow<CastRequest> = casts.receiveAsFlow()

    /** The cast the open sheet is about. */
    private var pending: CastRequest? = null

    /** A cast was sent and Home has not come back to the front since: further taps are the old one's echo. */
    private var castSent = false
    private var premiumTapped = false

    init {
        viewModelScope.launch { session.refreshStatus() }
        viewModelScope.launch {
            session.status.collect { s ->
                if (premiumTapped && s.premium) {
                    premiumTapped = false
                    session.log("quota_upsell_purchase", mapOf("option" to "premium", "placement" to "precast"))
                }
                // Bought or restored elsewhere (the paywall) while the sheet waited: one tap now starts the cast.
                _sheet.update { sh ->
                    if (sh != null && !sh.busy && sh.kind != PreCastSheetKind.READY && s.readingsLeft > 0) {
                        sh.copy(kind = PreCastSheetKind.READY, message = null)
                    } else {
                        sh
                    }
                }
            }
        }
    }

    // ---------- before casting ----------

    /** Home is in front again (first shown, or back from the casting screen). */
    fun onResumed() {
        castSent = false
        refreshDay()
        maybeAskForReview()
        // Retries an image that failed to load, e.g. offline when the status arrived.
        session.status.value.poster?.imageUrl?.let(::preload)
    }

    fun onStart(question: String, category: QuestionCategory?) {
        if (_deciding.value || _sheet.value != null || castSent) return
        _deciding.value = true
        viewModelScope.launch {
            try {
                // A stale status (yesterday's, or another device's) would offer the wrong thing.
                withTimeoutOrNull(STATUS_WAIT_MILLIS) { session.refreshStatus() }
                val request = CastRequest(question, category)
                when (preCastOffer(session.status.value, session.online.value)) {
                    PreCastOffer.NONE -> send(request)
                    PreCastOffer.AD -> openSheet(request, PreCastSheetKind.AD)
                    PreCastOffer.UPSELL -> openSheet(request, PreCastSheetKind.UPSELL)
                }
            } finally {
                _deciding.value = false
            }
        }
    }

    private fun openSheet(request: CastRequest, kind: PreCastSheetKind) {
        pending = request
        _sheet.value = PreCastSheetUi(kind, request.question, adsLeft = session.status.value.adsWatchableLeft)
        session.log("precast_sheet_shown", mapOf("variant" to if (kind == PreCastSheetKind.AD) "ad" else "upsell"))
        if (kind == PreCastSheetKind.UPSELL) onUpsellShown()
    }

    private fun onUpsellShown() {
        session.log("quota_upsell_shown", mapOf("placement" to "precast"))
        viewModelScope.launch {
            val products = runCatching { session.products() }.getOrElse { emptyList() }
            _sheet.update {
                it?.copy(
                    coins = products.firstOrNull { p -> p.kind == ProductKind.COINS },
                    premiumTrial = products.firstOrNull { p -> p.kind == ProductKind.YEARLY }?.let(languageHolder.strings.paywall::trialLabel),
                )
            }
        }
    }

    fun onWatchAd() {
        val sh = _sheet.value ?: return
        if (sh.kind != PreCastSheetKind.AD || sh.busy) return
        session.log("precast_choice", mapOf("option" to "ad"))
        _sheet.value = sh.copy(busy = true, message = null)
        viewModelScope.launch {
            when (session.watchAdForReading()) {
                is AdResult.Granted -> castFromSheet()
                AdResult.NotCompleted -> settle(languageHolder.strings.common.adMustFinish)
                is AdResult.Error -> settle(languageHolder.strings.home.adUnavailableOrScripture)
                AdResult.LimitReached -> {
                    _sheet.update { it?.copy(kind = PreCastSheetKind.UPSELL, busy = false, message = languageHolder.strings.common.adLimitReached) }
                    if (_sheet.value != null) onUpsellShown()
                }
            }
        }
    }

    fun onBuyCoins() {
        val sh = _sheet.value ?: return
        if (sh.kind != PreCastSheetKind.UPSELL || sh.busy) return
        session.log("precast_choice", mapOf("option" to "coins"))
        session.log("quota_upsell_tap", mapOf("option" to "coins", "placement" to "precast"))
        _sheet.value = sh.copy(busy = true, message = null)
        viewModelScope.launch {
            // The price may not have loaded yet; the button works anyway, so look the pack up now.
            val coins = sh.coins ?: runCatching { session.products() }.getOrNull()?.firstOrNull { it.kind == ProductKind.COINS }
            if (coins == null) {
                settle(languageHolder.strings.home.productsFailed)
                return@launch
            }
            when (session.purchase(coins)) {
                is PurchaseResult.Success -> {
                    session.log("quota_upsell_purchase", mapOf("option" to "coins", "placement" to "precast"))
                    castFromSheet()
                }
                PurchaseResult.Cancelled -> settle(null)
                PurchaseResult.Pending -> settle(languageHolder.strings.paywall.pending)
                PurchaseResult.AwaitingPayment -> settle(languageHolder.strings.paywall.awaitingPayment)
                is PurchaseResult.Error -> settle(languageHolder.strings.common.paymentFailed)
            }
        }
    }

    fun onScriptureOnly() {
        val sh = _sheet.value ?: return
        if (sh.busy) return
        session.log("precast_choice", mapOf("option" to "scripture"))
        viewModelScope.launch { castFromSheet() }
    }

    /** Only logs: the screen opens the paywall, and the sheet waits underneath for READY. */
    fun onPremium() {
        val sh = _sheet.value ?: return
        if (sh.busy) return
        session.log("precast_choice", mapOf("option" to "premium"))
        if (sh.kind == PreCastSheetKind.UPSELL) {
            premiumTapped = true
            session.log("quota_upsell_tap", mapOf("option" to "premium", "placement" to "precast"))
        }
    }

    fun onCastFromReady() {
        if (_sheet.value?.kind != PreCastSheetKind.READY) return
        viewModelScope.launch { castFromSheet() }
    }

    /** Closing never casts, even if an ad or a purchase still finishes afterwards. */
    fun onSheetDismissed() {
        if (_sheet.value == null) return
        session.log("precast_choice", mapOf("option" to "dismiss"))
        _sheet.value = null
        pending = null
        // A Premium bought later, from anywhere else, is not this sheet's sale.
        premiumTapped = false
    }

    private fun settle(message: String?) = _sheet.update { it?.copy(busy = false, message = message) }

    private suspend fun castFromSheet() {
        val request = pending ?: return
        if (_sheet.value == null) return
        _sheet.value = null
        pending = null
        premiumTapped = false
        send(request)
    }

    private val _prayer = MutableStateFlow<CastRequest?>(null)

    /** The cast waiting on the prayer dialog, or null when it is closed. The prayer comes after any ad. */
    val prayer: StateFlow<CastRequest?> = _prayer.asStateFlow()

    private fun send(request: CastRequest) {
        castSent = true
        _prayer.value = request
        session.log("prayer_shown", mapOf("placement" to "iching"))
    }

    /** Prayed: the cast opens. */
    fun onPrayed() {
        val request = _prayer.value ?: return
        _prayer.value = null
        session.log("prayer_done", mapOf("placement" to "iching"))
        viewModelScope.launch { casts.send(request) }
    }

    /** Not ready yet: nothing is spent, and Start works again. An ad already watched stays as a credit. */
    fun onPrayerDismissed() {
        if (_prayer.value == null) return
        _prayer.value = null
        castSent = false
        session.log("prayer_dismissed", mapOf("placement" to "iching"))
    }

    /** Runs on every resume too: the app may have stayed open past midnight. */
    fun refreshDay() {
        viewModelScope.launch {
            val millis = nowMillis()
            now.value = millis
            today.value = bangkokEpochDay(millis)
            _dailyHexagram.value = getDaily(millis)
        }
        // A cast year hexagram never changes, so ask only until there is one (e.g. back from casting it).
        if (_yearHexagram.value == null) {
            viewModelScope.launch {
                val year = try {
                    loadYearHexagram()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                if (year != null) _yearHexagram.value = year
            }
        }
    }

}
