package com.engboost.buisnesslogic.api

import kotlinx.coroutines.flow.Flow

interface BusinessLogic {
    val messagesToUser: Flow<String>

    fun start()

    fun loadConfig(configPath: String)

    fun sendByClient(message: String)
}
