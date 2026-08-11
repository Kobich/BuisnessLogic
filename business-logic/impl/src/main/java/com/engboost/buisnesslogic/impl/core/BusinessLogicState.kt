package com.engboost.buisnesslogic.impl.core

import java.time.Instant

internal sealed interface BusinessLogicState {
    val name: String

    data object NotStarted : BusinessLogicState {
        override val name = "NotStarted"
    }

    data object WaitingForConfig : BusinessLogicState {
        override val name = "WaitingForConfig"
    }

    data class WaitingForSendWindow(
        val messageIndex: Int,
    ) : BusinessLogicState {
        override val name = "WaitingForSendWindow"
    }

    data class WaitingForAnswer(
        val messageIndex: Int,
        val answerDeadline: Instant,
    ) : BusinessLogicState {
        override val name = "WaitingForAnswer"
    }
}
