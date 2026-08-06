package com.engboost.buisnesslogic.impl

import java.time.Duration
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BusinessLogicImplTest {
    @Test
    fun `sends messages in order and records only received answer`() {
        val startedAt = Instant.parse("2026-08-10T05:00:00Z")
        var now = startedAt
        val ticker = ManualTicker()
        val outgoingMessages = mutableListOf<String>()
        val savedAnswers = mutableListOf<AnswerRecord>()
        val logs = mutableListOf<String>()
        val businessLogic = BusinessLogicImpl(
            config = ScenarioConfig(
                configId = "config-1",
                checkInterval = Duration.ofSeconds(1),
                messages = listOf(
                    ScheduledMessage(
                        questionId = "question-1",
                        sendFrom = startedAt.plusSeconds(10),
                        sendUntil = startedAt.plusSeconds(20),
                        answerTimeout = Duration.ofSeconds(5),
                        text = "Первый вопрос",
                    ),
                    ScheduledMessage(
                        questionId = "question-2",
                        sendFrom = startedAt.plusSeconds(12),
                        sendUntil = startedAt.plusSeconds(30),
                        answerTimeout = Duration.ofSeconds(5),
                        text = "Второй вопрос",
                    ),
                ),
            ),
            currentTime = { now },
            ticker = ticker,
            saveAnswer = savedAnswers::add,
            log = logs::add,
        )

        businessLogic.start(outgoingMessages::add)
        now = startedAt.plusSeconds(10)
        ticker.tick()
        now = startedAt.plusSeconds(12)
        businessLogic.receiveMessageFromUser("Первый ответ")
        now = startedAt.plusSeconds(17)
        ticker.tick()

        logs.forEach { event -> println("[BusinessLogicTest] $event") }

        assertEquals(listOf("Первый вопрос", "Второй вопрос"), outgoingMessages)
        assertEquals(
            listOf(
                AnswerRecord(
                    configId = "config-1",
                    questionId = "question-1",
                    answerText = "Первый ответ",
                    answeredAt = startedAt.plusSeconds(12),
                ),
            ),
            savedAnswers,
        )
        assertEquals(
            listOf(
                "MESSAGE_SEND question=question-1",
                "ANSWER_SAVED question=question-1",
                "MESSAGE_SEND question=question-2",
                "ANSWER_TIMEOUT question=question-2 deadline=2026-08-10T05:00:17Z",
                "CONFIG_FINISHED config=config-1",
            ),
            logs.filter { log ->
                log.startsWith("MESSAGE_SEND ") ||
                    log.startsWith("ANSWER_SAVED ") ||
                    log.startsWith("ANSWER_TIMEOUT ") ||
                    log.startsWith("CONFIG_FINISHED ")
            },
        )
    }

    @Test
    fun `logs save error and continues processing`() {
        val now = Instant.parse("2026-08-10T05:00:00Z")
        val ticker = ManualTicker()
        val logs = mutableListOf<String>()
        val businessLogic = BusinessLogicImpl(
            config = ScenarioConfig(
                configId = "config-1",
                checkInterval = Duration.ofSeconds(1),
                messages = listOf(
                    ScheduledMessage(
                        questionId = "question-1",
                        sendFrom = now,
                        sendUntil = now.plusSeconds(10),
                        answerTimeout = Duration.ofSeconds(5),
                        text = "Первый вопрос",
                    ),
                ),
            ),
            currentTime = { now },
            ticker = ticker,
            saveAnswer = { error("storage unavailable") },
            log = logs::add,
        )

        businessLogic.start { }
        businessLogic.receiveMessageFromUser("Ответ")

        logs.forEach { event -> println("[BusinessLogicTest] $event") }

        assertTrue(logs.any { it == "ANSWER_SAVE_FAILED question=question-1 error=storage unavailable" })
        assertTrue(logs.any { it == "CONFIG_FINISHED config=config-1" })
    }

    private class ManualTicker : Ticker {
        private var action: (() -> Unit)? = null

        override fun start(interval: Duration, action: () -> Unit) {
            this.action = action
        }

        override fun stop() {
            action = null
        }

        fun tick() {
            checkNotNull(action).invoke()
        }
    }
}
