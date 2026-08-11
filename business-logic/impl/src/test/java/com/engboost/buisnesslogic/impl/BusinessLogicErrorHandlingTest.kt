package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.impl.runtime.CurrentTimeProvider
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicErrorHandlingTest {
    @Test
    fun `continues ticking after time provider failure`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = FailingCurrentTimeProvider(now)
        val ticker = ManualTicker()
        val logger = RecordingLogger()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            messageId = "message",
                            sendFrom = now.plusSeconds(10),
                            sendUntil = now.plusSeconds(20),
                            text = "Scheduled message",
                        ),
                    ),
                )
            },
            timeProvider = timeProvider,
            ticker = ticker,
            logger = logger,
        )

        businessLogic.start()
        businessLogic.loadConfig("config.json")

        timeProvider.failNextCall = true
        ticker.tick()
        assertTrue(logger.events.contains("TICK_FAILED error=time unavailable"))

        timeProvider.currentTime = now.plusSeconds(10)
        ticker.tick()
        assertEquals(listOf("Scheduled message"), receivedMessages(businessLogic, count = 1))
    }

    @Test
    fun `continues scenario when answer storage fails`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(now)
        val answerStorage = RecordingAnswerStorage().apply {
            saveError = IllegalStateException("storage unavailable")
        }
        val logger = RecordingLogger()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            messageId = "question",
                            sendFrom = now,
                            sendUntil = now.plusSeconds(10),
                        ),
                    ),
                )
            },
            timeProvider = timeProvider,
            answerStorage = answerStorage,
            logger = logger,
        )

        // 1. Загружаем вопрос, но настраиваем test storage на ошибку при сохранении.
        businessLogic.start()
        businessLogic.loadConfig("config.json")

        // 2. Передаем допустимый ответ. Сохранение падает, но логика продолжает сценарий.
        businessLogic.sendByClient("Ответ")

        // 3. В лог записана ошибка сохранения.
        assertTrue(
            logger.events.any {
                it == "ANSWER_SAVE_FAILED message=question error=storage unavailable"
            },
        )
        // 4. Несмотря на ошибку, конфиг корректно завершается.
        assertTrue(logger.events.any { it == "CONFIG_FINISHED config=config-1" })
    }
}

private class FailingCurrentTimeProvider(
    var currentTime: Instant,
) : CurrentTimeProvider {
    var failNextCall: Boolean = false

    override fun now(): Instant {
        if (failNextCall) {
            failNextCall = false
            throw IllegalStateException("time unavailable")
        }
        return currentTime
    }
}
