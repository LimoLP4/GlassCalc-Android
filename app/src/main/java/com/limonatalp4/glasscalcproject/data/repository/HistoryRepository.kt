package com.limonatalp4.glasscalcproject.data.repository

import android.content.Context
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.local.HistoryDao
import com.limonatalp4.glasscalcproject.data.local.HistoryEntry
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class HistoryRepository(
    private val historyDao: HistoryDao,
    private val preferences: GlassCalcPreferences? = null
) {
    constructor(
        context: Context,
        preferences: GlassCalcPreferences = GlassCalcPreferences(context.applicationContext)
    ) : this(
        historyDao = GlassCalcDatabase.getInstance(context.applicationContext).historyDao(),
        preferences = preferences
    )

    private val migrationMutex = Mutex()

    val historyFlow: Flow<List<CalculationHistoryItem>> =
        historyDao.observeRecent(HistoryDao.MAX_HISTORY_ENTRIES).map { entries ->
            entries.map { it.toCalculationHistoryItem() }
        }

    suspend fun getRecentSnapshot(): List<CalculationHistoryItem> =
        historyDao.getRecentSnapshot(HistoryDao.MAX_HISTORY_ENTRIES)
            .map { it.toCalculationHistoryItem() }

    suspend fun addEntry(
        expression: String,
        result: String,
        timestamp: Long = System.currentTimeMillis()
    ): Boolean {
        migrateLegacyHistoryIfNeeded()
        return historyDao.insertDeduplicatedAndTrim(
            HistoryEntry(
                id = 0L,
                expression = expression.trim(),
                result = result.trim(),
                timestamp = timestamp
            ),
            limit = HistoryDao.MAX_HISTORY_ENTRIES
        )
    }

    suspend fun deleteEntry(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun clearHistory() {
        historyDao.clearAll()
        preferences?.markLegacyHistoryMigrated()
    }

    suspend fun migrateLegacyHistoryIfNeeded() {
        val prefs = preferences ?: return
        migrationMutex.withLock {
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
                historyDao.insertMigratedEntries(
                    entriesOldestFirst = entriesOldestFirst,
                    limit = HistoryDao.MAX_HISTORY_ENTRIES
                )
            }
            prefs.markLegacyHistoryMigrated()
        }
    }
}
