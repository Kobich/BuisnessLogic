package com.engboost.buisnesslogic.impl.core

import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfig
import com.engboost.buisnesslogic.impl.config.BusinessLogicConfigLoader
import com.engboost.buisnesslogic.impl.logging.BusinessLogicLogger
import com.engboost.buisnesslogic.impl.runtime.CurrentTimeProvider
import com.engboost.buisnesslogic.impl.runtime.Ticker
import com.engboost.buisnesslogic.impl.storage.AnswerRecord
import com.engboost.buisnesslogic.impl.storage.AnswerStorage
import java.time.Duration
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
    private val messageChannel = Channel<String>(Channel.UNLIMITED)
    private var state: State = State.NotStarted
    private var config: BusinessLogicConfig? = null

    override val messagesToUser: Flow<String> = messageChannel.receiveAsFlow()

    override fun start() {
        synchronized(lock) {
            if (state != State.NotStarted) {
                log("START_IGNORED state=${state.name}")
                return
            }

            state = State.WaitingForConfig
            log("START")
        }
    }

    override fun loadConfig(configPath: String) {
        synchronized(lock) {
            if (state == State.NotStarted) {
                log("CONFIG_IGNORED reason=not_started")
                return
            }
            if (state != State.WaitingForConfig) {
                log("CONFIG_IGNORED state=${state.name}")
                return
            }

            val loadedConfig = try {
                configLoader.load(configPath).also(::validate)
            } catch (error: Exception) {
                log("CONFIG_LOAD_FAILED path=$configPath error=${error.message}")
                return
            }

            try {
                answerStorage.startConfig(loadedConfig.configId)
            } catch (error: Exception) {
                log("ANSWER_STORAGE_START_FAILED config=${loadedConfig.configId} error=${error.message}")
            }

            config = loadedConfig
            state = State.WaitingForSendWindow(index = 0)
            log("CONFIG_LOADED config=${loadedConfig.configId} path=$configPath")
            processCurrentState(currentTimeProvider.now())

            if (state != State.WaitingForConfig) {
                ticker.start(loadedConfig.checkInterval, ::onTick)
                log("TICKER_STARTED interval=${loadedConfig.checkInterval}")
            }
        }
    }

    override fun sendByClient(message: String) {
        synchronized(lock) {
            log("USER_MESSAGE_RECEIVED")
            val currentState = state

            if (currentState !is State.WaitingForAnswer) {
                log("USER_MESSAGE_IGNORED state=${state.name}")
                return
            }

            val now = currentTimeProvider.now()
            if (now >= currentState.answerDeadline) {
                val currentMessage = currentConfig().messages[currentState.index]
                log("USER_MESSAGE_LATE question=${currentMessage.questionId} now=$now")
                moveToNextMessage(currentState.index, now)
                return
            }

            val currentConfig = currentConfig()
            val currentMessage = currentConfig.messages[currentState.index]
            val answer = AnswerRecord(
                configId = currentConfig.configId,
                questionId = currentMessage.questionId,
                answerText = message,
                answeredAt = now,
            )

            log("ANSWER_ACCEPTED question=${currentMessage.questionId} at=$now")
            try {
                answerStorage.save(answer)
                log("ANSWER_SAVED question=${currentMessage.questionId}")
            } catch (error: Exception) {
                log("ANSWER_SAVE_FAILED question=${currentMessage.questionId} error=${error.message}")
            }

            moveToNextMessage(currentState.index, now)
        }
    }

    private fun onTick() {
        synchronized(lock) {
            if (state == State.NotStarted || state == State.WaitingForConfig) {
                return
            }

            val now = currentTimeProvider.now()
            log("TICK now=$now state=${state.name}")
            processCurrentState(now)
        }
    }

    private fun processCurrentState(now: Instant) {
        while (true) {
            when (val currentState = state) {
                is State.WaitingForSendWindow -> {
                    val currentMessage = currentConfig().messages[currentState.index]
                    when {
                        now < currentMessage.sendFrom -> {
                            log("WINDOW_NOT_OPEN question=${currentMessage.questionId} from=${currentMessage.sendFrom}")
                            return
                        }

                        now >= currentMessage.sendUntil -> {
                            log("MESSAGE_SKIPPED question=${currentMessage.questionId} until=${currentMessage.sendUntil}")
                            if (!selectNextMessage(currentState.index)) {
                                finishConfig()
                                return
                            }
                        }

                        else -> {
                            sendCurrentMessage(currentState.index)
                            return
                        }
                    }
                }

                is State.WaitingForAnswer -> {
                    if (now < currentState.answerDeadline) {
                        val currentMessage = currentConfig().messages[currentState.index]
                        log("ANSWER_WAIT question=${currentMessage.questionId} deadline=${currentState.answerDeadline}")
                        return
                    }

                    val currentMessage = currentConfig().messages[currentState.index]
                    log("ANSWER_TIMEOUT question=${currentMessage.questionId} deadline=${currentState.answerDeadline}")
                    if (!selectNextMessage(currentState.index)) {
                        finishConfig()
                        return
                    }
                }

                State.NotStarted,
                State.WaitingForConfig,
                -> return
            }
        }
    }

    private fun sendCurrentMessage(index: Int) {
        val message = currentConfig().messages[index]
        log("MESSAGE_SEND question=${message.questionId}")

        if (messageChannel.trySend(message.text).isFailure) {
            log("MESSAGE_SEND_FAILED question=${message.questionId}")
            return
        }

        val sentAt = currentTimeProvider.now()
        val answerDeadline = sentAt.plus(message.answerTimeout)
        state = State.WaitingForAnswer(index, answerDeadline)
        log("MESSAGE_SENT question=${message.questionId} sentAt=$sentAt deadline=$answerDeadline")
    }

    private fun moveToNextMessage(currentIndex: Int, now: Instant) {
        if (!selectNextMessage(currentIndex)) {
            finishConfig()
            return
        }

        processCurrentState(now)
    }

    private fun selectNextMessage(currentIndex: Int): Boolean {
        val nextIndex = currentIndex + 1
        val currentConfig = currentConfig()
        if (nextIndex >= currentConfig.messages.size) {
            return false
        }

        state = State.WaitingForSendWindow(nextIndex)
        log("NEXT_MESSAGE question=${currentConfig.messages[nextIndex].questionId}")
        return true
    }

    private fun finishConfig() {
        val finishedConfigId = currentConfig().configId
        ticker.stop()
        config = null
        state = State.WaitingForConfig
        log("CONFIG_FINISHED config=$finishedConfigId")
    }

    private fun currentConfig(): BusinessLogicConfig = checkNotNull(config)

    private fun log(event: String) {
        logger.log(event)
    }

    private fun validate(config: BusinessLogicConfig) {
        require(config.configId.isNotBlank())
        require('/' !in config.configId && '\\' !in config.configId) {
            "configId must not contain path separators"
        }
        require(config.checkInterval > Duration.ZERO)
        require(config.messages.isNotEmpty())
        require(config.messages.map { it.questionId }.distinct().size == config.messages.size)
        config.messages.forEach { message ->
            require(message.questionId.isNotBlank())
            require(message.text.isNotBlank())
            require(message.sendUntil > message.sendFrom)
            require(message.answerTimeout > Duration.ZERO)
        }
    }

    private val State.name: String
        get() = when (this) {
            State.NotStarted -> "NotStarted"
            State.WaitingForConfig -> "WaitingForConfig"
            is State.WaitingForSendWindow -> "WaitingForSendWindow"
            is State.WaitingForAnswer -> "WaitingForAnswer"
        }

    private sealed interface State {
        data object NotStarted : State

        data object WaitingForConfig : State

        data class WaitingForSendWindow(val index: Int) : State

        data class WaitingForAnswer(
            val index: Int,
            val answerDeadline: Instant,
        ) : State
    }
}
