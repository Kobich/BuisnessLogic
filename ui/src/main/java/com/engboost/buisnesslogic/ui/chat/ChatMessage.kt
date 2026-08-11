package com.engboost.buisnesslogic.ui.chat

data class ChatMessage(
    val id: String,
    val text: String,
    val sender: ChatMessageSender,
)

enum class ChatMessageSender {
    USER,
    MODULE,
}
