package com.engboost.buisnesslogic.impl.storage

import java.time.Instant

internal data class AnswerRecord(
    val configId: String,
    val messageId: String,
    val answerText: String,
    val answeredAt: Instant,
)
