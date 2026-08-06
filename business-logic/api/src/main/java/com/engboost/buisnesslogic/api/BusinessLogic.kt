package com.engboost.buisnesslogic.api

interface BusinessLogic {
    fun start(sendMessageToUser: (String) -> Unit)

    fun receiveMessageFromUser(message: String)
}
