package com.iching.ai.domain.usecase

import com.iching.ai.domain.model.AppSettings
import com.iching.ai.domain.model.Hexagram
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.model.StreakUpdate
import com.iching.ai.domain.model.recordView
import com.iching.ai.domain.model.AppLanguage
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.oracle.ScriptureReadingComposer
import com.iching.ai.domain.oracle.bangkokEpochDay
import com.iching.ai.domain.oracle.dailyHexagramId
import com.iching.ai.domain.repository.HexagramRepository
import com.iching.ai.domain.repository.JournalRepository
import com.iching.ai.domain.repository.SettingsRepository
import com.iching.ai.domain.wish.WishRows
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow

class GetHexagramsUseCase(private val hexagrams: HexagramRepository) {
    suspend operator fun invoke(): List<Hexagram> = hexagrams.all()
}

class GetHexagramUseCase(private val hexagrams: HexagramRepository) {
    suspend operator fun invoke(id: Int): Hexagram = hexagrams.byId(id)
}

/** A contemplation for today, the same for everyone on a given date. */
class GetDailyHexagramUseCase(private val hexagrams: HexagramRepository) {
    suspend operator fun invoke(nowMillis: Long): Hexagram =
        hexagrams.byId(dailyHexagramId(bangkokEpochDay(nowMillis)))
}

/** Counts opening today's hexagram toward the streak. Safe to call more than once a day. */
class RecordDailyViewUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(nowMillis: Long): StreakUpdate {
        lateinit var update: StreakUpdate
        settings.update { current ->
            update = current.streak.recordView(bangkokEpochDay(nowMillis))
            current.copy(streak = update.state)
        }
        return update
    }
}

/** True the one time the app may offer the daily push; marks it as offered in the same write. */
class ClaimPushPromptUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(): Boolean {
        var claimed = false
        settings.update { current ->
            claimed = !current.pushPromptShown && !current.dailyPushEnabled
            if (claimed) current.copy(pushPromptShown = true) else current
        }
        return claimed
    }
}

/** Matches Thai name, Chinese name, pinyin, number or keyword. */
class SearchHexagramsUseCase(private val hexagrams: HexagramRepository) {
    suspend operator fun invoke(query: String): List<Hexagram> {
        val all = hexagrams.all()
        val q = query.trim().lowercase()
        if (q.isEmpty()) return all
        return all.filter { h ->
            h.id.toString() == q ||
                h.nameTh.lowercase().contains(q) ||
                h.nameCn.contains(q) ||
                h.pinyin.lowercase().contains(q) ||
                h.keywords.any { it.lowercase().contains(q) }
        }
    }
}

class ObserveJournalUseCase(private val journal: JournalRepository) {
    operator fun invoke(): Flow<List<Reading>> = journal.observeAll()
}

class GetReadingUseCase(private val journal: JournalRepository, private val resolveCast: ResolveCastUseCase) {
    /**
     * A reading fetched from the server without AI text has nothing of its own to show, so it reads as scripture.
     * A Siam Si slip or a moon-block toss has no cast to read from; it shows itself, so it comes back as it is.
     */
    suspend operator fun invoke(id: Long, lang: AppLanguage = AppLanguage.TH): Reading? = journal.get(id)?.let { reading ->
        if (reading.siamsi != null || reading.pua != null || (reading.interpretation.isNotBlank() && reading.source != InterpretationSource.SCRIPTURE)) reading
        else reading.copy(interpretation = ScriptureReadingComposer.compose(resolveCast(reading.lines), lang))
    }
}

class SaveReadingUseCase(private val journal: JournalRepository) {
    suspend operator fun invoke(reading: Reading): Long = journal.save(reading)
}

/** Saves on the device and the server; offline, the reading stays marked for the next sign-in. */
class SaveOutcomeUseCase(
    private val journal: JournalRepository,
    private val saveOnServer: suspend (String, Outcome?, String?) -> Unit,
) {
    suspend operator fun invoke(reading: Reading) {
        val serverId = reading.serverId
        if (serverId != null) journal.markOutcomeUnsynced(serverId)
        journal.save(reading)
        if (serverId == null) return
        try {
            saveOnServer(serverId, reading.outcome, reading.outcomeNote)
            journal.outcomeSynced(serverId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Still marked: AppSession retries.
        }
    }
}

/** Deletes on the device and the server; offline, the server copy stays marked for the next sign-in. */
class DeleteReadingUseCase(
    private val journal: JournalRepository,
    /** Drops the device's reminders of a deleted wish. */
    private val forgetWish: (String) -> Unit = {},
    private val rows: WishRows = WishRows(),
    private val deleteOnServer: suspend (String) -> Unit,
) {
    suspend operator fun invoke(id: Long) {
        val serverId = rows.hold {
            val reading = journal.get(id)
            val serverId = reading?.serverId
            if (serverId != null && reading.wish != null) forgetWish(serverId)
            if (serverId != null) journal.markDeleted(serverId)
            journal.delete(id)
            serverId
        } ?: return
        try {
            deleteOnServer(serverId)
            journal.deletionSynced(serverId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Still marked: AppSession retries, and merging from the server skips it meanwhile.
        }
    }
}

/** Free seekers see the last [days] days of their journal; null = everything (Premium). */
class FilterJournalUseCase {
    operator fun invoke(readings: List<Reading>, days: Int?, nowMillis: Long): Pair<List<Reading>, Int> {
        if (days == null) return readings to 0
        val cutoff = nowMillis - days * 24L * 60 * 60 * 1000
        // A wish waits months to come true and was paid for, so it stays in a free journal past the cut (spec 8.5).
        val (visible, hidden) = readings.partition { it.createdAtMillis >= cutoff || it.wish != null }
        return visible to hidden.size
    }
}

class ObserveSettingsUseCase(private val settings: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = settings.settings
}

class UpdateSettingsUseCase(private val settings: SettingsRepository) {
    suspend operator fun invoke(transform: (AppSettings) -> AppSettings) = settings.update(transform)
}
