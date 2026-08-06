package com.engboost.buisnesslogic.impl

import com.engboost.buisnesslogic.api.BusinessLogic
import java.time.Duration
import java.time.Instant

internal class BusinessLogicImpl(
    private val config: ScenarioConfig,
    private val currentTime: () -> Instant,
    private val ticker: Ticker,
    private val saveAnswer: (AnswerRecord) -> Unit,
    private val log: (String) -> Unit,
) : BusinessLogic {
    private val lock = Any()
    private var state: State = State.NotStarted
    private var sendMessageToUser: ((String) -> Unit)? = null

    init {
        require(config.configId.isNotBlank())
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

    override fun start(sendMessageToUser: (String) -> Unit) {
        synchronized(lock) {
            if (state != State.NotStarted) {
                log("START_IGNORED state=${state.name}")
                return
            }

            this.sendMessageToUser = sendMessageToUser
            log("START config=${config.configId}")
            state = State.WaitingForSendWindow(index = 0)
            processCurrentState(currentTime())

            if (state != State.Finished) {
                ticker.start(config.checkInterval, ::onTick)
                log("TICKER_STARTED interval=${config.checkInterval}")
            }
        }
    }

    override fun receiveMessageFromUser(message: String) {
        synchronized(lock) {
            log("USER_MESSAGE_RECEIVED")
            val currentState = state

            if (currentState !is State.WaitingForAnswer) {
                log("USER_MESSAGE_IGNORED state=${state.name}")
                return
            }

            val now = currentTime()
            if (now >= currentState.answerDeadline) {
                val currentMessage = config.messages[currentState.index]
                log("USER_MESSAGE_LATE question=${currentMessage.questionId} now=$now")
                moveToNextMessage(currentState.index, now)
                return
            }

            val currentMessage = config.messages[currentState.index]
            val answer = AnswerRecord(
                configId = config.configId,
                questionId = currentMessage.questionId,
                answerText = message,
                answeredAt = now,
            )

            log("ANSWER_ACCEPTED question=${currentMessage.questionId} at=$now")
            try {
                saveAnswer(answer)
                log("ANSWER_SAVED question=${currentMessage.questionId}")
            } catch (error: Exception) {
                log("ANSWER_SAVE_FAILED question=${currentMessage.questionId} error=${error.message}")
            }

            moveToNextMessage(currentState.index, now)
        }
    }

    fun close() {
        synchronized(lock) {
            if (state == State.Closed) {
                return
            }

            ticker.stop()
            sendMessageToUser = null
            state = State.Closed
            log("CLOSED")
        }
    }

    private fun onTick() {
        synchronized(lock) {
            if (state == State.NotStarted || state == State.Finished || state == State.Closed) {
                return
            }

            val now = currentTime()
            log("TICK now=$now state=${state.name}")
            processCurrentState(now)
        }
    }

    private fun processCurrentState(now: Instant) {
        while (true) {
            when (val currentState = state) {
                is State.WaitingForSendWindow -> {
                    val currentMessage = config.messages[currentState.index]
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
                        val currentMessage = config.messages[currentState.index]
                        log("ANSWER_WAIT question=${currentMessage.questionId} deadline=${currentState.answerDeadline}")
                        return
                    }

                    val currentMessage = config.messages[currentState.index]
                    log("ANSWER_TIMEOUT question=${currentMessage.questionId} deadline=${currentState.answerDeadline}")
                    if (!selectNextMessage(currentState.index)) {
                        finishConfig()
                        return
                    }
                }

                State.NotStarted,
                State.Finished,
                State.Closed,
                -> return
            }
        }
    }

    private fun sendCurrentMessage(index: Int) {
        val message = config.messages[index]
        val output = checkNotNull(sendMessageToUser)

        log("MESSAGE_SEND question=${message.questionId}")
        try {
            output(message.text)
        } catch (error: Exception) {
            log("MESSAGE_SEND_FAILED question=${message.questionId} error=${error.message}")
            return
        }

        val sentAt = currentTime()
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
        if (nextIndex >= config.messages.size) {
            return false
        }

        state = State.WaitingForSendWindow(nextIndex)
        log("NEXT_MESSAGE question=${config.messages[nextIndex].questionId}")
        return true
    }

    private fun finishConfig() {
        ticker.stop()
        state = State.Finished
        log("CONFIG_FINISHED config=${config.configId}")
    }

    private val State.name: String
        get() = when (this) {
            State.NotStarted -> "NotStarted"
            is State.WaitingForSendWindow -> "WaitingForSendWindow"
            is State.WaitingForAnswer -> "WaitingForAnswer"
            State.Finished -> "Finished"
            State.Closed -> "Closed"
        }

    private sealed interface State {
        data object NotStarted : State

        data class WaitingForSendWindow(val index: Int) : State

        data class WaitingForAnswer(
            val index: Int,
            val answerDeadline: Instant,
        ) : State

        data object Finished : State

        data object Closed : State
    }
}

internal data class ScenarioConfig(
    val configId: String,
    val checkInterval: Duration,
    val messages: List<ScheduledMessage>,
)

internal data class ScheduledMessage(
    val questionId: String,
    val sendFrom: Instant,
    val sendUntil: Instant,
    val answerTimeout: Duration,
    val text: String,
)

internal data class AnswerRecord(
    val configId: String,
    val questionId: String,
    val answerText: String,
    val answeredAt: Instant,
)

internal interface Ticker {
    fun start(interval: Duration, action: () -> Unit)

    fun stop()
}
