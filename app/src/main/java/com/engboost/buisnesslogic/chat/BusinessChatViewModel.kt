package com.engboost.buisnesslogic.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.ui.session.model.SessionAttachment
import com.engboost.buisnesslogic.ui.session.model.SessionChatUiState
import com.engboost.buisnesslogic.ui.session.model.SessionConversation
import com.engboost.buisnesslogic.ui.session.model.SessionMessage
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BusinessChatViewModel(
    private val businessLogic: BusinessLogic,
    configPath: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        SessionChatUiState(
            conversations = listOf(SessionConversation(BUSINESS_CHAT_ID, "Business logic", "", "")),
            isReplyInputEnabled = true,
        )
    )
    val uiState = _uiState.asStateFlow()
    private var openedId: String? = null

    init {
        viewModelScope.launch {
            businessLogic.messagesToUser.collect { append(BUSINESS_CHAT_ID, it, outgoing = false) }
        }
        businessLogic.start()
        businessLogic.loadConfig(configPath)
    }

    fun open(id: String?) {
        openedId = id
        if (id == null) return
        _uiState.update { state ->
            state.copy(conversations = state.conversations.map {
                if (it.id == id) it.copy(unreadCount = 0) else it
            })
        }
    }

    fun createChat(title: String): String {
        val chat = SessionConversation(UUID.randomUUID().toString(), title, "", "")
        _uiState.update { it.copy(conversations = listOf(chat) + it.conversations) }
        return chat.id
    }

    fun renameProfile(name: String) {
        _uiState.update { it.copy(profileName = name) }
    }

    fun send(text: String) {
        val id = openedId ?: return
        if (text.isBlank()) return
        // Local demo history is independent of the mock's answer window.
        append(id, text, outgoing = true)
        if (id == BUSINESS_CHAT_ID) businessLogic.sendByClient(text)
    }

    fun attach(id: String, label: String, attachment: SessionAttachment) {
        append(id, label, outgoing = true, attachment)
    }

    private fun append(id: String, text: String, outgoing: Boolean, attachment: SessionAttachment? = null) {
        val time = LocalTime.now().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        val message = SessionMessage(
            UUID.randomUUID().toString(), id, text, time, outgoing, attachment = attachment,
        )
        _uiState.update { state ->
            val chat = state.conversations.first { it.id == id }
            val updated = chat.copy(
                preview = text,
                timestamp = time,
                unreadCount = if (outgoing || openedId == id) 0 else chat.unreadCount + 1,
            )
            state.copy(
                messages = state.messages + message,
                conversations = listOf(updated) + (state.conversations - chat),
            )
        }
    }

    private companion object {
        const val BUSINESS_CHAT_ID = "active-config"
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
