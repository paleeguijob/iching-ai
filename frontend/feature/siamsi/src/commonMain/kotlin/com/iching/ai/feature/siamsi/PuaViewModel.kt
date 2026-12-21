package com.iching.ai.feature.siamsi

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaOutcome
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.siamsi.tossPua
import kotlin.random.Random
import kotlin.time.Clock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The moon-blocks page: [rite] holds the tosses so far for this question. [landed] once the last toss's animation
 * finished, so a rebuilt screen draws it where it fell. [savedId] is the rite's journal row once saved. The way to ask
 * ([PuaRite.mode]) and [topic] can change until the first toss. [startedAt] is when that toss was made; it picks the
 * words of the answer.
 */
data class PuaUi(
    val rite: PuaRite = PuaRite(mode = PuaMode.QUICK),
    val topic: QuestionCategory? = null,
    val landed: Boolean = false,
    val savedId: Long? = null,
    val startedAt: Long = 0,
)

/**
 * A yes-or-no question put to the moon blocks: one toss answers a quick question, a big matter is tossed as at the
 * temple until three saks in a row, or until a laugh or a no ends it. No AI, no quota, no ad. Each rite is one journal row, kept up to date toss by toss, so a rite
 * left halfway is there too, and so is tossing until the answer pleases. Only a laugh, which answers nothing, gives
 * its row to the question asked again.
 */
class PuaViewModel(
    private val save: suspend (Reading) -> Long,
    private val log: (String, Map<String, String>) -> Unit,
    soundEnabled: Flow<Boolean>,
    mode: PuaMode = PuaMode.QUICK,
    topic: QuestionCategory? = null,
    private val random: Random = Random,
    private val nowMillis: () -> Long = { Clock.System.now().toEpochMilliseconds() },
) : ViewModel() {
    private val _state = MutableStateFlow(PuaUi(PuaRite(mode = mode), topic))
    val state: StateFlow<PuaUi> = _state.asStateFlow()

    val soundEnabled: StateFlow<Boolean> = soundEnabled.stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /**
     * True when a rite asks the same written question as the one before it, so analytics can see how often people
     * toss again hoping for another answer.
     */
    private var repeat = false
    private var lastAsked = ""

    /** The question of the rite under way: its journal row keeps the first toss's. */
    private var asked = ""

    /**
     * Saves run one at a time, so every toss of a rite lands in its row: [rows] maps each rite begun here, counted by
     * [riteNumber], to its journal row.
     */
    private val saving = Mutex()
    private val rows = mutableMapOf<Int, Long>()
    private var riteNumber = 0

    fun onMode(mode: PuaMode) = _state.update { if (it.rite.last == null) it.copy(rite = PuaRite(mode = mode)) else it }

    fun onTopic(topic: QuestionCategory?) = _state.update { if (it.rite.last == null) it.copy(topic = topic) else it }

    fun onToss(question: String) {
        val now = _state.value
        // Not while the last toss is in the air, and not once the rite is over.
        if (now.rite.done || (now.rite.last != null && !now.landed)) return
        val startedAt = if (now.rite.last == null) nowMillis() else now.startedAt
        if (now.rite.last == null) {
            lastAsked = asked
            asked = question.trim()
            repeat = asked.isNotEmpty() && asked == lastAsked
        }
        val result = tossPua(random)
        val rite = now.rite + result
        _state.value = now.copy(rite = rite, landed = false, startedAt = startedAt)
        log(
            "pua_toss",
            mapOf(
                "result" to result.name.lowercase(),
                "toss" to rite.tosses.size.toString(),
                "has_question" to asked.isNotEmpty().toString(),
                "repeat" to repeat.toString(),
                "mode" to modeOf(rite),
                "category" to categoryOf(now.topic),
            ),
        )
        if (rite.done) {
            log(
                "pua_rite",
                mapOf(
                    "outcome" to outcomeOf(rite),
                    "saks" to rite.saks.toString(),
                    "repeat" to repeat.toString(),
                    "mode" to modeOf(rite),
                    "category" to categoryOf(now.topic),
                ),
            )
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
            puaMode = rite.mode,
            category = now.topic,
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
        log("pua_to_iching", mapOf("outcome" to if (rite.done) outcomeOf(rite) else "unfinished", "has_question" to asked.isNotEmpty().toString(), "mode" to modeOf(rite)))
    }

    /** After a laugh, the same question asked better: a new rite in the same journal row, the way and topic kept. */
    fun onReword() {
        val now = _state.value
        if (now.rite.outcome != PuaOutcome.LAUGH) return
        log("pua_reword", mapOf("mode" to modeOf(now.rite), "has_question" to asked.isNotEmpty().toString()))
        _state.value = PuaUi(PuaRite(mode = now.rite.mode), now.topic)
    }

    /** The page clears its question for the next rite, which is asked the same way. */
    fun onNewQuestion() {
        riteNumber++
        _state.value = PuaUi(PuaRite(mode = _state.value.rite.mode))
    }

    private fun outcomeOf(rite: PuaRite) = if (rite.confirmed) "confirmed" else rite.last!!.name.lowercase()

    private fun modeOf(rite: PuaRite) = rite.mode.name.lowercase()

    private fun categoryOf(topic: QuestionCategory?) = topic?.wire ?: "none"
}
