package com.limonatalp4.glasscalcproject.data.local

import android.content.Context
import android.database.DatabaseErrorHandler
import android.database.sqlite.SQLiteDatabase as FrameworkSQLiteDatabase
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
            val legacyFileExisted: Boolean = false
        )

        internal fun prepareLegacyEntriesForMigration(appContext: Context): MutableList<HistoryEntry> {
            val statePrefs = appContext.getSharedPreferences(
                LEGACY_MIGRATION_STATE_PREFS,
                Context.MODE_PRIVATE
            )
            val readResult = readLegacyPlaintextDatabase(appContext)
            if (!readResult.readSucceeded) {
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

            if (!readResult.legacyFileExisted || readResult.entries.isEmpty()) {
                purgeDatabaseFiles(appContext, LEGACY_UNENCRYPTED_DATABASE_NAME)
            }
            return readResult.entries
        }

        /**
         * Reads legacy plaintext calculation history entries from [LEGACY_UNENCRYPTED_DATABASE_NAME]
         * without deleting any database files.
         *
         * Opens the database with an empty [DatabaseErrorHandler] so the Android framework does
         * not delete corrupt files behind the scenes before [prepareLegacyEntriesForMigration] can
         * apply the retry counter policy. Deletion is intentionally deferred so callers can
         * distinguish between:
         * - a missing legacy main file (orphaned `-wal`, `-shm`, and `-journal` sidecars are still
         *   purged by [prepareLegacyEntriesForMigration]),
         * - a cleanly read legacy database with zero valid entries (purged immediately by
         *   [prepareLegacyEntriesForMigration]),
         * - non-empty legacy entries (migrated in [migrateLegacyEntriesOnOpen] and purged only
         *   after the transaction commits), and
         * - read failures (`readSucceeded == false`), where files remain preserved up to
         *   [MAX_LEGACY_READ_FAILURES] consecutive failed launches before purging.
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
                    legacyDb.rawQuery(
                        "SELECT expression, result, timestamp FROM history_entries ORDER BY timestamp ASC, id ASC LIMIT ${HistoryDao.MAX_HISTORY_ENTRIES}",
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
                }
                LegacyReadResult(
                    entries = extracted,
                    readSucceeded = true,
                    legacyFileExisted = true
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to read legacy plaintext history database", e)
                LegacyReadResult(
                    entries = mutableListOf(),
                    readSucceeded = false,
                    legacyFileExisted = true
                )
            }
        }

        internal fun purgeDatabaseFiles(context: Context, dbName: String) {
            runCatching { context.deleteDatabase(dbName) }
            val dbPath = context.getDatabasePath(dbName)
            listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
                val f = File("${dbPath.absolutePath}$suffix")
                if (f.exists()) {
                    runCatching { f.delete() }
                }
            }
        }

        private fun isRobolectricEnvironment(): Boolean =
            Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    }
}
