package com.iching.ai.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.iching.ai.data.journal.MIGRATION_10_11
import com.iching.ai.data.journal.MIGRATION_4_5
import com.iching.ai.data.journal.MIGRATION_5_6
import com.iching.ai.data.journal.MIGRATION_6_7
import com.iching.ai.data.journal.MIGRATION_7_8
import com.iching.ai.data.journal.MIGRATION_8_9
import com.iching.ai.data.journal.MIGRATION_9_10
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * There is no SQLite engine on the host JVM, so this records the SQL the migration runs.
 * Adding one nullable column is what keeps every existing reading and gives it yearOf = NULL.
 */
private class RecordingConnection : SQLiteConnection {
    val executed = mutableListOf<String>()

    override fun prepare(sql: String): SQLiteStatement {
        executed += sql
        return object : SQLiteStatement {
            override fun bindBlob(index: Int, value: ByteArray) = Unit
            override fun bindDouble(index: Int, value: Double) = Unit
            override fun bindLong(index: Int, value: Long) = Unit
            override fun bindText(index: Int, value: String) = Unit
            override fun bindNull(index: Int) = Unit
            override fun getBlob(index: Int) = ByteArray(0)
            override fun getDouble(index: Int) = 0.0
            override fun getLong(index: Int) = 0L
            override fun getText(index: Int) = ""
            override fun isNull(index: Int) = true
            override fun getColumnCount() = 0
            override fun getColumnName(index: Int) = ""
            override fun getColumnType(index: Int) = 0
            override fun step() = false
            override fun reset() = Unit
            override fun clearBindings() = Unit
            override fun close() = Unit
        }
    }

    override fun close() = Unit
}

class JournalMigrationTest {

    // Data retention is verified on a device (Task 10) because the host JVM cannot load SQLite.
    @Test
    fun migration4To5AddsYearOfColumn() {
        val connection = RecordingConnection()
        MIGRATION_4_5.migrate(connection)

        assertEquals(4, MIGRATION_4_5.startVersion)
        assertEquals(5, MIGRATION_4_5.endVersion)
        // Only an added nullable column: no table is dropped or rebuilt, so no reading is lost.
        assertEquals(listOf("ALTER TABLE readings ADD COLUMN yearOf INTEGER"), connection.executed)
    }

    @Test
    fun migration5To6AddsSiamSiColumns() {
        val connection = RecordingConnection()
        MIGRATION_5_6.migrate(connection)
        assertEquals(5, MIGRATION_5_6.startVersion)
        assertEquals(6, MIGRATION_5_6.endVersion)
        assertEquals(
            listOf("ALTER TABLE readings ADD COLUMN siamsiSet TEXT", "ALTER TABLE readings ADD COLUMN siamsiStick INTEGER"),
            connection.executed,
        )
    }

    @Test
    fun migration6To7AddsIndices() {
        val connection = RecordingConnection()
        MIGRATION_6_7.migrate(connection)
        assertEquals(6, MIGRATION_6_7.startVersion)
        assertEquals(7, MIGRATION_6_7.endVersion)
        assertEquals(
            listOf(
                "CREATE INDEX IF NOT EXISTS `index_readings_createdAtMillis` ON `readings` (`createdAtMillis`)",
                "CREATE INDEX IF NOT EXISTS `index_readings_serverId` ON `readings` (`serverId`)",
            ),
            connection.executed,
        )
    }

    @Test
    fun migration7To8AddsTheMoonBlockColumn() {
        val connection = RecordingConnection()
        MIGRATION_7_8.migrate(connection)
        assertEquals(7, MIGRATION_7_8.startVersion)
        assertEquals(8, MIGRATION_7_8.endVersion)
        assertEquals(
            listOf("ALTER TABLE readings ADD COLUMN puaResult TEXT", "ALTER TABLE readings ADD COLUMN puaSaks INTEGER"),
            connection.executed,
        )
    }

    @Test
    fun migration8To9AddsTheWishColumnsOnly() {
        val connection = RecordingConnection()
        MIGRATION_8_9.migrate(connection)
        assertEquals(8, MIGRATION_8_9.startVersion)
        assertEquals(9, MIGRATION_8_9.endVersion)
        // Only nullable columns are added, so every v8 reading, its moon-block answer included, is kept.
        assertEquals(
            listOf(
                "ALTER TABLE readings ADD COLUMN wishCategory TEXT",
                "ALTER TABLE readings ADD COLUMN wishVow TEXT",
                "ALTER TABLE readings ADD COLUMN wishVowText TEXT",
                "ALTER TABLE readings ADD COLUMN wishPuaTosses INTEGER",
                "ALTER TABLE readings ADD COLUMN wishFestivalId TEXT",
                "ALTER TABLE readings ADD COLUMN wishStatus TEXT",
                "ALTER TABLE readings ADD COLUMN wishRemindAt INTEGER",
                "ALTER TABLE readings ADD COLUMN wishReadAt INTEGER",
                "ALTER TABLE readings ADD COLUMN wishFulfilledAt INTEGER",
                "ALTER TABLE readings ADD COLUMN wishThankedAt INTEGER",
            ),
            connection.executed,
        )
    }

    @Test
    fun migration9To10AddsTheMoonBlockMode() {
        val connection = RecordingConnection()
        MIGRATION_9_10.migrate(connection)
        assertEquals(9 to 10, MIGRATION_9_10.startVersion to MIGRATION_9_10.endVersion)
        assertEquals(listOf("ALTER TABLE readings ADD COLUMN puaMode TEXT"), connection.executed)
    }

    @Test
    fun migration10To11AddsTheTickedTasks() {
        val connection = RecordingConnection()
        MIGRATION_10_11.migrate(connection)
        assertEquals(10 to 11, MIGRATION_10_11.startVersion to MIGRATION_10_11.endVersion)
        assertEquals(listOf("ALTER TABLE readings ADD COLUMN wishTasksDone TEXT"), connection.executed)
    }
}
