package com.engboost.buisnesslogic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.BusinessLogicFactory
import com.engboost.buisnesslogic.ui.chat.ChatScreen
import com.engboost.buisnesslogic.ui.toolneuron.chat.ChatDrawerContent
import com.engboost.buisnesslogic.ui.toolneuron.model.Chat
import com.engboost.buisnesslogic.ui.toolneuron.model.ChatMessage
import com.engboost.buisnesslogic.ui.toolneuron.theme.ToolNeuronTheme

private const val ACTIVE_CHAT_ID = "active-config"

class MainActivity : ComponentActivity() {
    private val businessLogic: BusinessLogic by lazy {
        BusinessLogicFactory.create(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ToolNeuronTheme {
                DemoChatScreen(businessLogic)
            }
        }
    }
}

@Composable
private fun DemoChatScreen(
    businessLogic: BusinessLogic,
) {
    val createdAt = remember { System.currentTimeMillis() }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val chats = remember {
        mutableStateListOf(
            Chat(
                id = ACTIVE_CHAT_ID,
                title = "Бизнес-логика",
                modelId = "business-logic",
                modelName = "Активный конфиг",
                createdAt = createdAt,
                updatedAt = createdAt,
            ),
        )
    }
    val canSendAnswer = remember { mutableStateOf(false) }
    var selectedChatId by remember { mutableStateOf<String?>(null) }

    fun updateActiveChat() {
        val chatIndex = chats.indexOfFirst { it.id == ACTIVE_CHAT_ID }
        if (chatIndex >= 0) {
            chats[chatIndex] = chats[chatIndex].copy(
                updatedAt = System.currentTimeMillis(),
                messageCount = messages.size,
            )
        }
    }

    LaunchedEffect(businessLogic) {
        businessLogic.messagesToUser.collect { message ->
            messages += ChatMessage(
                id = "module-${messages.size}",
                chatId = ACTIVE_CHAT_ID,
                role = "assistant",
                content = message,
                timestamp = System.currentTimeMillis(),
            )
            updateActiveChat()
            canSendAnswer.value = true
        }
    }
    LaunchedEffect(businessLogic) {
        businessLogic.start()
        businessLogic.loadConfig("configs/active-config.json")
    }

    val selectedChat = chats.firstOrNull { it.id == selectedChatId }
    if (selectedChat == null) {
        ChatDrawerContent(
            chats = chats,
            currentChatId = selectedChatId,
            showNewChatAction = false,
            showApplicationLinks = false,
            chatActionsEnabled = false,
            onChatSelected = { chatId -> selectedChatId = chatId },
            onNewChat = {},
            onDeleteChat = {},
            onPinChat = { chatId, isPinned ->
                val chatIndex = chats.indexOfFirst { it.id == chatId }
                if (chatIndex >= 0) {
                    chats[chatIndex] = chats[chatIndex].copy(isPinned = isPinned)
                }
            },
            onExportChat = { _, _ -> },
            onNavigateToStore = {},
            onNavigateToGuide = {},
        )
    } else {
        ChatScreen(
            title = selectedChat.title,
            messages = messages.filter { it.chatId == selectedChat.id },
            canSend = canSendAnswer.value,
            onBack = { selectedChatId = null },
            onSend = { text ->
                messages += ChatMessage(
                    id = "user-${messages.size}",
                    chatId = selectedChat.id,
                    role = "user",
                    content = text,
                    timestamp = System.currentTimeMillis(),
                )
                updateActiveChat()
                businessLogic.sendByClient(text)
                canSendAnswer.value = false
            },
        )
    }
}
