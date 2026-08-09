package com.engboost.buisnesslogic.impl.storage

internal interface AnswerStorage {
    fun startConfig(configId: String)

    fun save(answer: AnswerRecord)
}
