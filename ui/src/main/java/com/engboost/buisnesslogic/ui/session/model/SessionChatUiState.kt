package com.engboost.buisnesslogic.ui.session.model

data class SessionChatUiState(
    val conversations: List<SessionConversation> = emptyList(),
    val messages: List<SessionMessage> = emptyList(),
    val isReplyInputEnabled: Boolean = false,
    val profileName: String = "B",
)
