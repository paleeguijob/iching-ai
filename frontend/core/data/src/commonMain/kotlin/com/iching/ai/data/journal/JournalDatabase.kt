package com.iching.ai.data.journal

import androidx.room.ConstructedBy
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.iching.ai.domain.model.FollowUpTurn
import com.iching.ai.domain.model.InterpretationSource
import com.iching.ai.domain.model.LineType
import com.iching.ai.domain.model.Outcome
import com.iching.ai.domain.model.QuestionCategory
import com.iching.ai.domain.model.Reading
import com.iching.ai.domain.siamsi.PuaMode
import com.iching.ai.domain.siamsi.PuaResult
import com.iching.ai.domain.siamsi.SiamSiPick
import com.iching.ai.domain.wish.WishCategory
import com.iching.ai.domain.wish.WishInfo
import com.iching.ai.domain.wish.WishStatus
import com.iching.ai.domain.wish.WishVow
import com.iching.ai.domain.repository.JournalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

@Entity(
    tableName = "readings",
    indices = [Index("createdAtMillis"), Index("serverId")],
)
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val question: String,
    val createdAtMillis: Long,
    /** Six line values bottom to top, e.g. "789867". */
    val lineValues: String,
    val primaryId: Int,
    val relatingId: Int?,
    val interpretation: String,
    val source: String,
    // ---- added in version 2 ----
    val serverId: String? = null,
    val category: String? = null,
    val outcome: String? = null,
    val outcomeNote: String? = null,
    /** JSON array of {q, a}. */
    val followUpsJson: String? = null,
    // ---- added in version 5 ----
    /** The year of a new-year reading. */
    val yearOf: Int? = null,
    // ---- added in version 6 ----
    val siamsiSet: String? = null,
    val siamsiStick: Int? = null,
    // ---- added in version 8 ----
    /** A moon-block toss: the [PuaResult] name. */
    val puaResult: String? = null,
    /** Saks in the rite before it ended. */
    val puaSaks: Int? = null,
    // ---- added in version 9 ----
    /** A wish rite: the [WishCategory] wire value; the other wish columns are set only with it. */
    val wishCategory: String? = null,
    val wishVow: String? = null,
    val wishVowText: String? = null,
    val wishPuaTosses: Int? = null,
    val wishFestivalId: String? = null,
    val wishStatus: String? = null,
    val wishRemindAt: Long? = null,
    val wishReadAt: Long? = null,
    val wishFulfilledAt: Long? = null,
    val wishThankedAt: Long? = null,
    /** The ticked tasks in order, "0,2"; null for none (added in version 11). */
    val wishTasksDone: String? = null,
    // ---- added in version 10 ----
    /** How the moon blocks were asked: the [PuaMode] name; null on rows from before there was a choice. */
    val puaMode: String? = null,
)

/** A server reading the seeker deleted here that the server has not confirmed deleting yet. */
@Entity(tableName = "deleted_readings")
data class DeletedReadingEntity(@PrimaryKey val serverId: String)

/** A server reading whose outcome changed here and that the server has not confirmed saving yet. */
@Entity(tableName = "unsynced_outcomes")
data class UnsyncedOutcomeEntity(@PrimaryKey val serverId: String)

@Dao
interface ReadingDao {
    @Query("SELECT * FROM readings ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM readings WHERE id = :id")
    suspend fun get(id: Long): ReadingEntity?

    @Query("SELECT serverId FROM readings WHERE serverId IS NOT NULL")
    suspend fun serverIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReadingEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<ReadingEntity>)

    @Query("DELETE FROM readings WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM readings")
    suspend fun clear()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markDeleted(entity: DeletedReadingEntity)

    @Query("SELECT serverId FROM deleted_readings")
    suspend fun deletedServerIds(): List<String>

    @Query("DELETE FROM deleted_readings WHERE serverId = :serverId")
    suspend fun deletionSynced(serverId: String)

    @Query("DELETE FROM deleted_readings")
    suspend fun clearDeleted()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun markOutcomeUnsynced(entity: UnsyncedOutcomeEntity)

    @Query("SELECT readings.* FROM readings INNER JOIN unsynced_outcomes ON readings.serverId = unsynced_outcomes.serverId")
    suspend fun unsyncedOutcomes(): List<ReadingEntity>

    @Query("DELETE FROM unsynced_outcomes WHERE serverId = :serverId")
    suspend fun outcomeSynced(serverId: String)

    @Query("DELETE FROM unsynced_outcomes")
    suspend fun clearUnsyncedOutcomes()
}

@Database(entities = [ReadingEntity::class, DeletedReadingEntity::class, UnsyncedOutcomeEntity::class], version = 11)
@ConstructedBy(JournalDatabaseConstructor::class)
abstract class JournalDatabase : RoomDatabase() {
    abstract fun readingDao(): ReadingDao
}

/** v1 → v2: server id, category, "did it come true?" outcome and follow-up turns. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE readings ADD COLUMN serverId TEXT")
        connection.execSQL("ALTER TABLE readings ADD COLUMN category TEXT")
        connection.execSQL("ALTER TABLE readings ADD COLUMN outcome TEXT")
        connection.execSQL("ALTER TABLE readings ADD COLUMN outcomeNote TEXT")
        connection.execSQL("ALTER TABLE readings ADD COLUMN followUpsJson TEXT")
    }
}

/** v2 → v3: server readings deleted on this device, so a journal sync does not bring them back. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `deleted_readings` (`serverId` TEXT NOT NULL, PRIMARY KEY(`serverId`))")
    }
}

/** v3 → v4: outcomes the server has not saved yet, so they are not lost with the device. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `unsynced_outcomes` (`serverId` TEXT NOT NULL, PRIMARY KEY(`serverId`))")
    }
}

/** v4 → v5: the year of a new-year reading. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE readings ADD COLUMN yearOf INTEGER")
    }
}

/** v5 → v6: the slip of a Siam Si reading. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE readings ADD COLUMN siamsiSet TEXT")
        connection.execSQL("ALTER TABLE readings ADD COLUMN siamsiStick INTEGER")
    }
}

/** v6 → v7: indexes on createdAtMillis (journal ordering) and serverId (sync and outcome lookups). */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_readings_createdAtMillis` ON `readings` (`createdAtMillis`)")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_readings_serverId` ON `readings` (`serverId`)")
    }
}

/** v7 → v8: the answer of a moon-block rite and its saks. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE readings ADD COLUMN puaResult TEXT")
        connection.execSQL("ALTER TABLE readings ADD COLUMN puaSaks INTEGER")
    }
}

/** v8 → v9: a wish rite, its vow and where it stands. */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(connection: SQLiteConnection) {
        listOf(
            "wishCategory TEXT", "wishVow TEXT", "wishVowText TEXT", "wishPuaTosses INTEGER", "wishFestivalId TEXT",
            "wishStatus TEXT", "wishRemindAt INTEGER", "wishReadAt INTEGER", "wishFulfilledAt INTEGER", "wishThankedAt INTEGER",
        ).forEach { connection.execSQL("ALTER TABLE readings ADD COLUMN $it") }
    }
}

/** v9 → v10: how the moon blocks were asked. */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE readings ADD COLUMN puaMode TEXT")
    }
}

/** v10 → v11: which of the sage's tasks are ticked. */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE readings ADD COLUMN wishTasksDone TEXT")
    }
}

// Room generates the actual implementations for each platform.
@Suppress("KotlinNoActualForExpect")
expect object JournalDatabaseConstructor : RoomDatabaseConstructor<JournalDatabase> {
    override fun initialize(): JournalDatabase
}

@Serializable
private data class TurnJson(val q: String, val a: String)

private val json = Json { ignoreUnknownKeys = true }
private val turnsSerializer = ListSerializer(TurnJson.serializer())

internal fun ReadingEntity.toDomain() = Reading(
    id = id,
    question = question,
    createdAtMillis = createdAtMillis,
    lines = lineValues.map { LineType.fromValue(it.digitToInt()) },
    primaryId = primaryId,
    relatingId = relatingId,
    interpretation = interpretation,
    source = InterpretationSource.valueOf(source),
    serverId = serverId,
    category = QuestionCategory.fromWire(category),
    outcome = outcome?.let { runCatching { Outcome.valueOf(it) }.getOrNull() },
    outcomeNote = outcomeNote,
    followUps = followUpsJson
        ?.let { runCatching { json.decodeFromString(turnsSerializer, it) }.getOrNull() }
        .orEmpty()
        .map { FollowUpTurn(it.q, it.a) },
    yearOf = yearOf,
    siamsi = if (siamsiSet != null && siamsiStick != null) SiamSiPick(siamsiSet, siamsiStick) else null,
    pua = puaResult?.let { name -> PuaResult.entries.firstOrNull { it.name == name } },
    puaSaks = puaSaks ?: 0,
    puaMode = PuaMode.fromName(puaMode),
    wish = wishOf(),
)

private fun ReadingEntity.wishOf(): WishInfo? {
    val category = WishCategory.fromWire(wishCategory) ?: return null
    return WishInfo(
        category = category,
        vow = WishVow.fromWire(wishVow),
        vowText = wishVowText,
        puaTosses = wishPuaTosses ?: 1,
        festivalId = wishFestivalId,
        status = WishStatus.fromWire(wishStatus) ?: WishStatus.CAST,
        remindAtMillis = wishRemindAt,
        readAtMillis = wishReadAt,
        fulfilledAtMillis = wishFulfilledAt,
        thankedAtMillis = wishThankedAt,
        tasksDone = wishTasksDone?.split(',')?.mapNotNull { it.toIntOrNull() }?.toSet().orEmpty(),
    )
}

internal fun Reading.toEntity() = ReadingEntity(
    id = id,
    question = question,
    createdAtMillis = createdAtMillis,
    lineValues = lines.joinToString("") { it.value.toString() },
    primaryId = primaryId,
    relatingId = relatingId,
    interpretation = interpretation,
    source = source.name,
    serverId = serverId,
    category = category?.wire,
    outcome = outcome?.name,
    outcomeNote = outcomeNote,
    followUpsJson = if (followUps.isEmpty()) null else json.encodeToString(turnsSerializer, followUps.map { TurnJson(it.question, it.answer) }),
    yearOf = yearOf,
    siamsiSet = siamsi?.setId,
    siamsiStick = siamsi?.number,
    puaResult = pua?.name,
    puaSaks = if (pua != null) puaSaks else null,
    puaMode = if (pua != null) puaMode.name else null,
    wishCategory = wish?.category?.wire,
    wishVow = wish?.vow?.wire,
    wishVowText = wish?.vowText,
    wishPuaTosses = wish?.puaTosses,
    wishFestivalId = wish?.festivalId,
    wishStatus = wish?.status?.wire,
    wishRemindAt = wish?.remindAtMillis,
    wishReadAt = wish?.readAtMillis,
    wishFulfilledAt = wish?.fulfilledAtMillis,
    wishThankedAt = wish?.thankedAtMillis,
    wishTasksDone = wish?.tasksDone?.takeIf { it.isNotEmpty() }?.sorted()?.joinToString(","),
)

class RoomJournalRepository(private val dao: ReadingDao) : JournalRepository {
    override fun observeAll(): Flow<List<Reading>> = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun get(id: Long): Reading? = dao.get(id)?.toDomain()
    override suspend fun save(reading: Reading): Long = dao.upsert(reading.toEntity())
    override suspend fun delete(id: Long) {
        dao.get(id)?.serverId?.let { dao.outcomeSynced(it) }
        dao.delete(id)
    }

    override suspend fun markDeleted(serverId: String) = dao.markDeleted(DeletedReadingEntity(serverId))
    override suspend fun pendingDeletions(): List<String> = dao.deletedServerIds()
    override suspend fun deletionSynced(serverId: String) = dao.deletionSynced(serverId)
    override suspend fun markOutcomeUnsynced(serverId: String) = dao.markOutcomeUnsynced(UnsyncedOutcomeEntity(serverId))
    override suspend fun unsyncedOutcomes(): List<Reading> = dao.unsyncedOutcomes().map { it.toDomain() }
    override suspend fun outcomeSynced(serverId: String) = dao.outcomeSynced(serverId)

    override suspend fun clear() {
        dao.clear()
        dao.clearDeleted()
        dao.clearUnsyncedOutcomes()
    }

    override suspend fun mergeFromServer(readings: List<Reading>): Int {
        val known = dao.serverIds().toSet() + dao.deletedServerIds()
        val fresh = readings.filter { it.serverId != null && it.serverId !in known }
        if (fresh.isNotEmpty()) dao.upsertAll(fresh.map { it.copy(id = 0).toEntity() })
        return fresh.size
    }
}
