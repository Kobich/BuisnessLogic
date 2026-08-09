package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.impl.storage.AnswerRecord
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicConfigLifecycleTest {
    @Test
    fun `ignores new config while another config is active`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(now)
        val logger = RecordingLogger()
        val loadedPaths = mutableListOf<String>()
        val businessLogic = createBusinessLogic(
            configLoader = { path ->
                loadedPaths += path
                config(
                    configId = path,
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
            logger = logger,
        )

        // 1. Первый конфиг становится активным и публикует свой вопрос.
        businessLogic.start()
        businessLogic.loadConfig("first-config")

        // 2. Пытаемся загрузить второй конфиг, пока первый ждет ответа.
        businessLogic.loadConfig("second-config")

        // 3. Loader не вызывается для второго конфига, а модуль пишет событие игнорирования.
        assertEquals(listOf("first-config"), loadedPaths)
        assertTrue(logger.events.any { it == "CONFIG_IGNORED state=WaitingForAnswer" })
    }

    @Test
    fun `reloads finished config with a fresh answer set`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val timeProvider = MutableCurrentTimeProvider(now)
        val answerStorage = RecordingAnswerStorage()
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
        )

        // 1. Загружаем конфиг и сохраняем первый ответ. После этого конфиг завершен.
        businessLogic.start()
        businessLogic.loadConfig("config.json")
        businessLogic.sendByClient("Первый ответ")

        // 2. Загружаем тот же configId снова. Хранилище очищает прежний набор ответов.
        businessLogic.loadConfig("config.json")
        businessLogic.sendByClient("Новый ответ")

        // 3. В новом наборе остается только ответ второго запуска.
        assertEquals(listOf("config-1", "config-1"), answerStorage.startedConfigIds)
        assertEquals(
            listOf(
                AnswerRecord(
                    configId = "config-1",
                    questionId = "question",
                    answerText = "Новый ответ",
                    answeredAt = now,
                ),
            ),
            answerStorage.answers,
        )
    }
}
