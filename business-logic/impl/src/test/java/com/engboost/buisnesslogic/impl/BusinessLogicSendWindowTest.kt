package com.engboost.buisnesslogic.impl

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicSendWindowTest {
    @Test
    fun `waits for send window before publishing message`() {
        val startedAt = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(startedAt)
        val ticker = ManualTicker()
        val logger = RecordingLogger()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            questionId = "first-question",
                            sendFrom = startedAt.plusSeconds(10),
                            sendUntil = startedAt.plusSeconds(20),
                            text = "Первый вопрос",
                        ),
                    ),
                )
            },
            timeProvider = timeProvider,
            ticker = ticker,
            logger = logger,
        )

        // 1. Запускаем модуль и загружаем конфиг до открытия окна отправки.
        businessLogic.start()
        businessLogic.loadConfig("config.json")

        // 2. Модуль не отправляет текст и сообщает, что окно еще не открылось.
        assertTrue(logger.events.any { it.startsWith("WINDOW_NOT_OPEN") })

        // 3. Переводим время к началу окна и вручную запускаем одну проверку времени.
        timeProvider.currentTime = startedAt.plusSeconds(10)
        ticker.tick()

        // 4. Теперь сообщение опубликовано в Flow.
        assertEquals(listOf("Первый вопрос"), receivedMessages(businessLogic, count = 1))
    }

    @Test
    fun `skips expired message and sends next suitable message`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(now)
        val logger = RecordingLogger()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            questionId = "expired-question",
                            sendFrom = now.minusSeconds(20),
                            sendUntil = now.minusSeconds(10),
                        ),
                        outgoingMessage(
                            questionId = "current-question",
                            sendFrom = now,
                            sendUntil = now.plusSeconds(10),
                            text = "Актуальный вопрос",
                        ),
                    ),
                )
            },
            timeProvider = timeProvider,
            logger = logger,
        )

        // 1. Загружаем конфиг, где первое сообщение уже просрочено, а второе еще актуально.
        businessLogic.start()
        businessLogic.loadConfig("config.json")

        // 2. Модуль пропускает первое сообщение и сразу публикует второе.
        assertEquals(listOf("Актуальный вопрос"), receivedMessages(businessLogic, count = 1))
        assertTrue(logger.events.any { it.startsWith("MESSAGE_SKIPPED question=expired-question") })
    }
}
