package com.iching.ai.feature.wish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.repository.ApiException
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
import com.iching.ai.domain.wish.WishRite
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.wish.offeringsFor
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The wish rite up to the free cast. Analytics see the category, the festival and each step, never the wish or
 * the vow's words.
 */
class WishViewModel(
    private val api: OracleApi,
    private val festival: () -> Festival?,
    private val log: (String, Map<String, String>) -> Unit,
    private val random: Random = Random,
) : ViewModel() {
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

    fun onLanded() {
        val result = _landing.value ?: return
        _landing.value = null
        _rite.update { it.toss(result) }
        log("wish_pua", mapOf("result" to result.name.lowercase(), "toss" to _rite.value.tosses.size.toString()))
    }

    /** The free cast, once the gods accepted the wish; a second call while it runs does nothing. */
    fun castNow() {
        val r = _rite.value
        if (r.step != RiteStep.ACCEPTED) return
        _rite.value = r.startCast()
        _castError.value = null
        viewModelScope.launch {
            try {
                when (val res = api.castWish(r.category!!, r.wish, r.vow, r.vowText, r.tosses.size)) {
                    is WishCastResult.Cast -> {
                        _cast.value = res.cast
                        _rite.update { it.copy(step = RiteStep.PAY) }
                    }
                    is WishCastResult.Safety -> {
                        _safety.value = res.message
                        _rite.update { it.copy(step = RiteStep.WISH) }
                    }
                }
            } catch (e: ApiException) {
                _castError.value = e.reason
                _rite.update { it.copy(step = RiteStep.ACCEPTED) }
            }
        }
    }
}
