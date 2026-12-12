package com.limonatalp4.glasscalcproject.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.limonatalp4.glasscalcproject.data.model.CalculationHistoryItem

@Entity(tableName = "history_entries")
data class HistoryEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "expression")
    val expression: String,
    @ColumnInfo(name = "result")
    val result: String,
    @ColumnInfo(name = "timestamp")
    val timestamp: Long
) {
    fun toCalculationHistoryItem(): CalculationHistoryItem = CalculationHistoryItem(
        id = id,
        expression = expression,
        result = result,
        timestamp = timestamp
    )
}
