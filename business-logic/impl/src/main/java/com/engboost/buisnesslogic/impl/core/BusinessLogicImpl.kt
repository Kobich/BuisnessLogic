package com.engboost.buisnesslogic.impl.core

import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfig
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfigLoader
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfigValidator
import com.engboost.buisnesslogic.impl.logging.BusinessLogicLogger
import com.engboost.buisnesslogic.impl.runtime.CurrentTimeProvider
import com.engboost.buisnesslogic.impl.runtime.Ticker
import com.engboost.buisnesslogic.impl.storage.AnswerRecord
import com.engboost.buisnesslogic.impl.storage.AnswerStorage
import java.time.Instant
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

internal class BusinessLogicImpl(
    private val configLoader: BusinessLogicConfigLoader,
    private val currentTimeProvider: CurrentTimeProvider,
    private val ticker: Ticker,
    private val answerStorage: AnswerStorage,
    private val logger: BusinessLogicLogger,
) : BusinessLogic {
    private val lock = Any()
    private val outgoingMessages = Channel<String>(Channel.UNLIMITED)

    private var state: BusinessLogicState = BusinessLogicState.NotStarted
    private var activeConfig: BusinessLogicConfig? = null

    override val messagesToUser: Flow<String> = outgoingMessages.receiveAsFlow()

    override fun start() {
        synchronized(lock) {
            if (state != BusinessLogicState.NotStarted) {
                log("START_IGNORED state=${state.name}")
                return
            }

            state = BusinessLogicState.WaitingForConfig
            log("START")
        }
    }

    override fun loadConfig(configPath: String) {
        synchronized(lock) {
            if (state == BusinessLogicState.NotStarted) {
                log("CONFIG_IGNORED reason=not_started")
                return
            }
            if (state != BusinessLogicState.WaitingForConfig) {
                log("CONFIG_IGNORED state=${state.name}")
                return
            }

            val loadedConfig = loadAndValidateConfig(configPath) ?: return
            prepareAnswerStorage(loadedConfig.configId)

            activeConfig = loadedConfig
            state = BusinessLogicState.WaitingForSendWindow(messageIndex = 0)
            log("CONFIG_LOADED config=${loadedConfig.configId} path=$configPath")

            processCurrentState(currentTimeProvider.now())
            if (state != BusinessLogicState.WaitingForConfig) {
                ticker.start(loadedConfig.checkInterval, ::onTick)
                log("TICKER_STARTED interval=${loadedConfig.checkInterval}")
            }
        }
    }

    override fun sendByClient(message: String) {
        synchronized(lock) {
            log("USER_MESSAGE_RECEIVED")
            if (message.isBlank()) {
                log("USER_MESSAGE_IGNORED reason=blank")
                return
            }

            val waitingForAnswer = state as? BusinessLogicState.WaitingForAnswer
            if (waitingForAnswer == null) {
                log("USER_MESSAGE_IGNORED state=${state.name}")
                return
            }

            val now = currentTimeProvider.now()
            val scheduledMessage = currentConfig().messages[waitingForAnswer.messageIndex]
            if (now >= waitingForAnswer.answerDeadline) {
                log("USER_MESSAGE_LATE message=${scheduledMessage.messageId} now=$now")
                moveToNextMessage(waitingForAnswer.messageIndex, now)
                return
            }

            val answer = AnswerRecord(
                configId = currentConfig().configId,
                messageId = scheduledMessage.messageId,
                answerText = message,
                answeredAt = now,
            )

            log("ANSWER_ACCEPTED message=${scheduledMessage.messageId} at=$now")
            saveAnswer(answer)
            moveToNextMessage(waitingForAnswer.messageIndex, now)
        }
    }

    private fun loadAndValidateConfig(configPath: String): BusinessLogicConfig? {
        return try {
            configLoader.load(configPath).also(BusinessLogicConfigValidator::validate)
        } catch (error: Exception) {
            log("CONFIG_LOAD_FAILED path=$configPath error=${error.message}")
            null
        }
    }

    private fun prepareAnswerStorage(configId: String) {
        try {
            answerStorage.startConfig(configId)
        } catch (error: Exception) {
            log("ANSWER_STORAGE_START_FAILED config=$configId error=${error.message}")
        }
    }

    private fun saveAnswer(answer: AnswerRecord) {
        try {
            answerStorage.save(answer)
            log("ANSWER_SAVED message=${answer.messageId}")
        } catch (error: Exception) {
            log("ANSWER_SAVE_FAILED message=${answer.messageId} error=${error.message}")
        }
    }

    private fun onTick() {
        try {
            synchronized(lock) {
                if (state == BusinessLogicState.NotStarted || state == BusinessLogicState.WaitingForConfig) {
                    return
                }

                val now = currentTimeProvider.now()
                log("TICK now=$now state=${state.name}")
                processCurrentState(now)
            }
        } catch (error: Exception) {
            log("TICK_FAILED error=${error.message}")
        }
    }

    private fun processCurrentState(now: Instant) {
        while (true) {
            when (val currentState = state) {
                is BusinessLogicState.WaitingForSendWindow -> {
                    val message = currentConfig().messages[currentState.messageIndex]
                    when {
                        now < message.sendFrom -> {
                            log("WINDOW_NOT_OPEN message=${message.messageId} from=${message.sendFrom}")
                            return
                        }

                        now >= message.sendUntil -> {
                            log("MESSAGE_SKIPPED message=${message.messageId} until=${message.sendUntil}")
                            if (!selectNextMessage(currentState.messageIndex)) {
                                finishConfig()
                                return
                            }
                        }

                        else -> {
                            publishCurrentMessage(currentState.messageIndex)
                            return
                        }
                    }
                }

                is BusinessLogicState.WaitingForAnswer -> {
                    if (now < currentState.answerDeadline) {
                        val message = currentConfig().messages[currentState.messageIndex]
                        log("ANSWER_WAIT message=${message.messageId} deadline=${currentState.answerDeadline}")
                        return
                    }

                    val message = currentConfig().messages[currentState.messageIndex]
                    log("ANSWER_TIMEOUT message=${message.messageId} deadline=${currentState.answerDeadline}")
                    if (!selectNextMessage(currentState.messageIndex)) {
                        finishConfig()
                        return
                    }
                }

                BusinessLogicState.NotStarted,
                BusinessLogicState.WaitingForConfig,
                -> return
            }
        }
    }

    private fun publishCurrentMessage(messageIndex: Int) {
        val message = currentConfig().messages[messageIndex]
        log("MESSAGE_SEND message=${message.messageId}")

        if (outgoingMessages.trySend(message.text).isFailure) {
            log("MESSAGE_SEND_FAILED message=${message.messageId}")
            return
        }

        val sentAt = currentTimeProvider.now()
        val answerDeadline = sentAt.plus(message.answerTimeout)
        state = BusinessLogicState.WaitingForAnswer(messageIndex, answerDeadline)
        log("MESSAGE_SENT message=${message.messageId} sentAt=$sentAt deadline=$answerDeadline")
    }

    private fun moveToNextMessage(currentMessageIndex: Int, now: Instant) {
        if (!selectNextMessage(currentMessageIndex)) {
            finishConfig()
            return
        }

        processCurrentState(now)
    }

    private fun selectNextMessage(currentMessageIndex: Int): Boolean {
        val nextMessageIndex = currentMessageIndex + 1
        val config = currentConfig()
        if (nextMessageIndex >= config.messages.size) {
            return false
        }

        state = BusinessLogicState.WaitingForSendWindow(nextMessageIndex)
        log("NEXT_MESSAGE message=${config.messages[nextMessageIndex].messageId}")
        return true
    }

    private fun finishConfig() {
        val finishedConfigId = currentConfig().configId
        ticker.stop()
        activeConfig = null
        state = BusinessLogicState.WaitingForConfig
        log("CONFIG_FINISHED config=$finishedConfigId")
    }

    private fun currentConfig(): BusinessLogicConfig = checkNotNull(activeConfig)

    private fun log(event: String) {
        logger.log(event)
    }
}
