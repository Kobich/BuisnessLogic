package com.engboost.buisnesslogic.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.ui.session.model.SessionChatUiState
import com.engboost.buisnesslogic.ui.session.model.SessionConversation
import com.engboost.buisnesslogic.ui.session.model.SessionMessage
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BusinessChatViewModel(
    private val businessLogic: BusinessLogic,
    configPath: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(initialState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            businessLogic.messagesToUser.collect(::onModuleMessageReceived)
        }
        businessLogic.start()
        businessLogic.loadConfig(configPath)
    }

    fun onConversationOpened(conversationId: String) {
        _uiState.update { state ->
            state.copy(
                conversations = state.conversations.map { conversation ->
                    if (conversation.id == conversationId) {
                        conversation.copy(unreadCount = 0)
                    } else {
                        conversation
                    }
                },
            )
        }
    }

    fun onMessageSubmitted(message: String) {
        val text = message.trim()
        val state = _uiState.value
        if (text.isEmpty() || !state.isReplyInputEnabled) return

        val sentAt = currentTimeText()
        _uiState.update { currentState ->
            currentState.copy(
                messages = currentState.messages + SessionMessage(
                    id = "client-${currentState.messages.size}",
                    conversationId = BUSINESS_CHAT_ID,
                    text = text,
                    timestamp = sentAt,
                    isOutgoing = true,
                ),
                conversations = currentState.conversations.map { conversation ->
                    if (conversation.id == BUSINESS_CHAT_ID) {
                        conversation.copy(
                            preview = text,
                            timestamp = sentAt,
                            unreadCount = 0,
                        )
                    } else {
                        conversation
                    }
                },
                isReplyInputEnabled = false,
            )
        }
        businessLogic.sendByClient(text)
    }

    private fun onModuleMessageReceived(message: String) {
        val receivedAt = currentTimeText()
        _uiState.update { state ->
            state.copy(
                messages = state.messages + SessionMessage(
                    id = "module-${state.messages.size}",
                    conversationId = BUSINESS_CHAT_ID,
                    text = message,
                    timestamp = receivedAt,
                    isOutgoing = false,
                ),
                conversations = state.conversations.map { conversation ->
                    if (conversation.id == BUSINESS_CHAT_ID) {
                        conversation.copy(
                            preview = message,
                            timestamp = receivedAt,
                            unreadCount = 1,
                        )
                    } else {
                        conversation
                    }
                },
                isReplyInputEnabled = true,
            )
        }
    }

    private fun initialState() = SessionChatUiState(
        conversations = listOf(
            SessionConversation(
                id = BUSINESS_CHAT_ID,
                title = "Business logic",
                preview = "No messages",
                timestamp = "",
            ),
        ),
    )

    private fun currentTimeText(): String = TIME_FORMATTER.format(Instant.now())

    private companion object {
        const val BUSINESS_CHAT_ID = "active-config"

        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter
            .ofPattern("h:mm a", Locale.US)
            .withZone(ZoneId.systemDefault())
    }

    class Factory(
        private val businessLogic: BusinessLogic,
        private val configPath: String,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(BusinessChatViewModel::class.java))
            return BusinessChatViewModel(businessLogic, configPath) as T
        }
    }
}
