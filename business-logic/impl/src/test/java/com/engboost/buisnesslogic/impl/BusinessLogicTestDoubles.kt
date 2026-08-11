package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfig
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfigLoader
import com.engboost.buisnesslogic.impl.config.ScheduledOutgoingMessage
import com.engboost.buisnesslogic.impl.core.BusinessLogicImpl
import com.engboost.buisnesslogic.impl.logging.BusinessLogicLogger
import com.engboost.buisnesslogic.impl.runtime.CurrentTimeProvider
import com.engboost.buisnesslogic.impl.runtime.Ticker
import com.engboost.buisnesslogic.impl.storage.AnswerRecord
import com.engboost.buisnesslogic.impl.storage.AnswerStorage
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * Общие тестовые двойники для сценариев бизнес-логики.
 *
 * Здесь находятся:
 * - [ManualTicker] — запускает проверку времени только по явному вызову [ManualTicker.tick];
 * - [MutableCurrentTimeProvider] — позволяет тесту вручную установить текущее время;
 * - [RecordingAnswerStorage] — хранит ответы в памяти и может имитировать ошибку сохранения;
 * - [RecordingLogger] — собирает технические события для проверок;
 * - функции создания конфига, модуля и чтения опубликованных сообщений.
 */
internal class ManualTicker : Ticker {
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

internal class MutableCurrentTimeProvider(
    var currentTime: Instant,
) : CurrentTimeProvider {
    override fun now(): Instant = currentTime
}

internal class RecordingAnswerStorage : AnswerStorage {
    val startedConfigIds = mutableListOf<String>()
    val answers = mutableListOf<AnswerRecord>()
    var saveError: Exception? = null

    override fun startConfig(configId: String) {
        startedConfigIds += configId
        answers.clear()
    }

    override fun save(answer: AnswerRecord) {
        saveError?.let { throw it }
        answers += answer
    }
}

internal class RecordingLogger : BusinessLogicLogger {
    val events = mutableListOf<String>()

    override fun log(event: String) {
        events += event
    }
}

internal fun createBusinessLogic(
    configLoader: (String) -> BusinessLogicConfig,
    timeProvider: CurrentTimeProvider,
    ticker: ManualTicker = ManualTicker(),
    answerStorage: RecordingAnswerStorage = RecordingAnswerStorage(),
    logger: RecordingLogger = RecordingLogger(),
): BusinessLogic {
    return BusinessLogicImpl(
        configLoader = BusinessLogicConfigLoader(configLoader),
        currentTimeProvider = timeProvider,
        ticker = ticker,
        answerStorage = answerStorage,
        logger = logger,
    )
}

internal fun outgoingMessage(
    messageId: String,
    sendFrom: Instant,
    sendUntil: Instant,
    timeoutSeconds: Long = 5,
    text: String = messageId,
): ScheduledOutgoingMessage {
    return ScheduledOutgoingMessage(
        messageId = messageId,
        sendFrom = sendFrom,
        sendUntil = sendUntil,
        answerTimeout = Duration.ofSeconds(timeoutSeconds),
        text = text,
    )
}

internal fun config(
    configId: String = "config-1",
    messages: List<ScheduledOutgoingMessage>,
): BusinessLogicConfig {
    return BusinessLogicConfig(
        configId = configId,
        checkInterval = Duration.ofSeconds(1),
        messages = messages,
    )
}

internal fun receivedMessages(businessLogic: BusinessLogic, count: Int): List<String> {
    return runBlocking {
        withTimeout(1_000) {
            businessLogic.messagesToUser.take(count).toList()
        }
    }
}
