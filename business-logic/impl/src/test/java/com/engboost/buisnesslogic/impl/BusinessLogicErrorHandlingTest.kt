package com.engboost.buisnesslogic.impl

import java.time.Instant
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicErrorHandlingTest {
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
                            questionId = "question",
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
                it == "ANSWER_SAVE_FAILED question=question error=storage unavailable"
            },
        )
        // 4. Несмотря на ошибку, конфиг корректно завершается.
        assertTrue(logger.events.any { it == "CONFIG_FINISHED config=config-1" })
    }
}
