package com.limonatalp4.glasscalcproject.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.limonatalp4.glasscalcproject.data.preferences.GlassCalcPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared synchronization helper between the main GlassCalc application and Glance homescreen widgets
 * (Single Source of Truth / Variante A) with strict filter for complex formulas.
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
        '%', ' '
    )

    /**
     * Verifies whether [expression] consists exclusively of tokens/operators supported by the widget.
     * Complex formulas with scientific functions (sin, cos, tan, log, etc.), roots, powers, constants (π, e),
     * variables, or parentheses return false.
     *
     * An empty or blank expression returns true (representing Clear / AC).
     */
    fun isWidgetCompatible(expression: String?): Boolean {
        if (expression.isNullOrBlank()) return true
        return expression.all { it in ALLOWED_WIDGET_CHARS }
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
            runCatching {
                val effectiveResult = if (trimmedExpr.isEmpty()) "0" else result.trim()
                val manager = GlanceAppWidgetManager(appContext)
                val glanceIds = manager.getGlanceIds(GlassCalcWidget::class.java)
                if (glanceIds.isNotEmpty()) {
                    glanceIds.forEach { glanceId ->
                        updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                            prefs.toMutablePreferences().apply {
                                this[GlassCalcWidget.KEY_EXPRESSION] = trimmedExpr
                                this[GlassCalcWidget.KEY_RESULT] = effectiveResult
                                this[GlassCalcWidget.KEY_HAS_ERROR] = hasError
                                this[GlassCalcWidget.KEY_JUST_CALCULATED] = justCalculated
                            }
                        }
                    }
                    GlassCalcWidget().updateAll(appContext)
                }

                // Persist calculation state to shared GlassCalcPreferences
                val prefs = GlassCalcPreferences(appContext)
                prefs.saveCalculationState(
                    expression = trimmedExpr,
                    result = effectiveResult
                )
            }
        }
        return true
    }

    /**
     * Synchronizes a widget-originated calculation action into all widget instances
     * and persists it to the shared GlassCalcPreferences data store.
     */
    suspend fun syncWidgetAction(
        context: Context,
        expression: String,
        result: String,
        hasError: Boolean = false,
        justCalculated: Boolean = false
    ) {
        val appContext = context.applicationContext ?: context
        withContext(Dispatchers.IO) {
            runCatching {
                val effectiveResult = if (expression.isEmpty()) "0" else result.trim()
                val manager = GlanceAppWidgetManager(appContext)
                val glanceIds = manager.getGlanceIds(GlassCalcWidget::class.java)
                if (glanceIds.isNotEmpty()) {
                    glanceIds.forEach { glanceId ->
                        updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                            prefs.toMutablePreferences().apply {
                                this[GlassCalcWidget.KEY_EXPRESSION] = expression
                                this[GlassCalcWidget.KEY_RESULT] = effectiveResult
                                this[GlassCalcWidget.KEY_HAS_ERROR] = hasError
                                this[GlassCalcWidget.KEY_JUST_CALCULATED] = justCalculated
                            }
                        }
                    }
                    GlassCalcWidget().updateAll(appContext)
                }

                val prefs = GlassCalcPreferences(appContext)
                prefs.saveCalculationState(
                    expression = expression,
                    result = effectiveResult
                )
            }
        }
    }
}
