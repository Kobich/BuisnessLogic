package com.engboost.buisnesslogic.impl.config

import java.time.Duration

internal object BusinessLogicConfigValidator {
    fun validate(config: BusinessLogicConfig) {
        require(config.configId.isNotBlank()) { "configId must not be blank" }
        require('/' !in config.configId && '\\' !in config.configId) {
            "configId must not contain path separators"
        }
        require(config.checkInterval > Duration.ZERO) { "checkInterval must be positive" }
        require(config.messages.isNotEmpty()) { "messages must not be empty" }

        config.messages.forEach(::validateMessage)

        val messageIds = config.messages.map(ScheduledOutgoingMessage::messageId)
        require(messageIds.distinct().size == messageIds.size) { "message ids must be unique" }
    }

    private fun validateMessage(message: ScheduledOutgoingMessage) {
        require(message.messageId.isNotBlank()) { "message id must not be blank" }
        require(message.text.isNotBlank()) { "message text must not be blank" }
        require(message.sendUntil > message.sendFrom) {
            "sendUntil must be later than sendFrom for message ${message.messageId}"
        }
        require(message.answerTimeout > Duration.ZERO) {
            "answerTimeout must be positive for message ${message.messageId}"
        }
    }
}
