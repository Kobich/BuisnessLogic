package com.engboost.buisnesslogic.ui.session.model

data class SessionMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val timestamp: String,
    val isOutgoing: Boolean,
)
