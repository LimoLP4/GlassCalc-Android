package com.limonatalp4.glasscalcproject.data.local

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.os.Build
import android.util.Log
import androidx.core.content.edit
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import net.sqlcipher.database.SQLiteDatabase
import net.sqlcipher.database.SupportFactory
import java.io.File
import java.util.Locale

@Database(
    entities = [HistoryEntry::class],
    version = 1,
    exportSchema = false
)
abstract class GlassCalcDatabase : RoomDatabase() {

    abstract fun historyDao(): HistoryDao

    companion object {
        private const val TAG = "GlassCalcDatabase"
        internal const val LEGACY_UNENCRYPTED_DATABASE_NAME = "glass_calc_database"
        internal const val ENCRYPTED_DATABASE_NAME = "glass_calc_history_encrypted.db"

        @Volatile
        private var INSTANCE: GlassCalcDatabase? = null

        fun getInstance(context: Context): GlassCalcDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext ?: context).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): GlassCalcDatabase {
            if (isRobolectricEnvironment()) {
                return createInMemory(appContext)
            }

            SQLiteDatabase.loadLibs(appContext)
            val legacyEntries = prepareLegacyEntriesForMigration(appContext)
            val passphrase = DatabaseKeyManager.getOrCreateDatabasePassphrase(appContext)
            val factory = SupportFactory(passphrase)

            return Room.databaseBuilder(
                appContext,
                GlassCalcDatabase::class.java,
                ENCRYPTED_DATABASE_NAME
            )
                .openHelperFactory(factory)
                .addCallback(createLegacyMigrationCallback(appContext, legacyEntries))
                .build()
        }

        internal fun createLegacyMigrationCallback(
            appContext: Context,
            legacyEntries: MutableList<HistoryEntry>
        ): Callback = object : Callback() {
            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                migrateLegacyEntriesOnOpen(appContext, db, legacyEntries)
            }
        }

        internal fun migrateLegacyEntriesOnOpen(
            appContext: Context,
            db: SupportSQLiteDatabase,
            legacyEntries: MutableList<HistoryEntry>
        ) {
            if (legacyEntries.isEmpty()) {
                return
            }

            try {
                db.beginTransaction()
                try {
                    legacyEntries.forEach { entry ->
                        db.execSQL(
                            """
                            INSERT INTO history_entries (expression, result, timestamp)
                            SELECT ?, ?, ? WHERE NOT EXISTS (
                                SELECT 1 FROM history_entries WHERE expression = ? AND result = ? AND timestamp = ?
                            )
                            """.trimIndent(),
                            arrayOf<Any>(
                                entry.expression,
                                entry.result,
                                entry.timestamp,
                                entry.expression,
                                entry.result,
                                entry.timestamp
                            )
                        )
                    }
                    db.execSQL(
                        """
                        DELETE FROM history_entries WHERE id NOT IN (
                            SELECT id FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT ?
                        )
                        """.trimIndent(),
                        arrayOf<Any>(HistoryDao.MAX_HISTORY_ENTRIES)
                    )
                    db.setTransactionSuccessful()
                } finally {
                    db.endTransaction()
                }
                purgeDatabaseFiles(appContext, LEGACY_UNENCRYPTED_DATABASE_NAME)
                legacyEntries.clear()
            } catch (e: Exception) {
                Log.e(TAG, "Failed to migrate legacy history entries into encrypted database", e)
            }
        }

        internal fun createInMemory(context: Context): GlassCalcDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext ?: context,
                GlassCalcDatabase::class.java
            ).allowMainThreadQueries().build()

        internal const val LEGACY_MIGRATION_STATE_PREFS = "legacy_history_migration_state"
        internal const val KEY_FAILED_READ_ATTEMPTS = "failed_read_attempts"
        internal const val MAX_LEGACY_READ_FAILURES = 3

        internal data class LegacyReadResult(
            val entries: MutableList<HistoryEntry>,
            val readSucceeded: Boolean,
            val legacyFileExisted: Boolean = false,
            val permanentFailure: Boolean = false
        )

        /**
         * Prepares legacy plaintext history entries for migration before the encrypted database
         * opens.
         *
         * Behavior by outcome of [reader]:
         * - **Permanent read failure** (`readSucceeded == false && permanentFailure == true`):
         *   increments [KEY_FAILED_READ_ATTEMPTS] in [LEGACY_MIGRATION_STATE_PREFS] with
         *   `commit = true` and purges the legacy database files once [MAX_LEGACY_READ_FAILURES]
         *   consecutive permanent failures are reached.
         * - **Transient read failure** (`readSucceeded == false && permanentFailure == false`):
         *   preserves all legacy files and leaves [KEY_FAILED_READ_ATTEMPTS] untouched so valid
         *   unmigrated history is not deleted due to temporary locks, I/O, or disk-full errors.
         * - **Successful read** (`readSucceeded == true`): clears any prior
         *   [KEY_FAILED_READ_ATTEMPTS] counter and immediately purges legacy/orphaned files if the
         *   main database file is missing or contains zero valid entries (only when at least one
         *   file exists via [hasAnyDatabaseFiles]). Non-empty entries are returned for transactional
         *   migration in [migrateLegacyEntriesOnOpen].
         */
        internal fun prepareLegacyEntriesForMigration(
            appContext: Context,
            reader: (Context) -> LegacyReadResult = ::readLegacyPlaintextDatabase
        ): MutableList<HistoryEntry> {
            val statePrefs = appContext.getSharedPreferences(
                LEGACY_MIGRATION_STATE_PREFS,
                Context.MODE_PRIVATE
            )
            val readResult = reader(appContext)
            if (!readResult.readSucceeded) {
                if (!readResult.permanentFailure) {
                    Log.w(
                        TAG,
                        "Transient failure while reading legacy plaintext database '$LEGACY_UNENCRYPTED_DATABASE_NAME'; keeping files and failure counter unchanged for next launch."
                    )
                    return mutableListOf()
                }
                val previousAttempts = runCatching {
                    statePrefs.getInt(KEY_FAILED_READ_ATTEMPTS, 0)
                }.getOrDefault(0)
                val attempts = previousAttempts + 1
                if (attempts >= MAX_LEGACY_READ_FAILURES) {
                    Log.w(
                        TAG,
                        "Purging unreadable legacy plaintext database '$LEGACY_UNENCRYPTED_DATABASE_NAME' after $attempts consecutive failed read attempts."
                    )
                    purgeDatabaseFiles(appContext, LEGACY_UNENCRYPTED_DATABASE_NAME)
                    statePrefs.edit(commit = true) {
                        remove(KEY_FAILED_READ_ATTEMPTS)
                    }
                } else {
                    statePrefs.edit(commit = true) {
                        putInt(KEY_FAILED_READ_ATTEMPTS, attempts)
                    }
                }
                return mutableListOf()
            }

            if (statePrefs.contains(KEY_FAILED_READ_ATTEMPTS)) {
                statePrefs.edit(commit = true) {
                    remove(KEY_FAILED_READ_ATTEMPTS)
                }
            }

            if ((!readResult.legacyFileExisted || readResult.entries.isEmpty()) &&
                hasAnyDatabaseFiles(appContext, LEGACY_UNENCRYPTED_DATABASE_NAME)
            ) {
                purgeDatabaseFiles(appContext, LEGACY_UNENCRYPTED_DATABASE_NAME)
            }
            return readResult.entries
        }

        internal fun isPermanentLegacyReadFailure(e: Exception): Boolean =
            when (e) {
                is SQLiteDatabaseCorruptException -> true
                is SQLiteDatabaseLockedException,
                is SQLiteDiskIOException,
                is SQLiteFullException -> false
                is SQLiteException -> {
                    val msg = e.message.orEmpty()
                    msg.contains("no such table", ignoreCase = true) ||
                        msg.contains("no such column", ignoreCase = true) ||
                        msg.contains("file is not a database", ignoreCase = true) ||
                        msg.contains("database disk image is malformed", ignoreCase = true)
                }
                else -> false
            }

        internal fun hasAnyDatabaseFiles(
            context: Context,
            dbName: String = LEGACY_UNENCRYPTED_DATABASE_NAME
        ): Boolean {
            val dbPath = context.getDatabasePath(dbName)
            return listOf("", "-wal", "-shm", "-journal").any { suffix ->
                File("${dbPath.absolutePath}$suffix").exists()
            }
        }

        /**
         * Reads legacy plaintext calculation history entries from [LEGACY_UNENCRYPTED_DATABASE_NAME]
         * without deleting any database files.
         *
         * Opens the database with an empty [DatabaseErrorHandler] so the Android framework does
         * not delete corrupt files behind the scenes before [prepareLegacyEntriesForMigration] can
         * evaluate [LegacyReadResult.permanentFailure] via [isPermanentLegacyReadFailure]. Before
         * querying rows, checks `sqlite_master` and `PRAGMA table_info(history_entries)` so an
         * empty 0-byte file or a database without a compatible `history_entries` schema cleanly
         * yields zero entries (`readSucceeded = true`) without relying on exception message text.
         *
         * Deletion is intentionally deferred so callers can distinguish between:
         * - a missing legacy main file (orphaned `-wal`, `-shm`, and `-journal` sidecars are still
         *   purged by [prepareLegacyEntriesForMigration] if any exist),
         * - a cleanly read legacy database with zero valid entries or no compatible table (purged
         *   immediately by [prepareLegacyEntriesForMigration]),
         * - non-empty legacy entries (migrated in [migrateLegacyEntriesOnOpen] and purged only
         *   after the transaction commits), and
         * - read failures (`readSucceeded == false`), where permanent failures count toward
         *   [MAX_LEGACY_READ_FAILURES] while transient failures preserve files without counting.
         */
        internal fun readLegacyPlaintextDatabase(context: Context): LegacyReadResult {
            val legacyDbFile = context.getDatabasePath(LEGACY_UNENCRYPTED_DATABASE_NAME)
            val extracted = mutableListOf<HistoryEntry>()
            if (!legacyDbFile.exists()) {
                return LegacyReadResult(
                    entries = extracted,
                    readSucceeded = true,
                    legacyFileExisted = false
                )
            }

            return try {
                FrameworkSQLiteDatabase.openDatabase(
                    legacyDbFile.absolutePath,
                    null,
                    FrameworkSQLiteDatabase.OPEN_READONLY,
                    DatabaseErrorHandler { }
                ).use { legacyDb ->
                    val hasHistoryTable = legacyDb.rawQuery(
                        "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = 'history_entries' LIMIT 1",
                        null
                    ).use { tableCursor ->
                        tableCursor.moveToFirst()
                    }
                    if (hasHistoryTable) {
                        val columns = mutableSetOf<String>()
                        legacyDb.rawQuery("PRAGMA table_info(history_entries)", null).use { colCursor ->
                            val nameIndex = colCursor.getColumnIndex("name")
                            while (colCursor.moveToNext()) {
                                if (nameIndex >= 0) {
                                    colCursor.getString(nameIndex)?.lowercase(Locale.ROOT)?.let { columns.add(it) }
                                }
                            }
                        }
                        if (columns.containsAll(setOf("id", "expression", "result", "timestamp"))) {
                            legacyDb.rawQuery(
                                "SELECT expression, result, timestamp FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT ${HistoryDao.MAX_HISTORY_ENTRIES}",
                                null
                            ).use { cursor ->
                                while (cursor.moveToNext()) {
                                    val expr = cursor.getString(0)?.trim().orEmpty()
                                    val res = cursor.getString(1)?.trim().orEmpty()
                                    val ts = cursor.getLong(2)
                                    if (expr.isNotEmpty() && res.isNotEmpty()) {
                                        extracted.add(
                                            HistoryEntry(
                                                id = 0L,
                                                expression = expr,
                                                result = res,
                                                timestamp = ts
                                            )
                                        )
                                    }
                                }
                            }
                            extracted.reverse()
                        }
                    }
                }
                LegacyReadResult(
                    entries = extracted,
                    readSucceeded = true,
                    legacyFileExisted = true
                )
            } catch (e: Exception) {
                val permanent = isPermanentLegacyReadFailure(e)
                Log.e(
                    TAG,
                    "Failed to read legacy plaintext history database (permanent=$permanent)",
                    e
                )
                LegacyReadResult(
                    entries = mutableListOf(),
                    readSucceeded = false,
                    legacyFileExisted = true,
                    permanentFailure = permanent
                )
            }
        }

        internal fun purgeDatabaseFiles(context: Context, dbName: String) {
            try {
                context.deleteDatabase(dbName)
            } catch (_: Throwable) {
            }
            val dbPath = context.getDatabasePath(dbName)
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                val f = File("${dbPath.absolutePath}$suffix")
                if (f.exists()) {
                    try {
                        f.delete()
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        private fun isRobolectricEnvironment(): Boolean =
            Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }
}
