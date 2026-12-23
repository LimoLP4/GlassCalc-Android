package com.limonatalp4.glasscalcproject.widget

import android.content.Context
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.limonatalp4.glasscalcproject.data.local.GlassCalcDatabase
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import com.limonatalp4.glasscalcproject.data.repository.HistoryRepository
import com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Shared synchronization helper between the main GlassCalc application and Glance homescreen widgets
 * (Single Source of Truth) with strict filtering for complex formulas and full SQLCipher Room
 * persistence for both overwritten complex formulas and completed widget calculations.
 */
object WidgetSyncHelper {

    /**
     * Allowed characters that can be directly typed on the widget's 4x5 mini keypad:
     * - Digits: 0-9
     * - Decimal separators: , and .
     * - Operators: +, -, −, ×, *, ÷, /, %
     * - Optional whitespace
     */
    private val ALLOWED_WIDGET_CHARS = setOf(
        '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
        ',', '.',
        '+', '-', '−', '×', '*', '÷', '/',
        '%', ' ',
        'E', 'e'
    )

    private val SCIENTIFIC_EXPONENT_REGEX = Regex("""(?<=\d)[eE][+\-−]?\d+""")

    /**
     * Verifies whether [expression] consists exclusively of tokens/operators supported by the widget.
     * Complex formulas with scientific functions (sin, cos, tan, log, etc.), roots, powers, constants (π, e),
     * variables, or parentheses return false. Scientific notation exponents (e.g. `1.23E15`, `1.5E-8`) are allowed.
     *
     * An empty or blank expression returns true (representing Clear / AC).
     */
    fun isWidgetCompatible(expression: String?): Boolean {
        if (expression.isNullOrBlank()) return true
        if (!expression.all { it in ALLOWED_WIDGET_CHARS }) return false
        if (expression.any { it == 'E' || it == 'e' }) {
            val withoutSci = SCIENTIFIC_EXPONENT_REGEX.replace(expression, "")
            if (withoutSci.any { it == 'E' || it == 'e' }) return false
        }
        return true
    }

    /**
     * Synchronizes expression and result from the main app into the Glance widget.
     * Complex expressions are ignored to prevent corrupting the mini widget state.
     * An empty expression (AC / Clear) always resets the widget cleanly.
     *
     * @return true if applied to the widget, false if skipped due to incompatibility.
     */
    suspend fun syncAppToWidget(
        context: Context,
        expression: String,
        result: String,
        hasError: Boolean = false,
        justCalculated: Boolean = false
    ): Boolean {
        val trimmedExpr = expression.trim()
        if (trimmedExpr.isNotEmpty() && !isWidgetCompatible(trimmedExpr)) {
            return false
        }

        val appContext = context.applicationContext ?: context
        withContext(Dispatchers.IO) {
            try {
                val effectiveResult = if (trimmedExpr.isEmpty()) "0" else result.trim()
                val validGlanceIds = GlassCalcWidget.getValidGlanceIds(appContext)
                if (validGlanceIds.isNotEmpty()) {
                    val widget = GlassCalcWidget()
                    validGlanceIds.forEach { glanceId ->
                        try {
                            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                                prefs.toMutablePreferences().apply {
                                    this[GlassCalcWidget.KEY_EXPRESSION] = trimmedExpr
                                    this[GlassCalcWidget.KEY_RESULT] = effectiveResult
                                    this[GlassCalcWidget.KEY_HAS_ERROR] = hasError
                                    this[GlassCalcWidget.KEY_JUST_CALCULATED] = justCalculated
                                }
                            }
                            widget.update(appContext, glanceId)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                        }
                    }
                }

                // Persist calculation state to shared GlassCalcPreferences
                val prefs = GlassCalcPreferences(appContext)
                prefs.saveCalculationState(
                    expression = trimmedExpr,
                    result = effectiveResult
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
        return true
    }

    /**
     * Checks if the previous expression in shared state is a complex formula and archives it into
     * the SQLCipher-encrypted Room history database before it gets overwritten by a widget action.
     * Deduplication prevents multiple identical entries in history during continuous widget typing.
     */
    suspend fun archiveComplexExpressionBeforeWidgetOverwriteIfNeeded(
        prefs: GlassCalcPreferences,
        historyRepository: HistoryRepository = HistoryRepository(prefs.appContext, prefs)
    ): Boolean {
        return try {
            val (previousExpr, previousResult) = prefs.savedStateFlow.first()
            val trimmedPrevious = previousExpr.trim()
            if (trimmedPrevious.isNotEmpty() && !isWidgetCompatible(trimmedPrevious)) {
                historyRepository.addEntry(
                    expression = trimmedPrevious,
                    result = if (previousResult.isBlank()) "0" else previousResult.trim(),
                    timestamp = System.currentTimeMillis()
                )
            } else {
                false
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Ensures the SQLCipher-encrypted [GlassCalcDatabase] is initialized and records a completed
     * calculation into encrypted Room history (matching [CalculatorViewModel.onEquals]).
     * Safe for background widget receivers (runs on IO, recovers gracefully on Keystore errors).
     */
    suspend fun recordWidgetCalculationToEncryptedHistory(
        context: Context,
        expression: String,
        result: String,
        historyRepository: HistoryRepository? = null
    ): Boolean {
        val trimmedExpr = expression.trim()
        val trimmedResult = result.trim()
        if (trimmedExpr.isEmpty() || trimmedResult.isEmpty()) return false

        val appContext = context.applicationContext ?: context
        return withContext(GlassCalcDispatchers.io) {
            try {
                GlassCalcDatabase.getInstance(appContext)
                val repo = historyRepository ?: HistoryRepository(appContext, GlassCalcPreferences(appContext))
                repo.addEntry(
                    expression = trimmedExpr,
                    result = trimmedResult,
                    timestamp = System.currentTimeMillis()
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                false
            }
        }
    }

    /**
     * Synchronizes a widget-originated calculation action into all widget instances
     * and persists it to the shared [GlassCalcPreferences] data store.
     *
     * Before overwriting the shared state, any existing complex formula in DataStore is
     * automatically archived into the SQLCipher-encrypted Room history database.
     * When [recordToHistory] is true (e.g. `=` evaluated cleanly), the calculation itself is
     * also saved to the SQLCipher-encrypted history database so it immediately appears in the app.
     */
    suspend fun syncWidgetAction(
        context: Context,
        expression: String,
        result: String,
        hasError: Boolean = false,
        justCalculated: Boolean = false,
        recordToHistory: Boolean = false
    ) {
        val appContext = context.applicationContext ?: context
        withContext(Dispatchers.IO) {
            try {
                val prefs = GlassCalcPreferences(appContext)
                val historyRepository = HistoryRepository(appContext, prefs)

                // Archive complex formula into SQLCipher Room history before overwriting with widget action
                archiveComplexExpressionBeforeWidgetOverwriteIfNeeded(prefs, historyRepository)

                val effectiveResult = if (expression.isEmpty()) "0" else result.trim()
                if (recordToHistory && !hasError && expression.isNotBlank()) {
                    try {
                        GlassCalcDatabase.getInstance(appContext)
                        historyRepository.addEntry(
                            expression = expression.trim(),
                            result = effectiveResult,
                            timestamp = System.currentTimeMillis()
                        )
                    } catch (ce: CancellationException) {
                        throw ce
                    } catch (_: Throwable) {
                    }
                }

                val validGlanceIds = GlassCalcWidget.getValidGlanceIds(appContext)
                if (validGlanceIds.isNotEmpty()) {
                    val widget = GlassCalcWidget()
                    validGlanceIds.forEach { glanceId ->
                        try {
                            updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { widgetPrefs ->
                                widgetPrefs.toMutablePreferences().apply {
                                    this[GlassCalcWidget.KEY_EXPRESSION] = expression
                                    this[GlassCalcWidget.KEY_RESULT] = effectiveResult
                                    this[GlassCalcWidget.KEY_HAS_ERROR] = hasError
                                    this[GlassCalcWidget.KEY_JUST_CALCULATED] = justCalculated
                                }
                            }
                            widget.update(appContext, glanceId)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                        }
                    }
                }

                prefs.saveCalculationState(
                    expression = expression,
                    result = effectiveResult
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
            }
        }
    }
}
