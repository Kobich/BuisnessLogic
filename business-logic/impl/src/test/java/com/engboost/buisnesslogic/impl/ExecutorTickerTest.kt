package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.impl.runtime.ExecutorTicker
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue
import org.junit.Test

class ExecutorTickerTest {
    @Test
    fun `starts again after stopping previous executor`() {
        val ticker = ExecutorTicker()
        val firstTick = CountDownLatch(1)
        val secondTick = CountDownLatch(1)

        try {
            ticker.start(Duration.ofMillis(1)) {
                firstTick.countDown()
            }
            assertTrue(firstTick.await(1, TimeUnit.SECONDS))

            ticker.stop()
            ticker.start(Duration.ofMillis(1)) {
                secondTick.countDown()
            }
            assertTrue(secondTick.await(1, TimeUnit.SECONDS))
        } finally {
            ticker.stop()
        }
    }
}
