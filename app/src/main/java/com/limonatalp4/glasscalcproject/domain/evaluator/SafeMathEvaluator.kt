package com.limonatalp4.glasscalcproject.domain.evaluator

import com.limonatalp4.glasscalcproject.data.model.AngleMode
import kotlinx.coroutines.CancellationException
import org.mariuszgromada.math.mxparser.Argument
import org.mariuszgromada.math.mxparser.Expression
import org.mariuszgromada.math.mxparser.License
import org.mariuszgromada.math.mxparser.mXparser
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ScheduledThreadPoolExecutor
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Thread-safe, crash-proof and ANR-proof wrapper around mXparser.
 *
 * Strictly intercepts Double.NaN, +/-Infinity, overflow values (abs(y) > 1e15),
 * ArithmeticException, StackOverflowError, and numerical singularities, returning null
 * instead of propagating invalid values or crashes.
 */
object SafeMathEvaluator {

    const val MAX_SAFE_VALUE: Double = 1e15
    const val MAX_INTEGRAL_STEPS: Int = 1000
    const val MIN_INTEGRAL_STEPS: Int = 100
    const val CALCULATION_TIMEOUT_MS: Long = 2000L
    const val MAX_SAFE_FACTORIAL: Double = 170.0
    private const val INTEGRATION_BATCH_SIZE: Int = 25

    private val SIMPLE_NUMBER_REGEX = Regex("""^[+\-]?(?:\d+(?:\.\d*)?|\.\d+)(?:[eE][+\-]?\d+)?$""")

    private val calculationTimeoutExecutor = ScheduledThreadPoolExecutor(1) { runnable ->
        Thread(runnable, "GlassCalc-EvalTimeout").apply { isDaemon = true }
    }.apply {
        removeOnCancelPolicy = true
    }

    private val calculationWorkerExecutor = ThreadPoolExecutor(
        0,
        2,
        30L,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(8),
        { runnable -> Thread(runnable, "GlassCalc-EvalWorker").apply { isDaemon = true } },
        ThreadPoolExecutor.AbortPolicy()
    )

    private val mxParserTokenGen = AtomicLong(0L)
    private val activeMxParserToken = AtomicLong(0L)
    private val stuckWorkerThreads = ConcurrentHashMap<Long, Thread>()
    private val stuckWorkerTokenMarker: Thread = Thread()

    private fun pruneFinishedStuckWorkers() {
        val iterator = stuckWorkerThreads.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val thread = entry.value
            if (thread !== stuckWorkerTokenMarker && !thread.isAlive) {
                iterator.remove()
            }
        }
    }

    /**
     * Begins an mXparser calculation run while holding [MxParserLock].
     * Returns an ownership token so timeout threads can cancel only this run.
     */
    internal fun beginMxParserRun(): Long {
        val token = mxParserTokenGen.incrementAndGet()
        activeMxParserToken.set(token)
        pruneFinishedStuckWorkers()
        if (stuckWorkerThreads.isEmpty()) {
            mXparser.resetCancelCurrentCalculationFlag()
        }
        return token
    }

    /**
     * Requests cancellation for [token] without acquiring [MxParserLock],
     * avoiding cancellation of a subsequent unrelated calculation.
     */
    internal fun cancelMxParserRun(token: Long) {
        if (token != 0L && activeMxParserToken.get() == token) {
            mXparser.cancelCurrentCalculation()
        }
    }

    /**
     * Ends an mXparser run, resetting the global cancel flag only if [token] is still active
     * and no timed-out worker is still unwinding.
     */
    internal fun endMxParserRun(token: Long) {
        if (token != 0L && activeMxParserToken.compareAndSet(token, 0L)) {
            pruneFinishedStuckWorkers()
            if (stuckWorkerThreads.isEmpty()) {
                mXparser.resetCancelCurrentCalculationFlag()
            }
        }
    }

    /**
     * Converts paired absolute-value bars `|...|` (including nested forms like `|x + |y||`)
     * into `abs(...)`.
     */
    fun replaceAbsoluteValueBars(expr: String): String {
        if (!expr.contains('|')) return expr
        val sb = StringBuilder(expr.length + 12)
        var barDepth = 0
        var prevWasOpening = true
        for (ch in expr) {
            if (ch == '|') {
                if (barDepth == 0 || prevWasOpening) {
                    sb.append("abs(")
                    barDepth++
                    prevWasOpening = true
                } else {
                    sb.append(')')
                    barDepth--
                    prevWasOpening = false
                }
            } else {
                sb.append(ch)
                if (!ch.isWhitespace()) {
                    prevWasOpening = ch in "+-−×÷⁄*/^#(,;=√ⁿ"
                }
            }
        }
        return sb.toString()
    }

    init {
        try {
            License.iConfirmNonCommercialUse("limonatalp4")
        } catch (_: Throwable) {
        }
    }

    /**
     * Rejects operators that can cause un-cancellable CPU loops or guaranteed IEEE-754 overflow
     * inside mXparser (tetration `^^`, stacked factorials like `5!!`, non-literal factorials
     * such as `(10^9)!`, and factorials of literals > 170 such as `99999999999!`).
     */
    fun hasUnsafeOperatorPattern(rawExpression: String): Boolean {
        if (rawExpression.contains("^^")) return true
        return hasUnsafeFactorial(rawExpression)
    }

    private fun hasUnsafeFactorial(expr: String): Boolean {
        for (i in expr.indices) {
            if (expr[i] != '!') continue
            if (expr.getOrNull(i + 1) == '=') continue
            var end = i - 1
            while (end >= 0 && expr[end].isWhitespace()) end--
            if (end < 0) return true

            if (expr[end] == ')') {
                val inner = unwrapMatchingParentheses(expr, end) ?: return true
                val trimmedInner = inner.trim()
                val operand = parseSafeFactorialLiteral(trimmedInner)
                if (operand == null || !operand.isFinite() || operand > MAX_SAFE_FACTORIAL) {
                    return true
                }
            } else if (expr[end].isDigit() || expr[end] == '.') {
                val literal = extractTrailingNumberLiteral(expr, end) ?: return true
                val operand = literal.toDoubleOrNull() ?: return true
                if (!operand.isFinite() || operand > MAX_SAFE_FACTORIAL) {
                    return true
                }
            } else if (expr[end].isLetter() || expr[end] == '_') {
                var start = end
                while (start > 0 && (expr[start - 1].isLetterOrDigit() || expr[start - 1] == '_')) {
                    start--
                }
                val ident = expr.substring(start, end + 1)
                if (ident != "pi" && ident != "e") {
                    return true
                }
            } else {
                // Reject stacked factorials (e.g. 5!!) and other unexpected operands before '!'
                return true
            }
        }
        return false
    }

    private fun parseSafeFactorialLiteral(text: String): Double? {
        if (SIMPLE_NUMBER_REGEX.matches(text)) {
            return text.toDoubleOrNull()
        }
        return when (text) {
            "pi" -> kotlin.math.PI
            "e" -> kotlin.math.E
            else -> null
        }
    }

    private fun unwrapMatchingParentheses(expr: String, closeIndex: Int): String? {
        var currentClose = closeIndex
        while (currentClose >= 0 && expr[currentClose] == ')') {
            var depth = 1
            var pos = currentClose - 1
            while (pos >= 0 && depth > 0) {
                when (expr[pos]) {
                    ')' -> depth++
                    '(' -> depth--
                }
                if (depth > 0) pos--
            }
            if (depth != 0) return null
            var beforeOpen = pos - 1
            while (beforeOpen >= 0 && expr[beforeOpen].isWhitespace()) beforeOpen--
            if (beforeOpen >= 0 && (expr[beforeOpen].isLetterOrDigit() || expr[beforeOpen] == '_')) {
                var tokenStart = beforeOpen
                while (tokenStart > 0 && (expr[tokenStart - 1].isLetterOrDigit() || expr[tokenStart - 1] == '_')) {
                    tokenStart--
                }
                if (expr[tokenStart].isLetter() || expr[tokenStart] == '_') {
                    return null
                }
            }
            val inner = expr.substring(pos + 1, currentClose).trim()
            if (inner.isEmpty()) return null
            if (inner.startsWith('(') && inner.endsWith(')') && isFullyWrapped(inner)) {
                currentClose = currentClose - 1
                while (currentClose >= 0 && expr[currentClose].isWhitespace()) currentClose--
                continue
            }
            return inner
        }
        return null
    }

    private fun isFullyWrapped(text: String): Boolean {
        if (text.length < 2 || text.first() != '(' || text.last() != ')') return false
        var depth = 0
        for (i in text.indices) {
            when (text[i]) {
                '(' -> depth++
                ')' -> {
                    depth--
                    if (depth == 0 && i != text.lastIndex) return false
                    if (depth < 0) return false
                }
            }
        }
        return depth == 0
    }

    private fun extractTrailingNumberLiteral(expr: String, endIndex: Int): String? {
        var start = endIndex
        while (start > 0 && (expr[start - 1].isDigit() || expr[start - 1] == '.')) {
            start--
        }
        val signPos = if (start >= 2 && (expr[start - 1] == '+' || expr[start - 1] == '-')) {
            start - 1
        } else {
            null
        }
        val eIdx = (signPos ?: start) - 1
        if (eIdx >= 1 && (expr[eIdx] == 'e' || expr[eIdx] == 'E') &&
            (expr[eIdx - 1].isDigit() || expr[eIdx - 1] == '.')
        ) {
            start = eIdx - 1
            while (start > 0 && (expr[start - 1].isDigit() || expr[start - 1] == '.')) {
                start--
            }
        }
        return expr.substring(start, endIndex + 1).takeIf { SIMPLE_NUMBER_REGEX.matches(it) }
    }

    private fun calculateWithTimeout(
        expression: Expression,
        timeoutMs: Long = CALCULATION_TIMEOUT_MS
    ): Pair<Double, Boolean> {
        if (hasUnsafeOperatorPattern(expression.expressionString)) {
            return Double.NaN to false
        }
        pruneFinishedStuckWorkers()
        if (stuckWorkerThreads.isNotEmpty()) {
            return Double.NaN to true
        }
        val token = beginMxParserRun()
        val timedOut = AtomicBoolean(false)
        val workerStarted = AtomicBoolean(false)
        val workerExited = AtomicBoolean(false)
        val timeoutTask = calculationTimeoutExecutor.schedule({
            timedOut.set(true)
            cancelMxParserRun(token)
        }, timeoutMs, TimeUnit.MILLISECONDS)
        val future = try {
            calculationWorkerExecutor.submit<Pair<Double, Boolean>> {
                if (!workerStarted.compareAndSet(false, true) || timedOut.get()) {
                    workerExited.set(true)
                    stuckWorkerThreads.remove(token)
                    endMxParserRun(token)
                    return@submit Double.NaN to true
                }
                val currentThread = Thread.currentThread()
                stuckWorkerThreads[token] = currentThread
                try {
                    val raw = expression.calculate()
                    val cancelled = timedOut.get() || mXparser.isCurrentCalculationCancelled()
                    raw to cancelled
                } finally {
                    workerExited.set(true)
                    stuckWorkerThreads.remove(token)
                    endMxParserRun(token)
                }
            }
        } catch (t: Throwable) {
            timeoutTask.cancel(false)
            endMxParserRun(token)
            throw t
        }
        return try {
            val (raw, workerCancelled) = future.get(timeoutMs + 150L, TimeUnit.MILLISECONDS)
            raw to (timedOut.get() || workerCancelled)
        } catch (_: TimeoutException) {
            timedOut.set(true)
            cancelMxParserRun(token)
            try {
                future.get(250L, TimeUnit.MILLISECONDS)
            } catch (_: Throwable) {
            }
            markWorkerStuckOrCleanup(token, future, workerStarted, workerExited)
            Double.NaN to true
        } catch (ie: InterruptedException) {
            timedOut.set(true)
            cancelMxParserRun(token)
            markWorkerStuckOrCleanup(token, future, workerStarted, workerExited)
            Thread.currentThread().interrupt()
            throw ie
        } finally {
            timeoutTask.cancel(false)
        }
    }

    internal fun markWorkerStuckOrCleanup(
        token: Long,
        future: java.util.concurrent.Future<*>,
        workerStarted: AtomicBoolean,
        workerExited: AtomicBoolean
    ) {
        if (!workerExited.get()) {
            stuckWorkerThreads.putIfAbsent(token, stuckWorkerTokenMarker)
            future.cancel(true)
            if (workerExited.get()) {
                stuckWorkerThreads.remove(token)
                endMxParserRun(token)
            } else if (!workerStarted.get() && workerStarted.compareAndSet(false, true)) {
                workerExited.set(true)
                stuckWorkerThreads.remove(token)
                endMxParserRun(token)
            }
        }
    }

    internal fun hasStuckWorkerToken(token: Long): Boolean {
        pruneFinishedStuckWorkers()
        return stuckWorkerThreads.containsKey(token)
    }

    internal fun clearStuckWorkerTokenForTest(token: Long) {
        stuckWorkerThreads.remove(token)
    }

    fun isSafeValue(value: Double, maxAbs: Double = MAX_SAFE_VALUE): Boolean {
        return !value.isNaN() &&
            value != Double.POSITIVE_INFINITY &&
            value != Double.NEGATIVE_INFINITY &&
            value.isFinite() &&
            abs(value) <= maxAbs
    }

    fun applyAngleMode(angleMode: AngleMode) {
        if (angleMode == AngleMode.DEG) {
            mXparser.setDegreesMode()
        } else {
            mXparser.setRadiansMode()
        }
    }

    /**
     * Evaluates a pre-built mXparser Expression with strict finite and magnitude bounds.
     * Returns null on NaN, Infinity, abs(y) > maxAbs, ArithmeticException, or StackOverflowError.
     */
    fun safeCalculate(
        expression: Expression,
        maxAbs: Double = MAX_SAFE_VALUE
    ): Double? {
        if (hasUnsafeOperatorPattern(expression.expressionString)) return null
        return try {
            val (raw, timedOut) = calculateWithTimeout(expression)
            if (!timedOut && isSafeValue(raw, maxAbs)) raw else null
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ArithmeticException) {
            null
        } catch (_: StackOverflowError) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Fast direct evaluation for tight bounded loops (e.g. Simpson integration, graph curve
     * sampling) already protected by an outer timeout/deadline and [MxParserLock].
     * Avoids allocating a ScheduledFuture + Executor Future on every sample point.
     */
    internal fun safeCalculateDirect(
        expression: Expression,
        maxAbs: Double = MAX_SAFE_VALUE,
        checkPattern: Boolean = true
    ): Double? {
        if (checkPattern && hasUnsafeOperatorPattern(expression.expressionString)) return null
        return try {
            val raw = expression.calculate()
            if (!mXparser.isCurrentCalculationCancelled() && isSafeValue(raw, maxAbs)) raw else null
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ArithmeticException) {
            null
        } catch (_: StackOverflowError) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Evaluates a pre-built mXparser Expression checking finiteness and exceptions without
     * the 1e15 graph magnitude cap (e.g. for standard calculator scientific notation like 50!).
     */
    fun safeCalculateFinite(expression: Expression): Pair<Double?, String?> {
        if (hasUnsafeOperatorPattern(expression.expressionString)) {
            return null to "UnsafeOperator"
        }
        return try {
            val (raw, timedOut) = calculateWithTimeout(expression)
            if (timedOut) {
                return null to "Timeout"
            }
            val err = expression.errorMessage
            val safe = if (!raw.isNaN() && raw.isFinite()) raw else null
            safe to err
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ArithmeticException) {
            null to "ArithmeticException"
        } catch (_: StackOverflowError) {
            null to "StackOverflowError"
        } catch (_: OutOfMemoryError) {
            null to "OutOfMemoryError"
        } catch (_: Throwable) {
            null to "Error"
        }
    }

    fun safeEvaluate(
        sanitizedExpression: String,
        angleMode: AngleMode = AngleMode.RAD,
        maxAbs: Double = MAX_SAFE_VALUE
    ): Double? {
        if (sanitizedExpression.isBlank()) return null
        return try {
            synchronized(MxParserLock) {
                applyAngleMode(angleMode)
                val expr = Expression(sanitizedExpression)
                safeCalculate(expr, maxAbs)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ArithmeticException) {
            null
        } catch (_: StackOverflowError) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    fun safeEvaluateWithVar(
        sanitizedExpression: String,
        varName: String,
        x: Double,
        angleMode: AngleMode = AngleMode.RAD,
        maxAbs: Double = MAX_SAFE_VALUE
    ): Double? {
        if (sanitizedExpression.isBlank() || !isSafeValue(x, maxAbs)) return null
        return try {
            synchronized(MxParserLock) {
                applyAngleMode(angleMode)
                val arg = Argument("$varName = 0")
                arg.argumentValue = x
                val expr = Expression(sanitizedExpression, arg)
                safeCalculate(expr, maxAbs)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ArithmeticException) {
            null
        } catch (_: StackOverflowError) {
            null
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * Adaptive, strictly bounded Composite Simpson integration over [a, b].
     *
     * - Caps subintervals strictly at [maxSteps] (default 1000).
     * - Calls [checkActive] before every lock batch to support fast coroutine cancellation.
     * - Detects singularities, poles (including between-sample asymptotes), NaN, Infinity,
     *   and overflow > [maxAbs], returning null cleanly on divergence.
     */
    fun integrateBounded(
        integrandSanitized: String,
        varName: String,
        a: Double,
        b: Double,
        angleMode: AngleMode,
        maxSteps: Int = MAX_INTEGRAL_STEPS,
        maxAbs: Double = MAX_SAFE_VALUE,
        checkActive: () -> Unit = {}
    ): Double? {
        checkActive()
        if (integrandSanitized.isBlank() || hasUnsafeOperatorPattern(integrandSanitized)) return null
        if (!isSafeValue(a, maxAbs) || !isSafeValue(b, maxAbs)) return null
        if (a == b) return 0.0

        val lower = minOf(a, b)
        val upper = maxOf(a, b)
        val sign = if (a > b) -1.0 else 1.0
        val span = upper - lower
        if (!span.isFinite() || span <= 0.0 || span > maxAbs) return null

        val cappedMax = maxSteps.coerceIn(2, MAX_INTEGRAL_STEPS)
        val desiredSteps = if (span <= cappedMax.toDouble() / 40.0) {
            (span * 40.0).roundToInt()
        } else {
            cappedMax
        }
        var n = desiredSteps.coerceIn(minOf(MIN_INTEGRAL_STEPS, cappedMax), cappedMax)
        if (n % 2 != 0) {
            n = if (n < cappedMax) n + 1 else n - 1
        }
        if (n < 2) n = 2

        val h = span / n
        if (!h.isFinite() || h <= 0.0) return null

        var sum = 0.0
        var prevX = lower
        var prevY = Double.NaN

        val deadlineNs = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(CALCULATION_TIMEOUT_MS)
        val timedOut = AtomicBoolean(false)
        val currentBatchToken = AtomicLong(0L)
        val timeoutTask = calculationTimeoutExecutor.schedule({
            timedOut.set(true)
            cancelMxParserRun(currentBatchToken.get())
        }, CALCULATION_TIMEOUT_MS, TimeUnit.MILLISECONDS)

        try {
            var k = 0
            while (k <= n) {
                checkActive()
                if (timedOut.get() || System.nanoTime() > deadlineNs) {
                    return null
                }
                val batchEnd = minOf(k + INTEGRATION_BATCH_SIZE - 1, n)
                val aborted = synchronized(MxParserLock) {
                    if (timedOut.get() || System.nanoTime() > deadlineNs) {
                        return@synchronized true
                    }
                    val token = beginMxParserRun()
                    currentBatchToken.set(token)
                    try {
                        applyAngleMode(angleMode)
                        val arg = Argument("$varName = 0")
                        val expr = Expression(integrandSanitized, arg)

                        for (idx in k..batchEnd) {
                            if (timedOut.get() || System.nanoTime() > deadlineNs) {
                                return@synchronized true
                            }
                            val xVal = if (idx == n) upper else lower + idx * h
                            arg.argumentValue = xVal
                            val yVal = safeCalculateDirect(expr, maxAbs, checkPattern = false)
                                ?: return@synchronized true

                            if (idx > 0 && hasPoleBetweenSamples(
                                    expr = expr,
                                    arg = arg,
                                    x1 = prevX,
                                    y1 = prevY,
                                    x2 = xVal,
                                    y2 = yVal,
                                    maxAbs = maxAbs,
                                    isCancelled = { timedOut.get() || System.nanoTime() > deadlineNs }
                                )
                            ) {
                                return@synchronized true
                            }

                            val coeff = when {
                                idx == 0 || idx == n -> 1.0
                                idx % 2 == 0 -> 2.0
                                else -> 4.0
                            }
                            val term = coeff * yVal
                            if (!term.isFinite()) return@synchronized true
                            sum += term
                            if (!sum.isFinite()) return@synchronized true

                            prevX = xVal
                            prevY = yVal
                        }
                        false
                    } finally {
                        currentBatchToken.compareAndSet(token, 0L)
                        endMxParserRun(token)
                    }
                }
                if (aborted) return null
                k = batchEnd + 1
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: ArithmeticException) {
            return null
        } catch (_: StackOverflowError) {
            return null
        } catch (_: OutOfMemoryError) {
            return null
        } catch (_: Throwable) {
            return null
        } finally {
            timeoutTask.cancel(false)
            currentBatchToken.set(0L)
        }

        val result = sign * (h / 3.0) * sum
        if (!isSafeValue(result, maxAbs)) return null
        return if (abs(result) < 1e-12) 0.0 else result
    }

    /**
     * Checks whether a hidden pole or singularity lies between two adjacent grid samples
     * (e.g. 1/x or tan(x) crossing an asymptote without hitting the exact pole coordinate).
     */
    internal fun hasPoleBetweenSamples(
        expr: Expression,
        arg: Argument,
        x1: Double,
        y1: Double,
        x2: Double,
        y2: Double,
        maxAbs: Double = MAX_SAFE_VALUE,
        isCancelled: () -> Boolean = { false }
    ): Boolean {
        if (isCancelled() || !y1.isFinite() || !y2.isFinite()) return true

        val oppositeSigns = (y1 > 0.0 && y2 < 0.0) || (y1 < 0.0 && y2 > 0.0)
        val jump = abs(y2 - y1)
        val minMag = min(abs(y1), abs(y2))

        // Sign-flip jump with large magnitudes on both sides (e.g. 1/(x-c) or tan(x))
        if (oppositeSigns && minMag > 20.0 && jump > 100.0) {
            var leftX = x1
            var leftY = y1
            var rightX = x2
            var rightY = y2
            repeat(4) {
                if (isCancelled()) return true
                val midX = 0.5 * (leftX + rightX)
                arg.argumentValue = midX
                val midY = safeCalculateDirect(expr, maxAbs, checkPattern = false) ?: return true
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

        // Same-sign extreme spike (e.g. 1/(x-c)^2 peaking near a grid interval)
        val maxMag = max(abs(y1), abs(y2))
        if (maxMag > 1e6 && jump > 1e5) {
            if (isCancelled()) return true
            val midX = 0.5 * (x1 + x2)
            arg.argumentValue = midX
            val midY = safeCalculateDirect(expr, maxAbs, checkPattern = false) ?: return true
            if (abs(midY) > maxMag * 2.0) return true
        }

        return false
    }
}
