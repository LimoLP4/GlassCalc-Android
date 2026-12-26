package com.limonatalp4.glasscalcproject.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {

    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = MAX_HISTORY_ENTRIES): Flow<List<HistoryEntry>>

    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT :limit")
    suspend fun getRecentSnapshot(limit: Int = MAX_HISTORY_ENTRIES): List<HistoryEntry>

    @Query("SELECT * FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT 1")
    suspend fun getLatestEntry(): HistoryEntry?

    @Query("SELECT COUNT(*) FROM history_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<HistoryEntry>)

    @Query("DELETE FROM history_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        "DELETE FROM history_entries WHERE id NOT IN " +
            "(SELECT id FROM history_entries ORDER BY timestamp DESC, id DESC LIMIT :limit)"
    )
    suspend fun trimToLimit(limit: Int = MAX_HISTORY_ENTRIES)

    @Query("DELETE FROM history_entries")
    suspend fun clearAll()

    @Transaction
    suspend fun insertDeduplicatedAndTrim(
        entry: HistoryEntry,
        limit: Int = MAX_HISTORY_ENTRIES
    ): Boolean {
        val normalizedExpr = entry.expression.trim()
        val normalizedResult = entry.result.trim()
        if (normalizedExpr.isEmpty() || normalizedResult.isEmpty()) return false

        val latest = getLatestEntry()
        if (latest != null &&
            latest.expression.trim() == normalizedExpr &&
            latest.result.trim() == normalizedResult
        ) {
            return false
        }

        insert(
            entry.copy(
                expression = normalizedExpr,
                result = normalizedResult
            )
        )
        trimToLimit(limit)
        return true
    }

    @Transaction
    suspend fun insertMigratedEntries(
        entriesOldestFirst: List<HistoryEntry>,
        limit: Int = MAX_HISTORY_ENTRIES
    ) {
        if (entriesOldestFirst.isEmpty()) return
        val existing = getRecentSnapshot(limit)
            .map { it.expression.trim() to it.result.trim() }
            .toHashSet()
        val toInsert = ArrayList<HistoryEntry>(entriesOldestFirst.size)
        var previousKey: Pair<String, String>? = null
        for (candidate in entriesOldestFirst) {
            val expr = candidate.expression.trim()
            val res = candidate.result.trim()
            if (expr.isEmpty() || res.isEmpty()) continue
            val key = expr to res
            if (key in existing || key == previousKey) continue
            toInsert.add(candidate.copy(expression = expr, result = res))
            previousKey = key
        }
        if (toInsert.isNotEmpty()) {
            insertAll(toInsert)
        }
        trimToLimit(limit)
    }

    companion object {
        const val MAX_HISTORY_ENTRIES = 20
    }
}
