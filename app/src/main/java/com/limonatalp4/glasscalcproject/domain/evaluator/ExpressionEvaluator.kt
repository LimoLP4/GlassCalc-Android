package com.limonatalp4.glasscalcproject.domain.evaluator

import androidx.compose.runtime.Immutable
import com.limonatalp4.glasscalcproject.R
import com.limonatalp4.glasscalcproject.data.model.AngleMode
import com.limonatalp4.glasscalcproject.domain.concurrency.GlassCalcDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import org.mariuszgromada.math.mxparser.Argument
import org.mariuszgromada.math.mxparser.Expression
import org.mariuszgromada.math.mxparser.License
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.*

@Immutable
sealed class EvaluationResult {
    @Immutable
    data class Success(val value: Double, val formatted: String) : EvaluationResult()
    @Immutable
    data class Error(val messageResId: Int) : EvaluationResult()
}

private class EvalStepException(val messageResId: Int) : RuntimeException()

object MxParserLock

class ExpressionEvaluator {

    companion object {
        private const val MAX_RECURSION_DEPTH = 16
        const val MAX_EXPRESSION_LENGTH = 500
        private const val MAX_RESOLVED_EXPRESSION_LENGTH = 2000

        private val ALLOWED_IDENTIFIERS = setOf(
            "sin", "cos", "tan",
            "asin", "acos", "atan",
            "sinh", "cosh", "tanh",
            "asinh", "acosh", "atanh",
            "ln", "log10", "log2", "exp",
            "sqrt", "cbrt", "root", "abs",
            "floor", "ceil", "round",
            "pi", "e"
        )

        internal val FORBIDDEN_CALCULUS_VARIABLE_NAMES = setOf(
            "sum", "prod", "int", "der", "for", "iff", "if", "log",
            "ispr", "pr", "prime", "fib", "fact", "comb", "perm",
            "gcd", "lcm", "mod", "solve", "lim", "diff",
            "gamma", "lgamma", "beta", "lbeta", "zeta",
            "erf", "erfc", "erfinv", "erfcinv", "ber", "harm",
            "sgn", "sign", "signum", "min", "max", "avg", "var", "std", "med", "mode", "perc",
            "rad", "deg", "not", "and", "or", "xor", "nand", "nor",
            "imp", "eqv", "cimp", "nimp", "cnimp",
            "true", "false", "nan", "inf",
            "cuberoot", "sinc", "phi", "euler"
        )

        private val TOKEN_SCAN_REGEX = Regex(
            """(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|([a-zA-Z_][a-zA-Z0-9_]*)"""
        )

        internal val MOD_KEYWORD_REGEX = Regex("""(?<![a-zA-Z_])mod(?![a-zA-Z_])""")

        private val DIV_BY_ZERO_REGEX = Regex(
            """/\s*0+(?:\.0+)?(?:[eE][+-]?\d+)?(?![\d.]|\s*[!^]|[eE][+-]?\d)"""
        )
        private val DIV_BY_ZERO_POS_POWER_REGEX = Regex(
            """/\s*0+(\.0+)?([eE][+-]?\d+)?\s*\^\s*(?:\(\s*)?[+]?(?:0*[1-9]\d*(?:\.\d+)?|0+\.0*[1-9]\d*)(?:\s*\))?(?![\d.])"""
        )

        init {
            try {
                License.iConfirmNonCommercialUse("limonatalp4")
            } catch (_: Throwable) {}
        }

        private val DECIMAL_FORMAT = ThreadLocal.withInitial {
            DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale.GERMANY)).apply {
                isGroupingUsed = false
            }
        }
        private val SCIENTIFIC_FORMAT = ThreadLocal.withInitial {
            DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
        }

        /**
         * Resolves n-th roots in both infix and prefix forms:
         * - Prefix: ⁿ√(n; x) -> root(n, x)
         * - Infix:  nⁿ√(x) or nⁿ√x or (expr)ⁿ√(x) -> root(n, x)
         */
        internal fun normalizeNthRoots(expr: String): String {
            var current = expr
            var guard = 0
            while (guard++ < 32) {
                val idx = current.indexOf("ⁿ√")
                if (idx == -1) break

                val afterToken = idx + 2
                if (afterToken >= current.length) {
                    throw IllegalArgumentException("Missing right operand for n-th root")
                }

                // Check if there is an index operand directly before ⁿ√
                val beforeOperandStart = findLeftOperandStart(current, idx)
                if (beforeOperandStart < idx) {
                    val nExpr = current.substring(beforeOperandStart, idx)
                    val (xExpr, afterRight) = extractRightOperand(current, afterToken)
                    val replacement = "root($nExpr, $xExpr)"
                    current = current.substring(0, beforeOperandStart) + replacement + current.substring(afterRight)
                } else if (current[afterToken] == '(') {
                    val closeParen = findMatchingParen(current, afterToken)
                    if (closeParen == -1) throw IllegalArgumentException("Unclosed parenthesis in n-th root")
                    val inner = current.substring(afterToken + 1, closeParen)
                    val args = splitTopLevelArgsForArity(inner, VALID_NTH_ROOT_ARITIES)
                    if (args.size != 2 || args[0].isBlank() || args[1].isBlank()) {
                        throw IllegalArgumentException("Invalid arguments for n-th root")
                    }
                    val replacement = "root(${args[0]}, ${args[1]})"
                    current = current.substring(0, idx) + replacement + current.substring(closeParen + 1)
                } else {
                    throw IllegalArgumentException("Missing index operand for n-th root")
                }
            }
            return current
        }

        private fun findLeftOperandStart(expr: String, opStart: Int): Int {
            var pos = opStart - 1
            while (pos >= 0 && expr[pos] == ' ') pos--
            if (pos < 0) return opStart

            if (expr[pos] == '|') {
                var openPos = pos - 1
                while (openPos >= 0 && expr[openPos] != '|') openPos--
                if (openPos < 0) return opStart
                return openPos
            }

            if (expr[pos] == ')') {
                var depth = 1
                pos--
                while (pos >= 0 && depth > 0) {
                    when (expr[pos]) {
                        ')' -> depth++
                        '(' -> depth--
                    }
                    if (depth > 0) pos--
                }
                if (depth != 0) return opStart
                val openParenPos = pos
                var identStart = openParenPos
                while (identStart > 0 && (expr[identStart - 1].isLetterOrDigit() || expr[identStart - 1] == '_') && expr[identStart - 1] != 'ⁿ') {
                    identStart--
                }
                while (identStart < openParenPos && expr[identStart].isDigit()) {
                    identStart++
                }
                if (identStart < openParenPos) {
                    return identStart
                }
                if (openParenPos > 0 && expr[openParenPos - 1] == '√') {
                    return if (openParenPos > 1 && expr[openParenPos - 2] == '³') {
                        openParenPos - 2
                    } else if (openParenPos > 1 && expr[openParenPos - 2] == 'ⁿ') {
                        openParenPos
                    } else {
                        openParenPos - 1
                    }
                }
                return openParenPos
            }

            if (expr[pos].isDigit() || expr[pos] == ',' || expr[pos] == '.') {
                while (pos > 0 && (expr[pos - 1].isDigit() || expr[pos - 1] == ',' || expr[pos - 1] == '.')) {
                    pos--
                }
                val expSignIdx = if (pos >= 2 && (expr[pos - 1] == '+' || expr[pos - 1] == '-' || expr[pos - 1] == '−')) {
                    pos - 1
                } else {
                    null
                }
                val eIdx = (expSignIdx ?: pos) - 1
                if (eIdx >= 1 && (expr[eIdx] == 'e' || expr[eIdx] == 'E') &&
                    (expr[eIdx - 1].isDigit() || expr[eIdx - 1] == '.' || expr[eIdx - 1] == ',')
                ) {
                    pos = eIdx - 1
                    while (pos > 0 && (expr[pos - 1].isDigit() || expr[pos - 1] == ',' || expr[pos - 1] == '.')) {
                        pos--
                    }
                }
                return pos
            }

            if (expr[pos] == 'π') {
                return pos
            }

            if (expr[pos] == 'e' && (pos == 0 || !expr[pos - 1].isLetterOrDigit())) {
                return pos
            }

            if (expr[pos].isLetter() && expr[pos] != 'ⁿ') {
                while (pos > 0 && expr[pos - 1].isLetterOrDigit() && expr[pos - 1] != 'ⁿ') {
                    pos--
                }
                return pos
            }

            return opStart
        }

        private fun extractRightOperand(expr: String, start: Int): Pair<String, Int> {
            var pos = start
            while (pos < expr.length && expr[pos] == ' ') pos++
            if (pos >= expr.length) throw IllegalArgumentException("Missing right operand for n-th root")

            if (expr[pos] == '(') {
                val close = findMatchingParen(expr, pos)
                if (close == -1) throw IllegalArgumentException("Unclosed parenthesis in n-th root")
                return expr.substring(pos + 1, close) to (close + 1)
            }

            if (expr[pos] == '|') {
                var close = pos + 1
                while (close < expr.length && expr[close] != '|') close++
                if (close >= expr.length) throw IllegalArgumentException("Unclosed absolute value bar in n-th root")
                return expr.substring(pos, close + 1) to (close + 1)
            }

            if (expr[pos] == '√' || (expr[pos] == '³' && expr.getOrNull(pos + 1) == '√')) {
                val rootLen = if (expr[pos] == '³') 2 else 1
                val (_, innerEnd) = extractRightOperand(expr, pos + rootLen)
                return expr.substring(pos, innerEnd) to innerEnd
            }

            if (expr[pos] == '-' || expr[pos] == '−') {
                var afterSign = pos + 1
                while (afterSign < expr.length && expr[afterSign] == ' ') afterSign++
                if (afterSign < expr.length && (
                        expr[afterSign] == '(' ||
                            expr[afterSign] == '|' ||
                            expr[afterSign] == '√' ||
                            (expr[afterSign] == '³' && expr.getOrNull(afterSign + 1) == '√')
                        )
                ) {
                    val (inner, nextEnd) = extractRightOperand(expr, afterSign)
                    return "-($inner)" to nextEnd
                }
            }

            var end = pos
            if (expr[end] == '-' || expr[end] == '−') end++
            val bodyStart = end
            while (end < expr.length) {
                val ch = expr[end]
                if ((ch.isLetterOrDigit() && ch != 'ⁿ') || ch == ',' || ch == '.' || ch == 'π') {
                    if ((ch == 'e' || ch == 'E') &&
                        end > bodyStart &&
                        (expr[end - 1].isDigit() || expr[end - 1] == '.' || expr[end - 1] == ',')
                    ) {
                        val afterE = expr.getOrNull(end + 1)
                        if ((afterE == '+' || afterE == '-' || afterE == '−') &&
                            expr.getOrNull(end + 2)?.isDigit() == true
                        ) {
                            end += 2
                            continue
                        }
                    }
                    end++
                } else {
                    break
                }
            }
            if (end == bodyStart) throw IllegalArgumentException("Missing right operand for n-th root")
            if (end < expr.length && expr[end] == '(') {
                val close = findMatchingParen(expr, end)
                if (close == -1) throw IllegalArgumentException("Unclosed parenthesis in n-th root")
                return expr.substring(pos, close + 1) to (close + 1)
            }
            return expr.substring(pos, end) to end
        }

        internal fun findMatchingParen(expr: String, openParenIndex: Int): Int {
            var depth = 1
            var i = openParenIndex + 1
            while (i < expr.length) {
                when (expr[i]) {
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

        internal fun isCalculusCallBoundary(expr: String, index: Int): Boolean {
            if (index <= 0) return true
            val prev = expr[index - 1]
            if (prev == '_' || prev.isLetter()) return false
            if (!prev.isDigit()) return true
            var k = index - 1
            while (k > 0 && (expr[k - 1].isLetterOrDigit() || expr[k - 1] == '_')) {
                k--
            }
            return expr[k].isDigit()
        }

        private val VALID_NTH_ROOT_ARITIES = setOf(2)
        private val VALID_INTEGRAL_ARITIES = setOf(1, 3, 4)
        private val VALID_DERIVATIVE_ARITIES = setOf(2, 3)
        private val ROOT_OPERAND_SUFFIX_PATTERN =
            """\s*([+-]?(?:(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|pi|e))\b"""
        private val CBRT_OPERAND_REGEX = Regex("³√$ROOT_OPERAND_SUFFIX_PATTERN")
        private val SQRT_OPERAND_REGEX = Regex("√$ROOT_OPERAND_SUFFIX_PATTERN")

        internal fun wrapSignedParenthesizedRoots(expr: String): String {
            if (!expr.contains("√")) return expr
            val sb = StringBuilder(expr.length + 12)
            var i = 0
            while (i < expr.length) {
                val isCbrt = expr.startsWith("³√", i)
                val isSqrt = !isCbrt && expr[i] == '√'
                if (isCbrt || isSqrt) {
                    val tokenLen = if (isCbrt) 2 else 1
                    var pos = i + tokenLen
                    while (pos < expr.length && expr[pos].isWhitespace()) pos++
                    if (pos < expr.length && (expr[pos] == '+' || expr[pos] == '-')) {
                        val sign = expr[pos]
                        var afterSign = pos + 1
                        while (afterSign < expr.length && expr[afterSign].isWhitespace()) afterSign++
                        if (afterSign < expr.length && expr[afterSign] == '(') {
                            val closeParen = findMatchingParen(expr, afterSign)
                            if (closeParen != -1) {
                                val fn = if (isCbrt) "cbrt" else "sqrt"
                                val inner = wrapSignedParenthesizedRoots(
                                    expr.substring(afterSign + 1, closeParen)
                                )
                                sb.append(fn).append('(').append(sign).append('(').append(inner).append("))")
                                i = closeParen + 1
                                continue
                            }
                        }
                    }
                }
                sb.append(expr[i])
                i++
            }
            return sb.toString()
        }

        internal fun wrapRootAbsCalls(expr: String): String {
            if (!expr.contains("abs(")) return expr
            val sb = StringBuilder(expr.length + 8)
            var i = 0
            while (i < expr.length) {
                val fn = when {
                    expr.startsWith("cbrt", i) -> "cbrt"
                    expr.startsWith("sqrt", i) -> "sqrt"
                    else -> null
                }
                val isBoundary = fn != null && (i == 0 || (!expr[i - 1].isLetterOrDigit() && expr[i - 1] != '_'))
                if (fn != null && isBoundary) {
                    var pos = i + fn.length
                    while (pos < expr.length && expr[pos].isWhitespace()) pos++
                    if (expr.startsWith("abs(", pos)) {
                        val openParen = pos + 3
                        val closeParen = findMatchingParen(expr, openParen)
                        if (closeParen != -1) {
                            val inner = wrapRootAbsCalls(expr.substring(openParen + 1, closeParen))
                            sb.append(fn).append("(abs(").append(inner).append("))")
                            i = closeParen + 1
                            continue
                        }
                    }
                }
                sb.append(expr[i])
                i++
            }
            return sb.toString()
        }

        internal fun splitTopLevelArgsForArity(inner: String, validArities: Set<Int>): List<String> {
            val primary = splitTopLevelArgs(inner, treatDigitCommaAsDecimal = true)
            if (primary.size in validArities || containsTopLevelChar(inner, ';')) {
                return primary
            }
            val commaSplit = splitTopLevelArgs(inner, treatDigitCommaAsDecimal = false)
            return if (commaSplit.size in validArities) commaSplit else primary
        }

        internal fun splitTopLevelArgs(
            inner: String,
            treatDigitCommaAsDecimal: Boolean = true
        ): List<String> {
            val hasTopLevelSemicolon = containsTopLevelChar(inner, ';')
            val result = mutableListOf<String>()
            val current = StringBuilder()
            var depth = 0

            for (idx in inner.indices) {
                val ch = inner[idx]
                when (ch) {
                    '(' -> {
                        depth++
                        current.append(ch)
                    }
                    ')' -> {
                        if (depth > 0) depth--
                        current.append(ch)
                    }
                    ';' -> {
                        if (depth == 0) {
                            result.add(current.toString().trim())
                            current.clear()
                        } else {
                            current.append(ch)
                        }
                    }
                    ',' -> {
                        val keepAsDecimal = hasTopLevelSemicolon ||
                            (treatDigitCommaAsDecimal && isDecimalComma(inner, idx))
                        if (depth == 0 && !keepAsDecimal) {
                            result.add(current.toString().trim())
                            current.clear()
                        } else {
                            current.append(ch)
                        }
                    }
                    else -> current.append(ch)
                }
            }
            result.add(current.toString().trim())
            return result
        }

        private fun containsTopLevelChar(text: String, target: Char): Boolean {
            var depth = 0
            for (ch in text) {
                when (ch) {
                    '(' -> depth++
                    ')' -> if (depth > 0) depth--
                    target -> if (depth == 0) return true
                }
            }
            return false
        }

        private fun isDecimalComma(text: String, commaIndex: Int): Boolean {
            val prev = text.getOrNull(commaIndex - 1) ?: return false
            val next = text.getOrNull(commaIndex + 1) ?: return false
            if (!prev.isDigit() || !next.isDigit()) return false

            var left = commaIndex - 1
            while (left >= 0 && (text[left].isDigit() || text[left] == ',' || text[left] == '.')) {
                if ((text[left] == ',' || text[left] == '.') && left != commaIndex) return false
                left--
            }
            var right = commaIndex + 1
            while (right < text.length && (text[right].isDigit() || text[right] == ',' || text[right] == '.')) {
                if ((text[right] == ',' || text[right] == '.') && right != commaIndex) return false
                right++
            }
            return true
        }

        private fun isLeadingDecimalCommaPrefix(text: String, commaIndex: Int): Boolean {
            var pos = commaIndex - 1
            while (pos >= 0 && text[pos].isWhitespace()) pos--
            return pos < 0 || text[pos] in "+-−*/(^#;,"
        }

        internal fun replaceDecimalCommas(text: String): String {
            if (!text.contains(',')) return text
            val sb = StringBuilder(text.length)
            for (i in text.indices) {
                val ch = text[i]
                if (ch == ',') {
                    val next = text.getOrNull(i + 1)
                    if (next == ' ' || next == null) {
                        sb.append(',')
                    } else if (isDecimalComma(text, i)) {
                        sb.append('.')
                    } else if (next.isDigit() && isLeadingDecimalCommaPrefix(text, i)) {
                        sb.append('.')
                    } else {
                        sb.append(ch)
                    }
                } else {
                    sb.append(ch)
                }
            }
            return sb.toString()
        }
    }

    suspend fun evaluateCancellable(
        expression: String,
        angleMode: AngleMode = AngleMode.DEG
    ): EvaluationResult = GlassCalcDispatchers.withInteractiveMathPriority {
        val ctx = currentCoroutineContext()
        evaluate(expression = expression, angleMode = angleMode, depth = 0) {
            ctx.ensureActive()
        }
    }

    fun evaluate(
        expression: String,
        angleMode: AngleMode = AngleMode.DEG,
        depth: Int = 0,
        checkActive: () -> Unit = {}
    ): EvaluationResult = evaluateInternal(
        expression = expression,
        angleMode = angleMode,
        depth = depth,
        checkActive = checkActive,
        maxLength = MAX_EXPRESSION_LENGTH
    )

    private fun evaluateInternal(
        expression: String,
        angleMode: AngleMode,
        depth: Int,
        checkActive: () -> Unit,
        maxLength: Int
    ): EvaluationResult {
        checkActive()
        if (depth > MAX_RECURSION_DEPTH) {
            return EvaluationResult.Error(R.string.error_syntax)
        }
        if (expression.length > maxLength) {
            return EvaluationResult.Error(R.string.error_invalid_expression)
        }
        if (expression.isBlank()) {
            return EvaluationResult.Success(0.0, "0")
        }

        try {
            // Preprocess integrals (bounded Simpson's rule), derivatives, and n-th roots
            val resolvedIntegrals = resolveIntegrals(expression, angleMode, depth, checkActive)
            val resolvedDerivatives = resolveDerivatives(resolvedIntegrals, angleMode, depth, checkActive)
            val withBars = SafeMathEvaluator.replaceAbsoluteValueBars(resolvedDerivatives)
            val resolvedNthRoots = resolveNthRoots(withBars)

            // Quick check for division by zero pattern after sanitizing
            val sanitized = sanitizeExpression(
                expr = resolvedNthRoots,
                allowedVariables = emptySet(),
                maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
            )

            // Check if dividing by literal 0 (e.g. /0, /0.0, or /0^2, without blocking /0.5, /0!, or /0^0)
            if (DIV_BY_ZERO_REGEX.containsMatchIn(sanitized) ||
                DIV_BY_ZERO_POS_POWER_REGEX.containsMatchIn(sanitized)
            ) {
                return EvaluationResult.Error(R.string.error_division_by_zero)
            }

            checkActive()
            val (result, errorMsg) = synchronized(MxParserLock) {
                SafeMathEvaluator.applyAngleMode(angleMode)
                val e = Expression(sanitized)
                SafeMathEvaluator.safeCalculateFinite(e)
            }

            if (result == null) {
                val err = errorMsg
                val userResId = when {
                    err == "Timeout" -> R.string.error_calculation
                    err == "ArithmeticException" -> R.string.error_calculation
                    err == "StackOverflowError" -> R.string.error_syntax
                    !err.isNullOrBlank() && !err.contains("no errors", ignoreCase = true) -> R.string.error_syntax
                    else -> R.string.error_not_defined
                }
                return EvaluationResult.Error(userResId)
            }

            val formatted = formatResult(result)
            return EvaluationResult.Success(result, formatted)
        } catch (ce: CancellationException) {
            throw ce
        } catch (ex: EvalStepException) {
            return EvaluationResult.Error(ex.messageResId)
        } catch (_: ArithmeticException) {
            return EvaluationResult.Error(R.string.error_calculation)
        } catch (_: IllegalArgumentException) {
            return EvaluationResult.Error(R.string.error_syntax)
        } catch (_: StackOverflowError) {
            return EvaluationResult.Error(R.string.error_syntax)
        } catch (_: OutOfMemoryError) {
            return EvaluationResult.Error(R.string.error_calculation)
        } catch (_: Throwable) {
            return EvaluationResult.Error(R.string.error_invalid_expression)
        }
    }

    /**
     * Evaluates definite integrals using Composite Simpson's Rule:
     * - ∫(f(x); a; b) or int(f(x); a; b) -> variable defaults to x
     * - ∫(f(t); t; a; b) or int(f(t); t; a; b) -> custom variable
     * - ∫(f(x)) or int(f(x)) -> definite integral over [0, 1]
     */
    private fun resolveIntegrals(
        expr: String,
        angleMode: AngleMode,
        depth: Int,
        checkActive: () -> Unit
    ): String {
        checkActive()
        if (depth > MAX_RECURSION_DEPTH) throw EvalStepException(R.string.error_syntax)
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            checkActive()
            val derivTokenLen = when {
                expr.startsWith("d/dx(", i) -> 5
                expr.startsWith("der(", i) && isCalculusCallBoundary(expr, i) -> 4
                else -> 0
            }
            if (derivTokenLen > 0) {
                val openParen = i + derivTokenLen - 1
                val closeParen = findMatchingParen(expr, openParen)
                if (closeParen == -1) {
                    throw EvalStepException(R.string.error_syntax)
                }
                sb.append(expr, i, closeParen + 1)
                i = closeParen + 1
                continue
            }

            val tokenLen = when {
                expr.startsWith("∫(", i) -> 2
                expr.startsWith("int(", i) && isCalculusCallBoundary(expr, i) -> 4
                else -> 0
            }

            if (tokenLen > 0) {
                val openParen = i + tokenLen - 1
                val closeParen = findMatchingParen(expr, openParen)
                if (closeParen == -1) {
                    throw EvalStepException(R.string.error_syntax)
                }

                val inner = expr.substring(openParen + 1, closeParen)
                val args = splitTopLevelArgsForArity(inner, VALID_INTEGRAL_ARITIES)
                val (integrandRaw, varName, lowerRaw, upperRaw) = when (args.size) {
                    4 -> Quad(args[0], args[1].trim(), args[2], args[3])
                    3 -> Quad(args[0], "x", args[1], args[2])
                    1 -> {
                        if (args[0].isBlank()) throw EvalStepException(R.string.error_syntax)
                        Quad(args[0], "x", "0", "1")
                    }
                    else -> throw EvalStepException(R.string.error_syntax)
                }

                val lowerVar = varName.lowercase(Locale.ROOT)
                if (integrandRaw.isBlank() ||
                    varName.length > 8 ||
                    varName in ALLOWED_IDENTIFIERS ||
                    lowerVar in ALLOWED_IDENTIFIERS ||
                    lowerVar in FORBIDDEN_CALCULUS_VARIABLE_NAMES ||
                    !Regex("""^[a-zA-Z_][a-zA-Z0-9_]*$""").matches(varName)
                ) {
                    throw EvalStepException(R.string.error_syntax)
                }

                val lowerVal = when (val lowerEval = evaluate(lowerRaw, angleMode, depth + 1, checkActive)) {
                    is EvaluationResult.Success -> lowerEval.value
                    is EvaluationResult.Error -> throw EvalStepException(lowerEval.messageResId)
                }
                val upperVal = when (val upperEval = evaluate(upperRaw, angleMode, depth + 1, checkActive)) {
                    is EvaluationResult.Success -> upperEval.value
                    is EvaluationResult.Error -> throw EvalStepException(upperEval.messageResId)
                }

                val needsNestedEvaluation = containsNestedDerivative(integrandRaw) ||
                    (containsNestedIntegral(integrandRaw) &&
                        substituteFreeVariable(integrandRaw, varName, "0") != integrandRaw)

                val integralValue = if (needsNestedEvaluation) {
                    simpsonIntegrateNested(
                        integrandRaw = integrandRaw,
                        varName = varName,
                        a = lowerVal,
                        b = upperVal,
                        angleMode = angleMode,
                        depth = depth + 1,
                        checkActive = checkActive
                    )
                } else {
                    val resolvedInnerIntegrals = resolveIntegrals(integrandRaw, angleMode, depth + 1, checkActive)
                    val resolvedInnerDerivatives = resolveDerivatives(resolvedInnerIntegrals, angleMode, depth + 1, checkActive)
                    val resolvedInnerWithBars = SafeMathEvaluator.replaceAbsoluteValueBars(
                        resolvedInnerDerivatives.replace(MOD_KEYWORD_REGEX, "#")
                    )
                    val resolvedInnerRoots = resolveNthRoots(resolvedInnerWithBars)

                    simpsonIntegrate(
                        integrandSanitized = sanitizeExpression(
                            expr = resolvedInnerRoots,
                            allowedVariables = setOf(varName),
                            maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
                        ),
                        varName = varName,
                        a = lowerVal,
                        b = upperVal,
                        angleMode = angleMode,
                        maxSteps = if (depth == 0) SafeMathEvaluator.MAX_INTEGRAL_STEPS else 200,
                        checkActive = checkActive
                    )
                }

                sb.append('(').append(integralValue).append(')')
                i = closeParen + 1
            } else {
                sb.append(expr[i])
                i++
            }
        }
        return sb.toString()
    }

    private fun simpsonIntegrate(
        integrandSanitized: String,
        varName: String,
        a: Double,
        b: Double,
        angleMode: AngleMode,
        maxSteps: Int = SafeMathEvaluator.MAX_INTEGRAL_STEPS,
        checkActive: () -> Unit
    ): Double {
        return SafeMathEvaluator.integrateBounded(
            integrandSanitized = integrandSanitized,
            varName = varName,
            a = a,
            b = b,
            angleMode = angleMode,
            maxSteps = maxSteps,
            maxAbs = SafeMathEvaluator.MAX_SAFE_VALUE,
            checkActive = checkActive
        ) ?: throw EvalStepException(R.string.error_not_defined)
    }

    private fun simpsonIntegrateNested(
        integrandRaw: String,
        varName: String,
        a: Double,
        b: Double,
        angleMode: AngleMode,
        depth: Int,
        checkActive: () -> Unit
    ): Double {
        if (!SafeMathEvaluator.isSafeValue(a) || !SafeMathEvaluator.isSafeValue(b)) {
            throw EvalStepException(R.string.error_not_defined)
        }
        if (a == b) return 0.0
        if (depth > MAX_RECURSION_DEPTH) throw EvalStepException(R.string.error_syntax)

        val steps = if (depth <= 1) 32 else 16
        val h = (b - a) / steps.toDouble()
        val deadlineNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(SafeMathEvaluator.CALCULATION_TIMEOUT_MS)
        var sum = 0.0
        var prevX = a
        var prevY = 0.0

        val evalPoint: (Double) -> Double = { x ->
            checkActive()
            if (System.nanoTime() > deadlineNs) {
                throw EvalStepException(R.string.error_calculation)
            }
            val substituted = substituteFreeVariable(integrandRaw, varName, "($x)")
            val y = when (val evalRes = evaluateInternal(
                expression = substituted,
                angleMode = angleMode,
                depth = depth,
                checkActive = checkActive,
                maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
            )) {
                is EvaluationResult.Success -> evalRes.value
                is EvaluationResult.Error -> throw EvalStepException(evalRes.messageResId)
            }
            if (!SafeMathEvaluator.isSafeValue(y)) {
                throw EvalStepException(R.string.error_not_defined)
            }
            y
        }

        for (k in 0..steps) {
            val xVal = if (k == steps) b else a + k * h
            val y = evalPoint(xVal)
            if (k > 0 && hasNestedPoleBetweenSamples(prevX, prevY, xVal, y, deadlineNs, evalPoint)) {
                throw EvalStepException(R.string.error_not_defined)
            }
            val weight = when {
                k == 0 || k == steps -> 1.0
                k % 2 == 1 -> 4.0
                else -> 2.0
            }
            sum += weight * y
            if (!sum.isFinite()) {
                throw EvalStepException(R.string.error_not_defined)
            }
            prevX = xVal
            prevY = y
        }

        val result = (h / 3.0) * sum
        if (!SafeMathEvaluator.isSafeValue(result)) {
            throw EvalStepException(R.string.error_not_defined)
        }
        return if (abs(result) < 1e-12) 0.0 else result
    }

    private fun hasNestedPoleBetweenSamples(
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        deadlineNs: Long,
        evalPoint: (Double) -> Double
    ): Boolean {
        if (!y1.isFinite() || !y2.isFinite()) return true
        val oppositeSigns = (y1 > 0.0 && y2 < 0.0) || (y1 < 0.0 && y2 > 0.0)
        val jump = abs(y2 - y1)
        val minMag = min(abs(y1), abs(y2))

        if (oppositeSigns && minMag > 20.0 && jump > 100.0) {
            var leftX = x1
            var leftY = y1
            var rightX = x2
            var rightY = y2
            repeat(4) {
                if (System.nanoTime() > deadlineNs) {
                    throw EvalStepException(R.string.error_calculation)
                }
                val midX = 0.5 * (leftX + rightX)
                val midY = evalPoint(midX)
                val peak = max(abs(leftY), abs(rightY))
                if (abs(midY) > peak * 1.5) return true
                if ((leftY > 0.0 && midY < 0.0) || (leftY < 0.0 && midY > 0.0)) {
                    rightX = midX
                    rightY = midY
                } else {
                    leftX = midX
                    leftY = midY
                }
            }
        }

        val maxMag = max(abs(y1), abs(y2))
        if (maxMag > 1e6 && jump > 1e5) {
            if (System.nanoTime() > deadlineNs) {
                throw EvalStepException(R.string.error_calculation)
            }
            val midX = 0.5 * (x1 + x2)
            val midY = evalPoint(midX)
            if (abs(midY) > maxMag * 2.0) return true
        }
        return false
    }

    /**
     * Supports central-difference numerical derivative for:
     * - der(f(x); x0) / d/dx(f(x); x0)
     * - der(f(t); t; x0) / d/dx(f(t); t; x0)
     */
    private fun resolveDerivatives(
        expr: String,
        angleMode: AngleMode,
        depth: Int,
        checkActive: () -> Unit
    ): String {
        checkActive()
        if (depth > MAX_RECURSION_DEPTH) throw EvalStepException(R.string.error_syntax)
        val sb = StringBuilder()
        var i = 0
        while (i < expr.length) {
            checkActive()
            val tokenLen = when {
                expr.startsWith("d/dx(", i) -> 5
                expr.startsWith("der(", i) && isCalculusCallBoundary(expr, i) -> 4
                else -> 0
            }

            if (tokenLen > 0) {
                val openParen = i + tokenLen - 1
                val closeParen = findMatchingParen(expr, openParen)
                if (closeParen == -1) {
                    throw EvalStepException(R.string.error_syntax)
                }

                val inner = expr.substring(openParen + 1, closeParen)
                val args = splitTopLevelArgsForArity(inner, VALID_DERIVATIVE_ARITIES)
                val (fnRaw, varName, pointRaw) = when (args.size) {
                    3 -> Triple(args[0], args[1].trim(), args[2])
                    2 -> Triple(args[0], "x", args[1])
                    else -> throw EvalStepException(R.string.error_syntax)
                }

                val lowerVar = varName.lowercase(Locale.ROOT)
                if (fnRaw.isBlank() ||
                    varName.length > 8 ||
                    varName in ALLOWED_IDENTIFIERS ||
                    lowerVar in ALLOWED_IDENTIFIERS ||
                    lowerVar in FORBIDDEN_CALCULUS_VARIABLE_NAMES ||
                    !Regex("""^[a-zA-Z_][a-zA-Z0-9_]*$""").matches(varName)
                ) {
                    throw EvalStepException(R.string.error_syntax)
                }

                val x0 = when (
                    val ptEval = evaluateInternal(
                        expression = pointRaw,
                        angleMode = angleMode,
                        depth = depth + 1,
                        checkActive = checkActive,
                        maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
                    )
                ) {
                    is EvaluationResult.Success -> ptEval.value
                    is EvaluationResult.Error -> throw EvalStepException(ptEval.messageResId)
                }
                if (!SafeMathEvaluator.isSafeValue(x0)) {
                    throw EvalStepException(R.string.error_not_defined)
                }

                val h = maxOf(1e-6, abs(x0) * 1e-6)
                val xPlus = x0 + h
                val xMinus = x0 - h
                val effectiveTwoH = xPlus - xMinus
                if (!h.isFinite() || !xPlus.isFinite() || !xMinus.isFinite() || effectiveTwoH == 0.0) {
                    throw EvalStepException(R.string.error_not_defined)
                }
                val (fPlus, fMinus) = if (containsNestedCalculus(fnRaw)) {
                    val plusExpr = substituteFreeVariable(fnRaw, varName, "($xPlus)")
                    val minusExpr = substituteFreeVariable(fnRaw, varName, "($xMinus)")
                    val plusVal = when (
                        val plusEval = evaluateInternal(
                            expression = plusExpr,
                            angleMode = angleMode,
                            depth = depth + 1,
                            checkActive = checkActive,
                            maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
                        )
                    ) {
                        is EvaluationResult.Success -> plusEval.value
                        is EvaluationResult.Error -> throw EvalStepException(plusEval.messageResId)
                    }
                    val minusVal = when (
                        val minusEval = evaluateInternal(
                            expression = minusExpr,
                            angleMode = angleMode,
                            depth = depth + 1,
                            checkActive = checkActive,
                            maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
                        )
                    ) {
                        is EvaluationResult.Success -> minusEval.value
                        is EvaluationResult.Error -> throw EvalStepException(minusEval.messageResId)
                    }
                    plusVal to minusVal
                } else {
                    val fnWithBars = SafeMathEvaluator.replaceAbsoluteValueBars(
                        fnRaw.replace(MOD_KEYWORD_REGEX, "#")
                    )
                    val sanitizedFn = sanitizeExpression(
                        expr = resolveNthRoots(fnWithBars),
                        allowedVariables = setOf(varName),
                        maxLength = MAX_RESOLVED_EXPRESSION_LENGTH
                    )
                    synchronized(MxParserLock) {
                        SafeMathEvaluator.applyAngleMode(angleMode)

                        val arg = Argument("$varName = 0")
                        val expression = Expression(sanitizedFn, arg)

                        arg.argumentValue = xPlus
                        val plusVal = SafeMathEvaluator.safeCalculate(expression)
                        arg.argumentValue = xMinus
                        val minusVal = SafeMathEvaluator.safeCalculate(expression)
                        plusVal to minusVal
                    }
                }

                if (fPlus == null || fMinus == null) {
                    throw EvalStepException(R.string.error_not_defined)
                }

                val deriv = (fPlus - fMinus) / effectiveTwoH
                if (!SafeMathEvaluator.isSafeValue(deriv)) {
                    throw EvalStepException(R.string.error_not_defined)
                }
                val cleanedDeriv = if (abs(deriv) < 1e-11) 0.0 else deriv
                sb.append('(').append(cleanedDeriv).append(')')
                i = closeParen + 1
            } else {
                sb.append(expr[i])
                i++
            }
        }
        return sb.toString()
    }

    private fun containsNestedDerivative(expr: String): Boolean {
        var i = 0
        while (i < expr.length) {
            if (expr.startsWith("d/dx(", i) ||
                (expr.startsWith("der(", i) && isCalculusCallBoundary(expr, i))
            ) {
                return true
            }
            i++
        }
        return false
    }

    private fun containsNestedIntegral(expr: String): Boolean {
        var i = 0
        while (i < expr.length) {
            if (expr.startsWith("∫(", i) ||
                (expr.startsWith("int(", i) && isCalculusCallBoundary(expr, i))
            ) {
                return true
            }
            i++
        }
        return false
    }

    private fun containsNestedCalculus(expr: String): Boolean =
        containsNestedIntegral(expr) || containsNestedDerivative(expr)

    private fun substituteFreeVariable(
        expr: String,
        varName: String,
        replacement: String
    ): String {
        val sb = StringBuilder(expr.length + 16)
        var i = 0
        while (i < expr.length) {
            val integralPrefix = when {
                expr.startsWith("∫(", i) -> "∫("
                expr.startsWith("int(", i) && isCalculusCallBoundary(expr, i) -> "int("
                else -> null
            }
            if (integralPrefix != null) {
                val openParen = i + integralPrefix.length - 1
                val closeParen = findMatchingParen(expr, openParen)
                if (closeParen == -1) throw EvalStepException(R.string.error_syntax)
                val args = splitTopLevelArgsForArity(expr.substring(openParen + 1, closeParen), VALID_INTEGRAL_ARITIES)
                val rewrittenArgs = when (args.size) {
                    4 -> {
                        val boundVar = args[1].trim()
                        val integrand = if (boundVar == varName) args[0] else substituteFreeVariable(args[0], varName, replacement)
                        listOf(
                            integrand,
                            args[1],
                            substituteFreeVariable(args[2], varName, replacement),
                            substituteFreeVariable(args[3], varName, replacement)
                        )
                    }
                    3 -> {
                        val integrand = if (varName == "x") args[0] else substituteFreeVariable(args[0], varName, replacement)
                        listOf(
                            integrand,
                            substituteFreeVariable(args[1], varName, replacement),
                            substituteFreeVariable(args[2], varName, replacement)
                        )
                    }
                    1 -> {
                        val integrand = if (varName == "x") args[0] else substituteFreeVariable(args[0], varName, replacement)
                        listOf(integrand)
                    }
                    else -> throw EvalStepException(R.string.error_syntax)
                }
                sb.append(integralPrefix).append(rewrittenArgs.joinToString(";")).append(')')
                i = closeParen + 1
                continue
            }

            val derivPrefix = when {
                expr.startsWith("d/dx(", i) -> "d/dx("
                expr.startsWith("der(", i) && isCalculusCallBoundary(expr, i) -> "der("
                else -> null
            }
            if (derivPrefix != null) {
                val openParen = i + derivPrefix.length - 1
                val closeParen = findMatchingParen(expr, openParen)
                if (closeParen == -1) throw EvalStepException(R.string.error_syntax)
                val args = splitTopLevelArgsForArity(expr.substring(openParen + 1, closeParen), VALID_DERIVATIVE_ARITIES)
                val rewrittenArgs = when (args.size) {
                    3 -> {
                        val boundVar = args[1].trim()
                        val body = if (boundVar == varName) args[0] else substituteFreeVariable(args[0], varName, replacement)
                        listOf(
                            body,
                            args[1],
                            substituteFreeVariable(args[2], varName, replacement)
                        )
                    }
                    2 -> {
                        val body = if (varName == "x") args[0] else substituteFreeVariable(args[0], varName, replacement)
                        listOf(
                            body,
                            substituteFreeVariable(args[1], varName, replacement)
                        )
                    }
                    else -> throw EvalStepException(R.string.error_syntax)
                }
                sb.append(derivPrefix).append(rewrittenArgs.joinToString(";")).append(')')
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

    private fun resolveNthRoots(expr: String): String = normalizeNthRoots(expr)

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    fun sanitizeExpression(
        expr: String,
        allowedVariables: Set<String> = emptySet(),
        maxLength: Int = MAX_EXPRESSION_LENGTH
    ): String {
        if (expr.length > maxLength) {
            throw IllegalArgumentException("Expression exceeds maximum allowed length of $maxLength")
        }

        val (cbrtRegex, sqrtRegex) = if (allowedVariables.isEmpty()) {
            CBRT_OPERAND_REGEX to SQRT_OPERAND_REGEX
        } else {
            val escapedVars = allowedVariables
                .filter { it.isNotBlank() }
                .sortedByDescending { it.length }
                .joinToString("|") { Regex.escape(it) }
            val pattern = if (escapedVars.isNotEmpty()) {
                """\s*([+-]?(?:(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+-]?\d+)?|pi|e|$escapedVars))\b"""
            } else {
                ROOT_OPERAND_SUFFIX_PATTERN
            }
            Regex("³√$pattern") to Regex("√$pattern")
        }

        val normalized = expr
            .replace("×", "*")
            .replace("÷", "/")
            .replace("⁄", "/")
            .replace("−", "-")
            .replace("π", "pi")
            .replace(MOD_KEYWORD_REGEX, "#")
            .let { SafeMathEvaluator.replaceAbsoluteValueBars(it) }
            .let { replaceDecimalCommas(it) }
            .let { wrapSignedParenthesizedRoots(it) }
            .replace(cbrtRegex, "cbrt($1)")
            .replace("³√", "cbrt")
            .replace(sqrtRegex, "sqrt($1)")
            .replace("√", "sqrt")
            .let { wrapRootAbsCalls(it) }
            .replace("²", "^2")
            .replace("³", "^3")
            .replace("arcsin", "asin")
            .replace("arccos", "acos")
            .replace("arctan", "atan")
            .replace("d/dx", "der")
            .replace("∫", "int")
            .replace(Regex("""(?<![a-zA-Z_])log\("""), "log10(")

        if (SafeMathEvaluator.hasUnsafeOperatorPattern(normalized)) {
            throw IllegalArgumentException("Disallowed or overflowing operator in expression")
        }

        TOKEN_SCAN_REGEX.findAll(normalized).forEach { match ->
            val group = match.groups[1] ?: return@forEach
            val identifier = group.value
            val isAllowedFunctionCall = identifier in ALLOWED_IDENTIFIERS
            var nextPos = group.range.last + 1
            while (nextPos < normalized.length && normalized[nextPos].isWhitespace()) nextPos++
            val isFollowedByParen = nextPos < normalized.length && normalized[nextPos] == '('
            if (isFollowedByParen && !isAllowedFunctionCall) {
                throw IllegalArgumentException("Disallowed function call in expression: $identifier")
            }
            if (!isAllowedFunctionCall && identifier !in allowedVariables) {
                throw IllegalArgumentException("Disallowed identifier in expression: $identifier")
            }
        }

        return normalized.replace(Regex("""(?<![a-zA-Z_])cbrt\("""), "root(3, ")
    }

    fun formatResult(value: Double, locale: Locale = Locale.GERMANY): String {
        if (value.isNaN() || value.isInfinite()) return "Error"
        if (value == 0.0) return "0"
        // Huge or very tiny numbers (checked before integer rounding so 0 < |x| < 1e-9 is not rounded to "0")
        if (abs(value) >= 1e12 || abs(value) < 1e-6) {
            val formatter = SCIENTIFIC_FORMAT.get() ?: DecimalFormat("0.######E0", DecimalFormatSymbols(Locale.US))
            return formatter.format(value)
        }
        // Whole number check
        if (abs(value - round(value)) < 1e-9) {
            return round(value).toLong().toString()
        }
        val formatter = if (locale == Locale.GERMANY) {
            DECIMAL_FORMAT.get() ?: DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale.GERMANY)).apply {
                isGroupingUsed = false
            }
        } else {
            DecimalFormat("#,##0.########", DecimalFormatSymbols(locale)).apply {
                isGroupingUsed = false
            }
        }
        return formatter.format(value)
    }
}
