package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.impl.storage.AnswerRecord
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicAnswerTest {
    @Test
    fun `ignores blank answer and keeps waiting for valid answer`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(now)
        val answerStorage = RecordingAnswerStorage()
        val logger = RecordingLogger()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            messageId = "message",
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

        businessLogic.start()
        businessLogic.loadConfig("config.json")
        businessLogic.sendByClient("   ")

        assertTrue(answerStorage.answers.isEmpty())
        assertTrue(logger.events.contains("USER_MESSAGE_IGNORED reason=blank"))

        businessLogic.sendByClient("Valid answer")

        assertEquals("Valid answer", answerStorage.answers.single().answerText)
    }

    @Test
    fun `saves valid answer and publishes next message`() {
        val startedAt = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(startedAt)
        val answerStorage = RecordingAnswerStorage()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            messageId = "first-question",
                            sendFrom = startedAt,
                            sendUntil = startedAt.plusSeconds(10),
                            text = "Первый вопрос",
                        ),
                        outgoingMessage(
                            messageId = "second-question",
                            sendFrom = startedAt,
                            sendUntil = startedAt.plusSeconds(10),
                            text = "Второй вопрос",
                        ),
                    ),
                )
            },
            timeProvider = timeProvider,
            answerStorage = answerStorage,
        )

        // 1. Загружаем два сообщения с уже открытыми окнами. Первое публикуется сразу.
        businessLogic.start()
        businessLogic.loadConfig("config.json")

        // 2. Отправляем допустимый ответ через две секунды после публикации первого сообщения.
        timeProvider.currentTime = startedAt.plusSeconds(2)
        businessLogic.sendByClient("Первый ответ")

        // 3. Ответ сохранен, а второе сообщение опубликовано следующим.
        assertEquals(listOf("Первый вопрос", "Второй вопрос"), receivedMessages(businessLogic, count = 2))
        assertEquals(
            listOf(
                AnswerRecord(
                    configId = "config-1",
                    messageId = "first-question",
                    answerText = "Первый ответ",
                    answeredAt = startedAt.plusSeconds(2),
                ),
            ),
            answerStorage.answers,
        )
    }

    @Test
    fun `does not save answer received at timeout`() {
        val startedAt = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(startedAt)
        val answerStorage = RecordingAnswerStorage()
        val logger = RecordingLogger()
        val businessLogic = createBusinessLogic(
            configLoader = {
                config(
                    messages = listOf(
                        outgoingMessage(
                            messageId = "first-question",
                            sendFrom = startedAt,
                            sendUntil = startedAt.plusSeconds(10),
                        ),
                    ),
                )
            },
            timeProvider = timeProvider,
            answerStorage = answerStorage,
            logger = logger,
        )

        // 1. Загружаем вопрос и публикуем его в момент startedAt.
        businessLogic.start()
        businessLogic.loadConfig("config.json")

        // 2. Передаем ответ ровно в момент дедлайна. Он уже считается поздним.
        timeProvider.currentTime = startedAt.plusSeconds(5)
        businessLogic.sendByClient("Поздний ответ")

        // 3. Ответ не сохранен, а единственный вопрос и конфиг завершены.
        assertTrue(answerStorage.answers.isEmpty())
        assertTrue(logger.events.any { it.startsWith("USER_MESSAGE_LATE message=first-question") })
        assertTrue(logger.events.any { it == "CONFIG_FINISHED config=config-1" })
    }
}
