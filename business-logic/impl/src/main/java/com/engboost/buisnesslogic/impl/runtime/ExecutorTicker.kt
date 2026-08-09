package com.engboost.buisnesslogic.impl.runtime

import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

internal class ExecutorTicker : Ticker {
    private val executor = Executors.newSingleThreadScheduledExecutor { runnable ->
        Thread(runnable, "business-logic-ticker").apply {
            isDaemon = true
        }
    }
    private var scheduledTask: ScheduledFuture<*>? = null

    override fun start(interval: Duration, action: () -> Unit) {
        scheduledTask?.cancel(false)
        val intervalMillis = interval.toMillis().coerceAtLeast(1)
        scheduledTask = executor.scheduleWithFixedDelay(
            action,
            intervalMillis,
            intervalMillis,
            TimeUnit.MILLISECONDS,
        )
    }

    override fun stop() {
        scheduledTask?.cancel(false)
        scheduledTask = null
    }
}
