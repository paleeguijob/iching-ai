package com.iching.ai.feature.siamsi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.tossPua
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The moon-blocks page: [result] is the answer of the last toss, null while the blocks wait. [landed] once its
 * animation finished, so a rebuilt screen draws it where it fell. [savedId] is its journal row once saved.
 */
data class PuaUi(val result: PuaResult? = null, val landed: Boolean = false, val savedId: Long? = null)

/**
 * A yes-or-no question answered by one toss of the moon blocks: no AI, no quota, no ad. Every toss goes into the
 * journal with its question, so tossing until the answer pleases is there to see.
 */
class PuaViewModel(
    private val save: suspend (Reading) -> Long,
    private val log: (String, Map<String, String>) -> Unit,
    private val random: Random = Random,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _state = MutableStateFlow(PuaUi())
    val state: StateFlow<PuaUi> = _state.asStateFlow()

    /** True after "toss again" on the same question, so analytics can see how often people re-toss. */
    private var repeat = false

    fun onToss(question: String) {
        if (_state.value.result != null) return
        val result = tossPua(random)
        val asked = question.trim()
        _state.value = PuaUi(result = result)
        log("pua_toss", mapOf("result" to result.name.lowercase(), "has_question" to asked.isNotEmpty().toString(), "repeat" to repeat.toString()))
        val reading = Reading(
            question = asked,
            createdAtMillis = nowMillis(),
            lines = emptyList(),
            primaryId = 0,
            relatingId = null,
            interpretation = "",
            source = InterpretationSource.SCRIPTURE,
            pua = result,
        )
        viewModelScope.launch {
            val id = save(reading)
            // Only if this toss is still on screen: a quick "toss again" must not take the old row's id.
            _state.update { if (it.result == result && it.savedId == null) it.copy(savedId = id) else it }
        }
    }

    fun logEvent(name: String, params: Map<String, String>) = log(name, params)

    fun onLanded() = _state.update { it.copy(landed = true) }

    /** The same question again: the blocks wait for another toss. */
    fun onTossAgain() {
        repeat = true
        _state.value = PuaUi()
    }

    /** The page clears its question; the next toss counts as a first one. */
    fun onNewQuestion() {
        repeat = false
        _state.value = PuaUi()
    }
}
