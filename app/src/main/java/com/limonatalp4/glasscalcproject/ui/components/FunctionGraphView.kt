package com.limonatalp4.glasscalcproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.ui.theme.LocalGlassProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers
import com.limonatalp4.glasscalcproject.domain.evaluator.ExpressionEvaluator
import com.limonatalp4.glasscalcproject.domain.evaluator.MxParserLock
import com.limonatalp4.glasscalcproject.domain.evaluator.SafeMathEvaluator
import com.limonatalp4.glasscalcproject.ui.util.HapticUtil
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticFeedbackEnabled
import com.limonatalp4.glasscalcproject.ui.util.LocalHapticIntensity
import io.github.nadeemiqbal.liquidglass.LiquidGlassState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.mariuszgromada.math.mxparser.Argument
import org.mariuszgromada.math.mxparser.Expression
import org.mariuszgromada.math.mxparser.mXparser
import java.util.Locale
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.roundToLong

enum class GraphPreset(val label: String, val formula: String) {
    SIN("sin(x)", "sin(x)"),
    COS("cos(x)", "cos(x)"),
    TAN("tan(x)", "tan(x)"),
    ARCSIN("arcsin", "asin(x)"),
    ARCCOS("arccos", "acos(x)"),
    ARCTAN("arctan", "atan(x)"),
    SINH("sinh(x)", "sinh(x)"),
    COSH("cosh(x)", "cosh(x)"),
    TANH("tanh(x)", "tanh(x)"),
    ABS("|x|", "abs(x)"),
    LN("ln(x)", "ln(x)"),
    LOG("log(x)", "log10(x)"),
    SQUARE("x²", "x^2"),
    SQRT("√x", "sqrt(x)"),
    DERIV("d/dx", "der(sin(x), x)"),
    INTEGRAL("∫", "int(sin(t), t, 0, x)"),
    CUSTOM("f(x)", "custom")
}

@Immutable
data class GraphPoint(val x: Double, val y: Double)

@Immutable
data class GraphBounds(
    val xMin: Double,
    val xMax: Double,
    val yMin: Double,
    val yMax: Double
)

/**
 * 1. CLEAR COORDINATE TRANSFORMATION FUNCTIONS (Screen to Math & Math to Screen)
 */
fun screenToMath(
    offsetX: Float,
    offsetY: Float,
    width: Float,
    height: Float,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double
): GraphPoint {
    val xSpan = xMax - xMin
    val ySpan = yMax - yMin
    val mathX = if (width > 0f) xMin + (offsetX / width) * xSpan else xMin
    val mathY = if (height > 0f) yMin + ((height - offsetY) / height) * ySpan else yMin
    return GraphPoint(mathX, mathY)
}

fun mathToScreen(
    x: Double,
    y: Double,
    width: Float,
    height: Float,
    xMin: Double,
    xMax: Double,
    yMin: Double,
    yMax: Double
): Offset {
    if (!x.isFinite() || !y.isFinite() || !width.isFinite() || !height.isFinite() || width <= 0f || height <= 0f) {
        return Offset(Float.NaN, Float.NaN)
    }
    val xSpan = xMax - xMin
    val ySpan = yMax - yMin
    if (!xSpan.isFinite() || !ySpan.isFinite()) {
        return Offset(Float.NaN, Float.NaN)
    }
    val pxDouble = if (xSpan > 1e-12) ((x - xMin) / xSpan) * width.toDouble() else 0.0
    val pyDouble = if (ySpan > 1e-12) height.toDouble() - (((y - yMin) / ySpan) * height.toDouble()) else 0.0
    if (!pxDouble.isFinite() || !pyDouble.isFinite()) {
        return Offset(Float.NaN, Float.NaN)
    }
    return Offset(pxDouble.toFloat(), pyDouble.toFloat())
}

fun defaultBoundsForPreset(
    preset: GraphPreset,
    angleMode: AngleMode,
    expression: String = ""
): GraphBounds {
    return when (preset) {
        GraphPreset.SIN, GraphPreset.COS, GraphPreset.TAN -> {
            if (angleMode == AngleMode.DEG) {
                GraphBounds(-360.0, 360.0, -2.5, 2.5)
            } else {
                GraphBounds(-6.28, 6.28, -2.0, 2.0)
            }
        }
        GraphPreset.ARCSIN -> {
            if (angleMode == AngleMode.DEG) {
                GraphBounds(-1.2, 1.2, -100.0, 100.0)
            } else {
                GraphBounds(-1.2, 1.2, -2.0, 2.0)
            }
        }
        GraphPreset.ARCCOS -> {
            if (angleMode == AngleMode.DEG) {
                GraphBounds(-1.2, 1.2, -15.0, 195.0)
            } else {
                GraphBounds(-1.2, 1.2, -0.5, 3.5)
            }
        }
        GraphPreset.ARCTAN -> {
            if (angleMode == AngleMode.DEG) {
                GraphBounds(-5.0, 5.0, -100.0, 100.0)
            } else {
                GraphBounds(-5.0, 5.0, -2.0, 2.0)
            }
        }
        GraphPreset.SINH, GraphPreset.COSH -> {
            GraphBounds(-3.5, 3.5, -5.0, 5.0)
        }
        GraphPreset.TANH -> {
            GraphBounds(-4.0, 4.0, -2.0, 2.0)
        }
        GraphPreset.ABS -> {
            GraphBounds(-10.0, 10.0, -2.0, 10.0)
        }
        GraphPreset.LN -> {
            GraphBounds(-0.5, 10.0, -4.0, 4.0)
        }
        GraphPreset.LOG -> {
            GraphBounds(-0.5, 10.0, -3.0, 2.0)
        }
        GraphPreset.SQUARE -> {
            GraphBounds(-10.0, 10.0, -5.0, 100.0)
        }
        GraphPreset.SQRT -> {
            GraphBounds(-0.5, 16.0, -1.0, 5.0)
        }
        GraphPreset.DERIV -> {
            val lower = expression.lowercase(Locale.ROOT)
            val isNonTrig = !GRAPH_TRIG_WORD_REGEX.containsMatchIn(lower) &&
                !lower.contains("arcsin") &&
                !lower.contains("arccos") &&
                !lower.contains("arctan")
            if (lower.contains("^2") ||
                lower.contains("²") ||
                lower.contains("x*x") ||
                (isNonTrig && (lower.contains("^3") || lower.contains("³") || lower.contains(";")))
            ) {
                GraphBounds(-10.0, 10.0, -20.0, 20.0)
            } else if (angleMode == AngleMode.DEG && (
                expression.isBlank() ||
                    !expression.contains("x", ignoreCase = true) ||
                    GRAPH_TRIG_WORD_REGEX.containsMatchIn(lower) ||
                    lower.contains("arcsin") ||
                    lower.contains("arccos") ||
                    lower.contains("arctan")
                )
            ) {
                GraphBounds(-360.0, 360.0, -0.05, 0.05)
            } else {
                GraphBounds(-6.28, 6.28, -2.0, 2.0)
            }
        }
        GraphPreset.INTEGRAL -> {
            if (angleMode == AngleMode.DEG) {
                GraphBounds(-360.0, 360.0, -10.0, 130.0)
            } else {
                GraphBounds(-6.28, 6.28, -3.0, 3.0)
            }
        }
        GraphPreset.CUSTOM -> {
            val lower = expression.lowercase(Locale.ROOT)
            if (lower.contains("acosh")) {
                GraphBounds(-0.5, 10.0, -0.5, 3.5)
            } else if (lower.contains("asinh")) {
                GraphBounds(-5.0, 5.0, -3.0, 3.0)
            } else if (lower.contains("atanh")) {
                GraphBounds(-1.2, 1.2, -3.5, 3.5)
            } else if (lower.contains("sinh") || lower.contains("cosh")) {
                GraphBounds(-3.5, 3.5, -5.0, 5.0)
            } else if (lower.contains("tanh")) {
                GraphBounds(-4.0, 4.0, -2.0, 2.0)
            } else if (lower.contains("arccos") || lower.contains("acos")) {
                if (angleMode == AngleMode.DEG) GraphBounds(-1.2, 1.2, -15.0, 195.0)
                else GraphBounds(-1.2, 1.2, -0.5, 3.5)
            } else if (lower.contains("arcsin") || lower.contains("asin")) {
                if (angleMode == AngleMode.DEG) GraphBounds(-1.2, 1.2, -100.0, 100.0)
                else GraphBounds(-1.2, 1.2, -2.0, 2.0)
            } else if (lower.contains("arctan") || lower.contains("atan")) {
                if (angleMode == AngleMode.DEG) GraphBounds(-5.0, 5.0, -100.0, 100.0)
                else GraphBounds(-5.0, 5.0, -2.0, 2.0)
            } else if (GRAPH_TRIG_WORD_REGEX.containsMatchIn(lower)) {
                if (angleMode == AngleMode.DEG) GraphBounds(-360.0, 360.0, -2.5, 2.5)
                else GraphBounds(-6.28, 6.28, -2.0, 2.0)
            } else if (lower.contains("^2") || lower.contains("²")) {
                GraphBounds(-10.0, 10.0, -5.0, 100.0)
            } else if (lower.contains("sqrt") || lower.contains("√")) {
                GraphBounds(-0.5, 16.0, -1.0, 5.0)
            } else if (lower.contains("log")) {
                GraphBounds(-0.5, 10.0, -3.0, 2.0)
            } else if (lower.contains("ln")) {
                GraphBounds(-0.5, 10.0, -4.0, 4.0)
            } else {
                GraphBounds(-10.0, 10.0, -10.0, 10.0)
            }
        }
    }
}

private fun calculateNiceStep(range: Double, targetSteps: Int): Double {
    if (!range.isFinite() || range <= 1e-12) return 1.0
    val rawStep = range / targetSteps.coerceAtLeast(1)
    if (!rawStep.isFinite() || rawStep <= 1e-12) return 1.0
    val exponent = floor(log10(rawStep))
    val magnitude = 10.0.pow(exponent)
    val normalized = rawStep / magnitude
    val niceFactor = when {
        normalized < 1.5 -> 1.0
        normalized < 3.5 -> 2.0
        normalized < 7.5 -> 5.0
        else -> 10.0
    }
    val step = niceFactor * magnitude
    return if (step.isFinite() && step > 1e-12) step else 1.0
}

internal fun formatAxisLabel(value: Double, step: Double = 0.0, locale: Locale = Locale.US): String {
    if (!value.isFinite()) return ""
    val normalizedZero = if (abs(value) < 1e-12) 0.0 else value
    val absVal = abs(normalizedZero)
    if (absVal == 0.0) return "0"
    if (absVal >= 1e12 || (step.isFinite() && step > 0.0 && step < 1e-3) || absVal < 1e-3) {
        return String.format(locale, "%.2e", normalizedZero)
    }
    val decimalSep = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
    if (step.isFinite() && step > 0.0) {
        val formatted = when {
            step < 0.01 -> String.format(locale, "%.3f", normalizedZero)
            step < 0.1 -> String.format(locale, "%.2f", normalizedZero)
            step < 1.0 -> String.format(locale, "%.1f", normalizedZero)
            abs(normalizedZero - normalizedZero.roundToLong()) < 1e-4 -> normalizedZero.roundToLong().toString()
            else -> String.format(locale, "%.1f", normalizedZero)
        }
        val trimmed = if (formatted.contains(decimalSep)) {
            formatted.trimEnd('0').trimEnd(decimalSep)
        } else {
            formatted
        }
        return if (trimmed == "-0" || trimmed.isEmpty()) "0" else trimmed
    }
    val rounded = (normalizedZero * 1000.0).roundToLong() / 1000.0
    if (abs(rounded) < 1e15 && abs(rounded - rounded.toLong()) < 1e-4) {
        return rounded.toLong().toString()
    }
    return when {
        abs(rounded) < 0.1 -> String.format(locale, "%.3f", rounded).trimEnd('0').trimEnd(decimalSep)
        abs(rounded) < 10.0 -> String.format(locale, "%.2f", rounded).trimEnd('0').trimEnd(decimalSep)
        else -> String.format(locale, "%.0f", rounded)
    }
}

internal fun formatRangeBound(value: Double, span: Double, locale: Locale = Locale.US): String {
    if (!value.isFinite()) return ""
    val normalizedZero = if (abs(value) < 1e-12) 0.0 else value
    val absVal = abs(normalizedZero)
    if (absVal == 0.0) return "0"
    if (absVal >= 1e5 || (span.isFinite() && span > 0.0 && span < 1e-2)) {
        return String.format(locale, "%.2e", normalizedZero)
    }
    val decimals = when {
        span < 0.2 -> 3
        span < 2.0 -> 2
        else -> 1
    }
    val decimalSep = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
    val raw = String.format(locale, "%.${decimals}f", normalizedZero)
    val trimmed = if (raw.contains(decimalSep)) raw.trimEnd('0').trimEnd(decimalSep) else raw
    return if (trimmed == "-0" || trimmed.isEmpty()) "0" else trimmed
}

internal const val MAX_GRAPH_EXPRESSION_LENGTH = 500
internal const val MAX_GRAPH_CURVE_TIMEOUT_MS: Long = 5000L

private val ALLOWED_GRAPH_IDENTIFIERS = setOf(
    "sin", "cos", "tan",
    "asin", "acos", "atan",
    "sinh", "cosh", "tanh",
    "asinh", "acosh", "atanh",
    "ln", "log10", "log2", "exp",
    "sqrt", "cbrt", "abs",
    "floor", "ceil", "round",
    "pi", "e",
    "x", "der", "int", "root"
)

private val GRAPH_TOKEN_SCAN_REGEX = Regex(
    """(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|([a-zA-Z_][a-zA-Z0-9_]*)"""
)

private val GRAPH_TRIG_WORD_REGEX = Regex("""(?<![a-zA-Z_])(?:(?:arc|a)?(?:sin|cos|tan))\b""")
private val GRAPH_VAR_X_REGEX = Regex("""(?<![a-zA-Z_])x(?![a-zA-Z0-9_])""", RegexOption.IGNORE_CASE)

internal fun containsGraphVariableX(expr: String): Boolean =
    expr.isNotBlank() && GRAPH_VAR_X_REGEX.containsMatchIn(expr)

private val GRAPH_ROOT_OPERAND_SUFFIX_PATTERN =
    """\s*([+-]?(?:(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|pi|e|x))\b"""
private val GRAPH_CBRT_OPERAND_REGEX = Regex("³√$GRAPH_ROOT_OPERAND_SUFFIX_PATTERN")
private val GRAPH_SQRT_OPERAND_REGEX = Regex("√$GRAPH_ROOT_OPERAND_SUFFIX_PATTERN")

private val graphCurveTimeoutExecutor = ScheduledThreadPoolExecutor(1) { runnable ->
    Thread(runnable, "GlassCalc-GraphTimeout").apply { isDaemon = true }
}.apply {
    removeOnCancelPolicy = true
}

private class GraphCurveTimeoutException : RuntimeException()

private val ALLOWED_GRAPH_FUNCTIONS = setOf(
    "sin", "cos", "tan",
    "asin", "acos", "atan",
    "sinh", "cosh", "tanh",
    "asinh", "acosh", "atanh",
    "ln", "log10", "log2", "exp",
    "sqrt", "cbrt", "abs",
    "floor", "ceil", "round",
    "der", "int", "root"
)

internal fun isValidGraphBoundVariableName(candidate: String): Boolean {
    val lower = candidate.lowercase(Locale.ROOT)
    return candidate.length in 1..8 &&
        GRAPH_VAR_NAME_REGEX.matches(candidate) &&
        lower !in ExpressionEvaluator.FORBIDDEN_CALCULUS_VARIABLE_NAMES &&
        (candidate == "x" || candidate !in ALLOWED_GRAPH_IDENTIFIERS)
}

private fun extractDeclaredCalculusVariables(expr: String): Set<String> {
    val declared = mutableSetOf<String>()
    var i = 0
    while (i < expr.length) {
        val isInt = expr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)
        val isDer = expr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)
        if (isInt || isDer) {
            val openParen = i + 3
            val closeParen = findClosingParen(expr, openParen)
            if (closeParen != -1) {
                val args = splitTopLevelCommaArgs(expr.substring(openParen + 1, closeParen))
                val candidateVar = when {
                    isInt && args.size == 4 -> args[1].trim()
                    isDer && args.size in 2..3 -> args[1].trim()
                    else -> null
                }
                if (candidateVar != null && isValidGraphBoundVariableName(candidateVar)) {
                    declared.add(candidateVar)
                }
            }
        }
        i++
    }
    return declared
}

internal fun sanitizeForGraphParser(expr: String): String {
    if (expr.length > MAX_GRAPH_EXPRESSION_LENGTH) {
        throw IllegalArgumentException(
            "Graph expression exceeds maximum allowed length of $MAX_GRAPH_EXPRESSION_LENGTH"
        )
    }

    var s = expr
        .lowercase(Locale.ROOT)
        .replace("π", "pi")
        .replace("−", "-")
        .replace("×", "*")
        .replace("÷", "/")
        .replace("⁄", "/")
        .replace(ExpressionEvaluator.MOD_KEYWORD_REGEX, "#")
        .let { SafeMathEvaluator.replaceAbsoluteValueBars(it) }
        .let { ExpressionEvaluator.normalizeNthRoots(it) }
        .replace("∫(", "int(")
        .replace("d/dx(", "der(")

    s = normalizeGraphCalculusAndDecimals(s)
    s = s.replace(";", ",")

    val declaredCalcVars = extractDeclaredCalculusVariables(s)
    val cbrtRegex = if (declaredCalcVars.isEmpty()) {
        GRAPH_CBRT_OPERAND_REGEX
    } else {
        val extraVars = declaredCalcVars.joinToString("|") { Regex.escape(it) }
        Regex("""³√\s*([+-]?(?:(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|pi|e|x|$extraVars))\b""")
    }
    val sqrtRegex = if (declaredCalcVars.isEmpty()) {
        GRAPH_SQRT_OPERAND_REGEX
    } else {
        val extraVars = declaredCalcVars.joinToString("|") { Regex.escape(it) }
        Regex("""√\s*([+-]?(?:(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|pi|e|x|$extraVars))\b""")
    }

    s = s
        .let { ExpressionEvaluator.wrapSignedParenthesizedRoots(it) }
        .replace(cbrtRegex, "cbrt($1)")
        .replace("³√", "cbrt")
        .replace(sqrtRegex, "sqrt($1)")
        .replace("√", "sqrt")
        .let { ExpressionEvaluator.wrapRootAbsCalls(it) }
        .replace("²", "^2")
        .replace("³", "^3")
        .replace("⁴", "^4")
        .replace("⁵", "^5")
        .replace("⁶", "^6")
        .replace("⁷", "^7")
        .replace("⁸", "^8")
        .replace("⁹", "^9")
        .replace("⁰", "^0")
        .replace("⁺", "+")
        .replace("⁻", "-")
        .replace("arcsin", "asin")
        .replace("arccos", "acos")
        .replace("arctan", "atan")
        .replace(Regex("""(?<![a-zA-Z_])log\("""), "log10(")

    s = expandSingleArgDerivatives(s)

    if (SafeMathEvaluator.hasUnsafeOperatorPattern(s)) {
        throw IllegalArgumentException("Disallowed or overflowing operator in graph expression")
    }

    validateGraphIdentifiersScoped(s, allowedBoundVars = emptySet(), depth = 0)

    return s.replace(Regex("""(?<![a-zA-Z_])cbrt\("""), "root(3, ")
}

private fun validateGraphIdentifiersScoped(
    expr: String,
    allowedBoundVars: Set<String>,
    depth: Int
) {
    if (depth > 16) {
        throw IllegalArgumentException("Graph expression nesting exceeds maximum allowed depth")
    }
    var i = 0
    while (i < expr.length) {
        val ch = expr[i]
        if (ch.isDigit() || (ch == '.' && expr.getOrNull(i + 1)?.isDigit() == true)) {
            while (i < expr.length && (expr[i].isDigit() || expr[i] == '.')) i++
            if (i < expr.length && (expr[i] == 'e' || expr[i] == 'E')) {
                val afterE = expr.getOrNull(i + 1)
                val digitStart = if (afterE == '+' || afterE == '-') i + 2 else i + 1
                if (expr.getOrNull(digitStart)?.isDigit() == true) {
                    i = digitStart
                    while (i < expr.length && expr[i].isDigit()) i++
                }
            }
            continue
        }
        if (ch.isLetter() || ch == '_') {
            val start = i
            i++
            while (i < expr.length && (expr[i].isLetterOrDigit() || expr[i] == '_')) {
                i++
            }
            val ident = expr.substring(start, i)
            var nextPos = i
            while (nextPos < expr.length && expr[nextPos].isWhitespace()) nextPos++
            val isFunctionCall = nextPos < expr.length && expr[nextPos] == '('

            if ((ident == "int" || ident == "der") && isFunctionCall) {
                val closeParen = findClosingParen(expr, nextPos)
                if (closeParen != -1) {
                    val args = splitTopLevelCommaArgs(expr.substring(nextPos + 1, closeParen))
                    if (ident == "int") {
                        when (args.size) {
                            4 -> {
                                val boundVar = args[1].trim()
                                if (!isValidGraphBoundVariableName(boundVar)) {
                                    throw IllegalArgumentException("Invalid integration variable: $boundVar")
                                }
                                validateGraphIdentifiersScoped(args[0], allowedBoundVars + boundVar, depth + 1)
                                validateGraphIdentifiersScoped(args[2], allowedBoundVars, depth + 1)
                                validateGraphIdentifiersScoped(args[3], allowedBoundVars, depth + 1)
                            }
                            else -> args.forEach {
                                validateGraphIdentifiersScoped(it, allowedBoundVars, depth + 1)
                            }
                        }
                    } else {
                        when {
                            args.size == 3 -> {
                                val boundVar = args[1].trim()
                                if (!isValidGraphBoundVariableName(boundVar)) {
                                    throw IllegalArgumentException("Invalid derivative variable: $boundVar")
                                }
                                validateGraphIdentifiersScoped(args[0], allowedBoundVars + boundVar, depth + 1)
                                validateGraphIdentifiersScoped(args[2], allowedBoundVars, depth + 1)
                            }
                            args.size == 2 && isValidGraphBoundVariableName(args[1].trim()) -> {
                                val boundVar = args[1].trim()
                                validateGraphIdentifiersScoped(args[0], allowedBoundVars + boundVar, depth + 1)
                            }
                            else -> args.forEach {
                                validateGraphIdentifiersScoped(it, allowedBoundVars, depth + 1)
                            }
                        }
                    }
                    i = closeParen + 1
                    continue
                }
            }

            if (isFunctionCall) {
                if (ident !in ALLOWED_GRAPH_FUNCTIONS) {
                    throw IllegalArgumentException("Disallowed function call in graph expression: $ident")
                }
            } else if (ident !in ALLOWED_GRAPH_IDENTIFIERS && ident !in allowedBoundVars) {
                throw IllegalArgumentException("Disallowed identifier in graph expression: $ident")
            }
            continue
        }
        i++
    }
}

private fun expandSingleArgDerivatives(input: String): String {
    val sb = StringBuilder(input.length)
    var i = 0
    while (i < input.length) {
        if (input.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(input, i)) {
            val openParen = i + 3
            var depth = 1
            var j = openParen + 1
            var hasTopLevelComma = false
            while (j < input.length && depth > 0) {
                when (input[j]) {
                    '(' -> depth++
                    ')' -> depth--
                    ',' -> if (depth == 1) hasTopLevelComma = true
                }
                if (depth > 0) j++
            }
            if (depth == 0) {
                val inner = input.substring(openParen + 1, j)
                val expandedInner = expandSingleArgDerivatives(inner)
                if (hasTopLevelComma) {
                    sb.append("der(").append(expandedInner).append(')')
                } else {
                    sb.append("der(").append(expandedInner).append(", x)")
                }
                i = j + 1
                continue
            }
        }
        sb.append(input[i])
        i++
    }
    return sb.toString()
}

internal fun resolveActiveFormula(preset: GraphPreset, expression: String): String {
    val hasVarX = containsGraphVariableX(expression)
    return when (preset) {
        GraphPreset.CUSTOM -> {
            if (hasVarX) {
                expression
            } else if (expression.isNotBlank()) {
                "($expression) * sin(x)"
            } else {
                "sin(x)"
            }
        }
        GraphPreset.DERIV -> {
            if (hasVarX) {
                if (expression.contains("d/dx", ignoreCase = true) || expression.contains("der(", ignoreCase = true)) {
                    expression
                } else {
                    "der($expression, x)"
                }
            } else {
                "der(sin(x), x)"
            }
        }
        GraphPreset.INTEGRAL -> {
            if (hasVarX) {
                if (expression.contains("int(", ignoreCase = true) || expression.contains("∫", ignoreCase = true)) {
                    expression
                } else {
                    "int($expression, x, 0, x)"
                }
            } else {
                "int(sin(t), t, 0, x)"
            }
        }
        GraphPreset.SQUARE -> "x^2"
        else -> preset.formula
    }
}

private val GRAPH_VALID_INTEGRAL_ARITIES = setOf(1, 3, 4)
private val GRAPH_VALID_DERIVATIVE_ARITIES = setOf(2, 3)
private val GRAPH_DECIMAL_TERM_PREFIX_REGEX = Regex("""(^|[+\-*/(])\s*\d+$""")
private val GRAPH_VAR_NAME_REGEX = Regex("""^[a-zA-Z_][a-zA-Z0-9_]*$""")

private fun hasTopLevelSemicolon(text: String): Boolean {
    var depth = 0
    for (ch in text) {
        when (ch) {
            '(' -> depth++
            ')' -> if (depth > 0) depth--
            ';' -> if (depth == 0) return true
        }
    }
    return false
}

private fun splitGraphDerivativeArgs(inner: String): List<String> {
    val primary = ExpressionEvaluator.splitTopLevelArgs(inner, treatDigitCommaAsDecimal = true)
    if (primary.size in GRAPH_VALID_DERIVATIVE_ARITIES || hasTopLevelSemicolon(inner)) {
        return primary
    }
    val commaSplit = ExpressionEvaluator.splitTopLevelArgs(inner, treatDigitCommaAsDecimal = false)
    if (commaSplit.size == 3 && GRAPH_VAR_NAME_REGEX.matches(commaSplit[1])) {
        return commaSplit
    }
    if (commaSplit.size == 2) {
        val first = commaSplit[0]
        val second = commaSplit[1]
        val firstIsPureNumber = first.isNotEmpty() && first.all { it.isDigit() || it == '.' || it == '+' || it == '-' || it == ' ' }
        val secondHasVariableX = containsGraphVariableX(second)
        val firstIsBareConstantWithExprSuffix = firstIsPureNumber && (secondHasVariableX || second.any { it.isLetter() || it == '(' })
        val looksLikeDecimalTerm = secondHasVariableX && GRAPH_DECIMAL_TERM_PREFIX_REGEX.containsMatchIn(first)
        if (firstIsBareConstantWithExprSuffix || looksLikeDecimalTerm) {
            return primary
        }
        return commaSplit
    }
    return primary
}

private fun normalizeGraphCalculusAndDecimals(expr: String): String {
    val sb = StringBuilder(expr.length)
    var i = 0
    while (i < expr.length) {
        val prefixLen = when {
            expr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i) -> 4
            expr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i) -> 4
            else -> 0
        }
        if (prefixLen > 0) {
            val prefix = expr.substring(i, i + prefixLen)
            val openParen = i + prefixLen - 1
            val closeParen = findClosingParen(expr, openParen)
            if (closeParen == -1) {
                sb.append(ExpressionEvaluator.replaceDecimalCommas(expr.substring(i)))
                return sb.toString()
            }
            val inner = expr.substring(openParen + 1, closeParen)
            val args = if (prefix == "int(") {
                ExpressionEvaluator.splitTopLevelArgsForArity(inner, GRAPH_VALID_INTEGRAL_ARITIES)
            } else {
                splitGraphDerivativeArgs(inner)
            }
            val normalizedArgs = args.map { arg -> normalizeGraphCalculusAndDecimals(arg) }
            sb.append(prefix).append(normalizedArgs.joinToString(", ")).append(')')
            i = closeParen + 1
        } else {
            val nextCall = findNextCalculusCallStart(expr, i)
            val chunkEnd = if (nextCall == -1) expr.length else nextCall
            sb.append(ExpressionEvaluator.replaceDecimalCommas(expr.substring(i, chunkEnd)))
            i = chunkEnd
        }
    }
    return sb.toString()
}

private fun findNextCalculusCallStart(expr: String, fromIndex: Int): Int {
    var i = fromIndex
    while (i < expr.length) {
        val isInt = expr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)
        val isDer = expr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)
        if (isInt || isDer) return i
        i++
    }
    return -1
}

private fun containsNestedGraphDerivative(expr: String): Boolean {
    var i = 0
    while (i < expr.length) {
        if (expr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)) {
            return true
        }
        i++
    }
    return false
}

private fun containsNestedGraphIntegral(expr: String): Boolean {
    var i = 0
    while (i < expr.length) {
        if (expr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)) {
            return true
        }
        i++
    }
    return false
}

private fun containsNestedGraphCalculus(expr: String): Boolean =
    containsNestedGraphIntegral(expr) || containsNestedGraphDerivative(expr)

private fun hasNestedGraphIntegralCall(sanitizedExpr: String): Boolean {
    var i = 0
    while (i < sanitizedExpr.length) {
        if (sanitizedExpr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(sanitizedExpr, i)) {
            val openParen = i + 3
            val closeParen = findClosingParen(sanitizedExpr, openParen)
            if (closeParen == -1) return false
            val parsed = parseIntegralCall(sanitizedExpr.substring(openParen + 1, closeParen))
            if (parsed != null && containsNestedGraphIntegral(parsed.integrand)) {
                return true
            }
            i = closeParen + 1
        } else {
            i++
        }
    }
    return false
}

private fun substituteFreeGraphVariable(
    expr: String,
    varName: String,
    replacement: String
): String? {
    val sb = StringBuilder(expr.length + 16)
    var i = 0
    while (i < expr.length) {
        val isInt = expr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)
        val isDer = expr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)
        if (isInt) {
            val openParen = i + 3
            val closeParen = findClosingParen(expr, openParen)
            if (closeParen == -1) return null
            val args = splitTopLevelCommaArgs(expr.substring(openParen + 1, closeParen))
            val rewritten = when (args.size) {
                4 -> {
                    val boundVar = args[1].trim()
                    val integrand = if (boundVar == varName) args[0] else (substituteFreeGraphVariable(args[0], varName, replacement) ?: return null)
                    val lower = substituteFreeGraphVariable(args[2], varName, replacement) ?: return null
                    val upper = substituteFreeGraphVariable(args[3], varName, replacement) ?: return null
                    listOf(integrand, args[1], lower, upper)
                }
                3 -> {
                    val integrand = if (varName == "x") args[0] else (substituteFreeGraphVariable(args[0], varName, replacement) ?: return null)
                    val lower = substituteFreeGraphVariable(args[1], varName, replacement) ?: return null
                    val upper = substituteFreeGraphVariable(args[2], varName, replacement) ?: return null
                    listOf(integrand, lower, upper)
                }
                1 -> {
                    val integrand = if (varName == "x") args[0] else (substituteFreeGraphVariable(args[0], varName, replacement) ?: return null)
                    listOf(integrand)
                }
                else -> return null
            }
            sb.append("int(").append(rewritten.joinToString(",")).append(')')
            i = closeParen + 1
            continue
        }
        if (isDer) {
            val openParen = i + 3
            val closeParen = findClosingParen(expr, openParen)
            if (closeParen == -1) return null
            val args = splitTopLevelCommaArgs(expr.substring(openParen + 1, closeParen))
            val rewritten = when {
                args.size == 3 -> {
                    val boundVar = args[1].trim()
                    val body = if (boundVar == varName) args[0] else (substituteFreeGraphVariable(args[0], varName, replacement) ?: return null)
                    val point = substituteFreeGraphVariable(args[2], varName, replacement) ?: return null
                    listOf(body, args[1], point)
                }
                args.size == 2 && isValidGraphBoundVariableName(args[1].trim()) -> {
                    val boundVar = args[1].trim()
                    if (boundVar == varName) {
                        listOf(args[0], boundVar, replacement)
                    } else {
                        val body = substituteFreeGraphVariable(args[0], varName, replacement) ?: return null
                        listOf(body, boundVar)
                    }
                }
                args.size == 2 -> {
                    val body = if (varName == "x") args[0] else (substituteFreeGraphVariable(args[0], varName, replacement) ?: return null)
                    val point = substituteFreeGraphVariable(args[1], varName, replacement) ?: return null
                    listOf(body, point)
                }
                else -> return null
            }
            sb.append("der(").append(rewritten.joinToString(",")).append(')')
            i = closeParen + 1
            continue
        }
        val ch = expr[i]
        if (ch.isLetter() || ch == '_') {
            val start = i
            i++
            while (i < expr.length && (expr[i].isLetterOrDigit() || expr[i] == '_')) {
                i++
            }
            val ident = expr.substring(start, i)
            sb.append(if (ident == varName) replacement else ident)
        } else {
            sb.append(ch)
            i++
        }
    }
    return sb.toString()
}

private fun hasValidGraphIntegralSyntax(sanitizedExpr: String): Boolean {
    if (!sanitizedExpr.contains("int(")) return true
    var i = 0
    while (i < sanitizedExpr.length) {
        if (sanitizedExpr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(sanitizedExpr, i)) {
            val openParen = i + 3
            val closeParen = findClosingParen(sanitizedExpr, openParen)
            if (closeParen == -1) return false
            val parsed = parseIntegralCall(sanitizedExpr.substring(openParen + 1, closeParen)) ?: return false
            if (!hasValidGraphIntegralSyntax(parsed.integrand) ||
                !hasValidGraphIntegralSyntax(parsed.lowerExpr) ||
                !hasValidGraphIntegralSyntax(parsed.upperExpr)
            ) {
                return false
            }
            i = closeParen + 1
        } else {
            i++
        }
    }
    return true
}

private data class ParsedGraphIntegral(
    val integrand: String,
    val varName: String,
    val lowerExpr: String,
    val upperExpr: String
)

private fun findClosingParen(text: String, openParenIndex: Int): Int {
    var depth = 1
    var i = openParenIndex + 1
    while (i < text.length) {
        when (text[i]) {
            '(' -> depth++
            ')' -> {
                depth--
                if (depth == 0) return i
            }
        }
        i++
    }
    return -1
}

private fun splitTopLevelCommaArgs(inner: String): List<String> {
    val args = mutableListOf<String>()
    val current = StringBuilder()
    var depth = 0
    for (ch in inner) {
        when (ch) {
            '(' -> {
                depth++
                current.append(ch)
            }
            ')' -> {
                if (depth > 0) depth--
                current.append(ch)
            }
            ',' -> {
                if (depth == 0) {
                    args.add(current.toString().trim())
                    current.clear()
                } else {
                    current.append(ch)
                }
            }
            else -> current.append(ch)
        }
    }
    args.add(current.toString().trim())
    return args
}

private fun parseIntegralCall(inner: String): ParsedGraphIntegral? {
    val args = splitTopLevelCommaArgs(inner)
    return when (args.size) {
        4 -> {
            if (args[0].isBlank() || !isValidGraphBoundVariableName(args[1])) null
            else ParsedGraphIntegral(args[0], args[1], args[2], args[3])
        }
        3 -> {
            if (args[0].isBlank()) null
            else ParsedGraphIntegral(args[0], "x", args[1], args[2])
        }
        1 -> {
            if (args[0].isBlank()) null
            else ParsedGraphIntegral(args[0], "x", "0", "1")
        }
        else -> null
    }
}

private fun extractTopLevelCumulativeIntegral(sanitizedExpr: String): ParsedGraphIntegral? {
    val trimmed = sanitizedExpr.trim()
    if (!trimmed.startsWith("int(") || !trimmed.endsWith(")")) return null
    if (findClosingParen(trimmed, 3) != trimmed.length - 1) return null
    val parsed = parseIntegralCall(trimmed.substring(4, trimmed.length - 1)) ?: return null
    if (!parsed.upperExpr.trim().equals("x", ignoreCase = true)) return null
    if (containsGraphVariableX(parsed.lowerExpr) ||
        parsed.lowerExpr.contains("int(") ||
        parsed.lowerExpr.contains("der(") ||
        containsNestedGraphCalculus(parsed.integrand)
    ) {
        return null
    }
    if (!parsed.varName.equals("x", ignoreCase = true) && containsGraphVariableX(parsed.integrand)) {
        return null
    }
    return parsed
}

private fun simpsonIntegrateNestedGraph(
    integrandSanitized: String,
    varName: String,
    a: Double,
    b: Double,
    outerX: Double,
    angleMode: AngleMode,
    depth: Int,
    checkActive: () -> Unit
): Double? {
    if (!SafeMathEvaluator.isSafeValue(a) || !SafeMathEvaluator.isSafeValue(b)) return null
    if (a == b) return 0.0
    if (depth > 8) return null

    val steps = if (depth <= 1) 32 else 16
    val h = (b - a) / steps.toDouble()
    var sum = 0.0
    val baseIntegrand = if (varName != "x") {
        substituteFreeGraphVariable(integrandSanitized, "x", "($outerX)") ?: return null
    } else {
        integrandSanitized
    }

    for (k in 0..steps) {
        checkActive()
        val sampleVarVal = if (k == steps) b else a + k * h
        val substituted = substituteFreeGraphVariable(baseIntegrand, varName, "($sampleVarVal)")
            ?: return null
        val effectiveX = if (varName != "x") outerX else sampleVarVal
        val withIntegrals = resolveGraphIntegralsAtX(
            substituted, effectiveX, angleMode, checkActive, depth + 1
        ) ?: return null
        val hasTrig = GRAPH_TRIG_WORD_REGEX.containsMatchIn(withIntegrals.lowercase(Locale.ROOT))
        val effectiveAngleMode = if (angleMode == AngleMode.DEG && hasTrig) AngleMode.DEG else AngleMode.RAD
        val withDerivs = if (containsNestedGraphDerivative(withIntegrals)) {
            replaceDerCallsNumerically(withIntegrals, effectiveX, effectiveAngleMode, checkActive, depth + 1)
                ?: return null
        } else {
            withIntegrals
        }
        val y = SafeMathEvaluator.safeEvaluateWithVar(
            sanitizedExpression = withDerivs,
            varName = "x",
            x = effectiveX,
            angleMode = effectiveAngleMode,
            maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE
        ) ?: return null
        if (!SafeMathEvaluator.isSafeValue(y)) return null
        val weight = when {
            k == 0 || k == steps -> 1.0
            k % 2 == 1 -> 4.0
            else -> 2.0
        }
        sum += weight * y
    }

    val result = (h / 3.0) * sum
    if (!SafeMathEvaluator.isSafeValue(result)) return null
    return if (abs(result) < 1e-12) 0.0 else result
}

/**
 * Resolves any bounded int(...) tokens at a given x using SafeMathEvaluator.integrateBounded,
 * strictly enforcing max 1000 subintervals, overflow checks, and pole/singularity detection.
 * Integrands or bounds containing nested der(...) calls are evaluated with variable-shadowing-safe
 * numerical integration.
 */
private fun resolveGraphIntegralsAtX(
    sanitizedExpr: String,
    x: Double,
    angleMode: AngleMode,
    checkActive: () -> Unit = {},
    depth: Int = 0
): String? {
    if (depth > 8) return null
    if (!sanitizedExpr.contains("int(")) return sanitizedExpr
    val sb = StringBuilder()
    var i = 0
    while (i < sanitizedExpr.length) {
        checkActive()
        if (sanitizedExpr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(sanitizedExpr, i)) {
            val openParen = i + 3
            val closeParen = findClosingParen(sanitizedExpr, openParen)
            if (closeParen == -1) return null
            // Keep der(...) intact so integrals depending on the differentiation variable are not collapsed to constants.
            sb.append(sanitizedExpr, i, closeParen + 1)
            i = closeParen + 1
            continue
        }
        if (sanitizedExpr.startsWith("int(", i) && ExpressionEvaluator.isCalculusCallBoundary(sanitizedExpr, i)) {
            val openParen = i + 3
            val closeParen = findClosingParen(sanitizedExpr, openParen)
            if (closeParen == -1) return null
            val parsed = parseIntegralCall(sanitizedExpr.substring(openParen + 1, closeParen)) ?: return null

            val resolvedLowerRaw = resolveGraphIntegralsAtX(parsed.lowerExpr, x, angleMode, checkActive, depth + 1)
                ?: return null
            val resolvedUpperRaw = resolveGraphIntegralsAtX(parsed.upperExpr, x, angleMode, checkActive, depth + 1)
                ?: return null

            val resolvedLower = if (containsNestedGraphDerivative(resolvedLowerRaw)) {
                replaceDerCallsNumerically(resolvedLowerRaw, x, angleMode, checkActive, depth + 1)
                    ?: return null
            } else {
                resolvedLowerRaw
            }
            val resolvedUpper = if (containsNestedGraphDerivative(resolvedUpperRaw)) {
                replaceDerCallsNumerically(resolvedUpperRaw, x, angleMode, checkActive, depth + 1)
                    ?: return null
            } else {
                resolvedUpperRaw
            }

            val lowerVal = SafeMathEvaluator.safeEvaluateWithVar(resolvedLower, "x", x, angleMode)
                ?: return null
            val upperVal = SafeMathEvaluator.safeEvaluateWithVar(resolvedUpper, "x", x, angleMode)
                ?: return null

            val needsNestedEvaluation = containsNestedGraphDerivative(parsed.integrand) ||
                (containsNestedGraphIntegral(parsed.integrand) &&
                    substituteFreeGraphVariable(parsed.integrand, parsed.varName, "0")
                        .let { it == null || it != parsed.integrand })

            val integralValue = if (needsNestedEvaluation) {
                simpsonIntegrateNestedGraph(
                    integrandSanitized = parsed.integrand,
                    varName = parsed.varName,
                    a = lowerVal,
                    b = upperVal,
                    outerX = x,
                    angleMode = angleMode,
                    depth = depth + 1,
                    checkActive = checkActive
                ) ?: return null
            } else {
                val resolvedInnerIntegrand = resolveGraphIntegralsAtX(
                    parsed.integrand, x, angleMode, checkActive, depth + 1
                ) ?: return null
                SafeMathEvaluator.integrateBounded(
                    integrandSanitized = resolvedInnerIntegrand,
                    varName = parsed.varName,
                    a = lowerVal,
                    b = upperVal,
                    angleMode = angleMode,
                    maxSteps = if (depth == 0) SafeMathEvaluator.MAX_INTEGRAL_STEPS else 24,
                    maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE,
                    checkActive = checkActive
                ) ?: return null
            }

            sb.append('(').append(integralValue).append(')')
            i = closeParen + 1
        } else {
            sb.append(sanitizedExpr[i])
            i++
        }
    }
    return sb.toString()
}

internal fun evaluateFormulaAtX(
    formula: String,
    x: Double,
    angleMode: AngleMode,
    checkActive: () -> Unit = {}
): Double? {
    checkActive()
    if (!SafeMathEvaluator.isSafeValue(x)) return null

    return try {
        val sanitizedExpr = sanitizeForGraphParser(formula)
        val resolvedExpr = resolveGraphIntegralsAtX(sanitizedExpr, x, angleMode, checkActive)
            ?: return null

        val lower = resolvedExpr.lowercase(Locale.ROOT)
        val hasTrig = GRAPH_TRIG_WORD_REGEX.containsMatchIn(lower)
        val hasDeriv = containsNestedGraphDerivative(resolvedExpr)
        val hasIntegral = containsNestedGraphIntegral(resolvedExpr)
        val effectiveAngleMode = if (angleMode == AngleMode.DEG && hasTrig) {
            AngleMode.DEG
        } else {
            AngleMode.RAD
        }

        if (hasDeriv && hasIntegral) {
            val resolvedDerivExpr = replaceDerCallsNumerically(
                expr = resolvedExpr,
                x = x,
                angleMode = effectiveAngleMode,
                checkActive = checkActive
            ) ?: return null
            return SafeMathEvaluator.safeEvaluateWithVar(
                sanitizedExpression = resolvedDerivExpr,
                varName = "x",
                x = x,
                angleMode = effectiveAngleMode,
                maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE
            )
        }

        val y = SafeMathEvaluator.safeEvaluateWithVar(
            sanitizedExpression = resolvedExpr,
            varName = "x",
            x = x,
            angleMode = effectiveAngleMode,
            maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE
        )
        if (y != null) return y

        // Numerical central difference fallback if mXparser returned null/NaN for any derivative call
        if (hasDeriv) {
            val resolvedDerivExpr = replaceDerCallsNumerically(
                expr = resolvedExpr,
                x = x,
                angleMode = effectiveAngleMode,
                checkActive = checkActive
            ) ?: return null
            return SafeMathEvaluator.safeEvaluateWithVar(
                sanitizedExpression = resolvedDerivExpr,
                varName = "x",
                x = x,
                angleMode = effectiveAngleMode,
                maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE
            )
        }
        null
    } catch (ce: CancellationException) {
        throw ce
    } catch (te: GraphCurveTimeoutException) {
        throw te
    } catch (_: Throwable) {
        null
    }
}

private fun replaceDerCallsNumerically(
    expr: String,
    x: Double,
    angleMode: AngleMode,
    checkActive: () -> Unit,
    depth: Int = 0
): String? {
    if (depth > 8 || !expr.contains("der(")) return expr
    val sb = StringBuilder(expr.length)
    var i = 0
    while (i < expr.length) {
        checkActive()
        if (expr.startsWith("der(", i) && ExpressionEvaluator.isCalculusCallBoundary(expr, i)) {
            val openParen = i + 3
            val closeParen = findClosingParen(expr, openParen)
            if (closeParen == -1) return null
            val args = splitTopLevelCommaArgs(expr.substring(openParen + 1, closeParen))
            if (args.isEmpty() || args[0].isBlank()) {
                return null
            }
            val fnRaw = args[0]
            val varName: String
            val evalAt: Double
            when {
                args.size == 2 && isValidGraphBoundVariableName(args[1]) -> {
                    varName = args[1]
                    evalAt = x
                }
                args.size == 2 -> {
                    val pointWithIntegrals = if (containsNestedGraphIntegral(args[1])) {
                        resolveGraphIntegralsAtX(args[1], x, angleMode, checkActive, depth + 1)
                            ?: return null
                    } else {
                        args[1]
                    }
                    val resolvedPointExpr = replaceDerCallsNumerically(
                        pointWithIntegrals, x, angleMode, checkActive, depth + 1
                    ) ?: return null
                    evalAt = SafeMathEvaluator.safeEvaluateWithVar(
                        resolvedPointExpr, "x", x, angleMode
                    ) ?: return null
                    varName = "x"
                }
                args.size == 3 && isValidGraphBoundVariableName(args[1]) && args[2].isNotBlank() -> {
                    val pointWithIntegrals = if (containsNestedGraphIntegral(args[2])) {
                        resolveGraphIntegralsAtX(args[2], x, angleMode, checkActive, depth + 1)
                            ?: return null
                    } else {
                        args[2]
                    }
                    val resolvedPointExpr = replaceDerCallsNumerically(
                        pointWithIntegrals, x, angleMode, checkActive, depth + 1
                    ) ?: return null
                    evalAt = SafeMathEvaluator.safeEvaluateWithVar(
                        resolvedPointExpr, "x", x, angleMode
                    ) ?: return null
                    varName = args[1]
                }
                else -> return null
            }
            val h = maxOf(1e-6, abs(evalAt) * 1e-6)
            val xPlus = evalAt + h
            val xMinus = evalAt - h
            val effectiveTwoH = xPlus - xMinus
            if (!h.isFinite() ||
                !SafeMathEvaluator.isSafeValue(xPlus) ||
                !SafeMathEvaluator.isSafeValue(xMinus) ||
                effectiveTwoH == 0.0
            ) {
                return null
            }

            val baseFn = if (varName != "x") {
                substituteFreeGraphVariable(fnRaw, "x", "($x)") ?: return null
            } else {
                fnRaw
            }
            val bodyHasIntegral = containsNestedGraphIntegral(baseFn)
            fun evaluateBodyAt(targetVarVal: Double): Double? {
                val subBody = if (varName != "x" || bodyHasIntegral) {
                    substituteFreeGraphVariable(baseFn, varName, "($targetVarVal)") ?: return null
                } else {
                    baseFn
                }
                val outerXVal = if (varName == "x") targetVarVal else x
                val withIntegrals = if (bodyHasIntegral) {
                    resolveGraphIntegralsAtX(subBody, outerXVal, angleMode, checkActive, depth + 1)
                        ?: return null
                } else {
                    subBody
                }
                val withDerivs = replaceDerCallsNumerically(
                    withIntegrals, outerXVal, angleMode, checkActive, depth + 1
                ) ?: return null
                return SafeMathEvaluator.safeEvaluateWithVar(withDerivs, varName, targetVarVal, angleMode)
            }

            val yCenter = evaluateBodyAt(evalAt) ?: return null
            if (!SafeMathEvaluator.isSafeValue(yCenter)) return null
            val yPlus = evaluateBodyAt(xPlus) ?: return null
            val yMinus = evaluateBodyAt(xMinus) ?: return null

            val deriv = (yPlus - yMinus) / effectiveTwoH
            if (!SafeMathEvaluator.isSafeValue(deriv)) return null
            sb.append('(').append(deriv).append(')')
            i = closeParen + 1
        } else {
            sb.append(expr[i])
            i++
        }
    }
    return sb.toString()
}

internal fun computeGraphCurvePoints(
    preset: GraphPreset,
    expression: String,
    angleMode: AngleMode,
    xMin: Double,
    xMax: Double,
    checkActive: () -> Unit = {}
): List<Pair<Double, Double>> {
    checkActive()
    if (!SafeMathEvaluator.isSafeValue(xMin) || !SafeMathEvaluator.isSafeValue(xMax) || xMax <= xMin) {
        return emptyList()
    }
    val formulaString = resolveActiveFormula(preset, expression)
    val sanitizedExpr = try {
        sanitizeForGraphParser(formulaString)
    } catch (_: IllegalArgumentException) {
        return emptyList()
    }
    val xSpan = xMax - xMin
    if (!xSpan.isFinite() || xSpan <= 0.0) return emptyList()

    val curveTimedOut = AtomicBoolean(false)
    val currentBatchToken = java.util.concurrent.atomic.AtomicLong(0L)
    val timeoutTask = graphCurveTimeoutExecutor.schedule({
        curveTimedOut.set(true)
        SafeMathEvaluator.cancelMxParserRun(currentBatchToken.get())
    }, MAX_GRAPH_CURVE_TIMEOUT_MS, TimeUnit.MILLISECONDS)

    val checkBudget: () -> Unit = {
        checkActive()
        if (curveTimedOut.get()) {
            throw GraphCurveTimeoutException()
        }
    }

    return try {
        val cumulativeIntegral = extractTopLevelCumulativeIntegral(sanitizedExpr)
        if (cumulativeIntegral != null) {
            return computeCumulativeIntegralCurve(
                parsed = cumulativeIntegral,
                angleMode = angleMode,
                xMin = xMin,
                xMax = xMax,
                xSpan = xSpan,
                currentBatchToken = currentBatchToken,
                checkActive = checkBudget
            )
        }

        val containsNonCumulativeIntegral = sanitizedExpr.contains("int(")
        val hasNestedIntegral = containsNonCumulativeIntegral && hasNestedGraphIntegralCall(sanitizedExpr)
        val maxPoints = when {
            hasNestedIntegral -> 32
            containsNonCumulativeIntegral -> 180
            else -> 1000
        }
        val minPoints = when {
            hasNestedIntegral -> 16
            containsNonCumulativeIntegral -> 80
            else -> 300
        }
        val stepMultiplier = if (hasNestedIntegral) 15 else 50
        val steps = (xSpan * stepMultiplier).let { if (it.isFinite()) it.toInt() else maxPoints }
            .coerceIn(minPoints, maxPoints)

        val xSamples = ArrayList<Double>(steps + 5)
        for (i in 0..steps) {
            checkBudget()
            xSamples.add(xMin + (i.toDouble() / steps) * xSpan)
        }
        val lowerSanitized = sanitizedExpr.lowercase(Locale.ROOT)
        if (lowerSanitized.contains("asin") || lowerSanitized.contains("acos")) {
            if (-1.0 in xMin..xMax) xSamples.add(-1.0)
            if (1.0 in xMin..xMax) xSamples.add(1.0)
        }
        if (lowerSanitized.contains("sqrt") && 0.0 in xMin..xMax) {
            xSamples.add(0.0)
        }
        xSamples.sort()

        if (containsNonCumulativeIntegral) {
            if (!hasValidGraphIntegralSyntax(sanitizedExpr)) {
                return emptyList()
            }
            val calculatedList = ArrayList<Pair<Double, Double>>(xSamples.size)
            for (x in xSamples) {
                checkBudget()
                val y = evaluateFormulaAtX(formulaString, x, angleMode, checkBudget)
                calculatedList.add(Pair(x, y ?: Double.NaN))
            }
            return calculatedList
        }

        val calculatedList = ArrayList<Pair<Double, Double>>(xSamples.size)
        val hasAnyDeriv = containsNestedGraphDerivative(sanitizedExpr)
        val singleDerivSpec: Triple<String, String, String?>? = if (
            sanitizedExpr.startsWith("der(") &&
            findClosingParen(sanitizedExpr, 3) == sanitizedExpr.length - 1
        ) {
            val parts = splitTopLevelCommaArgs(sanitizedExpr.substring(4, sanitizedExpr.length - 1))
            when {
                parts.isEmpty() || parts[0].isBlank() -> null
                parts.size == 1 -> Triple(parts[0], "x", null)
                parts.size == 2 && isValidGraphBoundVariableName(parts[1]) -> Triple(parts[0], parts[1], null)
                parts.size == 2 -> Triple(parts[0], "x", parts[1])
                parts.size == 3 && isValidGraphBoundVariableName(parts[1]) && parts[2].isNotBlank() ->
                    Triple(parts[0], parts[1], parts[2])
                else -> null
            }
        } else {
            null
        }
        val hasTrig = GRAPH_TRIG_WORD_REGEX.containsMatchIn(lowerSanitized)
        val effectiveAngleMode = if (angleMode == AngleMode.DEG && hasTrig) AngleMode.DEG else AngleMode.RAD
        val batchSize = 15

        for (startIdx in xSamples.indices step batchSize) {
            checkBudget()
            if (GlassCalcDispatchers.hasPendingMathPriority()) {
                Thread.yield()
                checkBudget()
            }
            val endIdx = minOf(startIdx + batchSize, xSamples.size)
            val fallbackIndices = if (hasAnyDeriv) ArrayList<Int>() else null
            synchronized(MxParserLock) {
                if (curveTimedOut.get()) {
                    throw GraphCurveTimeoutException()
                }
                val token = SafeMathEvaluator.beginMxParserRun()
                currentBatchToken.set(token)
                try {
                    SafeMathEvaluator.applyAngleMode(effectiveAngleMode)

                    val argX = Argument("x = 0")
                    val expr = Expression(sanitizedExpr, argX)
                    val subArg = singleDerivSpec?.let { Argument("${it.second} = 0") }
                    val subExpr = singleDerivSpec?.let { Expression(it.first, subArg) }
                    val pointArgX = singleDerivSpec?.third?.let { Argument("x = 0") }
                    val pointExpr = singleDerivSpec?.third?.let { Expression(it, pointArgX) }

                    for (idx in startIdx until endIdx) {
                        if (curveTimedOut.get()) {
                            throw GraphCurveTimeoutException()
                        }
                        val x = xSamples[idx]
                        if (!SafeMathEvaluator.isSafeValue(x)) {
                            calculatedList.add(Pair(x, Double.NaN))
                            continue
                        }

                        argX.argumentValue = x
                        var y = SafeMathEvaluator.safeCalculateDirect(expr, checkPattern = false)

                        if (y == null && subExpr != null && subArg != null) {
                            val evalAt = if (pointExpr != null && pointArgX != null) {
                                pointArgX.argumentValue = x
                                SafeMathEvaluator.safeCalculateDirect(pointExpr, checkPattern = false)
                            } else {
                                x
                            }
                            if (evalAt != null && SafeMathEvaluator.isSafeValue(evalAt)) {
                                subArg.argumentValue = evalAt
                                val yCenter = SafeMathEvaluator.safeCalculateDirect(subExpr, checkPattern = false)
                                if (yCenter != null) {
                                    val h = maxOf(1e-6, abs(evalAt) * 1e-6)
                                    val xPlus = evalAt + h
                                    val xMinus = evalAt - h
                                    val effectiveTwoH = xPlus - xMinus
                                    if (h.isFinite() &&
                                        SafeMathEvaluator.isSafeValue(xPlus) &&
                                        SafeMathEvaluator.isSafeValue(xMinus) &&
                                        effectiveTwoH != 0.0
                                    ) {
                                        subArg.argumentValue = xPlus
                                        val yPlus = SafeMathEvaluator.safeCalculateDirect(subExpr, checkPattern = false)
                                        subArg.argumentValue = xMinus
                                        val yMinus = SafeMathEvaluator.safeCalculateDirect(subExpr, checkPattern = false)
                                        if (yPlus != null && yMinus != null) {
                                            val deriv = (yPlus - yMinus) / effectiveTwoH
                                            if (SafeMathEvaluator.isSafeValue(deriv)) {
                                                y = deriv
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (y == null && fallbackIndices != null) {
                            fallbackIndices.add(idx)
                        }
                        calculatedList.add(Pair(x, y ?: Double.NaN))
                    }
                } finally {
                    currentBatchToken.compareAndSet(token, 0L)
                    SafeMathEvaluator.endMxParserRun(token)
                }
            }
            if (!fallbackIndices.isNullOrEmpty()) {
                for (idx in fallbackIndices) {
                    checkBudget()
                    val x = xSamples[idx]
                    val resolvedDerivExpr = replaceDerCallsNumerically(
                        expr = sanitizedExpr,
                        x = x,
                        angleMode = effectiveAngleMode,
                        checkActive = checkBudget
                    )
                    val fallbackY = resolvedDerivExpr?.let {
                        SafeMathEvaluator.safeEvaluateWithVar(
                            sanitizedExpression = it,
                            varName = "x",
                            x = x,
                            angleMode = effectiveAngleMode,
                            maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE
                        )
                    }
                    if (fallbackY != null) {
                        calculatedList[idx] = Pair(x, fallbackY)
                    }
                }
            }
        }
        calculatedList
    } catch (_: GraphCurveTimeoutException) {
        emptyList()
    } finally {
        timeoutTask.cancel(false)
        currentBatchToken.set(0L)
    }
}

internal fun hasCumulativeIntegralTrig(integrand: String, lowerExpr: String): Boolean {
    return GRAPH_TRIG_WORD_REGEX.containsMatchIn(integrand.lowercase(Locale.ROOT)) ||
        GRAPH_TRIG_WORD_REGEX.containsMatchIn(lowerExpr.lowercase(Locale.ROOT))
}

/**
 * Bounded O(N) adaptive cumulative integral curve sampler (max 600 steps) that guards against
 * poles, singularities, overflow, and rapid pan/zoom ANRs.
 */
private fun computeCumulativeIntegralCurve(
    parsed: ParsedGraphIntegral,
    angleMode: AngleMode,
    xMin: Double,
    xMax: Double,
    xSpan: Double,
    currentBatchToken: java.util.concurrent.atomic.AtomicLong,
    checkActive: () -> Unit
): List<Pair<Double, Double>> {
    checkActive()
    val hasTrig = hasCumulativeIntegralTrig(parsed.integrand, parsed.lowerExpr)
    val effectiveAngleMode = if (angleMode == AngleMode.DEG && hasTrig) AngleMode.DEG else AngleMode.RAD

    val a = SafeMathEvaluator.safeEvaluate(parsed.lowerExpr, effectiveAngleMode) ?: return emptyList()
    if (!SafeMathEvaluator.isSafeValue(a)) return emptyList()

    val steps = (xSpan * 30).let { if (it.isFinite()) it.toInt() else 600 }.coerceIn(200, 600)
    val xSamples = ArrayList<Double>(steps + 1)
    for (i in 0..steps) {
        checkActive()
        xSamples.add(xMin + (i.toDouble() / steps) * xSpan)
    }

    val yValues = DoubleArray(xSamples.size) { Double.NaN }
    val splitIdx = xSamples.indexOfFirst { it >= a }.let { if (it == -1) xSamples.size else it }

    fun integrateDirection(indices: IntProgression) {
        if (indices.isEmpty()) return
        var started = false
        var prevX = a
        var runningIntegral = 0.0
        var diverged = false

        val indexList = indices.toList()
        val batchSize = 15
        for (start in indexList.indices step batchSize) {
            checkActive()
            if (GlassCalcDispatchers.hasPendingMathPriority()) {
                Thread.yield()
                checkActive()
            }
            val end = minOf(start + batchSize, indexList.size)
            for (pos in start until end) {
                checkActive()
                val sampleIdx = indexList[pos]
                val targetX = xSamples[sampleIdx]
                if (diverged || !SafeMathEvaluator.isSafeValue(targetX)) {
                    yValues[sampleIdx] = Double.NaN
                    continue
                }

                if (!started) {
                    val anchor = SafeMathEvaluator.integrateBounded(
                        integrandSanitized = parsed.integrand,
                        varName = parsed.varName,
                        a = a,
                        b = targetX,
                        angleMode = effectiveAngleMode,
                        maxSteps = 400,
                        maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE,
                        checkActive = checkActive
                    )
                    if (anchor == null) {
                        diverged = true
                        yValues[sampleIdx] = Double.NaN
                    } else {
                        runningIntegral = anchor
                        prevX = targetX
                        started = true
                        yValues[sampleIdx] = anchor
                    }
                    continue
                }

                val dx = targetX - prevX
                if (!dx.isFinite() || dx == 0.0) {
                    yValues[sampleIdx] = runningIntegral
                    continue
                }

                val segValid = synchronized(MxParserLock) {
                    checkActive()
                    val token = SafeMathEvaluator.beginMxParserRun()
                    currentBatchToken.set(token)
                    try {
                        SafeMathEvaluator.applyAngleMode(effectiveAngleMode)
                        val arg = Argument("${parsed.varName} = 0")
                        val expr = Expression(parsed.integrand, arg)

                        checkActive()
                        arg.argumentValue = prevX
                        val y0 = SafeMathEvaluator.safeCalculateDirect(expr, checkPattern = false) ?: return@synchronized false
                        checkActive()
                        val midX = 0.5 * (prevX + targetX)
                        arg.argumentValue = midX
                        val yMid = SafeMathEvaluator.safeCalculateDirect(expr, checkPattern = false) ?: return@synchronized false
                        checkActive()
                        arg.argumentValue = targetX
                        val y1 = SafeMathEvaluator.safeCalculateDirect(expr, checkPattern = false) ?: return@synchronized false
                        checkActive()

                        if (SafeMathEvaluator.hasPoleBetweenSamples(expr, arg, prevX, y0, midX, yMid) ||
                            SafeMathEvaluator.hasPoleBetweenSamples(expr, arg, midX, yMid, targetX, y1)
                        ) {
                            return@synchronized false
                        }

                        val seg = (dx / 6.0) * (y0 + 4.0 * yMid + y1)
                        if (!SafeMathEvaluator.isSafeValue(seg)) return@synchronized false
                        val nextIntegral = runningIntegral + seg
                        if (!SafeMathEvaluator.isSafeValue(nextIntegral)) return@synchronized false
                        runningIntegral = nextIntegral
                        true
                    } finally {
                        currentBatchToken.compareAndSet(token, 0L)
                        SafeMathEvaluator.endMxParserRun(token)
                    }
                }

                if (!segValid) {
                    diverged = true
                    yValues[sampleIdx] = Double.NaN
                } else {
                    prevX = targetX
                    yValues[sampleIdx] = runningIntegral
                }
            }
        }
    }

    if (splitIdx < xSamples.size) {
        integrateDirection(splitIdx until xSamples.size)
    }
    if (splitIdx > 0) {
        integrateDirection((splitIdx - 1) downTo 0)
    }

    return xSamples.indices.map { i -> Pair(xSamples[i], yValues[i]) }
}

@Composable
fun FunctionGraphView(
    expression: String,
    angleMode: AngleMode,
    isGestureLocked: Boolean,
    onGestureLockChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    canvasHeight: Dp? = null,
    glassState: LiquidGlassState? = null,
    onApplyPointToCalculator: ((Double, Double) -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val glassProps = LocalGlassProperties.current
    val isTiefschwarz = glassProps.isTiefschwarz
    val localContext = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val windowContainerSize = LocalWindowInfo.current.containerSize
    val windowWidthDp = with(density) { windowContainerSize.width.toDp() }
    val windowHeightDp = with(density) { windowContainerSize.height.toDp() }
    val isCompactVertical = windowHeightDp < 500.dp || windowWidthDp > windowHeightDp
    val resolvedCanvasHeight = canvasHeight ?: if (isCompactVertical) {
        (windowHeightDp * 0.36f).coerceIn(130.dp, 190.dp)
    } else {
        230.dp
    }
    val textMeasurer = rememberTextMeasurer()
    val hapticEnabled = LocalHapticFeedbackEnabled.current
    val hapticIntensity = LocalHapticIntensity.current

    fun triggerClickHaptic() {
        HapticUtil.performAppHaptic(localContext, view, hapticEnabled, hapticIntensity)
    }

    var selectedPreset by rememberSaveable { mutableStateOf(GraphPreset.SIN) }
    var isGraphLocked by remember { mutableStateOf(isGestureLocked) }

    LaunchedEffect(isGestureLocked) {
        isGraphLocked = isGestureLocked
    }

    // Range bounds state - initialized based on default preset
    val initialBounds = remember { defaultBoundsForPreset(GraphPreset.SIN, angleMode, expression) }
    var xMin by rememberSaveable { mutableDoubleStateOf(initialBounds.xMin) }
    var xMax by rememberSaveable { mutableDoubleStateOf(initialBounds.xMax) }
    var yMin by rememberSaveable { mutableDoubleStateOf(initialBounds.yMin) }
    var yMax by rememberSaveable { mutableDoubleStateOf(initialBounds.yMax) }
    var lastBoundsKey by rememberSaveable { mutableStateOf("${GraphPreset.SIN.name}:${angleMode.name}") }

    // Cached curve evaluation points
    var cachedPoints by remember { mutableStateOf<List<Pair<Double, Double>>>(emptyList()) }
    var lastCurveSource by remember { mutableStateOf<Triple<GraphPreset, String, AngleMode>?>(null) }

    // Two manual inspected points (P1, P2) at mathematical (x, y)
    var point1 by remember { mutableStateOf<GraphPoint?>(null) }
    var point2 by remember { mutableStateOf<GraphPoint?>(null) }
    var nextPointIndex by remember { mutableIntStateOf(1) }
    var lastHapticTime by remember { mutableLongStateOf(0L) }

    val currentPreset by rememberUpdatedState(selectedPreset)
    val currentExpression by rememberUpdatedState(expression)
    val currentAngleMode by rememberUpdatedState(angleMode)
    val currentIsGraphLocked by rememberUpdatedState(isGraphLocked)
    val currentHapticEnabled by rememberUpdatedState(hapticEnabled)
    val currentHapticIntensity by rememberUpdatedState(hapticIntensity)
    val activeLocale = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0) ?: Locale.getDefault()
    val coroutineScope = rememberCoroutineScope()
    var tapEvalJob by remember { mutableStateOf<Job?>(null) }
    var tapEvalToken by remember { mutableLongStateOf(0L) }
    var curveEvalJob by remember { mutableStateOf<Job?>(null) }
    var curveEvalToken by remember { mutableLongStateOf(0L) }
    var isComputingCurve by remember { mutableStateOf(false) }
    val lockSnapshotRef = remember {
        java.util.concurrent.atomic.AtomicReference<Triple<Boolean, Boolean, Triple<GraphPreset, String, AngleMode>?>>(
            Triple(false, false, null)
        )
    }
    SideEffect {
        lockSnapshotRef.set(Triple(isGraphLocked, cachedPoints.isNotEmpty(), lastCurveSource))
    }

    DisposableEffect(Unit) {
        onDispose {
            curveEvalToken++
            tapEvalToken++
            curveEvalJob?.cancel()
            tapEvalJob?.cancel()
            isComputingCurve = false
        }
    }

    // Auto-bounds and point reset on preset or angleMode change (skipping warm-start recreation when key matches)
    LaunchedEffect(selectedPreset, angleMode) {
        val currentKey = "${selectedPreset.name}:${angleMode.name}"
        if (lastBoundsKey != currentKey) {
            lastBoundsKey = currentKey
            tapEvalToken++
            tapEvalJob?.cancel()
            curveEvalJob?.cancel()
            curveEvalToken++
            isComputingCurve = false
            val bounds = defaultBoundsForPreset(selectedPreset, angleMode, expression)
            xMin = bounds.xMin
            xMax = bounds.xMax
            yMin = bounds.yMin
            yMax = bounds.yMax
            point1 = null
            point2 = null
            nextPointIndex = 1
        }
    }

    // 4. CURVE DRAWING: Asynchronous sampling on GlassCalcDispatchers.graphCompute with explicit Job cancellation
    LaunchedEffect(selectedPreset, expression, angleMode, xMin, xMax) {
        val curveSource = Triple(selectedPreset, expression, angleMode)
        if (currentIsGraphLocked && cachedPoints.isNotEmpty() && lastCurveSource == curveSource) {
            isComputingCurve = false
            return@LaunchedEffect
        }

        curveEvalJob?.cancel()
        isComputingCurve = false
        val myToken = ++curveEvalToken
        val capturedXMin = xMin
        val capturedXMax = xMax
        val job = coroutineScope.launch(GlassCalcDispatchers.graphCompute) {
            val indicatorJob = launch(Dispatchers.Main.immediate) {
                delay(100L)
                if (curveEvalToken == myToken) {
                    isComputingCurve = true
                }
            }
            try {
                val computedPoints = computeGraphCurvePoints(
                    preset = selectedPreset,
                    expression = expression,
                    angleMode = angleMode,
                    xMin = capturedXMin,
                    xMax = capturedXMax,
                    checkActive = {
                        ensureActive()
                        val (locked, hasCached, cachedSource) = lockSnapshotRef.get()
                        if (locked && hasCached && cachedSource == curveSource) {
                            throw CancellationException("Graph locked")
                        }
                    }
                )
                ensureActive()
                withContext(Dispatchers.Main.immediate) {
                    if (curveEvalToken == myToken &&
                        (!currentIsGraphLocked || cachedPoints.isEmpty() || lastCurveSource != curveSource)
                    ) {
                        cachedPoints = computedPoints
                        lastCurveSource = curveSource
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                withContext(Dispatchers.Main.immediate) {
                    if (curveEvalToken == myToken &&
                        (!currentIsGraphLocked || cachedPoints.isEmpty() || lastCurveSource != curveSource)
                    ) {
                        cachedPoints = emptyList()
                        lastCurveSource = curveSource
                    }
                }
            } finally {
                indicatorJob.cancel()
                withContext(Dispatchers.Main.immediate + NonCancellable) {
                    if (curveEvalToken == myToken) {
                        isComputingCurve = false
                    }
                }
            }
        }
        curveEvalJob = job
    }

    fun resetView() {
        if (currentIsGraphLocked) return
        tapEvalToken++
        tapEvalJob?.cancel()
        curveEvalJob?.cancel()
        curveEvalToken++
        isComputingCurve = false
        val bounds = defaultBoundsForPreset(selectedPreset, angleMode, expression)
        xMin = bounds.xMin
        xMax = bounds.xMax
        yMin = bounds.yMin
        yMax = bounds.yMax
        point1 = null
        point2 = null
        nextPointIndex = 1
        triggerClickHaptic()
    }

    // 2. CORRECT CALCULATION OF POINTS (P1/P2): X from tap using screenToMath, Y strictly from function evaluation on Graph worker pool
    fun tryPlacePointAtTap(tapOffset: Offset, canvasWidth: Float, canvasHeight: Float) {
        if (currentIsGraphLocked || canvasWidth <= 0f || canvasHeight <= 0f) return

        val mathPoint = screenToMath(
            offsetX = tapOffset.x,
            offsetY = tapOffset.y,
            width = canvasWidth,
            height = canvasHeight,
            xMin = xMin,
            xMax = xMax,
            yMin = yMin,
            yMax = yMax
        )

        val tappedX = mathPoint.x
        if (!SafeMathEvaluator.isSafeValue(tappedX)) return
        val formula = resolveActiveFormula(currentPreset, currentExpression)
        val mode = currentAngleMode

        val myTapToken = ++tapEvalToken
        tapEvalJob?.cancel()
        tapEvalJob = coroutineScope.launch {
            try {
                val evaluatedY = withContext(GlassCalcDispatchers.graphCompute) {
                    evaluateFormulaAtX(formula, tappedX, mode) {
                        ensureActive()
                    }
                }

                if (tapEvalToken == myTapToken &&
                    !currentIsGraphLocked &&
                    evaluatedY != null &&
                    SafeMathEvaluator.isSafeValue(evaluatedY)
                ) {
                    val newPoint = GraphPoint(tappedX, evaluatedY)
                    when {
                        point1 == null -> {
                            point1 = newPoint
                            nextPointIndex = 2
                        }
                        point2 == null -> {
                            point2 = newPoint
                            nextPointIndex = 1
                        }
                        nextPointIndex == 1 -> {
                            point1 = newPoint
                            nextPointIndex = 2
                        }
                        else -> {
                            point2 = newPoint
                            nextPointIndex = 1
                        }
                    }
                    HapticUtil.performAppHaptic(
                        localContext,
                        view,
                        currentHapticEnabled,
                        currentHapticIntensity
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                // Schutz gegen unerwartete Rechen- oder Zustandsfehler beim Punktsetzen
            }
        }
    }

    val graphColor = colorScheme.primary
    val point1Color = graphColor
    val point1BadgeTextColor = colorScheme.onPrimary
    val point2Color = colorScheme.tertiary
    val point2BadgeTextColor = colorScheme.onTertiary
    val gridColor = colorScheme.onSurface.copy(alpha = 0.16f)
    val axisColor = colorScheme.onSurface.copy(alpha = 0.55f)
    val labelColor = colorScheme.onSurface.copy(alpha = 0.70f)

    GlassSurface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("function_graph_view"),
        glassState = glassState,
        shape = GlassDialogDefaults.UnifiedPillShape,
        customBgColor = GlassDialogDefaults.cardBackgroundColor(),
        borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
        glowScale = 0.45f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 14.dp,
                    vertical = if (isCompactVertical) 10.dp else 14.dp
                )
        ) {
            // Header Preset Selector Pill Bar + Lock Toggle (same position as before)
            val presetPillItems = remember {
                GraphPreset.entries.map { preset ->
                    GlassPillTabItem(
                        icon = null,
                        label = preset.label,
                        testTag = "tab_graph_preset_${preset.name}"
                    )
                }
            }
            val selectedPresetIndex = remember(selectedPreset) {
                GraphPreset.entries.indexOf(selectedPreset).coerceAtLeast(0)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassAutoCenterPillTabBar(
                    items = presetPillItems,
                    selectedIndex = selectedPresetIndex,
                    onSelectIndex = { index ->
                        val preset = GraphPreset.entries[index]
                        selectedPreset = preset
                        HapticUtil.performAppHaptic(
                            localContext,
                            view,
                            currentHapticEnabled,
                            currentHapticIntensity
                        )
                    },
                    isTiefschwarz = glassProps.isTiefschwarz,
                    glassProps = glassProps,
                    fillMaxWidth = true,
                    minTabHeight = 40.dp,
                    tabPadding = PaddingValues(horizontal = 11.dp, vertical = 8.dp),
                    labelFontSize = 11.5.sp,
                    tabSpacing = 4.dp,
                    activeIndicatorColor = GlassDialogDefaults.pillOptionBackgroundColor(selected = true),
                    activeContentColor = colorScheme.primary,
                    inactiveContentColor = colorScheme.primary.copy(alpha = 0.86f),
                    animationLabelPrefix = "graph_preset",
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(2.dp))

                GlassHeaderIconButton(
                    onClick = {
                        try {
                            val nextLocked = !isGraphLocked
                            isGraphLocked = nextLocked
                            onGestureLockChange(nextLocked)
                            triggerClickHaptic()
                        } catch (_: Throwable) {
                            // Schutz gegen Abstürze oder Blockaden beim Umschalten des Schlosses
                        }
                    },
                    icon = if (isGraphLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                    contentDescription = if (isGraphLocked) stringResource(R.string.graph_gesture_unlock) else stringResource(R.string.graph_gesture_lock),
                    glassProps = glassProps,
                    containerColor = if (isGraphLocked) {
                        GlassDialogDefaults.pillOptionBackgroundColor(selected = true)
                    } else {
                        GlassDialogDefaults.subtlePillBackgroundColor(glassProps)
                    },
                    borderStroke = if (isGraphLocked) {
                        GlassDialogDefaults.activeGlassBorderStroke(glassProps)
                    } else {
                        GlassDialogDefaults.hairlineBorderStroke(glassProps)
                    },
                    iconTint = colorScheme.primary,
                    modifier = Modifier.testTag("btn_lock_graph")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Main Canvas Plot Area with 2D Panning & Zooming (komplett deaktiviert wenn gesperrt)
            val gestureModifier = if (!isGraphLocked) {
                Modifier
                    .pointerInput(Unit) {
                        try {
                            detectTapGestures(
                                onTap = { offset ->
                                    if (!currentIsGraphLocked) {
                                        tryPlacePointAtTap(offset, size.width.toFloat(), size.height.toFloat())
                                    }
                                },
                                onLongPress = { offset ->
                                    if (!currentIsGraphLocked) {
                                        tryPlacePointAtTap(offset, size.width.toFloat(), size.height.toFloat())
                                    }
                                }
                            )
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                        }
                    }
                    .pointerInput(Unit) {
                        try {
                            detectTransformGestures { _, pan, zoom, _ ->
                                if (currentIsGraphLocked) return@detectTransformGestures
                                val width = size.width.toFloat()
                                val height = size.height.toFloat()
                                if (width > 0f && height > 0f && pan.x.isFinite() && pan.y.isFinite()) {
                                    if (!xMin.isFinite() || !xMax.isFinite() || !yMin.isFinite() || !yMax.isFinite() || xMin >= xMax || yMin >= yMax) {
                                        val fb = defaultBoundsForPreset(currentPreset, currentAngleMode, currentExpression)
                                        xMin = fb.xMin
                                        xMax = fb.xMax
                                        yMin = fb.yMin
                                        yMax = fb.yMax
                                    }
                                    val xSpan = (xMax - xMin).coerceIn(1e-4, 1e6)
                                    val ySpan = (yMax - yMin).coerceIn(1e-4, 1e6)

                                    val dx = -(pan.x / width) * xSpan
                                    val dy = (pan.y / height) * ySpan

                                    if (dx.isFinite() && dy.isFinite()) {
                                        val minDx = -1e7 - xMin
                                        val maxDx = 1e7 - xMax
                                        val clampedDx = if (minDx <= maxDx) dx.coerceIn(minDx, maxDx) else 0.0
                                        val minDy = -1e7 - yMin
                                        val maxDy = 1e7 - yMax
                                        val clampedDy = if (minDy <= maxDy) dy.coerceIn(minDy, maxDy) else 0.0
                                        xMin += clampedDx
                                        xMax += clampedDx
                                        yMin += clampedDy
                                        yMax += clampedDy
                                    }

                                    if (zoom.isFinite() && zoom != 1f && zoom > 0f) {
                                        val xCenter = ((xMin + xMax) / 2.0).coerceIn(-1e7, 1e7)
                                        val yCenter = ((yMin + yMax) / 2.0).coerceIn(-1e7, 1e7)
                                        val newXSpan = (xSpan / zoom).coerceIn(1e-4, 1e6)
                                        val newYSpan = (ySpan / zoom).coerceIn(1e-4, 1e6)
                                        val rawXMin = xCenter - newXSpan / 2.0
                                        val rawXMax = rawXMin + newXSpan
                                        xMin = when {
                                            rawXMin < -1e7 -> -1e7
                                            rawXMax > 1e7 -> 1e7 - newXSpan
                                            else -> rawXMin
                                        }
                                        xMax = xMin + newXSpan
                                        val rawYMin = yCenter - newYSpan / 2.0
                                        val rawYMax = rawYMin + newYSpan
                                        yMin = when {
                                            rawYMin < -1e7 -> -1e7
                                            rawYMax > 1e7 -> 1e7 - newYSpan
                                            else -> rawYMin
                                        }
                                        yMax = yMin + newYSpan
                                    }

                                    val now = System.currentTimeMillis()
                                    if (currentHapticEnabled && now - lastHapticTime > 80L) {
                                        lastHapticTime = now
                                        HapticUtil.performAppHaptic(
                                            localContext,
                                            view,
                                            currentHapticEnabled,
                                            currentHapticIntensity
                                        )
                                    }
                                }
                            }
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                        }
                    }
            } else {
                Modifier
            }

            val formulaDisplay = remember(selectedPreset, expression) {
                resolveActiveFormula(selectedPreset, expression)
            }
            val graphCanvasCd = stringResource(
                R.string.cd_graph_canvas,
                formulaDisplay,
                formatAxisLabel(xMin, locale = activeLocale),
                formatAxisLabel(xMax, locale = activeLocale),
                formatAxisLabel(yMin, locale = activeLocale),
                formatAxisLabel(yMax, locale = activeLocale)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(resolvedCanvasHeight)
                    .heightIn(max = if (isCompactVertical) 190.dp else 230.dp)
                    .clip(GlassDialogDefaults.UnifiedPillShape)
                    .background(GlassDialogDefaults.searchBarBackgroundColor(isTiefschwarz))
                    .border(
                        GlassDialogDefaults.hairlineBorderStroke(glassProps),
                        GlassDialogDefaults.UnifiedPillShape
                    )
                    .then(gestureModifier)
                    .semantics { contentDescription = graphCanvasCd }
                    .testTag("graph_canvas_container")
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val width = size.width
                    val height = size.height
                    if (width <= 0 || height <= 0) return@Canvas
                    val xSpan = xMax - xMin
                    val ySpan = yMax - yMin
                    if (!xSpan.isFinite() || xSpan <= 1e-12 || !ySpan.isFinite() || ySpan <= 1e-12) return@Canvas

                    val strokeWidth = 2.5.dp.toPx()
                    val gridStrokeWidth = 1.dp.toPx()
                    val axisStrokeWidth = 1.8.dp.toPx()

                    // Use mathToScreen for origin axes
                    val originOffset = mathToScreen(0.0, 0.0, width, height, xMin, xMax, yMin, yMax)
                    val zeroXpx = originOffset.x
                    val zeroYpx = originOffset.y

                    val axisTextStyle = TextStyle(
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = labelColor
                    )
                    val axisTitleStyle = TextStyle(
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = graphColor
                    )

                    // 1. DYNAMIC GRID LINES & AXIS LABELS
                    val xStep = calculateNiceStep(xSpan, targetSteps = 6)
                    val firstX = floor(xMin / xStep) * xStep
                    var currentX = firstX
                    var xGridCount = 0
                    while (currentX <= xMax + xStep * 0.1 && xGridCount++ < 80) {
                        val screenPt = mathToScreen(currentX, 0.0, width, height, xMin, xMax, yMin, yMax)
                        val gx = screenPt.x
                        if (gx.isFinite() && gx in 0f..width) {
                            drawLine(
                                color = gridColor,
                                start = Offset(gx, 0f),
                                end = Offset(gx, height),
                                strokeWidth = gridStrokeWidth,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            )

                            val tickMinY = 12.dp.toPx()
                            val tickMaxY = (height - 16.dp.toPx()).coerceAtLeast(tickMinY)
                            val tickY = (if (zeroYpx.isFinite()) zeroYpx else height / 2f).coerceIn(tickMinY, tickMaxY)
                            drawLine(
                                color = axisColor,
                                start = Offset(gx, tickY - 3.dp.toPx()),
                                end = Offset(gx, tickY + 3.dp.toPx()),
                                strokeWidth = axisStrokeWidth
                            )

                            if (abs(currentX) > xStep * 0.01) {
                                val labelText = formatAxisLabel(currentX, xStep, activeLocale)
                                val measured = textMeasurer.measure(labelText, style = axisTextStyle)
                                val edgePad = 4.dp.toPx()
                                val textX = (gx - measured.size.width / 2f).coerceIn(
                                    edgePad,
                                    (width - measured.size.width - edgePad).coerceAtLeast(edgePad)
                                )
                                val labelOffset = 4.dp.toPx()
                                val textY = if (zeroYpx >= 8.dp.toPx() &&
                                    zeroYpx + labelOffset + measured.size.height <= height - edgePad
                                ) {
                                    zeroYpx + labelOffset
                                } else {
                                    (height - measured.size.height - edgePad).coerceAtLeast(0f)
                                }
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = labelText,
                                    topLeft = Offset(textX, textY),
                                    style = axisTextStyle
                                )
                            }
                        }
                        val nextX = currentX + xStep
                        if (!nextX.isFinite() || nextX <= currentX) break
                        currentX = nextX
                    }

                    val yStep = calculateNiceStep(ySpan, targetSteps = 4)
                    val firstY = floor(yMin / yStep) * yStep
                    var currentY = firstY
                    var yGridCount = 0
                    while (currentY <= yMax + yStep * 0.1 && yGridCount++ < 80) {
                        val screenPt = mathToScreen(0.0, currentY, width, height, xMin, xMax, yMin, yMax)
                        val gy = screenPt.y
                        if (gy.isFinite() && gy in 0f..height) {
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(width, gy),
                                strokeWidth = gridStrokeWidth,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                            )

                            val tickMinX = 12.dp.toPx()
                            val tickMaxX = (width - 12.dp.toPx()).coerceAtLeast(tickMinX)
                            val tickX = (if (zeroXpx.isFinite()) zeroXpx else width / 2f).coerceIn(tickMinX, tickMaxX)
                            drawLine(
                                color = axisColor,
                                start = Offset(tickX - 3.dp.toPx(), gy),
                                end = Offset(tickX + 3.dp.toPx(), gy),
                                strokeWidth = axisStrokeWidth
                            )

                            if (abs(currentY) > yStep * 0.01) {
                                val labelText = formatAxisLabel(currentY, yStep, activeLocale)
                                val measured = textMeasurer.measure(labelText, style = axisTextStyle)
                                val edgePad = 4.dp.toPx()
                                val labelOffset = 4.dp.toPx()
                                val textX = if (zeroXpx >= measured.size.width + labelOffset + edgePad &&
                                    zeroXpx <= width - edgePad
                                ) {
                                    zeroXpx - measured.size.width - labelOffset
                                } else {
                                    edgePad
                                }
                                val textY = (gy - measured.size.height / 2f).coerceIn(
                                    edgePad,
                                    (height - measured.size.height - edgePad).coerceAtLeast(edgePad)
                                )
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = labelText,
                                    topLeft = Offset(textX, textY),
                                    style = axisTextStyle
                                )
                            }
                        }
                        val nextY = currentY + yStep
                        if (!nextY.isFinite() || nextY <= currentY) break
                        currentY = nextY
                    }

                    // 2. MAIN COORDINATE AXES (X = 0 & Y = 0)
                    if (zeroYpx in 0f..height) {
                        drawLine(
                            color = axisColor,
                            start = Offset(0f, zeroYpx),
                            end = Offset(width, zeroYpx),
                            strokeWidth = axisStrokeWidth
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = "x",
                            topLeft = Offset(width - 14.dp.toPx(), (zeroYpx - 14.dp.toPx()).coerceAtLeast(4f)),
                            style = axisTitleStyle
                        )
                    }

                    if (zeroXpx in 0f..width) {
                        drawLine(
                            color = axisColor,
                            start = Offset(zeroXpx, 0f),
                            end = Offset(zeroXpx, height),
                            strokeWidth = axisStrokeWidth
                        )
                        drawText(
                            textMeasurer = textMeasurer,
                            text = "y",
                            topLeft = Offset((zeroXpx + 5.dp.toPx()).coerceAtMost(width - 16.dp.toPx()), 4.dp.toPx()),
                            style = axisTitleStyle
                        )
                    }

                    if (zeroXpx in 10.dp.toPx()..(width - 10.dp.toPx()) &&
                        zeroYpx in 10.dp.toPx()..(height - 16.dp.toPx())
                    ) {
                        drawText(
                            textMeasurer = textMeasurer,
                            text = "0",
                            topLeft = Offset(zeroXpx - 10.dp.toPx(), zeroYpx + 3.dp.toPx()),
                            style = axisTextStyle
                        )
                    }

                    // 3. CURVE DRAWING using mathToScreen with Skia-safe clamping and pole discontinuity breaks
                    if (cachedPoints.isNotEmpty()) {
                        val path = Path()
                        var isFirst = true
                        var hasPathData = false
                        var lastPy = 0f
                        var lastRawPy = 0f
                        var lastMathY = 0.0
                        val count = cachedPoints.size
                        val safeMinX = -maxOf(width, 500f) * 2f
                        val safeMaxX = width + maxOf(width, 500f) * 2f
                        val safeMinY = -maxOf(height, 500f) * 2f
                        val safeMaxY = height + maxOf(height, 500f) * 2f

                        for (i in 0 until count) {
                            val (x, y) = cachedPoints[i]
                            if (!SafeMathEvaluator.isSafeValue(x) || !SafeMathEvaluator.isSafeValue(y)) {
                                isFirst = true
                                continue
                            }
                            val screenPt = mathToScreen(x, y, width, height, xMin, xMax, yMin, yMax)
                            val rawPx = screenPt.x
                            val rawPy = screenPt.y
                            if (!rawPx.isFinite() || !rawPy.isFinite()) {
                                isFirst = true
                                continue
                            }

                            val px = rawPx.coerceIn(safeMinX, safeMaxX)
                            val py = rawPy.coerceIn(safeMinY, safeMaxY)
                            if (!px.isFinite() || !py.isFinite()) {
                                isFirst = true
                                continue
                            }

                            val crossedSignFlipPole = !isFirst &&
                                ((lastMathY > 0.0 && y < 0.0) || (lastMathY < 0.0 && y > 0.0)) &&
                                (abs(py - lastPy) > height * 0.45f || abs(rawPy - lastRawPy) > height * 0.8f)

                            val largeDiscontinuity = !isFirst && abs(py - lastPy) > height * 0.45f
                            val bothOffScreenSameSide = !isFirst &&
                                ((lastRawPy < -height && rawPy < -height) || (lastRawPy > height * 2f && rawPy > height * 2f))

                            if (isFirst || crossedSignFlipPole || largeDiscontinuity || bothOffScreenSameSide) {
                                path.moveTo(px, py)
                                isFirst = false
                            } else {
                                path.lineTo(px, py)
                                hasPathData = true
                            }
                            lastPy = py
                            lastRawPy = rawPy
                            lastMathY = y
                        }

                        if (hasPathData) {
                            drawPath(
                                path = path,
                                color = graphColor,
                                style = Stroke(width = strokeWidth)
                            )
                        }
                    }

                    // 4. TWO-POINT MARKER OVERLAY (P1, P2 using mathToScreen)
                    fun drawPointMarker(
                        point: GraphPoint,
                        label: String,
                        markerColor: Color,
                        badgeTextColor: Color,
                        preferBadgeBelow: Boolean = false
                    ) {
                        val screenPt = mathToScreen(point.x, point.y, width, height, xMin, xMax, yMin, yMax)
                        val px = screenPt.x
                        val py = screenPt.y
                        if (!px.isFinite() || !py.isFinite()) return

                        val markerPos = Offset(px, py)
                        val crosshairPathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)

                        if (px in 0f..width) {
                            drawLine(
                                color = markerColor.copy(alpha = 0.45f),
                                start = Offset(px, 0f),
                                end = Offset(px, height),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = crosshairPathEffect
                            )
                        }

                        if (py in 0f..height) {
                            drawLine(
                                color = markerColor.copy(alpha = 0.45f),
                                start = Offset(0f, py),
                                end = Offset(width, py),
                                strokeWidth = 1.2.dp.toPx(),
                                pathEffect = crosshairPathEffect
                            )
                        }

                        if (px in -20f..(width + 20f) && py in -20f..(height + 20f)) {
                            drawCircle(
                                color = markerColor.copy(alpha = 0.28f),
                                radius = 11.dp.toPx(),
                                center = markerPos
                            )
                            drawCircle(
                                color = markerColor,
                                radius = 6.dp.toPx(),
                                center = markerPos
                            )
                            drawCircle(
                                color = badgeTextColor,
                                radius = 2.4.dp.toPx(),
                                center = markerPos
                            )

                            val badgeStyle = TextStyle(
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = badgeTextColor
                            )
                            val measuredBadge = textMeasurer.measure(label, style = badgeStyle)
                            val padH = 5.dp.toPx()
                            val padV = 2.dp.toPx()
                            val badgeW = measuredBadge.size.width + padH * 2f
                            val badgeH = measuredBadge.size.height + padV * 2f

                            val rawX = if (px + 10.dp.toPx() + badgeW <= width - 4f) {
                                px + 10.dp.toPx()
                            } else {
                                px - 10.dp.toPx() - badgeW
                            }
                            val rawY = if (!preferBadgeBelow && py - 8.dp.toPx() - badgeH >= 4f) {
                                py - 8.dp.toPx() - badgeH
                            } else if (py + 8.dp.toPx() + badgeH <= height - 4f) {
                                py + 8.dp.toPx()
                            } else {
                                py - 8.dp.toPx() - badgeH
                            }

                            val badgeX = rawX.coerceIn(4f, (width - badgeW - 4f).coerceAtLeast(4f))
                            val badgeY = rawY.coerceIn(4f, (height - badgeH - 4f).coerceAtLeast(4f))

                            drawRoundRect(
                                color = markerColor,
                                topLeft = Offset(badgeX, badgeY),
                                size = Size(badgeW, badgeH),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                            drawText(
                                textMeasurer = textMeasurer,
                                text = label,
                                topLeft = Offset(badgeX + padH, badgeY + padV),
                                style = badgeStyle
                            )
                        }
                    }

                    val p1 = point1
                    val p2 = point2
                    if (p1 != null && p2 != null) {
                        val pt1 = mathToScreen(p1.x, p1.y, width, height, xMin, xMax, yMin, yMax)
                        val pt2 = mathToScreen(p2.x, p2.y, width, height, xMin, xMax, yMin, yMax)
                        val maxCoord = maxOf(width, height, 500f) * 3f
                        if (pt1.x.isFinite() && pt1.y.isFinite() && pt2.x.isFinite() && pt2.y.isFinite()) {
                            val clampedPt1 = Offset(
                                pt1.x.coerceIn(-maxCoord, width + maxCoord),
                                pt1.y.coerceIn(-maxCoord, height + maxCoord)
                            )
                            val clampedPt2 = Offset(
                                pt2.x.coerceIn(-maxCoord, width + maxCoord),
                                pt2.y.coerceIn(-maxCoord, height + maxCoord)
                            )
                            drawLine(
                                color = colorScheme.secondary.copy(alpha = 0.80f),
                                start = clampedPt1,
                                end = clampedPt2,
                                strokeWidth = 1.6.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )
                        }
                    }

                    p1?.let {
                        drawPointMarker(
                            point = it,
                            label = "P1",
                            markerColor = point1Color,
                            badgeTextColor = point1BadgeTextColor
                        )
                    }
                    p2?.let {
                        drawPointMarker(
                            point = it,
                            label = "P2",
                            markerColor = point2Color,
                            badgeTextColor = point2BadgeTextColor,
                            preferBadgeBelow = p1 != null && abs(p1.x - it.x) < xSpan * 0.12
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isComputingCurve,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(GlassDialogDefaults.UnifiedPillShape)
                            .background(GlassDialogDefaults.dialogShellBackgroundColor(glassProps).copy(alpha = 0.82f))
                            .border(
                                GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                GlassDialogDefaults.UnifiedPillShape
                            )
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                            .testTag("graph_computing_indicator")
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.6.dp,
                            color = graphColor
                        )
                    }
                }

                val hasCurveError = remember(cachedPoints, lastCurveSource, isComputingCurve) {
                    lastCurveSource != null &&
                        !isComputingCurve &&
                        cachedPoints.isEmpty()
                }

                if (hasCurveError) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 16.dp)
                            .clip(GlassDialogDefaults.UnifiedPillShape)
                            .background(GlassDialogDefaults.dialogShellBackgroundColor(glassProps).copy(alpha = 0.88f))
                            .border(
                                width = 1.dp,
                                color = colorScheme.error.copy(alpha = 0.45f),
                                shape = GlassDialogDefaults.UnifiedPillShape
                            )
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("graph_error_indicator")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.error_invalid_expression),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (point1 == null || point2 == null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(GlassDialogDefaults.UnifiedPillShape)
                            .background(GlassDialogDefaults.dialogShellBackgroundColor(glassProps).copy(alpha = 0.78f))
                            .border(
                                GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                GlassDialogDefaults.UnifiedPillShape
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TouchApp,
                                contentDescription = null,
                                tint = graphColor.copy(alpha = 0.85f),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(
                                    if (point1 == null) R.string.graph_hint_scan else R.string.graph_hint_second_point
                                ),
                                fontSize = 9.sp,
                                color = labelColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Graph Controls Footer (Range readout + Pan, Zoom, Reset Pill)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val xSpanDisplay = xMax - xMin
                val ySpanDisplay = yMax - yMin
                Text(
                    text = "X: ${formatRangeBound(xMin, xSpanDisplay, activeLocale)}..${formatRangeBound(xMax, xSpanDisplay, activeLocale)} | Y: ${formatRangeBound(yMin, ySpanDisplay, activeLocale)}..${formatRangeBound(yMax, ySpanDisplay, activeLocale)}",
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    color = labelColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                val controlTint = if (isGraphLocked) graphColor.copy(alpha = 0.30f) else graphColor
                GlassSurface(
                    shape = GlassDialogDefaults.UnifiedPillShape,
                    glassState = glassState,
                    customBgColor = GlassDialogDefaults.cardBackgroundColor(),
                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                    glowScale = 0.30f,
                    modifier = Modifier.testTag("graph_controls_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pan Left (◀)
                        val panLeftInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                if (currentIsGraphLocked) return@IconButton
                                if (!xMin.isFinite() || !xMax.isFinite() || !yMin.isFinite() || !yMax.isFinite() || xMin >= xMax || yMin >= yMax) {
                                    val fb = defaultBoundsForPreset(selectedPreset, angleMode, expression)
                                    xMin = fb.xMin
                                    xMax = fb.xMax
                                    yMin = fb.yMin
                                    yMax = fb.yMax
                                }
                                val shift = (xMax - xMin) * 0.25
                                if (shift.isFinite()) {
                                    val minDx = -1e7 - xMin
                                    val maxDx = 1e7 - xMax
                                    val clampedDx = if (minDx <= maxDx) (-shift).coerceIn(minDx, maxDx) else 0.0
                                    xMin += clampedDx
                                    xMax += clampedDx
                                }
                                triggerClickHaptic()
                            },
                            enabled = !isGraphLocked,
                            interactionSource = panLeftInteraction,
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScale(panLeftInteraction, enabled = !isGraphLocked)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.graph_pan_left),
                                tint = controlTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Pan Right (▶)
                        val panRightInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                if (currentIsGraphLocked) return@IconButton
                                if (!xMin.isFinite() || !xMax.isFinite() || !yMin.isFinite() || !yMax.isFinite() || xMin >= xMax || yMin >= yMax) {
                                    val fb = defaultBoundsForPreset(selectedPreset, angleMode, expression)
                                    xMin = fb.xMin
                                    xMax = fb.xMax
                                    yMin = fb.yMin
                                    yMax = fb.yMax
                                }
                                val shift = (xMax - xMin) * 0.25
                                if (shift.isFinite()) {
                                    val minDx = -1e7 - xMin
                                    val maxDx = 1e7 - xMax
                                    val clampedDx = if (minDx <= maxDx) shift.coerceIn(minDx, maxDx) else 0.0
                                    xMin += clampedDx
                                    xMax += clampedDx
                                }
                                triggerClickHaptic()
                            },
                            enabled = !isGraphLocked,
                            interactionSource = panRightInteraction,
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScale(panRightInteraction, enabled = !isGraphLocked)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = stringResource(R.string.graph_pan_right),
                                tint = controlTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Zoom In (+)
                        val zoomInInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                if (currentIsGraphLocked) return@IconButton
                                if (!xMin.isFinite() || !xMax.isFinite() || !yMin.isFinite() || !yMax.isFinite() || xMin >= xMax || yMin >= yMax) {
                                    val fb = defaultBoundsForPreset(selectedPreset, angleMode, expression)
                                    xMin = fb.xMin
                                    xMax = fb.xMax
                                    yMin = fb.yMin
                                    yMax = fb.yMax
                                }
                                val xRange = ((xMax - xMin) * 0.75).coerceIn(1e-4, 1e6)
                                val xCenter = ((xMin + xMax) / 2).coerceIn(-1e7, 1e7)
                                xMin = (xCenter - xRange / 2).coerceIn(-1e7, 1e7)
                                xMax = (xCenter + xRange / 2).coerceIn(-1e7, 1e7)
                                val yRange = ((yMax - yMin) * 0.75).coerceIn(1e-4, 1e6)
                                val yCenter = ((yMin + yMax) / 2).coerceIn(-1e7, 1e7)
                                yMin = (yCenter - yRange / 2).coerceIn(-1e7, 1e7)
                                yMax = (yCenter + yRange / 2).coerceIn(-1e7, 1e7)
                                triggerClickHaptic()
                            },
                            enabled = !isGraphLocked,
                            interactionSource = zoomInInteraction,
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScale(zoomInInteraction, enabled = !isGraphLocked)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.graph_zoom_in),
                                tint = controlTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Zoom Out (-)
                        val zoomOutInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = {
                                if (currentIsGraphLocked) return@IconButton
                                if (!xMin.isFinite() || !xMax.isFinite() || !yMin.isFinite() || !yMax.isFinite() || xMin >= xMax || yMin >= yMax) {
                                    val fb = defaultBoundsForPreset(selectedPreset, angleMode, expression)
                                    xMin = fb.xMin
                                    xMax = fb.xMax
                                    yMin = fb.yMin
                                    yMax = fb.yMax
                                }
                                val xRange = ((xMax - xMin) * 1.35).coerceIn(1e-4, 1e6)
                                val xCenter = ((xMin + xMax) / 2).coerceIn(-1e7, 1e7)
                                xMin = (xCenter - xRange / 2).coerceIn(-1e7, 1e7)
                                xMax = (xCenter + xRange / 2).coerceIn(-1e7, 1e7)
                                val yRange = ((yMax - yMin) * 1.35).coerceIn(1e-4, 1e6)
                                val yCenter = ((yMin + yMax) / 2).coerceIn(-1e7, 1e7)
                                yMin = (yCenter - yRange / 2).coerceIn(-1e7, 1e7)
                                yMax = (yCenter + yRange / 2).coerceIn(-1e7, 1e7)
                                triggerClickHaptic()
                            },
                            enabled = !isGraphLocked,
                            interactionSource = zoomOutInteraction,
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScale(zoomOutInteraction, enabled = !isGraphLocked)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = stringResource(R.string.graph_zoom_out),
                                tint = controlTint,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        // Reset View (↺)
                        val resetInteraction = remember { MutableInteractionSource() }
                        IconButton(
                            onClick = { resetView() },
                            enabled = !isGraphLocked,
                            interactionSource = resetInteraction,
                            modifier = Modifier
                                .clip(CircleShape)
                                .pressScale(resetInteraction, enabled = !isGraphLocked)
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = stringResource(R.string.graph_reset),
                                tint = if (isGraphLocked) colorScheme.primary.copy(alpha = 0.3f) else colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            if (point1 != null || point2 != null) {
                Spacer(modifier = Modifier.height(8.dp))

                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("graph_trace_hud"),
                    glassState = glassState,
                    shape = GlassDialogDefaults.UnifiedPillShape,
                    customBgColor = GlassDialogDefaults.searchBarBackgroundColor(isTiefschwarz),
                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                    glowScale = 0.35f
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedPreset.label} @ [${angleMode.name}]",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = graphColor
                            )

                            val clearPointsInteraction = remember { MutableInteractionSource() }
                            IconButton(
                                onClick = {
                                    tapEvalToken++
                                    tapEvalJob?.cancel()
                                    point1 = null
                                    point2 = null
                                    nextPointIndex = 1
                                    triggerClickHaptic()
                                },
                                interactionSource = clearPointsInteraction,
                                modifier = Modifier.testTag("btn_clear_graph_points")
                            ) {
                                GlassSurface(
                                    shape = GlassDialogDefaults.UnifiedPillShape,
                                    customBgColor = GlassDialogDefaults.subtlePillBackgroundColor(glassProps),
                                    borderStroke = GlassDialogDefaults.hairlineBorderStroke(glassProps),
                                    glassState = glassState,
                                    enableBorderGlow = false,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .pressScale(clearPointsInteraction)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.nav_close),
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }

                        point1?.let { p1 ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("graph_point_1_info")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(point1Color)
                                )
                                Text(
                                    text = String.format(activeLocale, "P1:  x = %.3f  |  y = %.4f", p1.x, p1.y),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorScheme.primary
                                )
                            }
                        }

                        val p2 = point2
                        if (p2 != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.testTag("graph_point_2_info")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(point2Color)
                                )
                                Text(
                                    text = String.format(activeLocale, "P2:  x = %.3f  |  y = %.4f", p2.x, p2.y),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = FontFamily.Monospace,
                                    color = colorScheme.primary
                                )
                            }

                            point1?.let { p1 ->
                                val dx = p2.x - p1.x
                                val dy = p2.y - p1.y
                                val distance = hypot(dx, dy)
                                val slope = if (abs(dx) > 1e-9) dy / dx else Double.NaN
                                val slopeText = if (slope.isFinite()) {
                                    String.format(activeLocale, "%.4f", slope)
                                } else {
                                    "∞"
                                }
                                val distanceText = String.format(activeLocale, "%.4f", distance)
                                Text(
                                    text = stringResource(R.string.graph_points_analysis, slopeText, distanceText),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    color = graphColor,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .testTag("graph_points_analysis")
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.graph_hint_second_point),
                                fontSize = 10.sp,
                                color = colorScheme.primary
                            )
                        }
                    }
                }
            }

            if (onApplyPointToCalculator != null) {
                Spacer(modifier = Modifier.height(10.dp))

                val activePoint = if (nextPointIndex == 1 && point2 != null) point2 else point1 ?: point2
                val hasActivePoint = activePoint != null

                GlassPrimaryActionPillButton(
                    text = stringResource(R.string.graph_btn_apply_to_calc),
                    icon = Icons.Default.Calculate,
                    onClick = {
                        activePoint?.let { pt ->
                            triggerClickHaptic()
                            onApplyPointToCalculator(pt.x, pt.y)
                        }
                    },
                    enabled = hasActivePoint,
                    glassState = glassState,
                    testTag = "btn_apply_graph_point"
                )
            }
        }
    }
}
