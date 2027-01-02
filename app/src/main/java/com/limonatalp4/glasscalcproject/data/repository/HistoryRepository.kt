package com.limonatalp4.glasscalcproject.data.repository

import android.content.Context
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.local.HistoryDao
import com.limonatalp4.glasscalcproject.data.local.HistoryEntry
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

class HistoryRepository private constructor(
    private val daoProvider: suspend () -> HistoryDao,
    private val preferences: GlassCalcPreferences? = null
) {
    constructor(
        historyDao: HistoryDao,
        preferences: GlassCalcPreferences? = null
    ) : this(
        daoProvider = { historyDao },
        preferences = preferences
    )

    constructor(
        context: Context,
        preferences: GlassCalcPreferences = GlassCalcPreferences(context.applicationContext ?: context)
    ) : this(
        daoProvider = {
            val appCtx = context.applicationContext ?: context
            withContext(GlassCalcDispatchers.io) {
                GlassCalcDatabase.getInstance(appCtx).historyDao()
            }
        },
        preferences = preferences
    )

    val historyFlow: Flow<List<CalculationHistoryItem>> = flow {
        val dao = daoProvider()
        emitAll(
            dao.observeRecent(HistoryDao.MAX_HISTORY_ENTRIES).map { entries ->
                entries.map { it.toCalculationHistoryItem() }
            }
        )
    }.flowOn(GlassCalcDispatchers.io)

    suspend fun getRecentSnapshot(): List<CalculationHistoryItem> =
        withContext(GlassCalcDispatchers.io) {
            daoProvider().getRecentSnapshot(HistoryDao.MAX_HISTORY_ENTRIES)
                .map { it.toCalculationHistoryItem() }
        }

    suspend fun addEntry(
        expression: String,
        result: String,
        timestamp: Long = System.currentTimeMillis(),
        expectedClearEpoch: Long? = null
    ): Boolean = withContext(GlassCalcDispatchers.io) {
        migrationMutex.withLock {
            if (expectedClearEpoch != null && globalClearEpoch.get() != expectedClearEpoch) {
                return@withLock false
            }
            migrateLegacyHistoryIfNeededLocked()
            daoProvider().insertDeduplicatedAndTrim(
                HistoryEntry(
                    id = 0L,
                    expression = expression.trim(),
                    result = result.trim(),
                    timestamp = timestamp
                ),
                limit = HistoryDao.MAX_HISTORY_ENTRIES
            )
        }
    }

    suspend fun deleteEntry(id: Long) {
        withContext(GlassCalcDispatchers.io) {
            migrationMutex.withLock {
                daoProvider().deleteById(id)
            }
        }
    }

    suspend fun clearHistory(advanceEpoch: Boolean = true) {
        if (advanceEpoch) {
            globalClearEpoch.incrementAndGet()
        }
        withContext(GlassCalcDispatchers.io) {
            migrationMutex.withLock {
                daoProvider().clearAll()
                preferences?.markLegacyHistoryMigrated()
            }
        }
    }

    suspend fun migrateLegacyHistoryIfNeeded() {
        if (preferences == null) return
        withContext(GlassCalcDispatchers.io) {
            migrationMutex.withLock {
                migrateLegacyHistoryIfNeededLocked()
            }
        }
    }

    private suspend fun migrateLegacyHistoryIfNeededLocked() {
        val prefs = preferences ?: return
        if (prefs.legacyHistoryMigratedFlow.first()) return
        val legacyItems = prefs.historyFlow.first()
        if (legacyItems.isNotEmpty()) {
            // Legacy DataStore items were stored newest-first; insert oldest-first so auto-generated IDs
            // preserve exact order when queried via ORDER BY timestamp DESC, id DESC.
            val entriesOldestFirst = legacyItems
                .take(HistoryDao.MAX_HISTORY_ENTRIES)
                .reversed()
                .map { item ->
                    HistoryEntry(
                        id = 0L,
                        expression = item.expression.trim(),
                        result = item.result.trim(),
                        timestamp = item.timestamp
                    )
                }
            daoProvider().insertMigratedEntries(
                entriesOldestFirst = entriesOldestFirst,
                limit = HistoryDao.MAX_HISTORY_ENTRIES
            )
        }
        prefs.markLegacyHistoryMigrated()
    }

    companion object {
        // Shared across all HistoryRepository instances (e.g. CalculatorViewModel & WidgetSyncHelper)
        // so clearHistory(), addEntry(), deleteEntry(), and legacy migration serialize globally.
        private val migrationMutex = Mutex()
        private val globalClearEpoch = AtomicLong(0L)

        fun currentClearEpoch(): Long = globalClearEpoch.get()

        fun advanceClearEpoch(): Long = globalClearEpoch.incrementAndGet()
    }
}
