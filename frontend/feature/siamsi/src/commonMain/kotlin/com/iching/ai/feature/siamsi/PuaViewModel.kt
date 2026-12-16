package com.iching.ai.feature.siamsi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.siamsi.tossPua
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The moon-blocks page: [rite] holds the tosses so far for this question. [landed] once the last toss's animation
 * finished, so a rebuilt screen draws it where it fell. [savedId] is the rite's journal row once saved.
 */
data class PuaUi(val rite: PuaRite = PuaRite(), val landed: Boolean = false, val savedId: Long? = null)

/**
 * A yes-or-no question put to the moon blocks as at the temple: tossed until three saks in a row, or until a laugh
 * or a no ends it. No AI, no quota, no ad. Each rite is one journal row, kept up to date toss by toss, so a rite
 * left halfway is there too, and so is tossing until the answer pleases.
 */
class PuaViewModel(
    private val save: suspend (Reading) -> Long,
    private val log: (String, Map<String, String>) -> Unit,
    private val random: Random = Random,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _state = MutableStateFlow(PuaUi())
    val state: StateFlow<PuaUi> = _state.asStateFlow()

    /** True after "toss again" on the same question, so analytics can see how often people start over. */
    private var repeat = false

    /** The question and start time of the rite under way: its journal row keeps the first toss's. */
    private var asked = ""
    private var startedAt = 0L

    /**
     * Saves run one at a time, so every toss of a rite lands in its row: [rows] maps each rite begun here, counted by
     * [riteNumber], to its journal row.
     */
    private val saving = Mutex()
    private val rows = mutableMapOf<Int, Long>()
    private var riteNumber = 0

    fun onToss(question: String) {
        val now = _state.value
        // Not while the last toss is in the air, and not once the rite is over.
        if (now.rite.done || (now.rite.last != null && !now.landed)) return
        if (now.rite.last == null) {
            asked = question.trim()
            startedAt = nowMillis()
        }
        val result = tossPua(random)
        val rite = now.rite + result
        _state.value = now.copy(rite = rite, landed = false)
        log(
            "pua_toss",
            mapOf(
                "result" to result.name.lowercase(),
                "toss" to rite.tosses.size.toString(),
                "has_question" to asked.isNotEmpty().toString(),
                "repeat" to repeat.toString(),
            ),
        )
        if (rite.done) {
            log("pua_rite", mapOf("outcome" to outcomeOf(rite), "saks" to rite.saks.toString(), "repeat" to repeat.toString()))
        }
        val reading = Reading(
            question = asked,
            createdAtMillis = startedAt,
            lines = emptyList(),
            primaryId = 0,
            relatingId = null,
            interpretation = "",
            source = InterpretationSource.SCRIPTURE,
            pua = result,
            puaSaks = rite.saks,
        )
        val number = riteNumber
        viewModelScope.launch {
            saving.withLock {
                val id = save(reading.copy(id = rows[number] ?: 0))
                rows[number] = id
                // Started over meanwhile: the toss is kept in its own rite's row, but the page shows the new rite.
                if (number == riteNumber) _state.update { it.copy(savedId = id) }
            }
        }
    }

    fun logEvent(name: String, params: Map<String, String>) = log(name, params)

    fun onLanded() = _state.update { it.copy(landed = true) }

    /** The question goes on to the I Ching: counted, since this is the way from the free blocks to a reading. */
    fun onAskIChing() {
        val rite = _state.value.rite
        log("pua_to_iching", mapOf("outcome" to if (rite.done) outcomeOf(rite) else "unfinished", "has_question" to asked.isNotEmpty().toString()))
    }

    /** The same question again, from the first toss. */
    fun onTossAgain() {
        repeat = true
        reset()
    }

    /** The page clears its question; the next rite counts as a first one. */
    fun onNewQuestion() {
        repeat = false
        reset()
    }

    private fun reset() {
        riteNumber++
        _state.value = PuaUi()
    }

    private fun outcomeOf(rite: PuaRite) = if (rite.confirmed) "confirmed" else rite.last!!.name.lowercase()
}
