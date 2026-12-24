package com.engboost.buisnesslogic.ui.session.model

data class SessionMessage(
    val id: String,
    val conversationId: String,
    val text: String,
    val timestamp: String,
    val isOutgoing: Boolean,
    val isSent: Boolean = isOutgoing,
    val attachment: SessionAttachment? = null,
)

data class SessionAttachment(val uri: String, val mimeType: String, val isVoice: Boolean = false)
