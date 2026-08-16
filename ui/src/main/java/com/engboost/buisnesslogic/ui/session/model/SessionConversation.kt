package com.engboost.buisnesslogic.ui.session.model

data class SessionConversation(
    val id: String,
    val title: String,
    val preview: String,
    val timestamp: String,
    val unreadCount: Int = 0,
)
