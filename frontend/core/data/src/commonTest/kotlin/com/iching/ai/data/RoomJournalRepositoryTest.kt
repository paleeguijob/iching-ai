package com.iching.ai.data

import com.iching.ai.data.journal.DeletedReadingEntity
import com.iching.ai.data.journal.ReadingDao
import com.iching.ai.data.journal.ReadingEntity
import com.iching.ai.data.journal.toDomain
import com.iching.ai.data.journal.RoomJournalRepository
import com.iching.ai.data.journal.UnsyncedOutcomeEntity
import com.iching.ai.data.journal.toDomain
import com.iching.ai.data.journal.toEntity
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.PuaRite
import com.iching.ai.domain.siamsi.SiamSiPick
import kotlin.test.Test
import kotlin.test.assertEquals

private class FakeDao : ReadingDao {
    val rows = mutableListOf<ReadingEntity>()
    val deleted = mutableSetOf<String>()
    override fun observeAll(): Flow<List<ReadingEntity>> = flowOf(rows)
    override suspend fun get(id: Long) = rows.firstOrNull { it.id == id }
    override suspend fun serverIds() = rows.mapNotNull { it.serverId }
    override suspend fun upsert(entity: ReadingEntity): Long {
        val id = if (entity.id == 0L) rows.size + 1L else entity.id
        rows += entity.copy(id = id)
        return id
    }
    override suspend fun upsertAll(entities: List<ReadingEntity>) {
        rows += entities
    }
    override suspend fun delete(id: Long) {
        rows.removeAll { it.id == id }
    }
    override suspend fun clear() = rows.clear()
    override suspend fun markDeleted(entity: DeletedReadingEntity) {
        deleted += entity.serverId
    }
    override suspend fun deletedServerIds() = deleted.toList()
    override suspend fun deletionSynced(serverId: String) {
        deleted -= serverId
    }
    override suspend fun clearDeleted() = deleted.clear()
    val unsynced = mutableSetOf<String>()
    override suspend fun markOutcomeUnsynced(entity: UnsyncedOutcomeEntity) {
        unsynced += entity.serverId
    }
    override suspend fun unsyncedOutcomes() = rows.filter { it.serverId in unsynced }
    override suspend fun outcomeSynced(serverId: String) {
        unsynced -= serverId
    }
    override suspend fun clearUnsyncedOutcomes() = unsynced.clear()
}

private fun serverReading(id: String) = Reading(
    question = "q", createdAtMillis = 1, lines = List(6) { LineType.YOUNG_YANG }, primaryId = 1, relatingId = null,
    interpretation = "text", source = InterpretationSource.AI, serverId = id,
)

class RoomJournalRepositoryTest {

    @Test
    fun mergeSkipsReadingsWaitingToBeDeleted() = runTest {
        val dao = FakeDao()
        val repo = RoomJournalRepository(dao)
        repo.markDeleted("gone")

        val added = repo.mergeFromServer(listOf(serverReading("gone"), serverReading("new")))

        assertEquals(1, added)
        assertEquals(listOf("new"), dao.rows.map { it.serverId })
    }

    @Test
    fun unsyncedOutcomesReturnTheMarkedReadings() = runTest {
        val dao = FakeDao()
        val repo = RoomJournalRepository(dao)
        repo.save(serverReading("a"))
        repo.save(serverReading("b"))

        repo.markOutcomeUnsynced("a")
        assertEquals(listOf("a"), repo.unsyncedOutcomes().map { it.serverId })

        repo.outcomeSynced("a")
        assertEquals(emptyList(), repo.unsyncedOutcomes())
    }

    @Test
    fun deletingAReadingForgetsItsUnsyncedOutcome() = runTest {
        val dao = FakeDao()
        val repo = RoomJournalRepository(dao)
        dao.rows += serverReading("a").toEntity().copy(id = 7)
        repo.markOutcomeUnsynced("a")

        repo.delete(7)

        assertEquals(emptySet(), dao.unsynced)
    }

    @Test
    fun clearForgetsUnsyncedOutcomes() = runTest {
        val dao = FakeDao()
        val repo = RoomJournalRepository(dao)
        repo.markOutcomeUnsynced("a")

        repo.clear()

        assertEquals(emptySet(), dao.unsynced)
    }

    @Test
    fun clearForgetsPendingDeletions() = runTest {
        val dao = FakeDao()
        val repo = RoomJournalRepository(dao)
        repo.markDeleted("gone")

        repo.clear()

        assertEquals(emptyList(), repo.pendingDeletions())
    }

    @Test
    fun theYearOfAReadingSurvivesTheEntity() {
        val reading = serverReading("s1").copy(yearOf = 2027, category = QuestionCategory.NEWYEAR)
        val back = reading.toEntity().toDomain()
        assertEquals(2027, back.yearOf)
        assertEquals(QuestionCategory.NEWYEAR, back.category)
    }

    @Test
    fun siamsiReadingKeepsItsSlipThroughSaveAndLoad() = runTest {
        val dao = FakeDao()
        val repo = RoomJournalRepository(dao)
        val slip = Reading(
            question = "", createdAtMillis = 1, lines = emptyList(), primaryId = 0, relatingId = null,
            interpretation = "", source = InterpretationSource.SCRIPTURE, siamsi = SiamSiPick("guanyin100", 17),
        )
        repo.save(slip)
        repo.save(serverReading("x"))
        // The fake DAO keeps rows as written (no generated ids), so read them back through the mapper.
        val (savedSlip, savedCast) = dao.rows.map { it.toDomain() }
        assertEquals("guanyin100", dao.rows[0].siamsiSet)
        assertEquals(17, dao.rows[0].siamsiStick)
        assertEquals(SiamSiPick("guanyin100", 17), savedSlip.siamsi)
        assertEquals(emptyList(), savedSlip.lines)
        assertEquals(null, savedCast.siamsi)
    }

    @Test
    fun aMoonBlockTossKeepsItsResultAndNothingElse() {
        val toss = Reading(
            question = "ไปสัมภาษณ์พรุ่งนี้ดีไหม", createdAtMillis = 5, lines = emptyList(), primaryId = 0, relatingId = null,
            interpretation = "", source = InterpretationSource.SCRIPTURE, pua = PuaResult.LAUGH,
        )
        val entity = toss.toEntity()
        assertEquals("LAUGH", entity.puaResult)
        val back = entity.toDomain()
        assertEquals(PuaResult.LAUGH, back.pua)
        assertEquals(null, back.siamsi)
        assertEquals(null, serverReading("y").toEntity().toDomain().pua)
        // A value from a newer app the mapper does not know reads as no toss rather than crashing the journal.
        assertEquals(null, entity.copy(puaResult = "SPIN").toDomain().pua)
    }

    @Test
    fun aMoonBlockRiteKeepsItsSaks() {
        val rite = Reading(
            question = "", createdAtMillis = 5, lines = emptyList(), primaryId = 0, relatingId = null,
            interpretation = "", source = InterpretationSource.SCRIPTURE, pua = PuaResult.SAK, puaSaks = 3,
        )
        assertEquals(3, rite.toEntity().puaSaks)
        assertEquals(3, rite.toEntity().toDomain().puaSaks)
        // Other readings leave the column empty.
        assertEquals(null, serverReading("y").toEntity().puaSaks)
    }

    @Test
    fun aMoonBlockRiteKeepsTheWayItWasAsked() {
        val quick = Reading(
            question = "", createdAtMillis = 5, lines = emptyList(), primaryId = 0, relatingId = null,
            interpretation = "", source = InterpretationSource.SCRIPTURE, pua = PuaResult.SAK, puaSaks = 1, puaMode = PuaMode.QUICK,
        )
        assertEquals("QUICK", quick.toEntity().puaMode)
        assertEquals(PuaMode.QUICK, quick.toEntity().toDomain().puaMode)
        assertEquals(null, serverReading("y").toEntity().puaMode)
        // A row from before the choice: one sak is still a rite left halfway, never a yes.
        val old = quick.toEntity().copy(puaMode = null).toDomain()
        assertEquals(null, PuaRite.of(old.pua!!, old.puaSaks, old.puaMode).outcome)
    }

    @Test
    fun aWishIsSavedAndReadBackWhole() = runTest {
        val repo = RoomJournalRepository(FakeDao())
        val wish = com.iching.ai.domain.wish.WishInfo(
            com.iching.ai.domain.wish.WishCategory.FAMILY, com.iching.ai.domain.wish.WishVow.OTHER, "สร้างศาลา", 2, "cny2570",
            com.iching.ai.domain.wish.WishStatus.READ, 30L, 6L, null, null,
        )
        val id = repo.save(serverReading("w1").copy(wish = wish))
        assertEquals(wish, repo.get(id)!!.wish)
        assertEquals(null, repo.get(repo.save(serverReading("plain")))!!.wish)
    }

    @Test
    fun theTickedTasksAreOneColumn() {
        val row = serverReading("w1").copy(
            wish = com.iching.ai.domain.wish.WishInfo(
                com.iching.ai.domain.wish.WishCategory.WORK, null, null, 1, null, com.iching.ai.domain.wish.WishStatus.READ, null, 6L, null, null,
                tasksDone = setOf(2, 0),
            ),
        )
        assertEquals("0,2", row.toEntity().wishTasksDone)
        assertEquals(setOf(0, 2), row.toEntity().toDomain().wish!!.tasksDone)
        assertEquals(null, row.copy(wish = row.wish!!.copy(tasksDone = emptySet())).toEntity().wishTasksDone)
        // A wish kept before the ticks has none.
        assertEquals(emptySet(), row.toEntity().copy(wishTasksDone = null).toDomain().wish!!.tasksDone)
    }
}
