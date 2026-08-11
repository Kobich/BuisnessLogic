package com.engboost.buisnesslogic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.engboost.buisnesslogic.api.BusinessLogic
import com.engboost.buisnesslogic.impl.BusinessLogicFactory
import com.engboost.buisnesslogic.ui.chat.ChatMessage
import com.engboost.buisnesslogic.ui.chat.ChatMessageSender
import com.engboost.buisnesslogic.ui.chat.ChatScreen
import com.engboost.buisnesslogic.ui.theme.BuisnessLogicTheme

class MainActivity : ComponentActivity() {
    private val businessLogic: BusinessLogic by lazy {
        BusinessLogicFactory.create(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BuisnessLogicTheme {
                DemoChatScreen(businessLogic)
            }
        }
    }
}

@Composable
private fun DemoChatScreen(
    businessLogic: BusinessLogic,
) {
    val messages = remember { mutableStateListOf<ChatMessage>() }
    val canSendAnswer = remember { mutableStateOf(false) }

    LaunchedEffect(businessLogic) {
        businessLogic.messagesToUser.collect { message ->
            messages += ChatMessage(
                id = "module-${messages.size}",
                text = message,
                sender = ChatMessageSender.MODULE,
            )
            canSendAnswer.value = true
        }
    }
    LaunchedEffect(businessLogic) {
        businessLogic.start()
        businessLogic.loadConfig("configs/active-config.json")
    }

    ChatScreen(
        messages = messages,
        canSend = canSendAnswer.value,
        onSend = { text ->
            messages += ChatMessage(
                id = "user-${messages.size}",
                text = text,
                sender = ChatMessageSender.USER,
            )
            businessLogic.sendByClient(text)
            canSendAnswer.value = false
        },
    )
}
