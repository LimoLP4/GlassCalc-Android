package com.limonatalp4.glasscalcproject.domain.concurrency

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExecutorCoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * Centralized worker-thread dispatchers for GlassCalc so all CPU-intensive
 * mathematics, graph sampling, search filtering, font parsing, and encrypted
 * Room/SQLCipher I/O run strictly off the Android UI/Main thread.
 */
object GlassCalcDispatchers {

    private val mathThreadCounter = AtomicInteger(0)
    private val graphThreadCounter = AtomicInteger(0)
    private val activeInteractiveMathCount = AtomicInteger(0)

    private val defaultMathPoolSize: Int =
        Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

    private val mathExecutorDispatcher: ExecutorCoroutineDispatcher =
        Executors.newFixedThreadPool(defaultMathPoolSize) { runnable ->
            Thread(
                runnable,
                "GlassCalc-MathWorker-${mathThreadCounter.incrementAndGet()}"
            ).apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY
            }
        }.asCoroutineDispatcher()

    private val graphExecutorDispatcher: ExecutorCoroutineDispatcher =
        Executors.newFixedThreadPool(2) { runnable ->
            Thread(
                runnable,
                "GlassCalc-GraphWorker-${graphThreadCounter.incrementAndGet()}"
            ).apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY - 1
            }
        }.asCoroutineDispatcher()

    @Volatile
    private var mathOverride: CoroutineDispatcher? = null

    @Volatile
    private var graphOverride: CoroutineDispatcher? = null

    @Volatile
    private var ioOverride: CoroutineDispatcher? = null

    val mathCompute: CoroutineDispatcher
        get() = mathOverride ?: mathExecutorDispatcher

    val graphCompute: CoroutineDispatcher
        get() = graphOverride ?: graphExecutorDispatcher

    val io: CoroutineDispatcher
        get() = ioOverride ?: Dispatchers.IO

    fun beginInteractiveMath() {
        activeInteractiveMathCount.incrementAndGet()
    }

    fun endInteractiveMath() {
        while (true) {
            val current = activeInteractiveMathCount.get()
            if (current <= 0) break
            if (activeInteractiveMathCount.compareAndSet(current, current - 1)) break
        }
    }

    fun hasPendingMathPriority(): Boolean = activeInteractiveMathCount.get() > 0

    suspend inline fun <T> withInteractiveMathPriority(
        crossinline block: suspend () -> T
    ): T = withContext(mathCompute) {
        beginInteractiveMath()
        try {
            block()
        } finally {
            endInteractiveMath()
        }
    }

    internal fun setOverridesForTesting(
        math: CoroutineDispatcher? = null,
        graph: CoroutineDispatcher? = null,
        io: CoroutineDispatcher? = null
    ) {
        mathOverride = math
        graphOverride = graph
        ioOverride = io
    }

    internal fun resetOverridesForTesting() {
        mathOverride = null
        graphOverride = null
        ioOverride = null
    }
}
