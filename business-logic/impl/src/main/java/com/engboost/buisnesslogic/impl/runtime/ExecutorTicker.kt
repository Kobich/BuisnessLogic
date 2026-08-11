package com.engboost.buisnesslogic.impl.runtime

import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

internal class ExecutorTicker : Ticker {
    private var executor: ScheduledExecutorService? = null
    private var scheduledTask: ScheduledFuture<*>? = null

    @Synchronized
    override fun start(interval: Duration, action: () -> Unit) {
        stop()

        val newExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, THREAD_NAME).apply {
                isDaemon = true
            }
        }
        val intervalMillis = interval.toMillis().coerceAtLeast(MIN_INTERVAL_MILLIS)

        executor = newExecutor
        scheduledTask = newExecutor.scheduleWithFixedDelay(
            action,
            intervalMillis,
            intervalMillis,
            TimeUnit.MILLISECONDS,
        )
    }

    @Synchronized
    override fun stop() {
        scheduledTask?.cancel(false)
        scheduledTask = null
        executor?.shutdown()
        executor = null
    }

    private companion object {
        const val THREAD_NAME = "business-logic-ticker"
        const val MIN_INTERVAL_MILLIS = 1L
    }
}
