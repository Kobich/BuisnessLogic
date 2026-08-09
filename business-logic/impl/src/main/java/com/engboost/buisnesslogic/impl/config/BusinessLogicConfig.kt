package com.engboost.buisnesslogic.impl.config

import java.time.Duration
import java.time.Instant

internal data class BusinessLogicConfig(
    val configId: String,
    val checkInterval: Duration,
    val messages: List<ScheduledOutgoingMessage>,
)

internal data class ScheduledOutgoingMessage(
    val questionId: String,
    val sendFrom: Instant,
    val sendUntil: Instant,
    val answerTimeout: Duration,
    val text: String,
)
